package com.fawaterak.sdk

import android.net.Uri
import android.os.Bundle

data class PaymentMethodInfo @JvmOverloads constructor(
    val code: String,
    val label: String,
    val category: PaymentRail = PaymentRail.ALL
)

data class ReportMetric @JvmOverloads constructor(
    val count: Int = 0,
    val amountMinorUnits: Long = 0L
)

data class ReportTransactionItem @JvmOverloads constructor(
    val transactionId: Long,
    val intentKey: String? = null,
    val ecrRef: String? = null,
    val transType: String,
    val paymentMethod: String,
    val amountMinorUnits: Long,
    val currency: String = "EGP",
    val status: Int = 0,
    val statusLabel: String = "",
    val createdAt: String? = null,
    val refNo: String? = null
)

sealed class FawaterakResult {
    abstract val operationType: OperationType
    abstract val rspCode: Int
    abstract val rspMsg: String
    abstract val backendErrorCode: Int?
    abstract val extraBundle: Bundle?

    val isSuccess: Boolean
        get() = rspCode == SdkResultCode.SUCC
}

data class InitAppResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val isReady: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isCardModuleReady: Boolean = false,
    val merchantName: String? = null,
    val merchantId: String? = null,
    val terminalId: String? = null,
    val fleetTerminalId: String? = null,
    val currency: String = "EGP",
    val enabledPaymentMethods: List<PaymentMethodInfo> = emptyList()
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.INIT_APP
}

data class SaleResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val intentKey: String? = null,
    val transactionId: Long? = null,
    val ecrRef: String? = null,
    val amountMinorUnits: Long = 0L,
    val currency: String = "EGP",
    val paymentMethod: String? = null,
    val refNo: String? = null,
    val authCode: String? = null,
    val stan: String? = null,
    val voucherNo: Long? = null,
    val batchNo: Long? = null,
    val cardNoMasked: String? = null,
    val transTime: String? = null,
    val status: Int = 0,
    val statusLabel: String? = null
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.SALE
}

data class ReprintResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val intentKey: String? = null,
    val printedCopyType: ReceiptCopyOption = ReceiptCopyOption.BOTH,
    val printerStatusCode: Int = 0
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.REPRINT
}

data class VoidResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val intentKey: String? = null,
    val transactionId: Long? = null,
    val ecrRef: String? = null,
    val refNo: String? = null,
    val authCode: String? = null,
    val cardNoMasked: String? = null,
    val status: Int = 0,
    val statusLabel: String? = null,
    val amountMinorUnits: Long = 0L,
    val currency: String = "EGP"
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.VOID
}

data class RefundResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val intentKey: String? = null,
    val transactionId: Long? = null,
    val ecrRef: String? = null,
    val refNo: String? = null,
    val authCode: String? = null,
    val cardNoMasked: String? = null,
    val refundedAmountMinorUnits: Long = 0L,
    val currency: String = "EGP",
    val reason: String? = null,
    val status: Int = 0,
    val statusLabel: String? = null
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.REFUND
}

data class InquiryResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val intentKey: String? = null,
    val transactionId: Long? = null,
    val trId: Long? = null,
    val status: Int = 0,
    val statusLabel: String? = null,
    val paid: Boolean = false,
    val amountMinorUnits: Long = 0L,
    val currency: String = "EGP",
    val paymentMethod: String? = null,
    val paymentReference: String? = null,
    val ecrRef: String? = null,
    val refNo: String? = null,
    val authCode: String? = null,
    val stan: String? = null,
    val cardNoMasked: String? = null,
    val canVoid: Boolean = false,
    val canRefund: Boolean = false,
    val paidAt: String? = null,
    val createdAt: String? = null
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.INQUIRY
}

data class ReportsResult @JvmOverloads constructor(
    override val rspCode: Int,
    override val rspMsg: String = SdkResultCode.defaultMessage(rspCode),
    override val backendErrorCode: Int? = null,
    override val extraBundle: Bundle? = null,
    val currency: String = "EGP",
    val periodFrom: String? = null,
    val periodTo: String? = null,
    val netSalesMinorUnits: Long = 0L,
    val sales: ReportMetric? = null,
    val refunds: ReportMetric? = null,
    val voids: ReportMetric? = null,
    val byPaymentMethod: Map<String, ReportMetric> = emptyMap(),
    val items: List<ReportTransactionItem> = emptyList(),
    val itemsUri: Uri? = null
) : FawaterakResult() {
    override val operationType: OperationType = OperationType.REPORTS
}

object SdkErrorResultFactory {
    @JvmStatic
    @JvmOverloads
    fun errorFor(
        operationType: OperationType,
        rspCode: Int,
        rspMsg: String = SdkResultCode.defaultMessage(rspCode),
        backendErrorCode: Int? = null,
        extraBundle: Bundle? = null
    ): FawaterakResult = when (operationType) {
        OperationType.INIT_APP -> InitAppResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.SALE -> SaleResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.REPRINT -> ReprintResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.VOID -> VoidResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.REFUND -> RefundResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.INQUIRY -> InquiryResult(rspCode, rspMsg, backendErrorCode, extraBundle)
        OperationType.REPORTS -> ReportsResult(rspCode, rspMsg, backendErrorCode, extraBundle)
    }
}
