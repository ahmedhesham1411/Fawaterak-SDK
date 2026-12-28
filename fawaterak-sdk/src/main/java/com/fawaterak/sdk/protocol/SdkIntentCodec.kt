package com.fawaterak.sdk.protocol

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.os.BundleCompat
import androidx.core.content.IntentCompat
import com.fawaterak.sdk.BuildConfig
import com.fawaterak.sdk.FawaterakRequest
import com.fawaterak.sdk.FawaterakResult
import com.fawaterak.sdk.InitAppRequest
import com.fawaterak.sdk.InitAppResult
import com.fawaterak.sdk.InquiryRequest
import com.fawaterak.sdk.InquiryResult
import com.fawaterak.sdk.OperationType
import com.fawaterak.sdk.PaymentRail
import com.fawaterak.sdk.ReceiptCopyOption
import com.fawaterak.sdk.RefundRequest
import com.fawaterak.sdk.RefundResult
import com.fawaterak.sdk.ReportMetric
import com.fawaterak.sdk.ReportScope
import com.fawaterak.sdk.ReportsRequest
import com.fawaterak.sdk.ReportsResult
import com.fawaterak.sdk.ReprintRequest
import com.fawaterak.sdk.ReprintResult
import com.fawaterak.sdk.ReprintTarget
import com.fawaterak.sdk.SaleRequest
import com.fawaterak.sdk.SaleResult
import com.fawaterak.sdk.SdkErrorResultFactory
import com.fawaterak.sdk.SdkResultCode
import com.fawaterak.sdk.UiMode
import com.fawaterak.sdk.VoidRequest
import com.fawaterak.sdk.VoidResult

internal interface SdkKeyValueStore {
    fun containsKey(key: String): Boolean
    fun putString(key: String, value: String?)
    fun getString(key: String): String?
    fun putInt(key: String, value: Int)
    fun getInt(key: String, default: Int = 0): Int
    fun putLong(key: String, value: Long)
    fun getLong(key: String, default: Long = 0L): Long
    fun putBoolean(key: String, value: Boolean)
    fun getBoolean(key: String, default: Boolean = false): Boolean
    fun putUri(key: String, value: Uri?)
    fun getUri(key: String): Uri?
    fun putExtraBundle(key: String, value: Bundle?)
    fun getExtraBundle(key: String): Bundle?
}

internal class BundleKeyValueStore(
    private val bundle: Bundle = Bundle()
) : SdkKeyValueStore {
    fun asBundle(): Bundle = bundle

    override fun containsKey(key: String): Boolean = bundle.containsKey(key)

    override fun putString(key: String, value: String?) {
        if (value != null) bundle.putString(key, value) else bundle.remove(key)
    }

    override fun getString(key: String): String? = bundle.getString(key)

    override fun putInt(key: String, value: Int) = bundle.putInt(key, value)

    override fun getInt(key: String, default: Int): Int = bundle.getInt(key, default)

    override fun putLong(key: String, value: Long) = bundle.putLong(key, value)

    override fun getLong(key: String, default: Long): Long = bundle.getLong(key, default)

    override fun putBoolean(key: String, value: Boolean) = bundle.putBoolean(key, value)

    override fun getBoolean(key: String, default: Boolean): Boolean = bundle.getBoolean(key, default)

    override fun putUri(key: String, value: Uri?) {
        if (value != null) bundle.putParcelable(key, value) else bundle.remove(key)
    }

    override fun getUri(key: String): Uri? = BundleCompat.getParcelable(bundle, key, Uri::class.java)

    override fun putExtraBundle(key: String, value: Bundle?) {
        if (value != null) bundle.putBundle(key, value) else bundle.remove(key)
    }

    override fun getExtraBundle(key: String): Bundle? = bundle.getBundle(key)
}

internal class MapKeyValueStore : SdkKeyValueStore {
    private val map = LinkedHashMap<String, Any?>()

    override fun containsKey(key: String): Boolean = map.containsKey(key)

    override fun putString(key: String, value: String?) {
        if (value != null) map[key] = value else map.remove(key)
    }

    override fun getString(key: String): String? = map[key] as? String

    override fun putInt(key: String, value: Int) {
        map[key] = value
    }

    override fun getInt(key: String, default: Int): Int = (map[key] as? Int) ?: default

    override fun putLong(key: String, value: Long) {
        map[key] = value
    }

    override fun getLong(key: String, default: Long): Long = (map[key] as? Long) ?: default

