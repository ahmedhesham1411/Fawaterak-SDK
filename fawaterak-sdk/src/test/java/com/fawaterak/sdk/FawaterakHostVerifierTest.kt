package com.fawaterak.sdk

import com.fawaterak.sdk.protocol.FawaterakHostVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FawaterakHostVerifierTest {

    @Test
    fun `normalizeSha256 strips colons and lowercases hex consistently`() {
        val formatted = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val normalized = FawaterakHostVerifier.normalizeSha256(formatted)
        assertEquals("aabbccddeeff00112233445566778899", normalized)
    }

    @Test
    fun `debug build allows any caller package while release enforces sha256 allowlist`() {
        val allowlist = mapOf(
            "com.partner.ecr" to setOf("AA:BB:CC:11:22:33")
        )

        // Debug mode: allows unknown/demo caller package without certificate entry
        assertTrue(
            FawaterakHostVerifier.isCallerAuthorized(
                callerPackage = "com.fawaterak.demo",
                callerFingerprints = emptySet(),
                allowedSigners = allowlist,
                allowAnyInDebug = true,
                isDebugBuild = true
            )
        )
        // Debug mode still rejects missing caller package
        assertFalse(
            FawaterakHostVerifier.isCallerAuthorized(
                callerPackage = " ",
                callerFingerprints = setOf("aabbcc112233"),
                allowedSigners = allowlist,
                allowAnyInDebug = true,
                isDebugBuild = true
            )
        )

        // Release mode: rejects unlisted caller or mismatched signature, allows matching signer
        assertFalse(
            FawaterakHostVerifier.isCallerAuthorized(
                callerPackage = "com.fawaterak.demo",
                callerFingerprints = setOf("aabbcc112233"),
                allowedSigners = allowlist,
                allowAnyInDebug = true,
                isDebugBuild = false
            )
        )
        assertFalse(
            FawaterakHostVerifier.isCallerAuthorized(
                callerPackage = "com.partner.ecr",
                callerFingerprints = setOf("999999999999"),
                allowedSigners = allowlist,
                allowAnyInDebug = true,
                isDebugBuild = false
            )
        )
        assertTrue(
            FawaterakHostVerifier.isCallerAuthorized(
                callerPackage = "com.partner.ecr",
                callerFingerprints = setOf("aabbcc112233"),
                allowedSigners = allowlist,
                allowAnyInDebug = true,
                isDebugBuild = false
            )
        )
    }
}
