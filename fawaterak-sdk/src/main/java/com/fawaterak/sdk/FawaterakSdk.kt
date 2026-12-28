package com.fawaterak.sdk

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import com.fawaterak.sdk.protocol.FawaterakHostVerifier
import com.fawaterak.sdk.protocol.ReportPayloadCodec
import com.fawaterak.sdk.protocol.SdkIntentCodec
import com.fawaterak.sdk.protocol.SdkProtocol

/**
 * Primary entry point for partner Android applications integrating Fawaterak App2App POS operations.
 */
object FawaterakSdk {

    const val VERSION_NAME: String = BuildConfig.SDK_VERSION_NAME

    @JvmStatic
    @JvmOverloads
    fun create(
        context: Context,
        config: FawaterakSdkConfig = FawaterakSdkConfig()
    ): IFawaterakSdk = FawaterakSdkClient(context.applicationContext ?: context, config)

    @JvmStatic
    @JvmOverloads
    fun contract(
        config: FawaterakSdkConfig = FawaterakSdkConfig()
    ): ActivityResultContract<FawaterakRequest, FawaterakResult> = FawaterakActivityContract(config)

    @JvmStatic
    @JvmOverloads
    fun isHostInstalled(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Boolean = FawaterakHostVerifier.isHostInstalled(context, hostPackage)

    @JvmStatic
    @JvmOverloads
    fun isGatewayAvailable(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Boolean = FawaterakHostVerifier.isGatewayAvailable(context, hostPackage)

    @JvmStatic
    fun readReportItems(
        context: Context,
        result: ReportsResult
    ): List<ReportTransactionItem> = ReportPayloadCodec.readReportItems(context, result)
}

internal class FawaterakSdkClient(
    private val appContext: Context,
    override val config: FawaterakSdkConfig
) : IFawaterakSdk {

    @Volatile
    private var lastRequestedOperation: OperationType? = null

    override fun isHostInstalled(): Boolean =
        FawaterakHostVerifier.isHostInstalled(appContext, config.hostPackage)

    override fun isGatewayAvailable(): Boolean =
        FawaterakHostVerifier.isGatewayAvailable(appContext, config.hostPackage)

    override fun getHostVersionCode(): Long? =
        FawaterakHostVerifier.getHostVersionCode(appContext, config.hostPackage)

    override fun prepareLaunch(request: FawaterakRequest): SdkPreparedLaunch {
        val enriched = withCallerMetadata(appContext, request, config)
        val validationError = enriched.validate()
        if (validationError != null) {
            return SdkPreparedLaunch.ImmediateError(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_INVALID_ARGS,
                    rspMsg = validationError
                )
            )
        }
        if (!isHostInstalled()) {
            return SdkPreparedLaunch.ImmediateError(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_NOT_INSTALLED,
                    rspMsg = SdkResultCode.defaultMessage(SdkResultCode.ERR_NOT_INSTALLED)
                )
            )
        }
        if (!FawaterakHostVerifier.isOperationSupported(appContext, config.hostPackage, enriched.operationType)) {
            return SdkPreparedLaunch.ImmediateError(
                SdkErrorResultFactory.errorFor(
                    operationType = enriched.operationType,
                    rspCode = SdkResultCode.ERR_NOT_INSTALLED,
                    rspMsg = "Fawaterak SDK gateway not available in ${config.hostPackage}; install or update Fawaterak POS"
                )
            )
        }
        return SdkPreparedLaunch.Ready(
            SdkIntentCodec.encodeRequestToIntent(enriched, config.hostPackage)
        )
    }

    @Suppress("DEPRECATION")
    override fun startOperation(
        activity: Activity,
        request: FawaterakRequest,
        requestCode: Int
    ): FawaterakResult? {
        return when (val prepared = prepareLaunch(request)) {
            is SdkPreparedLaunch.ImmediateError -> prepared.errorResult
            is SdkPreparedLaunch.Ready -> {
                lastRequestedOperation = request.operationType
                try {
                    activity.startActivityForResult(prepared.intent, requestCode)
                    null
                } catch (_: ActivityNotFoundException) {
                    SdkErrorResultFactory.errorFor(
                        operationType = request.operationType,
                        rspCode = SdkResultCode.ERR_NOT_INSTALLED,
                        rspMsg = "Fawaterak SDK gateway activity not found in ${config.hostPackage}"
                    )
                }
            }
        }
    }

    override fun parseResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
        expectedRequestCode: Int
    ): FawaterakResult? {
        if (requestCode != expectedRequestCode) return null
        return parseResult(resultCode, data)
    }

    override fun parseResult(resultCode: Int, data: Intent?): FawaterakResult {
        return SdkIntentCodec.decodeResult(
            intent = data,
            expectedOperation = lastRequestedOperation,
            resultCode = resultCode
        )
    }

    override fun readReportItems(result: ReportsResult): List<ReportTransactionItem> =
        ReportPayloadCodec.readReportItems(appContext, result)
}