    override fun putBoolean(key: String, value: Boolean) {
        map[key] = value
    }

    override fun getBoolean(key: String, default: Boolean): Boolean = (map[key] as? Boolean) ?: default

    override fun putUri(key: String, value: Uri?) {
        if (value != null) map[key] = value else map.remove(key)
    }

    override fun getUri(key: String): Uri? = map[key] as? Uri

    override fun putExtraBundle(key: String, value: Bundle?) {
        if (value != null) map[key] = value else map.remove(key)
    }

    override fun getExtraBundle(key: String): Bundle? = map[key] as? Bundle
}

/**
 * Encodes and decodes typed [FawaterakRequest] and [FawaterakResult] objects across
 * Android App2App `Intent` / `Bundle` boundaries using API 24-37 safe getters.
 */
object SdkIntentCodec {

    @JvmStatic
    @JvmOverloads
    fun encodeRequestToIntent(
        request: FawaterakRequest,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Intent {
        val extras = BundleKeyValueStore()
        encodeRequest(request, extras)
        return Intent(SdkProtocol.ACTION_SDK_ENTRY).apply {
            setPackage(hostPackage)
            addCategory(request.operationType.category)
            putExtras(extras.asBundle())
        }
    }

    @JvmStatic
    fun decodeRequest(intent: Intent?): FawaterakRequest? {
        if (intent == null) return null
        val extras = intent.extras ?: return null
        val categoryOp = intent.categories?.firstNotNullOfOrNull { OperationType.fromCategory(it) }
        return decodeRequest(BundleKeyValueStore(extras), categoryOp)
    }

    @JvmStatic
    fun encodeResultToIntent(result: FawaterakResult): Intent {
        val extras = BundleKeyValueStore()
        encodeResult(result, extras)
        return Intent().apply {
            putExtras(extras.asBundle())
            if (result is ReportsResult && result.itemsUri != null) {
                clipData = ClipData.newRawUri("fawaterak_report_items", result.itemsUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    @JvmStatic
    @JvmOverloads
    fun decodeResult(
        intent: Intent?,
        expectedOperation: OperationType? = null,
        resultCode: Int = Activity.RESULT_CANCELED
    ): FawaterakResult {
        val extras = intent?.extras
        val store = extras?.let { BundleKeyValueStore(it) }
        val opFromStore = store?.getString(SdkProtocol.KEY_OPERATION_TYPE)?.let { OperationType.fromWire(it) }
        val op = opFromStore ?: expectedOperation

        if (store == null || !store.containsKey(SdkProtocol.KEY_RSP_CODE)) {
            val code = if (resultCode == Activity.RESULT_CANCELED) {
                SdkResultCode.ERR_TRANS_CANCEL
            } else {
                SdkResultCode.ERR_UNKNOWN
            }
            return if (op != null) {
                SdkErrorResultFactory.errorFor(op, code)
            } else {
                SaleResult(rspCode = code, rspMsg = SdkResultCode.defaultMessage(code))
            }
        }

        val clipUri = intent?.let {
            IntentCompat.getParcelableExtra(it, SdkProtocol.KEY_REPORT_ITEMS_URI, Uri::class.java)
                ?: it.data
                ?: it.clipData?.takeIf { cd -> cd.itemCount > 0 }?.getItemAt(0)?.uri
        }
        if (clipUri != null && !store.containsKey(SdkProtocol.KEY_REPORT_ITEMS_URI)) {
            store.putUri(SdkProtocol.KEY_REPORT_ITEMS_URI, clipUri)
        }
        return decodeResult(store, op)
    }

    internal fun encodeRequest(request: FawaterakRequest, store: SdkKeyValueStore) {
        store.putInt(SdkProtocol.KEY_PROTOCOL_VERSION, SdkProtocol.PROTOCOL_VERSION)
        store.putString("fawaterak.sdk.extra.SDK_VERSION", BuildConfig.SDK_VERSION_NAME)
        store.putString(SdkProtocol.KEY_OPERATION_TYPE, request.operationType.wireValue)
        store.putString(SdkProtocol.KEY_APP_ID, request.appId)
        store.putString(SdkProtocol.KEY_CALLER_PACKAGE, request.callerPackage)
        store.putString(SdkProtocol.KEY_UI_MODE, request.uiMode.name)
        store.putExtraBundle(SdkProtocol.KEY_EXTRA_BUNDLE, request.extraBundle)

        when (request) {
            is InitAppRequest -> {
                store.putString(SdkProtocol.KEY_TERMINAL_ID, request.terminalId)
                store.putString(SdkProtocol.KEY_PASSWORD, request.password)
                store.putBoolean(SdkProtocol.KEY_INIT_CARD_TERMINAL, request.initCardTerminal)
            }
            is SaleRequest -> {
                store.putLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, request.amountMinorUnits)
                store.putString(SdkProtocol.KEY_CURRENCY, request.currency)
                store.putString(SdkProtocol.KEY_ECR_REF_NO, request.ecrRefNo)
                store.putString(SdkProtocol.KEY_PAYMENT_RAIL_FILTER, request.paymentRailFilter.name)
                store.putLong(SdkProtocol.KEY_DISCOUNT_MINOR_UNITS, request.discountMinorUnits)
                store.putBoolean(SdkProtocol.KEY_NEED_RECEIPT, request.needReceipt)
                store.putBoolean(SdkProtocol.KEY_SHOW_RECEIPT_SCREEN, request.showReceiptScreen)
            }
            is ReprintRequest -> {
                when (val target = request.target) {
                    is ReprintTarget.ByIntentKey -> {
                        store.putString(SdkProtocol.KEY_REPRINT_TARGET_TYPE, SdkProtocol.REPRINT_TARGET_INTENT_KEY)
                        store.putString(SdkProtocol.KEY_REPRINT_TARGET_VALUE, target.intentKey)
                    }
                    is ReprintTarget.ByEcrRef -> {
                        store.putString(SdkProtocol.KEY_REPRINT_TARGET_TYPE, SdkProtocol.REPRINT_TARGET_ECR_REF)
                        store.putString(SdkProtocol.KEY_REPRINT_TARGET_VALUE, target.ecrRef)
                    }
                    ReprintTarget.LastTransaction -> {
                        store.putString(SdkProtocol.KEY_REPRINT_TARGET_TYPE, SdkProtocol.REPRINT_TARGET_LAST)
                    }
                }
                store.putString(SdkProtocol.KEY_REPRINT_COPY_TYPE, request.copyType.name)
                store.putBoolean(SdkProtocol.KEY_SHOW_UI, request.showUi)
            }
            is VoidRequest -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, request.intentKey)
                store.putString(SdkProtocol.KEY_ECR_REF_NO, request.ecrRef)
                store.putString(SdkProtocol.KEY_REASON, request.reason)
                store.putBoolean(SdkProtocol.KEY_NEED_RECEIPT, request.needReceipt)
                store.putBoolean(SdkProtocol.KEY_SHOW_CONFIRM_UI, request.showConfirmUi)
            }
            is RefundRequest -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, request.intentKey)
                store.putString(SdkProtocol.KEY_ECR_REF_NO, request.ecrRef)
                store.putString(SdkProtocol.KEY_REASON, request.reason)
                store.putBoolean(SdkProtocol.KEY_NEED_RECEIPT, request.needReceipt)
            }
            is InquiryRequest -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, request.intentKey)
                store.putString(SdkProtocol.KEY_TRANSACTION_ID_STR, request.transactionId)
                store.putString(SdkProtocol.KEY_ECR_REF_NO, request.ecrRef)
                store.putBoolean(SdkProtocol.KEY_SHOW_UI, request.showUi)
            }
            is ReportsRequest -> {
                store.putString(SdkProtocol.KEY_CREATED_AT_FROM, request.createdAtFrom)
                store.putString(SdkProtocol.KEY_CREATED_AT_TO, request.createdAtTo)
                store.putString(SdkProtocol.KEY_REPORT_SCOPE, request.scope.name)
                request.paymentMethodId?.let { store.putInt(SdkProtocol.KEY_PAYMENT_METHOD_ID, it) }
                store.putInt(SdkProtocol.KEY_PAGE, request.page)
                store.putBoolean(SdkProtocol.KEY_PRINT_REPORT, request.printReport)
                store.putBoolean(SdkProtocol.KEY_SHOW_UI, request.showUi)
            }
        }
    }

    internal fun decodeRequest(
        store: SdkKeyValueStore,
        fallbackOperation: OperationType? = null
    ): FawaterakRequest? {
        val op = OperationType.fromWire(store.getString(SdkProtocol.KEY_OPERATION_TYPE))
            ?: fallbackOperation
            ?: return null
        val appId = store.getString(SdkProtocol.KEY_APP_ID).orEmpty()
        val callerPackage = store.getString(SdkProtocol.KEY_CALLER_PACKAGE).orEmpty()
        val uiMode = UiMode.fromWire(store.getString(SdkProtocol.KEY_UI_MODE))
        val extraBundle = store.getExtraBundle(SdkProtocol.KEY_EXTRA_BUNDLE)

        return when (op) {
            OperationType.INIT_APP -> InitAppRequest(
                terminalId = store.getString(SdkProtocol.KEY_TERMINAL_ID).orEmpty(),
                password = store.getString(SdkProtocol.KEY_PASSWORD).orEmpty(),
                initCardTerminal = store.getBoolean(SdkProtocol.KEY_INIT_CARD_TERMINAL, true),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
            OperationType.SALE -> SaleRequest(
                amountMinorUnits = store.getLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, 0L),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                ecrRefNo = store.getString(SdkProtocol.KEY_ECR_REF_NO).orEmpty(),
                paymentRailFilter = PaymentRail.fromWire(store.getString(SdkProtocol.KEY_PAYMENT_RAIL_FILTER)),
                discountMinorUnits = store.getLong(SdkProtocol.KEY_DISCOUNT_MINOR_UNITS, 0L),
                needReceipt = store.getBoolean(SdkProtocol.KEY_NEED_RECEIPT, true),
                showReceiptScreen = store.getBoolean(SdkProtocol.KEY_SHOW_RECEIPT_SCREEN, true),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
            OperationType.REPRINT -> {
                val targetValue = store.getString(SdkProtocol.KEY_REPRINT_TARGET_VALUE).orEmpty()
                val target = when (store.getString(SdkProtocol.KEY_REPRINT_TARGET_TYPE)) {
                    SdkProtocol.REPRINT_TARGET_INTENT_KEY -> ReprintTarget.ByIntentKey(targetValue)
                    SdkProtocol.REPRINT_TARGET_ECR_REF -> ReprintTarget.ByEcrRef(targetValue)
                    else -> ReprintTarget.LastTransaction
                }
                ReprintRequest(
                    target = target,
                    copyType = ReceiptCopyOption.fromWire(store.getString(SdkProtocol.KEY_REPRINT_COPY_TYPE)),
                    showUi = store.getBoolean(SdkProtocol.KEY_SHOW_UI, false),
                    appId = appId,
                    callerPackage = callerPackage,
                    uiMode = uiMode,
                    extraBundle = extraBundle
                )
            }
            OperationType.VOID -> VoidRequest(
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                reason = store.getString(SdkProtocol.KEY_REASON),
                needReceipt = store.getBoolean(SdkProtocol.KEY_NEED_RECEIPT, true),
                showConfirmUi = store.getBoolean(SdkProtocol.KEY_SHOW_CONFIRM_UI, false),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
            OperationType.REFUND -> RefundRequest(
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                reason = store.getString(SdkProtocol.KEY_REASON),
                needReceipt = store.getBoolean(SdkProtocol.KEY_NEED_RECEIPT, true),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
            OperationType.INQUIRY -> InquiryRequest(
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                transactionId = store.getString(SdkProtocol.KEY_TRANSACTION_ID_STR),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                showUi = store.getBoolean(SdkProtocol.KEY_SHOW_UI, false),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
            OperationType.REPORTS -> ReportsRequest(
                createdAtFrom = store.getString(SdkProtocol.KEY_CREATED_AT_FROM),
                createdAtTo = store.getString(SdkProtocol.KEY_CREATED_AT_TO),
                scope = ReportScope.fromWire(store.getString(SdkProtocol.KEY_REPORT_SCOPE)),
                paymentMethodId = store.optionalInt(SdkProtocol.KEY_PAYMENT_METHOD_ID),
                page = store.getInt(SdkProtocol.KEY_PAGE, 1),
                printReport = store.getBoolean(SdkProtocol.KEY_PRINT_REPORT, false),
                showUi = store.getBoolean(SdkProtocol.KEY_SHOW_UI, false),
                appId = appId,
                callerPackage = callerPackage,
                uiMode = uiMode,
                extraBundle = extraBundle
            )
        }
    }

    internal fun encodeResult(result: FawaterakResult, store: SdkKeyValueStore) {
        store.putInt(SdkProtocol.KEY_PROTOCOL_VERSION, SdkProtocol.PROTOCOL_VERSION)
        store.putString(SdkProtocol.KEY_OPERATION_TYPE, result.operationType.wireValue)
        store.putInt(SdkProtocol.KEY_RSP_CODE, result.rspCode)
        store.putString(SdkProtocol.KEY_RSP_MSG, result.rspMsg)
        result.backendErrorCode?.let { store.putInt(SdkProtocol.KEY_BACKEND_ERROR_CODE, it) }
        store.putExtraBundle(SdkProtocol.KEY_EXTRA_BUNDLE, result.extraBundle)

        when (result) {
            is InitAppResult -> {
                store.putBoolean(SdkProtocol.KEY_IS_READY, result.isReady)
                store.putBoolean(SdkProtocol.KEY_IS_LOGGED_IN, result.isLoggedIn)
                store.putBoolean(SdkProtocol.KEY_IS_CARD_MODULE_READY, result.isCardModuleReady)
                store.putString(SdkProtocol.KEY_MERCHANT_NAME, result.merchantName)
                store.putString(SdkProtocol.KEY_MERCHANT_ID, result.merchantId)
                store.putString(SdkProtocol.KEY_TERMINAL_ID, result.terminalId)
                store.putString(SdkProtocol.KEY_FLEET_TERMINAL_ID, result.fleetTerminalId)
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
                if (result.enabledPaymentMethods.isNotEmpty()) {
                    store.putString(
                        SdkProtocol.KEY_ENABLED_PAYMENT_METHODS_JSON,
                        ReportPayloadCodec.encodePaymentMethods(result.enabledPaymentMethods)
                    )
                }
            }
            is SaleResult -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, result.intentKey)
                result.transactionId?.let { store.putLong(SdkProtocol.KEY_TRANSACTION_ID, it) }
                store.putString(SdkProtocol.KEY_ECR_REF_NO, result.ecrRef)
                store.putLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, result.amountMinorUnits)
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
                store.putString(SdkProtocol.KEY_PAYMENT_METHOD, result.paymentMethod)
                store.putString(SdkProtocol.KEY_REF_NO, result.refNo)
                store.putString(SdkProtocol.KEY_AUTH_CODE, result.authCode)
                store.putString(SdkProtocol.KEY_STAN, result.stan)
                result.voucherNo?.let { store.putLong(SdkProtocol.KEY_VOUCHER_NO, it) }
                result.batchNo?.let { store.putLong(SdkProtocol.KEY_BATCH_NO, it) }
                store.putString(SdkProtocol.KEY_CARD_NO_MASKED, result.cardNoMasked)
                store.putString(SdkProtocol.KEY_TRANS_TIME, result.transTime)
                store.putInt(SdkProtocol.KEY_STATUS, result.status)
                store.putString(SdkProtocol.KEY_STATUS_LABEL, result.statusLabel)
            }
            is ReprintResult -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, result.intentKey)
                store.putString(SdkProtocol.KEY_REPRINT_COPY_TYPE, result.printedCopyType.name)
                store.putInt(SdkProtocol.KEY_PRINTER_STATUS_CODE, result.printerStatusCode)
            }
            is VoidResult -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, result.intentKey)
                result.transactionId?.let { store.putLong(SdkProtocol.KEY_TRANSACTION_ID, it) }
                store.putString(SdkProtocol.KEY_ECR_REF_NO, result.ecrRef)
                store.putString(SdkProtocol.KEY_REF_NO, result.refNo)
                store.putString(SdkProtocol.KEY_AUTH_CODE, result.authCode)
                store.putString(SdkProtocol.KEY_CARD_NO_MASKED, result.cardNoMasked)
                store.putInt(SdkProtocol.KEY_STATUS, result.status)
                store.putString(SdkProtocol.KEY_STATUS_LABEL, result.statusLabel)
                store.putLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, result.amountMinorUnits)
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
            }
            is RefundResult -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, result.intentKey)
                result.transactionId?.let { store.putLong(SdkProtocol.KEY_TRANSACTION_ID, it) }
                store.putString(SdkProtocol.KEY_ECR_REF_NO, result.ecrRef)
                store.putString(SdkProtocol.KEY_REF_NO, result.refNo)
                store.putString(SdkProtocol.KEY_AUTH_CODE, result.authCode)
                store.putString(SdkProtocol.KEY_CARD_NO_MASKED, result.cardNoMasked)
                store.putLong(SdkProtocol.KEY_REFUNDED_AMOUNT_MINOR_UNITS, result.refundedAmountMinorUnits)
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
                store.putString(SdkProtocol.KEY_REASON, result.reason)
                store.putInt(SdkProtocol.KEY_STATUS, result.status)
                store.putString(SdkProtocol.KEY_STATUS_LABEL, result.statusLabel)
            }
            is InquiryResult -> {
                store.putString(SdkProtocol.KEY_INTENT_KEY, result.intentKey)
                result.transactionId?.let { store.putLong(SdkProtocol.KEY_TRANSACTION_ID, it) }
                result.trId?.let { store.putLong(SdkProtocol.KEY_TR_ID, it) }
                store.putInt(SdkProtocol.KEY_STATUS, result.status)
                store.putString(SdkProtocol.KEY_STATUS_LABEL, result.statusLabel)
                store.putBoolean(SdkProtocol.KEY_PAID, result.paid)
                store.putLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, result.amountMinorUnits)
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
                store.putString(SdkProtocol.KEY_PAYMENT_METHOD, result.paymentMethod)
                store.putString(SdkProtocol.KEY_PAYMENT_REFERENCE, result.paymentReference)
                store.putString(SdkProtocol.KEY_ECR_REF_NO, result.ecrRef)
                store.putString(SdkProtocol.KEY_REF_NO, result.refNo)
                store.putString(SdkProtocol.KEY_AUTH_CODE, result.authCode)
                store.putString(SdkProtocol.KEY_STAN, result.stan)
                store.putString(SdkProtocol.KEY_CARD_NO_MASKED, result.cardNoMasked)
                store.putBoolean(SdkProtocol.KEY_CAN_VOID, result.canVoid)
                store.putBoolean(SdkProtocol.KEY_CAN_REFUND, result.canRefund)
                store.putString(SdkProtocol.KEY_PAID_AT, result.paidAt)
                store.putString(SdkProtocol.KEY_CREATED_AT, result.createdAt)
            }
            is ReportsResult -> {
                store.putString(SdkProtocol.KEY_CURRENCY, result.currency)
                store.putString(SdkProtocol.KEY_PERIOD_FROM, result.periodFrom)
                store.putString(SdkProtocol.KEY_PERIOD_TO, result.periodTo)
                store.putLong(SdkProtocol.KEY_NET_SALES_MINOR_UNITS, result.netSalesMinorUnits)
                result.sales?.let {
                    store.putInt(SdkProtocol.KEY_SALES_COUNT, it.count)
                    store.putLong(SdkProtocol.KEY_SALES_AMOUNT_MINOR_UNITS, it.amountMinorUnits)
                }
                result.refunds?.let {
                    store.putInt(SdkProtocol.KEY_REFUNDS_COUNT, it.count)
                    store.putLong(SdkProtocol.KEY_REFUNDS_AMOUNT_MINOR_UNITS, it.amountMinorUnits)
                }
                result.voids?.let {
                    store.putInt(SdkProtocol.KEY_VOIDS_COUNT, it.count)
                    store.putLong(SdkProtocol.KEY_VOIDS_AMOUNT_MINOR_UNITS, it.amountMinorUnits)
                }
                if (result.byPaymentMethod.isNotEmpty()) {
                    store.putString(
                        SdkProtocol.KEY_BY_PAYMENT_METHOD_JSON,
                        ReportPayloadCodec.encodeMetricsMap(result.byPaymentMethod)
                    )
                }
                if (result.items.isNotEmpty()) {
                    store.putString(
                        SdkProtocol.KEY_REPORT_ITEMS_JSON,
                        ReportPayloadCodec.encodeReportItems(result.items)
                    )
                }
                result.itemsUri?.let { store.putUri(SdkProtocol.KEY_REPORT_ITEMS_URI, it) }
            }
        }
    }

    internal fun decodeResult(
        store: SdkKeyValueStore,
        fallbackOperation: OperationType? = null
    ): FawaterakResult {
        val op = OperationType.fromWire(store.getString(SdkProtocol.KEY_OPERATION_TYPE))
            ?: fallbackOperation
            ?: OperationType.SALE
        val rspCode = store.getInt(SdkProtocol.KEY_RSP_CODE, SdkResultCode.ERR_UNKNOWN)
        val rspMsg = store.getString(SdkProtocol.KEY_RSP_MSG) ?: SdkResultCode.defaultMessage(rspCode)
        val backendErrorCode = store.optionalInt(SdkProtocol.KEY_BACKEND_ERROR_CODE)
        val extraBundle = store.getExtraBundle(SdkProtocol.KEY_EXTRA_BUNDLE)

        return when (op) {
            OperationType.INIT_APP -> InitAppResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                isReady = store.getBoolean(SdkProtocol.KEY_IS_READY, false),
                isLoggedIn = store.getBoolean(SdkProtocol.KEY_IS_LOGGED_IN, false),
                isCardModuleReady = store.getBoolean(SdkProtocol.KEY_IS_CARD_MODULE_READY, false),
                merchantName = store.getString(SdkProtocol.KEY_MERCHANT_NAME),
                merchantId = store.getString(SdkProtocol.KEY_MERCHANT_ID),
                terminalId = store.getString(SdkProtocol.KEY_TERMINAL_ID),
                fleetTerminalId = store.getString(SdkProtocol.KEY_FLEET_TERMINAL_ID),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                enabledPaymentMethods = ReportPayloadCodec.decodePaymentMethods(
                    store.getString(SdkProtocol.KEY_ENABLED_PAYMENT_METHODS_JSON)
                )
            )
            OperationType.SALE -> SaleResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                transactionId = store.optionalLong(SdkProtocol.KEY_TRANSACTION_ID),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                amountMinorUnits = store.getLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, 0L),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                paymentMethod = store.getString(SdkProtocol.KEY_PAYMENT_METHOD),
                refNo = store.getString(SdkProtocol.KEY_REF_NO),
                authCode = store.getString(SdkProtocol.KEY_AUTH_CODE),
                stan = store.getString(SdkProtocol.KEY_STAN),
                voucherNo = store.optionalLong(SdkProtocol.KEY_VOUCHER_NO),
                batchNo = store.optionalLong(SdkProtocol.KEY_BATCH_NO),
                cardNoMasked = store.getString(SdkProtocol.KEY_CARD_NO_MASKED),
                transTime = store.getString(SdkProtocol.KEY_TRANS_TIME),
                status = store.getInt(SdkProtocol.KEY_STATUS, 0),
                statusLabel = store.getString(SdkProtocol.KEY_STATUS_LABEL)
            )
            OperationType.REPRINT -> ReprintResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                printedCopyType = ReceiptCopyOption.fromWire(store.getString(SdkProtocol.KEY_REPRINT_COPY_TYPE)),
                printerStatusCode = store.getInt(SdkProtocol.KEY_PRINTER_STATUS_CODE, 0)
            )
            OperationType.VOID -> VoidResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                transactionId = store.optionalLong(SdkProtocol.KEY_TRANSACTION_ID),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                refNo = store.getString(SdkProtocol.KEY_REF_NO),
                authCode = store.getString(SdkProtocol.KEY_AUTH_CODE),
                cardNoMasked = store.getString(SdkProtocol.KEY_CARD_NO_MASKED),
                status = store.getInt(SdkProtocol.KEY_STATUS, 0),
                statusLabel = store.getString(SdkProtocol.KEY_STATUS_LABEL),
                amountMinorUnits = store.getLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, 0L),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP"
            )
            OperationType.REFUND -> RefundResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                transactionId = store.optionalLong(SdkProtocol.KEY_TRANSACTION_ID),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                refNo = store.getString(SdkProtocol.KEY_REF_NO),
                authCode = store.getString(SdkProtocol.KEY_AUTH_CODE),
                cardNoMasked = store.getString(SdkProtocol.KEY_CARD_NO_MASKED),
                refundedAmountMinorUnits = store.getLong(SdkProtocol.KEY_REFUNDED_AMOUNT_MINOR_UNITS, 0L),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                reason = store.getString(SdkProtocol.KEY_REASON),
                status = store.getInt(SdkProtocol.KEY_STATUS, 0),
                statusLabel = store.getString(SdkProtocol.KEY_STATUS_LABEL)
            )
            OperationType.INQUIRY -> InquiryResult(
                rspCode = rspCode,
                rspMsg = rspMsg,
                backendErrorCode = backendErrorCode,
                extraBundle = extraBundle,
                intentKey = store.getString(SdkProtocol.KEY_INTENT_KEY),
                transactionId = store.optionalLong(SdkProtocol.KEY_TRANSACTION_ID),
                trId = store.optionalLong(SdkProtocol.KEY_TR_ID),
                status = store.getInt(SdkProtocol.KEY_STATUS, 0),
                statusLabel = store.getString(SdkProtocol.KEY_STATUS_LABEL),
                paid = store.getBoolean(SdkProtocol.KEY_PAID, false),
                amountMinorUnits = store.getLong(SdkProtocol.KEY_AMOUNT_MINOR_UNITS, 0L),
                currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                paymentMethod = store.getString(SdkProtocol.KEY_PAYMENT_METHOD),
                paymentReference = store.getString(SdkProtocol.KEY_PAYMENT_REFERENCE),
                ecrRef = store.getString(SdkProtocol.KEY_ECR_REF_NO),
                refNo = store.getString(SdkProtocol.KEY_REF_NO),
                authCode = store.getString(SdkProtocol.KEY_AUTH_CODE),
                stan = store.getString(SdkProtocol.KEY_STAN),
                cardNoMasked = store.getString(SdkProtocol.KEY_CARD_NO_MASKED),
                canVoid = store.getBoolean(SdkProtocol.KEY_CAN_VOID, false),
                canRefund = store.getBoolean(SdkProtocol.KEY_CAN_REFUND, false),
                paidAt = store.getString(SdkProtocol.KEY_PAID_AT),
                createdAt = store.getString(SdkProtocol.KEY_CREATED_AT)
            )
            OperationType.REPORTS -> {
                val salesMetric = if (
                    store.containsKey(SdkProtocol.KEY_SALES_COUNT) ||
                    store.containsKey(SdkProtocol.KEY_SALES_AMOUNT_MINOR_UNITS)
                ) {
                    ReportMetric(
                        count = store.getInt(SdkProtocol.KEY_SALES_COUNT, 0),
                        amountMinorUnits = store.getLong(SdkProtocol.KEY_SALES_AMOUNT_MINOR_UNITS, 0L)
                    )
                } else null
                val refundsMetric = if (
                    store.containsKey(SdkProtocol.KEY_REFUNDS_COUNT) ||
                    store.containsKey(SdkProtocol.KEY_REFUNDS_AMOUNT_MINOR_UNITS)
                ) {
                    ReportMetric(
                        count = store.getInt(SdkProtocol.KEY_REFUNDS_COUNT, 0),
                        amountMinorUnits = store.getLong(SdkProtocol.KEY_REFUNDS_AMOUNT_MINOR_UNITS, 0L)
                    )
                } else null
                val voidsMetric = if (
                    store.containsKey(SdkProtocol.KEY_VOIDS_COUNT) ||
                    store.containsKey(SdkProtocol.KEY_VOIDS_AMOUNT_MINOR_UNITS)
                ) {
                    ReportMetric(
                        count = store.getInt(SdkProtocol.KEY_VOIDS_COUNT, 0),
                        amountMinorUnits = store.getLong(SdkProtocol.KEY_VOIDS_AMOUNT_MINOR_UNITS, 0L)
                    )
                } else null

                ReportsResult(
                    rspCode = rspCode,
                    rspMsg = rspMsg,
                    backendErrorCode = backendErrorCode,
                    extraBundle = extraBundle,
                    currency = store.getString(SdkProtocol.KEY_CURRENCY) ?: "EGP",
                    periodFrom = store.getString(SdkProtocol.KEY_PERIOD_FROM),
                    periodTo = store.getString(SdkProtocol.KEY_PERIOD_TO),
                    netSalesMinorUnits = store.getLong(SdkProtocol.KEY_NET_SALES_MINOR_UNITS, 0L),
                    sales = salesMetric,
                    refunds = refundsMetric,
                    voids = voidsMetric,
                    byPaymentMethod = ReportPayloadCodec.decodeMetricsMap(
                        store.getString(SdkProtocol.KEY_BY_PAYMENT_METHOD_JSON)
                    ),
                    items = ReportPayloadCodec.decodeReportItems(
                        store.getString(SdkProtocol.KEY_REPORT_ITEMS_JSON)
                    ),
                    itemsUri = store.getUri(SdkProtocol.KEY_REPORT_ITEMS_URI)
                )
            }
        }
    }

    private fun SdkKeyValueStore.optionalInt(key: String): Int? =
        if (containsKey(key)) getInt(key, 0) else null

    private fun SdkKeyValueStore.optionalLong(key: String): Long? =
        if (containsKey(key)) getLong(key, 0L) else null
}
