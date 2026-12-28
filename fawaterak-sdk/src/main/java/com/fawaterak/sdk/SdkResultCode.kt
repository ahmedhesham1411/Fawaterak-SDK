package com.fawaterak.sdk

/**
 * Standard response codes returned in [FawaterakResult.rspCode].
 */
object SdkResultCode {
    const val SUCC: Int = 0
    const val ERR_TRANS_TIMEOUT: Int = -1
    const val ERR_TRANS_CANCEL: Int = -2
    const val ERR_TRANS_FAIL: Int = -3
    const val ERR_NOT_INSTALLED: Int = -4
    const val ERR_AUTH_REQUIRED: Int = -5
    const val ERR_UNAUTHORIZED_CALLER: Int = -6
    const val ERR_INVALID_ARGS: Int = -7
    const val ERR_PRINTER_FAIL: Int = -8
    const val ERR_UNKNOWN: Int = -101

    @JvmStatic
    fun isSuccess(code: Int): Boolean = code == SUCC

    @JvmStatic
    fun defaultMessage(code: Int): String = when (code) {
        SUCC -> "Success"
        ERR_TRANS_TIMEOUT -> "Transaction timed out"
        ERR_TRANS_CANCEL -> "Operation cancelled"
        ERR_TRANS_FAIL -> "Operation failed"
        ERR_NOT_INSTALLED -> "Fawaterak app is not installed"
        ERR_AUTH_REQUIRED -> "Terminal session is not authenticated"
        ERR_UNAUTHORIZED_CALLER -> "Caller application is not authorized"
        ERR_INVALID_ARGS -> "Invalid request parameters"
        ERR_PRINTER_FAIL -> "Thermal printer error"
        else -> "Unknown error"
    }
}
