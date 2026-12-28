package com.fawaterak.sdk.protocol

/**
 * Shared IPC constants between the partner-facing SDK (`com.fawaterak.sdk`)
 * and the Fawaterak host gateway (`com.fawaterak.pos`).
 */
object SdkProtocol {
    const val PROTOCOL_VERSION: Int = 1
    const val DEFAULT_HOST_PACKAGE: String = "com.fawaterak.pos"
    const val ACTION_SDK_ENTRY: String = "com.fawaterak.pos.sdk.ENTRY"
    const val DEFAULT_REQUEST_CODE: Int = 0x4657 // "FW"

    // Request envelope keys
    const val KEY_PROTOCOL_VERSION: String = "fawaterak.sdk.extra.PROTOCOL_VERSION"
    const val KEY_OPERATION_TYPE: String = "fawaterak.sdk.extra.OPERATION_TYPE"
    const val KEY_APP_ID: String = "fawaterak.sdk.extra.APP_ID"
    const val KEY_CALLER_PACKAGE: String = "fawaterak.sdk.extra.CALLER_PACKAGE"
    const val KEY_UI_MODE: String = "fawaterak.sdk.extra.UI_MODE"
    const val KEY_EXTRA_BUNDLE: String = "fawaterak.sdk.extra.EXTRA_BUNDLE"

    // Common & InitApp keys
    const val KEY_TERMINAL_ID: String = "fawaterak.sdk.extra.TERMINAL_ID"
    const val KEY_PASSWORD: String = "fawaterak.sdk.extra.PASSWORD"
    const val KEY_INIT_CARD_TERMINAL: String = "fawaterak.sdk.extra.INIT_CARD_TERMINAL"

    // Sale / Void / Refund / Inquiry / Reprint keys
    const val KEY_AMOUNT_MINOR_UNITS: String = "fawaterak.sdk.extra.AMOUNT_MINOR_UNITS"
    const val KEY_DISCOUNT_MINOR_UNITS: String = "fawaterak.sdk.extra.DISCOUNT_MINOR_UNITS"
    const val KEY_CURRENCY: String = "fawaterak.sdk.extra.CURRENCY"
    const val KEY_ECR_REF_NO: String = "fawaterak.sdk.extra.ECR_REF_NO"
    const val KEY_PAYMENT_RAIL_FILTER: String = "fawaterak.sdk.extra.PAYMENT_RAIL_FILTER"
    const val KEY_NEED_RECEIPT: String = "fawaterak.sdk.extra.NEED_RECEIPT"
    const val KEY_SHOW_RECEIPT_SCREEN: String = "fawaterak.sdk.extra.SHOW_RECEIPT_SCREEN"
    const val KEY_INTENT_KEY: String = "fawaterak.sdk.extra.INTENT_KEY"
    const val KEY_TRANSACTION_ID_STR: String = "fawaterak.sdk.extra.TRANSACTION_ID_STR"
    const val KEY_REASON: String = "fawaterak.sdk.extra.REASON"
    const val KEY_SHOW_CONFIRM_UI: String = "fawaterak.sdk.extra.SHOW_CONFIRM_UI"
    const val KEY_SHOW_UI: String = "fawaterak.sdk.extra.SHOW_UI"
    const val KEY_REPRINT_TARGET_TYPE: String = "fawaterak.sdk.extra.REPRINT_TARGET_TYPE"
    const val KEY_REPRINT_TARGET_VALUE: String = "fawaterak.sdk.extra.REPRINT_TARGET_VALUE"
    const val KEY_REPRINT_COPY_TYPE: String = "fawaterak.sdk.extra.REPRINT_COPY_TYPE"

    // Reports request keys
    const val KEY_CREATED_AT_FROM: String = "fawaterak.sdk.extra.CREATED_AT_FROM"
    const val KEY_CREATED_AT_TO: String = "fawaterak.sdk.extra.CREATED_AT_TO"
    const val KEY_REPORT_SCOPE: String = "fawaterak.sdk.extra.REPORT_SCOPE"
    const val KEY_PAYMENT_METHOD_ID: String = "fawaterak.sdk.extra.PAYMENT_METHOD_ID"
    const val KEY_PAGE: String = "fawaterak.sdk.extra.PAGE"
    const val KEY_PRINT_REPORT: String = "fawaterak.sdk.extra.PRINT_REPORT"

    // Response envelope keys
    const val KEY_RSP_CODE: String = "fawaterak.sdk.result.RSP_CODE"
    const val KEY_RSP_MSG: String = "fawaterak.sdk.result.RSP_MSG"
    const val KEY_BACKEND_ERROR_CODE: String = "fawaterak.sdk.result.BACKEND_ERROR_CODE"

