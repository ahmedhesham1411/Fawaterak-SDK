# Fawaterak App2App Android SDK — Client Integration Guide

**SDK Artifact:** `fawaterak-app2app-sdk-release.aar` (v`1.0.0`)  
**SDK Namespace:** `com.fawaterak.sdk`  
**Host Application:** `com.fawaterak.pos` (Fawaterak POS)  
**Supported Android Versions:** Android 7.0 – 17 (`minSdk = 24`, `compileSdk = 35+`)  
**Languages Supported:** Kotlin & Java (`JVM 11+`) — **Jetpack (`ActivityResultContract`)** & **Legacy (`startActivityForResult`)**

---

## Table of Contents
1. [Overview & Integration Flow](#1-overview--integration-flow)
2. [Installation & Gradle Setup (`.aar`)](#2-installation--gradle-setup-aar)
3. [Integration Styles: Jetpack vs. Legacy (Kotlin & Java)](#3-integration-styles-jetpack-vs-legacy-kotlin--java)
4. [Common Types, Enums & Response Codes](#4-common-types-enums--response-codes)
5. [All 7 Operations — Complete Request & Response Reference](#5-all-7-operations--complete-request--response-reference)
    - [5.1 `initApp` — Terminal Login, Config & Card Init](#51-initapp--terminal-login-config--card-init)
    - [5.2 `startSale` — Accept Payment](#52-startsale--accept-payment)
    - [5.3 `reprint` — Reprint Transaction Receipt](#53-reprint--reprint-transaction-receipt)
    - [5.4 `void` — Void Transaction](#54-void--void-transaction)
    - [5.5 `refund` — Refund Transaction](#55-refund--refund-transaction)
    - [5.6 `inquiry` — Check Transaction Status & Eligibility](#56-inquiry--check-transaction-status--eligibility)
    - [5.7 `reports` — Summary & Detailed Reports](#57-reports--summary--detailed-reports)
6. [Production Checklist & Troubleshooting](#6-production-checklist--troubleshooting)

---

## 1. Overview & Integration Flow

The **Fawaterak App2App SDK** (`fawaterak-app2app-sdk-release.aar`) lets your external Android application (ECR, retail cashier, hospitality, delivery, or ERP app) installed on the same PAX / Android terminal communicate with **Fawaterak POS (`com.fawaterak.pos`)** using strongly typed Kotlin/Java request and result objects.

```text
+--------------------------+   Typed FawaterakRequest    +-----------------------------+
|   Client App (Caller)    | --------------------------> | Fawaterak (com.fawaterak.pos)|
|                          |     Intent + IPC Bundle     |                             |
| Bundles SDK .aar:        |                             | SdkGatewayActivity          |
| • Jetpack Contract       | <-------------------------- | • Package & SHA-256 Verify  |
| • Classic IFawaterakSdk  |   Typed FawaterakResult /   | • Session Auth & Sale Rails |
|                          |   FileProvider itemsUri     | • Thermal Print & Reports   |
+--------------------------+                             +-----------------------------+
```

### Prerequisites on the Terminal
1. **Fawaterak POS (`com.fawaterak.pos`)** is installed and updated on the terminal.
2. **Release Security Allowlist (Production Only):**
    - **Debug builds** of Fawaterak POS allow any calling app package for quick testing.
    - **Release builds** verify the OS-reported calling package (`callingActivity`) and its **SHA-256 signing certificate fingerprint**. Share your app's `applicationId` and release SHA-256 certificate fingerprint(s) with Fawaterak before going live.

---

## 2. Installation & Gradle Setup (`.aar`)

### Step 1: Copy the `.aar` into Your App Module
Place `fawaterak-app2app-sdk-release.aar` inside your module's `libs/` folder:

```text
your-android-project/
└── app/
    ├── libs/
    │   └── fawaterak-app2app-sdk-release.aar
    └── build.gradle.kts
```

### Step 2: Add Dependencies in Gradle

**Kotlin DSL (`app/build.gradle.kts`):**
```kotlin
dependencies {
    implementation(files("libs/fawaterak-app2app-sdk-release.aar"))

    // Required AndroidX runtime libraries
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.1") // or activity-compose
}
```

**Groovy DSL (`app/build.gradle`):**
```groovy
dependencies {
    implementation files('libs/fawaterak-app2app-sdk-release.aar')

    implementation 'androidx.core:core-ktx:1.15.0'
    implementation 'androidx.activity:activity-ktx:1.10.1'
}
```

### Step 3: Package Visibility & ProGuard / R8 (Handled Automatically)
- **Android 11+ `<queries>`:** Already bundled inside the `.aar` manifest (`com.fawaterak.pos` and `com.fawaterak.pos.sdk.ENTRY`). No manual `<queries>` edit is needed unless targeting a custom host package name.
- **ProGuard / R8:** Consumer keep rules (`consumer-rules.pro`) are already bundled inside the `.aar` for `com.fawaterak.sdk.**`.
- **Java Compatibility:** The SDK targets **Java 11+** (`sourceCompatibility` / `targetCompatibility = JavaVersion.VERSION_11`) and exposes `@JvmOverloads`, `@JvmStatic`, and `@JvmField` on constructors and helpers.

### Step 4: Pre-Flight Host Check (Optional)

**Kotlin:**
```kotlin
val installed: Boolean = FawaterakSdk.isHostInstalled(context)
val gatewayReady: Boolean = FawaterakSdk.isGatewayAvailable(context)
```

**Java:**
```java
boolean installed = FawaterakSdk.isHostInstalled(context);
boolean gatewayReady = FawaterakSdk.isGatewayAvailable(context);
```

---

## 3. Integration Styles: Jetpack vs. Legacy (Kotlin & Java)

The SDK supports **both** modern Jetpack `ActivityResultContract` and legacy `startActivityForResult` / `onActivityResult`. Both construct the exact same `FawaterakRequest` and return the exact same `FawaterakResult`.

| Feature | Option A: Jetpack `ActivityResultContract` | Option B: Legacy `IFawaterakSdk` |
|---|---|---|
| **API Entry** | `FawaterakSdk.contract(config)` | `FawaterakSdk.create(context, config)` |
| **Launch Call** | `launcher.launch(request)` | `sdk.startOperation(activity, request)` or `sdk.startSale(...)`, etc. |
| **Callback Style** | Typed callback lambda / `ActivityResultCallback` | `onActivityResult(requestCode, resultCode, data)` + `sdk.parseResult(...)` |
| **Best For** | Jetpack Compose, `ComponentActivity`, `AppCompatActivity`, `Fragment` | Plain `android.app.Activity`, legacy codebases, custom `Intent` launch control via `prepareLaunch()` |

---

### Option A Setup — Jetpack `ActivityResultContract`

Register the contract during `Activity` / `Fragment` initialization (before `STARTED`).

#### Kotlin (`ComponentActivity` / `AppCompatActivity`):
```kotlin
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.fawaterak.sdk.*

class PosMainActivity : ComponentActivity() {

    private val fawaterakLauncher = registerForActivityResult(
        FawaterakSdk.contract(FawaterakSdkConfig(defaultAppId = "my-ecr-app"))
    ) { result: FawaterakResult ->
        when (result) {
            is InitAppResult -> onInitResult(result)
            is SaleResult -> onSaleResult(result)
            is ReprintResult -> onReprintResult(result)
            is VoidResult -> onVoidResult(result)
            is RefundResult -> onRefundResult(result)
            is InquiryResult -> onInquiryResult(result)
            is ReportsResult -> {
                val items = FawaterakSdk.readReportItems(this, result)
                onReportsResult(result, items)
            }
        }
    }

    // In Jetpack Compose inside a @Composable, you can also use:
    // val launcher = rememberLauncherForActivityResult(FawaterakSdk.contract()) { result -> ... }
}
```

#### Java (`AppCompatActivity` / `ComponentActivity`):
```java
import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;
import com.fawaterak.sdk.*;
import java.util.List;

public class JetpackJavaPosActivity extends AppCompatActivity {

    private final ActivityResultLauncher<FawaterakRequest> fawaterakLauncher =
        registerForActivityResult(FawaterakSdk.contract(), result -> {
            if (result instanceof InitAppResult) {
                onInitResult((InitAppResult) result);
            } else if (result instanceof SaleResult) {
                onSaleResult((SaleResult) result);
            } else if (result instanceof ReprintResult) {
                onReprintResult((ReprintResult) result);
            } else if (result instanceof VoidResult) {
                onVoidResult((VoidResult) result);
            } else if (result instanceof RefundResult) {
                onRefundResult((RefundResult) result);
            } else if (result instanceof InquiryResult) {
                onInquiryResult((InquiryResult) result);
            } else if (result instanceof ReportsResult) {
                ReportsResult reports = (ReportsResult) result;
                List<ReportTransactionItem> items = FawaterakSdk.readReportItems(this, reports);
                onReportsResult(reports, items);
            }
        });
}
```

> **Automatic Pre-Flight Errors:** `FawaterakSdk.contract()` validates parameters and checks host availability before launching Fawaterak. On error (`ERR_INVALID_ARGS` `-7` or `ERR_NOT_INSTALLED` `-4`), your callback receives a typed error `FawaterakResult` synchronously without starting another Activity.

---

### Option B Setup — Legacy `IFawaterakSdk` (`startActivityForResult` / `onActivityResult`)

Works with any `android.app.Activity` in Kotlin or Java. Calling `startOperation(...)` (or typed shortcuts like `initApp`, `startSale`, `reprint`, `voidTransaction`, `refund`, `inquiry`, `reports`) returns:
- **`null`** if Fawaterak POS launched (the result arrives later in `onActivityResult`).
- **A non-null `FawaterakResult`** immediately if pre-flight validation failed or Fawaterak POS is missing.

#### Kotlin (Legacy `Activity`):
```kotlin
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.fawaterak.sdk.*

class LegacyKotlinPosActivity : Activity() {

    private lateinit var fawaterakSdk: IFawaterakSdk

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fawaterakSdk = FawaterakSdk.create(
            context = this,
            config = FawaterakSdkConfig(defaultAppId = packageName)
        )
    }

    private fun launch(request: FawaterakRequest) {
        val immediateError = fawaterakSdk.startOperation(this, request)
        if (immediateError != null) {
            handleResult(immediateError)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val result = fawaterakSdk.parseResult(requestCode, resultCode, data) ?: return
        handleResult(result)
    }

    private fun handleResult(result: FawaterakResult) {
        when (result) {
            is InitAppResult -> { /* ... */ }
            is SaleResult -> { /* ... */ }
            is ReprintResult -> { /* ... */ }
            is VoidResult -> { /* ... */ }
            is RefundResult -> { /* ... */ }
            is InquiryResult -> { /* ... */ }
            is ReportsResult -> {
                val items = fawaterakSdk.readReportItems(result)
                /* ... */
            }
        }
    }
}
```

#### Java (Legacy `Activity`):
```java
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import com.fawaterak.sdk.*;
import java.util.List;

public class LegacyJavaPosActivity extends Activity {

    private IFawaterakSdk fawaterakSdk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fawaterakSdk = FawaterakSdk.create(
            this,
            new FawaterakSdkConfig("com.fawaterak.pos", getPackageName())
        );
    }

    private void launch(FawaterakRequest request) {
        FawaterakResult immediateError = fawaterakSdk.startOperation(this, request);
        if (immediateError != null) {
            handleResult(immediateError);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        FawaterakResult result = fawaterakSdk.parseResult(requestCode, resultCode, data);
        if (result == null) return;
        handleResult(result);
    }

    private void handleResult(FawaterakResult result) {
        if (result instanceof ReportsResult) {
            ReportsResult reports = (ReportsResult) result;
            List<ReportTransactionItem> items = fawaterakSdk.readReportItems(reports);
            // ...
        }
        // Handle InitAppResult, SaleResult, ReprintResult, VoidResult, RefundResult, InquiryResult
    }
}
```

> **Alternative Custom Launcher (`prepareLaunch`):** If you want to build the `Intent` yourself and launch with a custom flow, call `SdkPreparedLaunch prepared = fawaterakSdk.prepareLaunch(request)` — it returns `SdkPreparedLaunch.Ready(intent)` or `SdkPreparedLaunch.ImmediateError(errorResult)`. Notice `IFawaterakSdk` also provides convenience wrappers: `initApp(...)`, `startSale(...)`, `reprint(...)`, `voidTransaction(...)`, `refund(...)`, `inquiry(...)`, `reports(...)`.

---

## 4. Common Types, Enums & Response Codes

### Base Request Properties (`FawaterakRequest`)
Every `*Request` inherits these optional base parameters (usually omitted because the SDK fills `callerPackage` automatically):

| Property | Type | Default | Description |
|---|---|---|---|
| `appId` | `String` | `""` | Partner app identifier (falls back to `FawaterakSdkConfig.defaultAppId`). |
| `callerPackage` | `String` | `""` | Automatically populated by the SDK with `context.packageName`. |
| `uiMode` | `UiMode` | `UiMode.AUTO` | `AUTO`, `HEADLESS`, or `INTERACTIVE`. Controls whether optional UI prompts/screens appear. |
| `extraBundle` | `Bundle?` | `null` | Optional `Bundle` forwarded alongside the request. |

Helper method on every request: `request.validate(): String?` (returns `null` when valid) and `request.isValid(): Boolean`.

---

### Base Response Properties (`FawaterakResult`)
Every `*Result` returned to your app exposes:

| Property | Type | Java Getter | Description |
|---|---|---|---|
| `operationType` | `OperationType` | `getOperationType()` | `INIT_APP`, `SALE`, `REPRINT`, `VOID`, `REFUND`, `INQUIRY`, or `REPORTS`. |
| `rspCode` | `Int` | `getRspCode()` | Status code from `SdkResultCode` (`0` = success). |
| `rspMsg` | `String` | `getRspMsg()` | Human-readable result or error message. |
| `backendErrorCode` | `Int?` | `getBackendErrorCode()` | Optional backend HTTP/API error code when a server call fails. |
| `extraBundle` | `Bundle?` | `getExtraBundle()` | Optional metadata returned from Fawaterak. |
| `isSuccess` | `Boolean` | `isSuccess()` | Convenience flag (`rspCode == SdkResultCode.SUCC`). |

---

### Response Codes (`SdkResultCode`)

| Code | Constant | Default Message | Recommended Client Handling |
|---|---|---|---|
| `0` | `SUCC` | `"Success"` | Process operation result normally. |
| `-1` | `ERR_TRANS_TIMEOUT` | `"Transaction timed out"` | Do **not** blindly retry a sale—run `InquiryRequest(ecrRef = ...)` to confirm final state. |
| `-2` | `ERR_TRANS_CANCEL` | `"Operation cancelled"` | Cashier or customer pressed back/cancel. Safe to retry or cancel order. |
| `-3` | `ERR_TRANS_FAIL` | `"Operation failed"` | Payment declined, transaction ineligible, or server error. Display `rspMsg`. |
| `-4` | `ERR_NOT_INSTALLED` | `"Fawaterak app is not installed"` | Prompt operator to install or update Fawaterak POS (`com.fawaterak.pos`). |
| `-5` | `ERR_AUTH_REQUIRED` | `"Terminal session is not authenticated"` | Invoke `InitAppRequest(terminalId, password)` to log in and sync config. |
| `-6` | `ERR_UNAUTHORIZED_CALLER` | `"Caller application is not authorized"` | Your package/SHA-256 certificate is not allowlisted on a release build. |
| `-7` | `ERR_INVALID_ARGS` | `"Invalid request parameters"` | Fix client inputs shown in `rspMsg` (e.g., invalid amount or missing ref). |
| `-8` | `ERR_PRINTER_FAIL` | `"Thermal printer error"` | Paper out / hardware busy (`printerStatusCode` available on `ReprintResult`). Offer reprint retry. |
| `-101` | `ERR_UNKNOWN` | `"Unknown error"` | Log `rspMsg` and reconcile via `inquiry` if a transaction was in progress. |

---

### Enums & Value Types

- **`OperationType`:** `INIT_APP`, `SALE`, `REPRINT`, `VOID`, `REFUND`, `INQUIRY`, `REPORTS`
- **`UiMode`:**
    - `UiMode.AUTO` — Balanced default: runs silent/direct where configured, shows Fawaterak UI where required (e.g., payment method selection, card PIN/tap, receipt screen, refund reason sheet when reason is omitted).
    - `UiMode.HEADLESS` — Suppresses optional Fawaterak confirmation/receipt/preview screens (`showReceiptScreen`, `showConfirmUi`, etc.). Note: hardware card PIN/tap UI and `initApp` branded screens still run as required.
    - `UiMode.INTERACTIVE` — Forces interactive Fawaterak UI where available (`Reprint`, `Inquiry`, `Reports`, payment method picker).
- **`PaymentRail`:** `ALL`, `CARD`, `INSTALLMENT`, `QR_WALLET`, `INSTAPAY`
- **`ReceiptCopyOption`:** `MERCHANT`, `CUSTOMER`, `BOTH`
- **`ReportScope`:** `SUMMARY`, `DETAILED`, `BOTH`
- **`ReprintTarget`:**
    - Kotlin: `ReprintTarget.LastTransaction`, `ReprintTarget.ByIntentKey(intentKey)`, `ReprintTarget.ByEcrRef(ecrRef)`
    - Java: `ReprintTarget.LAST_TRANSACTION`, `new ReprintTarget.ByIntentKey(intentKey)`, `new ReprintTarget.ByEcrRef(ecrRef)`

> **Money Unit Convention:** All currency amounts (`amountMinorUnits`, `discountMinorUnits`, `refundedAmountMinorUnits`, `netSalesMinorUnits`, `ReportMetric.amountMinorUnits`, `ReportTransactionItem.amountMinorUnits`) are **integers in minor units (piastres)** — e.g., `15000L` = `150.00 EGP`.

---

## 5. All 7 Operations — Complete Request & Response Reference

### 5.1 `initApp` — Terminal Login, Config & Card Init

Authenticates Fawaterak POS using `terminalId` and `password` on a dedicated **Fawaterak logo-only screen**, downloads merchant & payment configuration, initializes the PAX card payment application (`com.ebe.edc.fawaterak`) if installed and requested, and on success displays a **5-second redirect countdown screen** before returning `InitAppResult` to your app.

> Call `initApp` at app startup or whenever any operation returns `SdkResultCode.ERR_AUTH_REQUIRED` (`-5`).

#### Request: `InitAppRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `terminalId` | `String` | — | **Yes** | Must not be blank. Supports Western and Arabic digits (normalized automatically). |
| `password` | `String` | — | **Yes** | Must not be blank. Masked in `toString()`. |
| `initCardTerminal` | `Boolean` | `true` | No | Initializes the EBE card payment module if installed on the terminal (if card app is absent, digital rails remain ready). |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `InitAppResult`
*(Includes base `FawaterakResult` fields: `operationType`, `rspCode`, `rspMsg`, `backendErrorCode`, `extraBundle`, `isSuccess`)*

| Field | Type | Default | Description |
|---|---|---|---|
| `isReady` | `Boolean` | `false` | `true` when logged in, config loaded, and (if card init ran) card module is ready. |
| `isLoggedIn` | `Boolean` | `false` | `true` when backend authentication succeeded. |
| `isCardModuleReady` | `Boolean` | `false` | `true` when the EBE card payment module initialized successfully. |
| `merchantName` | `String?` | `null` | Merchant/profile display name from terminal config. |
| `merchantId` | `String?` | `null` | Payment merchant ID (`MID`). |
| `terminalId` | `String?` | `null` | Resolved payment terminal ID (`TID`). |
| `fleetTerminalId` | `String?` | `null` | Fleet terminal ID from terminal config (if assigned). |
| `currency` | `String` | `"EGP"` | Settlement/display currency code. |
| `enabledPaymentMethods` | `List<PaymentMethodInfo>` | `emptyList()` | Enabled rails (`code`, `label`, `category: PaymentRail`), e.g. `card`, `wallet`, `instapay`, `souhoola`, `aman`, `contact`, `valu`. |

#### Code Examples — `initApp`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun initTerminal(terminalId: String, password: String) {
    val request = InitAppRequest(
        terminalId = terminalId,
        password = password,
        initCardTerminal = true
    )
    fawaterakLauncher.launch(request)
}

private fun onInitResult(result: InitAppResult) {
    if (result.isSuccess && result.isReady) {
        val methods = result.enabledPaymentMethods.joinToString { "${it.label} [${it.category}]" }
        Log.d("POS", "Ready: ${result.merchantName}, TID=${result.terminalId}, rails=$methods")
    } else {
        Log.e("POS", "Init failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun initTerminalLegacy(terminalId: String, password: String) {
    val request = InitAppRequest(terminalId = terminalId, password = password)
    fawaterakSdk.initApp(this, request)?.let { immediateError ->
        onInitResult(immediateError as InitAppResult)
    }
}
// In onActivityResult -> parseResult(...) returns InitAppResult
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void initTerminal(String terminalId, String password) {
    InitAppRequest request = new InitAppRequest(terminalId, password, true);
    FawaterakResult immediateError = fawaterakSdk.initApp(this, request);
    if (immediateError != null) {
        onInitResult((InitAppResult) immediateError);
    }
}

private void onInitResult(InitAppResult result) {
    if (result.isSuccess() && result.isReady()) {
        for (PaymentMethodInfo method : result.getEnabledPaymentMethods()) {
            Log.d("POS", "Method: " + method.getCode() + " (" + method.getCategory() + ")");
        }
        Log.d("POS", "Merchant: " + result.getMerchantName() + " TID=" + result.getTerminalId());
    } else {
        Log.e("POS", "Init error [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

### 5.2 `startSale` — Accept Payment

Starts a payment in Fawaterak POS.
- **Direct Card Shortcut:** When `paymentRailFilter = PaymentRail.CARD` and `uiMode != UiMode.INTERACTIVE`, Fawaterak skips the payment-rail picker and launches card payment directly.
- **Amount Limits:** `amountMinorUnits > 0`, `discountMinorUnits >= 0`, `discountMinorUnits < amountMinorUnits`, and **net amount (`amountMinorUnits - discountMinorUnits`) must be between `30` (0.30 EGP) and `100_000_000` (1,000,000.00 EGP)**.
- **Receipt Behavior:** When `showReceiptScreen = true` (and `uiMode != UiMode.HEADLESS`), Fawaterak displays the branded digital receipt screen (where the cashier can print/close). When `showReceiptScreen = false` or `uiMode = UiMode.HEADLESS`, if `needReceipt = true` and the sale succeeded, Fawaterak prints silently and immediately returns `SaleResult`.

#### Request: `SaleRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `amountMinorUnits` | `Long` | — | **Yes** | Total order amount in minor units (`> 0`). E.g. `15000L` = `150.00 EGP`. |
| `currency` | `String` | `"EGP"` | Yes | Must not be blank. |
| `ecrRefNo` | `String` | — | **Yes** | Your unique order/invoice reference (stored and echoed in results/inquiries). |
| `paymentRailFilter` | `PaymentRail` | `PaymentRail.ALL` | No | `ALL` (picker), `CARD`, `INSTALLMENT`, `QR_WALLET`, or `INSTAPAY`. |
| `discountMinorUnits` | `Long` | `0L` | No | Optional discount (`>= 0` and `< amountMinorUnits`). Net amount must be `30..100_000_000`. |
| `needReceipt` | `Boolean` | `true` | No | Whether to auto-print thermal receipt when running without receipt screen UI. |
| `showReceiptScreen` | `Boolean` | `true` | No | Show Fawaterak digital receipt screen after payment (`false` in `HEADLESS`). |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `SaleResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `intentKey` | `String?` | `null` | Fawaterak transaction intent key (save for `inquiry`, `reprint`, `void`, `refund`). |
| `transactionId` | `Long?` | `null` | Numeric Fawaterak transaction ID. |
| `ecrRef` | `String?` | `null` | Echoed/resolved ECR order reference (`ecrRefNo`). |
| `amountMinorUnits` | `Long` | `0L` | Paid/authorized net amount in minor units. |
| `currency` | `String` | `"EGP"` | Transaction currency code. |
| `paymentMethod` | `String?` | `null` | Payment rail or card scheme name (e.g., `"VISA"`, `"MASTER"`, `"Card"`, `"InstaPay"`). |
| `refNo` | `String?` | `null` | Acquirer/provider RRN or payment reference number. |
| `authCode` | `String?` | `null` | Card authorization code (card payments). |
| `stan` | `String?` | `null` | System Trace Audit Number (card payments). |
| `voucherNo` | `Long?` | `null` | Card terminal voucher number (card payments). |
| `batchNo` | `Long?` | `null` | Card terminal batch number (card payments). |
| `cardNoMasked` | `String?` | `null` | Masked PAN (e.g., `"123456******6789"`). |
| `transTime` | `String?` | `null` | Timestamp of payment authorization/completion. |
| `status` | `Int` | `0` | Numeric status code (e.g., `1` = Paid). |
| `statusLabel` | `String?` | `null` | Human-readable status label (e.g., `"Paid"`, `"Failed"`). |

#### Code Examples — `startSale`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun startOrderPayment(orderRef: String, amountPiastres: Long) {
    val request = SaleRequest(
        amountMinorUnits = amountPiastres, // 15000L = 150.00 EGP
        currency = "EGP",
        ecrRefNo = orderRef,               // e.g. "ORD-2026-0041"
        paymentRailFilter = PaymentRail.ALL,
        discountMinorUnits = 0L,
        needReceipt = true,
        showReceiptScreen = true
    )
    fawaterakLauncher.launch(request)
}

private fun onSaleResult(result: SaleResult) {
    if (result.isSuccess) {
        savePaymentRecord(
            ecrRef = result.ecrRef,
            intentKey = result.intentKey,
            txId = result.transactionId,
            refNo = result.refNo,
            card = result.cardNoMasked
        )
    } else if (result.rspCode == SdkResultCode.ERR_TRANS_TIMEOUT) {
        // Reconcile status with inquiry before retrying!
        checkOrderStatus(ecrRef = result.ecrRef ?: lastOrderRef)
    } else {
        Log.e("POS", "Sale failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun startOrderPaymentLegacy(orderRef: String, amountPiastres: Long) {
    val request = SaleRequest(
        amountMinorUnits = amountPiastres,
        currency = "EGP",
        ecrRefNo = orderRef,
        paymentRailFilter = PaymentRail.CARD
    )
    fawaterakSdk.startSale(this, request)?.let { immediateError ->
        onSaleResult(immediateError as SaleResult)
    }
}
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void startOrderPayment(String orderRef, long amountPiastres) {
    SaleRequest request = new SaleRequest(
        amountPiastres,     // amountMinorUnits
        "EGP",              // currency
        orderRef,           // ecrRefNo
        PaymentRail.ALL,    // paymentRailFilter
        0L,                 // discountMinorUnits
        true,               // needReceipt
        true                // showReceiptScreen
    );
    FawaterakResult immediateError = fawaterakSdk.startSale(this, request);
    if (immediateError != null) {
        onSaleResult((SaleResult) immediateError);
    }
}

private void onSaleResult(SaleResult result) {
    if (result.isSuccess()) {
        Log.d("POS", "Paid " + result.getAmountMinorUnits() + " " + result.getCurrency()
            + " intentKey=" + result.getIntentKey()
            + " refNo=" + result.getRefNo()
            + " card=" + result.getCardNoMasked());
    } else {
        Log.e("POS", "Sale failed [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

### 5.3 `reprint` — Reprint Transaction Receipt

Reprints the latest transaction or a specific transaction looked up by `intentKey` or `ecrRef`.
- Prints silently on the terminal thermal printer by default (`showUi = false`).
- Opens the digital receipt preview screen inside Fawaterak when `showUi = true` or `uiMode = UiMode.INTERACTIVE`.

#### Request: `ReprintRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `target` | `ReprintTarget` | `ReprintTarget.LastTransaction` | No | `LastTransaction` (`LAST_TRANSACTION` in Java), `ByIntentKey(key)`, or `ByEcrRef(ref)`. Values must not be blank. |
| `copyType` | `ReceiptCopyOption` | `ReceiptCopyOption.BOTH` | No | `MERCHANT`, `CUSTOMER`, or `BOTH`. |
| `showUi` | `Boolean` | `false` | No | When `true` (or `uiMode = INTERACTIVE`), shows receipt preview UI instead of printing silently. |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `ReprintResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `intentKey` | `String?` | `null` | Resolved `intentKey` of the printed transaction. |
| `printedCopyType` | `ReceiptCopyOption` | `ReceiptCopyOption.BOTH` | Copy option processed (`MERCHANT`, `CUSTOMER`, `BOTH`). |
| `printerStatusCode` | `Int` | `0` | PAX Neptune printer status (`0` on success; non-zero when `rspCode == ERR_PRINTER_FAIL`). |

#### Code Examples — `reprint`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun reprintOrder(ecrRef: String) {
    val request = ReprintRequest(
        target = ReprintTarget.ByEcrRef(ecrRef),
        // Or: ReprintTarget.ByIntentKey(intentKey)
        // Or: ReprintTarget.LastTransaction
        copyType = ReceiptCopyOption.BOTH,
        showUi = false
    )
    fawaterakLauncher.launch(request)
}

private fun onReprintResult(result: ReprintResult) {
    if (result.isSuccess) {
        Log.d("POS", "Printed ${result.printedCopyType} for ${result.intentKey}")
    } else if (result.rspCode == SdkResultCode.ERR_PRINTER_FAIL) {
        Log.e("POS", "Printer error code=${result.printerStatusCode}: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun reprintLastLegacy() {
    val request = ReprintRequest(
        target = ReprintTarget.LastTransaction,
        copyType = ReceiptCopyOption.CUSTOMER,
        showUi = false
    )
    fawaterakSdk.reprint(this, request)?.let { err ->
        onReprintResult(err as ReprintResult)
    }
}
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void reprintByEcrRef(String ecrRef) {
    ReprintRequest request = new ReprintRequest(
        new ReprintTarget.ByEcrRef(ecrRef),
        // Or: ReprintTarget.LAST_TRANSACTION
        ReceiptCopyOption.BOTH,
        false // showUi
    );
    FawaterakResult immediateError = fawaterakSdk.reprint(this, request);
    if (immediateError != null) {
        onReprintResult((ReprintResult) immediateError);
    }
}

private void onReprintResult(ReprintResult result) {
    if (result.isSuccess()) {
        Log.d("POS", "Reprinted " + result.getPrintedCopyType() + " intent=" + result.getIntentKey());
    } else {
        Log.e("POS", "Reprint failed [" + result.getRspCode()
            + "] printerCode=" + result.getPrinterStatusCode() + ": " + result.getRspMsg());
    }
}
```

---

### 5.4 `void` — Void Transaction

Voids an eligible same-day / unsettled transaction (Card or digital).
- Looks up the transaction prioritizing `ecrRef` if supplied, otherwise `intentKey`.
- Verifies the transaction is not already voided and `accVoid == true` (otherwise returns `ERR_TRANS_FAIL` `-3`).
- Runs immediately by default (`showConfirmUi = false`), or displays Fawaterak's confirmation prompt when `showConfirmUi = true` (and `uiMode != UiMode.HEADLESS`).

#### Request: `VoidRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `intentKey` | `String?` | `null` | One of `intentKey` / `ecrRef` | Fawaterak `intentKey` from `SaleResult` or `InquiryResult`. |
| `ecrRef` | `String?` | `null` | One of `intentKey` / `ecrRef` | Your original `ecrRefNo` (prioritized when provided). |
| `reason` | `String?` | `null` | No | Optional internal/audit reason string. |
| `needReceipt` | `Boolean` | `true` | No | Prints void receipt on thermal printer (best effort). |
| `showConfirmUi` | `Boolean` | `false` | No | Shows confirmation dialog inside Fawaterak when `true` (ignored in `HEADLESS`). |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `VoidResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `intentKey` | `String?` | `null` | Voided transaction `intentKey`. |
| `transactionId` | `Long?` | `null` | Numeric transaction ID. |
| `ecrRef` | `String?` | `null` | Original order `ecrRef`. |
| `refNo` | `String?` | `null` | Void RRN / payment reference. |
| `authCode` | `String?` | `null` | Card authorization code (card voids). |
| `cardNoMasked` | `String?` | `null` | Masked PAN (card voids). |
| `status` | `Int` | `0` | Updated status code (e.g., `9` = Voided). |
| `statusLabel` | `String?` | `null` | Updated status label (e.g., `"Voided"`). |
| `amountMinorUnits` | `Long` | `0L` | Voided amount in minor units. |
| `currency` | `String` | `"EGP"` | Currency code. |

#### Code Examples — `void`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun voidOrder(ecrRef: String, intentKey: String?) {
    val request = VoidRequest(
        intentKey = intentKey,
        ecrRef = ecrRef,
        reason = "Cashier cancelled order",
        needReceipt = true,
        showConfirmUi = true
    )
    fawaterakLauncher.launch(request)
}

private fun onVoidResult(result: VoidResult) {
    if (result.isSuccess) {
        Log.d("POS", "Voided ${result.ecrRef}: amount=${result.amountMinorUnits}, status=${result.statusLabel}")
    } else {
        Log.e("POS", "Void failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun voidOrderHeadlessLegacy(intentKey: String) {
    val request = VoidRequest(
        intentKey = intentKey,
        needReceipt = true,
        showConfirmUi = false,
        uiMode = UiMode.HEADLESS
    )
    fawaterakSdk.voidTransaction(this, request)?.let { err ->
        onVoidResult(err as VoidResult)
    }
}
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void voidOrder(String ecrRef, String intentKey) {
    VoidRequest request = new VoidRequest(
        intentKey,
        ecrRef,
        "Customer cancelled",
        true,   // needReceipt
        false   // showConfirmUi
    );
    FawaterakResult immediateError = fawaterakSdk.voidTransaction(this, request);
    if (immediateError != null) {
        onVoidResult((VoidResult) immediateError);
    }
}

private void onVoidResult(VoidResult result) {
    if (result.isSuccess()) {
        Log.d("POS", "Voided status=" + result.getStatusLabel() + " refNo=" + result.getRefNo());
    } else {
        Log.e("POS", "Void failed [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

### 5.5 `refund` — Refund Transaction

Refunds an eligible settled transaction (Card or digital).
- Resolves the transaction prioritizing `ecrRef`, otherwise `intentKey`, and verifies `accRefund == true` and not already refunded.
- **Reason Handling:**
    - If `reason` is non-blank, the refund executes immediately without prompting.
    - If `reason` is `null` or blank and `uiMode != UiMode.HEADLESS`, Fawaterak fetches server refund reasons and displays the Refund Reason bottom sheet.
    - In `UiMode.HEADLESS`, `reason` is **required** (otherwise returns `ERR_INVALID_ARGS` `-7`).

#### Request: `RefundRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `intentKey` | `String?` | `null` | One of `intentKey` / `ecrRef` | Fawaterak `intentKey`. |
| `ecrRef` | `String?` | `null` | One of `intentKey` / `ecrRef` | Partner `ecrRefNo` (prioritized when provided). |
| `reason` | `String?` | `null` | Required in `HEADLESS` | Refund reason text; when blank in `AUTO`/`INTERACTIVE`, UI picker is shown. |
| `needReceipt` | `Boolean` | `true` | No | Prints refund receipt on thermal printer (best effort). |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `RefundResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `intentKey` | `String?` | `null` | Refunded transaction `intentKey`. |
| `transactionId` | `Long?` | `null` | Numeric transaction ID. |
| `ecrRef` | `String?` | `null` | Original order `ecrRef`. |
| `refNo` | `String?` | `null` | Refund RRN / provider reference. |
| `authCode` | `String?` | `null` | Card authorization code (card refunds). |
| `cardNoMasked` | `String?` | `null` | Masked PAN (card refunds). |
| `refundedAmountMinorUnits` | `Long` | `0L` | Refunded amount in minor units. |
| `currency` | `String` | `"EGP"` | Currency code. |
| `reason` | `String?` | `null` | Applied refund reason string. |
| `status` | `Int` | `0` | Updated status code (e.g., `3` = Refunded). |
| `statusLabel` | `String?` | `null` | Updated status label (e.g., `"Refunded"`). |

#### Code Examples — `refund`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun refundOrder(ecrRef: String, reason: String? = null) {
    val request = RefundRequest(
        ecrRef = ecrRef,
        reason = reason, // Pass null to let Fawaterak show reason picker in AUTO mode
        needReceipt = true
    )
    fawaterakLauncher.launch(request)
}

private fun onRefundResult(result: RefundResult) {
    if (result.isSuccess) {
        Log.d(
            "POS",
            "Refunded ${result.refundedAmountMinorUnits} ${result.currency}, " +
                "status=${result.statusLabel}, reason=${result.reason}"
        )
    } else {
        Log.e("POS", "Refund failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun refundOrderHeadlessLegacy(intentKey: String) {
    val request = RefundRequest(
        intentKey = intentKey,
        reason = "Customer returned item",
        needReceipt = true,
        uiMode = UiMode.HEADLESS
    )
    fawaterakSdk.refund(this, request)?.let { err ->
        onRefundResult(err as RefundResult)
    }
}
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void refundOrder(String intentKey, String ecrRef, String reason) {
    RefundRequest request = new RefundRequest(
        intentKey,
        ecrRef,
        reason,
        true // needReceipt
    );
    FawaterakResult immediateError = fawaterakSdk.refund(this, request);
    if (immediateError != null) {
        onRefundResult((RefundResult) immediateError);
    }
}

private void onRefundResult(RefundResult result) {
    if (result.isSuccess()) {
        Log.d("POS", "Refunded " + result.getRefundedAmountMinorUnits()
            + " " + result.getCurrency() + " reason=" + result.getReason());
    } else {
        Log.e("POS", "Refund failed [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

### 5.6 `inquiry` — Check Transaction Status & Eligibility

Queries Fawaterak POS for live transaction status, card/reference metadata, and void/refund eligibility (`canVoid`, `canRefund`).
- **Lookup Priority:** If `ecrRef` is supplied, Fawaterak queries by `ecrRef` first; otherwise it queries by `intentKey`, then `transactionId`.
- **Silent vs. UI Mode:** Runs silently by default (`showUi = false`). When `showUi = true` or `uiMode = UiMode.INTERACTIVE`, Fawaterak opens the read-only **Transaction Details** screen (with a top Back button and a direct **Print receipt** button, hiding Void/Refund action buttons), and returns `InquiryResult` when the user navigates back.

#### Request: `InquiryRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `intentKey` | `String?` | `null` | At least one identifier | Fawaterak `intentKey` (checked if `ecrRef` is omitted). |
| `transactionId` | `String?` | `null` | At least one identifier | Numeric/string transaction ID (fallback when `ecrRef` and `intentKey` are absent). |
| `ecrRef` | `String?` | `null` | At least one identifier | Your `ecrRefNo` (**prioritized first** whenever non-blank). |
| `showUi` | `Boolean` | `false` | No | Opens Fawaterak's Transaction Details + Print Receipt UI when `true` or `INTERACTIVE`. |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `InquiryResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `intentKey` | `String?` | `null` | Transaction `intentKey`. |
| `transactionId` | `Long?` | `null` | Primary transaction ID (`detail.id ?: detail.transactionId`). |
| `trId` | `Long?` | `null` | Backend `trId` reference. |
| `status` | `Int` | `0` | Numeric status (`1` = Paid, `3` = Refunded, `9` = Voided, etc.). |
| `statusLabel` | `String?` | `null` | Status label (`"Paid"`, `"Void"`, `"Refunded"`, etc.). |
| `paid` | `Boolean` | `false` | `true` when paid/settled (even if later checked before/during eligibility). |
| `amountMinorUnits` | `Long` | `0L` | Transaction amount in minor units. |
| `currency` | `String` | `"EGP"` | Currency code. |
| `paymentMethod` | `String?` | `null` | Payment method label. |
| `paymentReference` | `String?` | `null` | Provider payment reference. |
| `ecrRef` | `String?` | `null` | Partner `ecrRef`. |
| `refNo` | `String?` | `null` | RRN / payment reference. |
| `authCode` | `String?` | `null` | Card authorization code. |
| `stan` | `String?` | `null` | Card STAN. |
| `cardNoMasked` | `String?` | `null` | Masked PAN. |
| `canVoid` | `Boolean` | `false` | `true` only if paid, not voided/refunded, and backend `accVoid == true`. |
| `canRefund` | `Boolean` | `false` | `true` only if paid, not voided/refunded, and backend `accRefund == true`. |
| `paidAt` | `String?` | `null` | Timestamp when paid. |
| `createdAt` | `String?` | `null` | Timestamp when created. |

#### Code Examples — `inquiry`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun checkOrderStatus(ecrRef: String, showUi: Boolean = false) {
    val request = InquiryRequest(
        ecrRef = ecrRef,
        showUi = showUi
    )
    fawaterakLauncher.launch(request)
}

private fun onInquiryResult(result: InquiryResult) {
    if (result.isSuccess) {
        Log.d(
            "POS",
            "Order=${result.ecrRef} paid=${result.paid} status=${result.statusLabel} " +
                "canVoid=${result.canVoid} canRefund=${result.canRefund}"
        )
    } else {
        Log.e("POS", "Inquiry failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun checkOrderStatusLegacy(intentKey: String?, transactionId: String?, ecrRef: String?) {
    val request = InquiryRequest(
        intentKey = intentKey,
        transactionId = transactionId,
        ecrRef = ecrRef,
        showUi = true // Opens details + print screen in Fawaterak
    )
    fawaterakSdk.inquiry(this, request)?.let { err ->
        onInquiryResult(err as InquiryResult)
    }
}
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void checkOrderStatus(String ecrRef) {
    InquiryRequest request = new InquiryRequest(
        null,   // intentKey
        null,   // transactionId
        ecrRef, // ecrRef (prioritized)
        false   // showUi
    );
    FawaterakResult immediateError = fawaterakSdk.inquiry(this, request);
    if (immediateError != null) {
        onInquiryResult((InquiryResult) immediateError);
    }
}

private void onInquiryResult(InquiryResult result) {
    if (result.isSuccess()) {
        Log.d("POS", "Paid=" + result.getPaid()
            + " canVoid=" + result.getCanVoid()
            + " canRefund=" + result.getCanRefund()
            + " amount=" + result.getAmountMinorUnits());
    } else {
        Log.e("POS", "Inquiry failed [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

### 5.7 `reports` — Summary & Detailed Reports

Fetches POS summary totals (`ReportScope.SUMMARY`), paginated detailed transactions (`ReportScope.DETAILED`), or `ReportScope.BOTH`.
- **Headless vs. Interactive UI:**
    - When `showUi = false` (and `uiMode != UiMode.INTERACTIVE`), fetches data, optionally prints (`printReport = true`), and returns `ReportsResult` immediately.
    - When `showUi = true` or `uiMode = UiMode.INTERACTIVE`, opens Fawaterak's Reports UI (`Summary` screen for `SUMMARY`, paginated `Transactions` list for `DETAILED`, or both segmented tabs for `BOTH`) with calendar date filter, payment-method filter (on detailed ledger), infinite scroll pagination, transaction detail/reprint drill-down, and thermal **Print Report** button.
- **Large Report Payload Decoding (Mandatory Helper):** When detailed items exceed ~250 KB UTF-8, Fawaterak transfers them via a temporary `FileProvider` `Uri` (`result.itemsUri`) to stay safe below Android's 1 MB Binder limit. **Always** read detailed rows using `FawaterakSdk.readReportItems(context, result)` (Jetpack) or `fawaterakSdk.readReportItems(result)` (Legacy), which seamlessly merges inline `items` and `itemsUri`.

#### Request: `ReportsRequest`
| Parameter | Type | Default | Required | Validation / Notes |
|---|---|---|---|---|
| `createdAtFrom` | `String?` | `null` | No | Optional `yyyy-MM-dd` start date (`null`/blank defaults to 1 year ago). |
| `createdAtTo` | `String?` | `null` | No | Optional `yyyy-MM-dd` end date (`null`/blank defaults to today; must be `>= createdAtFrom`). |
| `scope` | `ReportScope` | `ReportScope.SUMMARY` | No | `SUMMARY`, `DETAILED`, or `BOTH`. |
| `paymentMethodId` | `Int?` | `null` | No | Optional payment method ID filter for `DETAILED` / `BOTH` items. |
| `page` | `Int` | `1` | No | Page number for headless detailed fetch (`>= 1`). |
| `printReport` | `Boolean` | `false` | No | Prints thermal summary/detailed report when `true`. |
| `showUi` | `Boolean` | `false` | No | Opens Fawaterak's interactive Reports UI when `true` or `INTERACTIVE`. |
| `appId`, `callerPackage`, `uiMode`, `extraBundle` | Base fields | `""`, `""`, `AUTO`, `null` | No | Inherited from `FawaterakRequest`. |

#### Response: `ReportsResult`
*(Includes base `FawaterakResult` fields)*

| Field | Type | Default | Description |
|---|---|---|---|
| `currency` | `String` | `"EGP"` | Currency code for metrics and amounts. |
| `periodFrom` | `String?` | `null` | Effective period start date (`yyyy-MM-dd`). |
| `periodTo` | `String?` | `null` | Effective period end date (`yyyy-MM-dd`). |
| `netSalesMinorUnits` | `Long` | `0L` | Total net sales in minor units. |
| `sales` | `ReportMetric?` | `null` | Total sales metric (`count: Int`, `amountMinorUnits: Long`). |
| `refunds` | `ReportMetric?` | `null` | Total refunds metric (`count: Int`, `amountMinorUnits: Long`). |
| `voids` | `ReportMetric?` | `null` | Total voids metric (`count: Int`, `amountMinorUnits: Long`). |
| `byPaymentMethod` | `Map<String, ReportMetric>` | `emptyMap()` | Per-rail summary metrics (keys: `"CARD"`, `"QR"`, `"INSTAPAY"`, `"INSTALLMENTS"`). |
| `items` | `List<ReportTransactionItem>` | `emptyList()` | Inline transaction rows (use `FawaterakSdk.readReportItems(...)` instead of reading directly). |
| `itemsUri` | `Uri?` | `null` | `FileProvider` JSON URI used automatically when payloads exceed inline size limit. |

**`ReportTransactionItem` Fields:** `transactionId: Long`, `intentKey: String?`, `ecrRef: String?`, `transType: String` (`"SALE"`, `"VOID"`, `"REFUND"`), `paymentMethod: String`, `amountMinorUnits: Long`, `currency: String`, `status: Int`, `statusLabel: String`, `createdAt: String?`, `refNo: String?`.

#### Code Examples — `reports`

#### Jetpack `ActivityResultContract` (Kotlin)
```kotlin
fun loadReports(fromDate: String? = null, toDate: String? = null) {
    val request = ReportsRequest(
        createdAtFrom = fromDate,       // e.g. "2026-12-01" or null for default 1-year range
        createdAtTo = toDate,           // e.g. "2026-12-24" or null for today
        scope = ReportScope.BOTH,
        page = 1,
        printReport = false,
        showUi = true
    )
    fawaterakLauncher.launch(request)
}

private fun onReportsResult(result: ReportsResult, items: List<ReportTransactionItem>) {
    if (result.isSuccess) {
        Log.d(
            "POS",
            "Net=${result.netSalesMinorUnits} ${result.currency}, " +
                "Sales=${result.sales?.count}, DetailedItems=${items.size}"
        )
    } else {
        Log.e("POS", "Reports failed [${result.rspCode}]: ${result.rspMsg}")
    }
}
```

#### Legacy `IFawaterakSdk` (Kotlin)
```kotlin
fun fetchHeadlessDetailedReportLegacy() {
    val request = ReportsRequest(
        scope = ReportScope.DETAILED,
        page = 1,
        printReport = false,
        showUi = false,
        uiMode = UiMode.HEADLESS
    )
    fawaterakSdk.reports(this, request)?.let { err ->
        onReportsResult(err as ReportsResult, emptyList())
    }
}
// In onActivityResult: val items = fawaterakSdk.readReportItems(result)
```

#### Legacy `IFawaterakSdk` (Java)
```java
public void openReportsUi(String fromDate, String toDate) {
    ReportsRequest request = new ReportsRequest(
        fromDate,           // createdAtFrom (or null)
        toDate,             // createdAtTo (or null)
        ReportScope.BOTH,   // SUMMARY, DETAILED, or BOTH
        null,               // paymentMethodId filter
        1,                  // page (>= 1)
        false,              // printReport
        true                // showUi
    );
    FawaterakResult immediateError = fawaterakSdk.reports(this, request);
    if (immediateError != null) {
        ReportsResult r = (ReportsResult) immediateError;
        onReportsResult(r, fawaterakSdk.readReportItems(r));
    }
}

private void onReportsResult(ReportsResult result, List<ReportTransactionItem> items) {
    if (result.isSuccess()) {
        ReportMetric sales = result.getSales();
        int salesCount = sales != null ? sales.getCount() : 0;
        Log.d("POS", "Net=" + result.getNetSalesMinorUnits() + " " + result.getCurrency()
            + " salesCount=" + salesCount + " decodedItems=" + items.size());
    } else {
        Log.e("POS", "Reports failed [" + result.getRspCode() + "]: " + result.getRspMsg());
    }
}
```

---

## 6. Production Checklist & Troubleshooting

### Go-Live Checklist
1. **Allowlist Your Release Signing Key:** Provide your production `applicationId` and release keystore **SHA-256** fingerprint(s) to Fawaterak (`SdkCallerAuthorizer.RELEASE_ALLOWED_SIGNERS`).
2. **Session Onboarding Flow:** Call `initApp` first after install/login reset or whenever any operation returns `ERR_AUTH_REQUIRED` (`-5`).
3. **Persist Both Identifiers:** Always send a unique `ecrRefNo` on `SaleRequest` and save `SaleResult.intentKey` for later `inquiry`, `reprint`, `void`, and `refund`.
4. **Reconcile Timeouts Before Retry:** If `startSale` returns `ERR_TRANS_TIMEOUT` (`-1`) or your app was killed mid-sale, call `InquiryRequest(ecrRef = orderRef)` first so you never double-charge a customer.
5. **Minor Units Everywhere:** Never convert to `Double`/`Float` for payment calls (`100.50 EGP` -> `10050L`).
6. **Always Decode Reports via Helper:** Use `FawaterakSdk.readReportItems(context, result)` or `fawaterakSdk.readReportItems(result)`.

### Common Error Troubleshooting

| Symptom | Likely Cause | Fix |
|---|---|---|
| `rspCode = -4` (`ERR_NOT_INSTALLED`) | Fawaterak POS (`com.fawaterak.pos`) is missing or outdated on the device | Install/update Fawaterak POS on the PAX terminal and re-check `FawaterakSdk.isGatewayAvailable(context)`. |
| `rspCode = -5` (`ERR_AUTH_REQUIRED`) | Terminal is not logged in yet | Call `InitAppRequest(terminalId, password)`. |
| `rspCode = -6` (`ERR_UNAUTHORIZED_CALLER`) | Production Fawaterak build does not have your app's SHA-256 fingerprint | Send your release APK `applicationId` + SHA-256 fingerprint (`keytool -list -v`) to Fawaterak. |
| `rspCode = -7` (`ERR_INVALID_ARGS`) | Net amount outside `30..100_000_000` piastres, missing `ecrRef`/`intentKey`, bad `yyyy-MM-dd` date, or `HEADLESS` refund missing `reason` | Inspect `result.rspMsg` and fix input validation before launch. |
| Empty `ReportsResult.items` when detailed items exist | Caller read `result.getItems()` directly instead of reading `itemsUri` | Always call `FawaterakSdk.readReportItems(context, result)` or `fawaterakSdk.readReportItems(result)`. |
