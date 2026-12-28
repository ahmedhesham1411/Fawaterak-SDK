package com.fawaterak.sdk.protocol

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.fawaterak.sdk.OperationType
import java.security.MessageDigest
import java.util.Locale

/**
 * Android 7-17 (API 24-37) compatible host package and APK signing verification helpers.
 */
object FawaterakHostVerifier {

    @JvmStatic
    @JvmOverloads
    fun isHostInstalled(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Boolean = getPackageInfoSafe(context, hostPackage, 0L) != null

    @JvmStatic
    @JvmOverloads
    fun isGatewayAvailable(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Boolean = isOperationSupported(context, hostPackage, OperationType.SALE)

    @JvmStatic
    @JvmOverloads
    fun isOperationSupported(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE,
        operationType: OperationType
    ): Boolean {
        val probe = Intent(SdkProtocol.ACTION_SDK_ENTRY).apply {
            setPackage(hostPackage)
            addCategory(operationType.category)
        }
        val pm = context.packageManager ?: return false
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(probe, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved.isNotEmpty()
    }

    @JvmStatic
    @JvmOverloads
    fun getHostVersionCode(
        context: Context,
        hostPackage: String = SdkProtocol.DEFAULT_HOST_PACKAGE
    ): Long? {
        val info = getPackageInfoSafe(context, hostPackage, 0L) ?: return null
        return PackageInfoCompat.getLongVersionCode(info)
    }

    @JvmStatic
    fun getPackageSha256Fingerprints(context: Context, packageName: String): Set<String> {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getPackageInfoSafe(context, packageName, PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        } else {
            @Suppress("DEPRECATION")
            getPackageInfoSafe(context, packageName, PackageManager.GET_SIGNATURES.toLong())
        } ?: return emptySet()

        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        } ?: return emptySet()

        return rawSignatures.mapNotNull { sig ->
            runCatching { sha256Hex(sig.toByteArray()) }.getOrNull()
        }.toSet()
    }

    @JvmStatic
    fun isCallerAuthorized(
        callerPackage: String?,
        callerFingerprints: Set<String>,
        allowedSigners: Map<String, Set<String>>,
        allowAnyInDebug: Boolean,
        isDebugBuild: Boolean
    ): Boolean {
        val pkg = callerPackage?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        if (allowAnyInDebug && isDebugBuild) {
            return true
        }
        val expected = allowedSigners[pkg]?.map { normalizeSha256(it) }?.toSet() ?: return false
        if (expected.isEmpty()) return false
        return callerFingerprints.map { normalizeSha256(it) }.any { it in expected }
    }

    @JvmStatic
    fun normalizeSha256(raw: String): String =
        raw.replace(":", "").trim().lowercase(Locale.US)

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) {
                append("%02x".format(Locale.US, b.toInt() and 0xFF))
            }
        }
    }

    private fun getPackageInfoSafe(
        context: Context,
        packageName: String,
        flags: Long
    ): PackageInfo? {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags.toInt())
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
