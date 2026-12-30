package com.sipun.sonora.core.update

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateReleaseClientTest {
    @Test
    fun sanitizeApkFileName_stripsQueryAndFragment() {
        assertEquals(
            "Sonora_v3.3.apk",
            UpdateReleaseClient.sanitizeApkFileName(
                "https://github.com/Darkstar085/Sonora/releases/download/v3.3/Sonora_v3.3.apk?token=abc#frag",
                "3.3",
            ),
        )
    }

    @Test
    fun sanitizeApkFileName_rejectsTraversalAndNonApk() {
        assertEquals(
            "Sonora_v3.3.apk",
            UpdateReleaseClient.sanitizeApkFileName("https://example.com/..%2Fevil.apk", "3.3"),
        )
        assertEquals(
            "Sonora_v3.3.apk",
            UpdateReleaseClient.sanitizeApkFileName("https://example.com/%2e%2e%2fevil.apk", "3.3"),
        )
        assertEquals(
            "payload.apk",
            UpdateReleaseClient.sanitizeApkFileName("https://example.com/../../payload.apk", "3.3"),
        )
        assertEquals(
            "Sonora_v3.3.apk",
            UpdateReleaseClient.sanitizeApkFileName("https://example.com/not-an-apk.bin", "3.3"),
        )
    }
}
