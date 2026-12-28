package com.fawaterak.sdk

import android.app.Activity
import android.content.Intent
import com.fawaterak.sdk.protocol.SdkProtocol

sealed class SdkPreparedLaunch {
    data class Ready(val intent: Intent) : SdkPreparedLaunch()
    data class ImmediateError(val errorResult: FawaterakResult) : SdkPreparedLaunch()
}

/**
 * Classic partner API facade supporting both `startActivityForResult` / `onActivityResult`
 * and [prepareLaunch] alongside modern Jetpack [FawaterakSdk.contract].
 */
interface IFawaterakSdk {
    val config: FawaterakSdkConfig

    fun isHostInstalled(): Boolean

    fun isGatewayAvailable(): Boolean

    fun getHostVersionCode(): Long?

    /**
     * Validates [request], checks host installation, and builds an explicit launch [Intent]
     * populated with `appId` and `callerPackage`.
     */
    fun prepareLaunch(request: FawaterakRequest): SdkPreparedLaunch

    /**
     * Launches the requested operation via [Activity.startActivityForResult].
     *
     * @return `null` if the host activity was launched (result will arrive in `onActivityResult`),
     * or a synchronous [FawaterakResult] error if pre-flight checks or launch failed.
     */
    fun startOperation(
        activity: Activity,
        request: FawaterakRequest,
        requestCode: Int = SdkProtocol.DEFAULT_REQUEST_CODE
    ): FawaterakResult?

    /**
     * Parses an `onActivityResult` callback for [SdkProtocol.DEFAULT_REQUEST_CODE] or custom [expectedRequestCode].
     * Returns `null` when [requestCode] does not match [expectedRequestCode].
     */
    fun parseResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
        expectedRequestCode: Int = SdkProtocol.DEFAULT_REQUEST_CODE
    ): FawaterakResult?

    fun parseResult(resultCode: Int, data: Intent?): FawaterakResult

    fun readReportItems(result: ReportsResult): List<ReportTransactionItem>

    fun initApp(activity: Activity, request: InitAppRequest): FawaterakResult? =
        startOperation(activity, request)

    fun startSale(activity: Activity, request: SaleRequest): FawaterakResult? =
        startOperation(activity, request)

    fun reprint(activity: Activity, request: ReprintRequest): FawaterakResult? =
        startOperation(activity, request)

    fun voidTransaction(activity: Activity, request: VoidRequest): FawaterakResult? =
        startOperation(activity, request)

    fun refund(activity: Activity, request: RefundRequest): FawaterakResult? =
        startOperation(activity, request)

    fun inquiry(activity: Activity, request: InquiryRequest): FawaterakResult? =
        startOperation(activity, request)

    fun reports(activity: Activity, request: ReportsRequest): FawaterakResult? =
        startOperation(activity, request)
}
