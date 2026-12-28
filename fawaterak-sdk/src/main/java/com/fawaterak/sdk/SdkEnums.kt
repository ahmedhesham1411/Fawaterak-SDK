package com.fawaterak.sdk

enum class OperationType(
    val wireValue: String,
    val category: String
) {
    INIT_APP("INIT_APP", "com.fawaterak.sdk.category.INIT_APP"),
    SALE("SALE", "com.fawaterak.sdk.category.SALE"),
    REPRINT("REPRINT", "com.fawaterak.sdk.category.REPRINT"),
    VOID("VOID", "com.fawaterak.sdk.category.VOID"),
    REFUND("REFUND", "com.fawaterak.sdk.category.REFUND"),
    INQUIRY("INQUIRY", "com.fawaterak.sdk.category.INQUIRY"),
    REPORTS("REPORTS", "com.fawaterak.sdk.category.REPORTS");

    companion object {
        @JvmStatic
        fun fromWire(value: String?): OperationType? =
            entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }

        @JvmStatic
        fun fromCategory(category: String?): OperationType? =
            entries.firstOrNull { it.category == category?.trim() }
    }
}

enum class UiMode {
    AUTO,
    HEADLESS,
    INTERACTIVE;

    companion object {
        @JvmStatic
        fun fromWire(value: String?, default: UiMode = AUTO): UiMode =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: default
    }
}

enum class PaymentRail {
    ALL,
    CARD,
    INSTALLMENT,
    QR_WALLET,
    INSTAPAY;

    companion object {
        @JvmStatic
        fun fromWire(value: String?, default: PaymentRail = ALL): PaymentRail =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: default
    }
}

enum class ReceiptCopyOption {
    MERCHANT,
    CUSTOMER,
    BOTH;

    companion object {
        @JvmStatic
        fun fromWire(value: String?, default: ReceiptCopyOption = BOTH): ReceiptCopyOption =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: default
    }
}

enum class ReportScope {
    SUMMARY,
    DETAILED,
    BOTH;

    companion object {
        @JvmStatic
        fun fromWire(value: String?, default: ReportScope = SUMMARY): ReportScope =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: default
    }
}
