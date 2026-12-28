package com.fawaterak.sdk

import com.fawaterak.sdk.protocol.SdkProtocol

/**
 * Configuration options for initializing [IFawaterakSdk] or [FawaterakSdk.contract].
 */
data class FawaterakSdkConfig @JvmOverloads constructor(
    val hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE,
    val defaultAppId: String = ""
) {
    init {
        require(hostPackage.isNotBlank()) { "hostPackage cannot be blank" }
    }
}