    // InitAppResult keys
    const val KEY_IS_READY: String = "fawaterak.sdk.result.IS_READY"
    const val KEY_IS_LOGGED_IN: String = "fawaterak.sdk.result.IS_LOGGED_IN"
    const val KEY_IS_CARD_MODULE_READY: String = "fawaterak.sdk.result.IS_CARD_MODULE_READY"
    const val KEY_MERCHANT_NAME: String = "fawaterak.sdk.result.MERCHANT_NAME"
    const val KEY_MERCHANT_ID: String = "fawaterak.sdk.result.MERCHANT_ID"
    const val KEY_FLEET_TERMINAL_ID: String = "fawaterak.sdk.result.FLEET_TERMINAL_ID"
    const val KEY_ENABLED_PAYMENT_METHODS_JSON: String = "fawaterak.sdk.result.ENABLED_PAYMENT_METHODS_JSON"

    // Transaction result keys
    const val KEY_TRANSACTION_ID: String = "fawaterak.sdk.result.TRANSACTION_ID"
    const val KEY_TR_ID: String = "fawaterak.sdk.result.TR_ID"
    const val KEY_PAYMENT_METHOD: String = "fawaterak.sdk.result.PAYMENT_METHOD"
    const val KEY_PAYMENT_REFERENCE: String = "fawaterak.sdk.result.PAYMENT_REFERENCE"
    const val KEY_REF_NO: String = "fawaterak.sdk.result.REF_NO"
    const val KEY_AUTH_CODE: String = "fawaterak.sdk.result.AUTH_CODE"
    const val KEY_STAN: String = "fawaterak.sdk.result.STAN"
    const val KEY_VOUCHER_NO: String = "fawaterak.sdk.result.VOUCHER_NO"
    const val KEY_BATCH_NO: String = "fawaterak.sdk.result.BATCH_NO"
    const val KEY_CARD_NO_MASKED: String = "fawaterak.sdk.result.CARD_NO_MASKED"
    const val KEY_TRANS_TIME: String = "fawaterak.sdk.result.TRANS_TIME"
    const val KEY_STATUS: String = "fawaterak.sdk.result.STATUS"
    const val KEY_STATUS_LABEL: String = "fawaterak.sdk.result.STATUS_LABEL"
    const val KEY_PAID: String = "fawaterak.sdk.result.PAID"
    const val KEY_CAN_VOID: String = "fawaterak.sdk.result.CAN_VOID"
    const val KEY_CAN_REFUND: String = "fawaterak.sdk.result.CAN_REFUND"
    const val KEY_PAID_AT: String = "fawaterak.sdk.result.PAID_AT"
    const val KEY_CREATED_AT: String = "fawaterak.sdk.result.CREATED_AT"
    const val KEY_PRINTER_STATUS_CODE: String = "fawaterak.sdk.result.PRINTER_STATUS_CODE"
    const val KEY_REFUNDED_AMOUNT_MINOR_UNITS: String = "fawaterak.sdk.result.REFUNDED_AMOUNT_MINOR_UNITS"

    // Reports result keys
    const val KEY_PERIOD_FROM: String = "fawaterak.sdk.result.PERIOD_FROM"
    const val KEY_PERIOD_TO: String = "fawaterak.sdk.result.PERIOD_TO"
    const val KEY_NET_SALES_MINOR_UNITS: String = "fawaterak.sdk.result.NET_SALES_MINOR_UNITS"
    const val KEY_SALES_COUNT: String = "fawaterak.sdk.result.SALES_COUNT"
    const val KEY_SALES_AMOUNT_MINOR_UNITS: String = "fawaterak.sdk.result.SALES_AMOUNT_MINOR_UNITS"
    const val KEY_REFUNDS_COUNT: String = "fawaterak.sdk.result.REFUNDS_COUNT"
    const val KEY_REFUNDS_AMOUNT_MINOR_UNITS: String = "fawaterak.sdk.result.REFUNDS_AMOUNT_MINOR_UNITS"
    const val KEY_VOIDS_COUNT: String = "fawaterak.sdk.result.VOIDS_COUNT"
    const val KEY_VOIDS_AMOUNT_MINOR_UNITS: String = "fawaterak.sdk.result.VOIDS_AMOUNT_MINOR_UNITS"
    const val KEY_BY_PAYMENT_METHOD_JSON: String = "fawaterak.sdk.result.BY_PAYMENT_METHOD_JSON"
    const val KEY_REPORT_ITEMS_JSON: String = "fawaterak.sdk.result.REPORT_ITEMS_JSON"
    const val KEY_REPORT_ITEMS_URI: String = "fawaterak.sdk.result.REPORT_ITEMS_URI"

    const val REPRINT_TARGET_INTENT_KEY: String = "BY_INTENT_KEY"
    const val REPRINT_TARGET_ECR_REF: String = "BY_ECR_REF"
    const val REPRINT_TARGET_LAST: String = "LAST_TRANSACTION"
}
