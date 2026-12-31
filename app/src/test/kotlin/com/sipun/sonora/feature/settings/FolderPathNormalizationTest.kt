package com.sipun.sonora.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPathNormalizationTest {
    @Test
    fun normalizesPrimaryAndSdCardDocumentTreePaths() {
        assertEquals(
            "/storage/emulated/0/Music/Podcasts",
            normalizeDocumentTreePath("/tree/primary:Music/Podcasts"),
        )
        assertEquals(
            "/storage/emulated/0",
            normalizeDocumentTreePath("/tree/primary:"),
        )
        assertEquals(
            "/storage/ABCD-1234/Audio/Books",
            normalizeDocumentTreePath("/tree/ABCD-1234:Audio/Books"),
        )
        assertEquals(
            "/storage/emulated/0/Music",
            normalizeDocumentTreePath("/storage/emulated/0/Music/"),
        )
    }
}
