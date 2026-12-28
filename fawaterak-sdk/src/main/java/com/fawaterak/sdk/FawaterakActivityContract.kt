package com.fawaterak.sdk

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import com.fawaterak.sdk.protocol.FawaterakHostVerifier
import com.fawaterak.sdk.protocol.SdkIntentCodec

/**
 * Modern Jetpack [ActivityResultContract] for calling all 7 Fawaterak POS operations.
 */
class FawaterakActivityContract @JvmOverloads constructor(
    private val config: FawaterakSdkConfig = FawaterakSdkConfig()
) : ActivityResultContract<FawaterakRequest, FawaterakResult>() {

    @Volatile
    private var lastRequestedOperation: OperationType? = null

    override fun getSynchronousResult(
        context: Context,
        input: FawaterakRequest
    ): SynchronousResult<FawaterakResult>? {
        val enriched = withCallerMetadata(context, input, config)
        val validationError = enriched.validate()
        if (validationError != null) {
            return SynchronousResult(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_INVALID_ARGS,
                    rspMsg = validationError
                )
            )
        }
        if (!FawaterakHostVerifier.isHostInstalled(context, config.hostPackage)) {
            return SynchronousResult(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_NOT_INSTALLED,
                    rspMsg = SdkResultCode.defaultMessage(SdkResultCode.ERR_NOT_INSTALLED)
                )
            )
        }
        if (!FawaterakHostVerifier.isOperationSupported(context, config.hostPackage, enriched.operationType)) {
            return SynchronousResult(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_NOT_INSTALLED,
                    rspMsg = "Fawaterak SDK gateway not available in ${config.hostPackage}; install or update Fawaterak POS"
                )
            )
        }
        return null
    }

    override fun createIntent(context: Context, input: FawaterakRequest): Intent {
        val enriched = withCallerMetadata(context, input, config)
        lastRequestedOperation = enriched.operationType
        return SdkIntentCodec.encodeRequestToIntent(enriched, config.hostPackage)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): FawaterakResult {
        return SdkIntentCodec.decodeResult(
            intent = intent,
            expectedOperation = lastRequestedOperation,
            resultCode = resultCode
        )
    }
}

internal fun withCallerMetadata(
    context: Context,
    request: FawaterakRequest,
    config: FawaterakSdkConfig
): FawaterakRequest {
    val resolvedPkg = request.callerPackage.takeIf { it.isNotBlank() } ?: context.packageName.orEmpty()
    val resolvedAppId = request.appId.takeIf { it.isNotBlank() } ?: config.defaultAppId
    if (resolvedPkg == request.callerPackage && resolvedAppId == request.appId) {
        return request
    }
    return when (request) {
        is InitAppRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is SaleRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is ReprintRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is VoidRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is RefundRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is InquiryRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
        is ReportsRequest -> request.copy(appId = resolvedAppId, callerPackage = resolvedPkg)
    }
}
