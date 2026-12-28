package com.fawaterak.sdk

import android.os.Bundle
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

sealed class FawaterakRequest {
    abstract val operationType: OperationType
    abstract val appId: String
    abstract val callerPackage: String
    abstract val uiMode: UiMode
    abstract val extraBundle: Bundle?

    /**
     * Returns `null` when valid, or a human-readable validation error message when invalid.
     */
    abstract fun validate(): String?

    fun isValid(): Boolean = validate() == null
}

sealed class ReprintTarget {
    data class ByIntentKey(val intentKey: String) : ReprintTarget()
    data class ByEcrRef(val ecrRef: String) : ReprintTarget()
    data object LastTransaction : ReprintTarget()

    companion object {
        @JvmField
        val LAST_TRANSACTION: ReprintTarget = LastTransaction
    }
}

/**
 * Authenticates the Fawaterak terminal using [terminalId] and [password] on the dedicated
 * Fawaterak logo screen, refreshes merchant configuration, and initializes the card terminal.
 */
data class InitAppRequest @JvmOverloads constructor(
    val terminalId: String,
    val password: String,
    val initCardTerminal: Boolean = true,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.INIT_APP

    override fun validate(): String? {
        if (terminalId.isBlank()) return "terminalId is required"
        if (password.isBlank()) return "password is required"
        return null
    }

    override fun toString(): String {
        return "InitAppRequest(terminalId='$terminalId', password='***', initCardTerminal=$initCardTerminal, appId='$appId', callerPackage='$callerPackage', uiMode=$uiMode)"
    }
}

data class SaleRequest @JvmOverloads constructor(
    val amountMinorUnits: Long,
    val currency: String = "EGP",
    val ecrRefNo: String,
    val paymentRailFilter: PaymentRail = PaymentRail.ALL,
    val discountMinorUnits: Long = 0L,
    val needReceipt: Boolean = true,
    val showReceiptScreen: Boolean = true,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.SALE

    override fun validate(): String? {
        if (amountMinorUnits <= 0L) return "amountMinorUnits must be greater than 0"
        if (discountMinorUnits < 0L) return "discountMinorUnits cannot be negative"
        if (discountMinorUnits >= amountMinorUnits) {
            return "discountMinorUnits must be less than amountMinorUnits"
        }
        if (currency.isBlank()) return "currency is required"
        if (ecrRefNo.isBlank()) return "ecrRefNo is required"
        return null
    }
}

data class ReprintRequest @JvmOverloads constructor(
    val target: ReprintTarget = ReprintTarget.LastTransaction,
    val copyType: ReceiptCopyOption = ReceiptCopyOption.BOTH,
    val showUi: Boolean = false,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.REPRINT

    override fun validate(): String? {
        return when (target) {
            is ReprintTarget.ByIntentKey -> if (target.intentKey.isBlank()) "intentKey is required" else null
            is ReprintTarget.ByEcrRef -> if (target.ecrRef.isBlank()) "ecrRef is required" else null
            ReprintTarget.LastTransaction -> null
        }
    }
}

data class VoidRequest @JvmOverloads constructor(
    val intentKey: String? = null,
    val ecrRef: String? = null,
    val reason: String? = null,
    val needReceipt: Boolean = true,
    val showConfirmUi: Boolean = false,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.VOID

    override fun validate(): String? {
        if (intentKey.isNullOrBlank() && ecrRef.isNullOrBlank()) {
            return "intentKey or ecrRef is required"
        }
        return null
    }
}

data class RefundRequest @JvmOverloads constructor(
    val intentKey: String? = null,
    val ecrRef: String? = null,
    val reason: String? = null,
    val needReceipt: Boolean = true,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.REFUND

    override fun validate(): String? {
        if (intentKey.isNullOrBlank() && ecrRef.isNullOrBlank()) {
            return "intentKey or ecrRef is required"
        }
        if (uiMode == UiMode.HEADLESS && reason.isNullOrBlank()) {
            return "reason is required in HEADLESS mode"
        }
        return null
    }
}

data class InquiryRequest @JvmOverloads constructor(
    val intentKey: String? = null,
    val transactionId: String? = null,
    val ecrRef: String? = null,
    val showUi: Boolean = false,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.INQUIRY

    override fun validate(): String? {
        if (intentKey.isNullOrBlank() && transactionId.isNullOrBlank() && ecrRef.isNullOrBlank()) {
            return "At least one of intentKey, transactionId, or ecrRef is required"
        }
        return null
    }
}

data class ReportsRequest @JvmOverloads constructor(
    val createdAtFrom: String? = null,
    val createdAtTo: String? = null,
    val scope: ReportScope = ReportScope.SUMMARY,
    val paymentMethodId: Int? = null,
    val page: Int = 1,
    val printReport: Boolean = false,
    val showUi: Boolean = false,
    override val appId: String = "",
    override val callerPackage: String = "",
    override val uiMode: UiMode = UiMode.AUTO,
    override val extraBundle: Bundle? = null
) : FawaterakRequest() {
    override val operationType: OperationType = OperationType.REPORTS

    override fun validate(): String? {
        if (page < 1) return "page must be >= 1"
        val from = createdAtFrom?.trim()?.takeIf { it.isNotEmpty() }
        val to = createdAtTo?.trim()?.takeIf { it.isNotEmpty() }
        if (from != null && !isValidIsoDate(from)) {
            return "createdAtFrom must use yyyy-MM-dd format"
        }
        if (to != null && !isValidIsoDate(to)) {
            return "createdAtTo must use yyyy-MM-dd format"
        }
        if (from != null && to != null && from > to) {
            return "createdAtFrom must not be after createdAtTo"
        }
        return null
    }
}

private val ISO_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

private fun isValidIsoDate(raw: String): Boolean {
    if (!ISO_DATE_REGEX.matches(raw)) return false
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }
    return try {
        sdf.parse(raw) != null
    } catch (_: ParseException) {
        false
    }
}
