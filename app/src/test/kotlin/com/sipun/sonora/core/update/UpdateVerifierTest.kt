package com.sipun.sonora.core.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest

class UpdateVerifierTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun verifyDigest_matchesValidSha256AndAcceptsUppercase() {
        val file = tempFolder.newFile("update.apk").apply {
            writeBytes("sonora-update-payload".toByteArray(Charsets.UTF_8))
        }
        val hex = sha256Hex(file.readBytes())

        assertTrue(UpdateVerifier.verifyDigest(file, "sha256:$hex"))
        assertTrue(UpdateVerifier.verifyDigest(file, "sha256:${hex.uppercase()}"))
    }

    @Test
    fun verifyDigest_rejectsWrongShortAndNonHexDigests() {
        val file = tempFolder.newFile("update.apk").apply {
            writeBytes("sonora-update-payload".toByteArray(Charsets.UTF_8))
        }
        val wrong = "0".repeat(64)

        assertFalse(UpdateVerifier.verifyDigest(file, "sha256:$wrong"))
        assertFalse(UpdateVerifier.verifyDigest(file, "sha256:abcd"))
        assertFalse(UpdateVerifier.verifyDigest(file, "sha256:${"z".repeat(64)}"))
        assertFalse(UpdateVerifier.verifyDigest(file, wrong))
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
