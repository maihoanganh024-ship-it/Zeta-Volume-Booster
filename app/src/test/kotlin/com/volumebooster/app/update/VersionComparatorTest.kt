package com.volumebooster.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
    @Test
    fun normalizeRepoSlug_handlesShortAndFullUrls() {
        assertEquals("zeta/volume-booster", VersionComparator.normalizeRepoSlug("zeta/volume-booster"))
        assertEquals(
            "zeta/volume-booster",
            VersionComparator.normalizeRepoSlug("https://github.com/zeta/volume-booster"),
        )
        assertEquals(
            "zeta/volume-booster",
            VersionComparator.normalizeRepoSlug("https://github.com/zeta/volume-booster/releases/latest"),
        )
        assertEquals(
            "zeta/volume-booster",
            VersionComparator.normalizeRepoSlug("http://www.github.com/zeta/volume-booster.git"),
        )
        assertNull(VersionComparator.normalizeRepoSlug(""))
        assertNull(VersionComparator.normalizeRepoSlug("just-one-word"))
        assertNull(VersionComparator.normalizeRepoSlug("bad user/repo"))
    }

    @Test
    fun isNewerVersion_comparesSemanticVersionsAccurately() {
        assertTrue(VersionComparator.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(VersionComparator.isNewerVersion("2.0", "1.9.9"))
        assertTrue(VersionComparator.isNewerVersion("v1.1.0-beta", "1.0.0"))

        assertFalse(VersionComparator.isNewerVersion("v1.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("0.9.5", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("invalid", "1.0.0"))
    }

    @Test
    fun pickBestApkAsset_prefersReleaseApkOverDebugAndNonApk() {
        val assets = listOf(
            ReleaseAsset("checksums.txt", "https://example.com/checksums.txt", 128),
            ReleaseAsset("ZetaVolumeBooster-debug.apk", "https://example.com/debug.apk", 12_000_000),
            ReleaseAsset("ZetaVolumeBooster-v1.1.0-release.apk", "https://example.com/release.apk", 11_000_000),
        )
        val picked = VersionComparator.pickBestApkAsset(assets)
        assertEquals("ZetaVolumeBooster-v1.1.0-release.apk", picked?.name)

        val nonApkOnly = listOf(ReleaseAsset("notes.txt", "https://example.com/notes.txt", 100))
        assertNull(VersionComparator.pickBestApkAsset(nonApkOnly))
    }

    @Test
    fun formatFileSize_formatsMbAndKb() {
        assertEquals("12.5 MB", VersionComparator.formatFileSize((12.5 * 1024 * 1024).toLong()))
        assertEquals("512 KB", VersionComparator.formatFileSize(512 * 1024))
        assertEquals("", VersionComparator.formatFileSize(0))
    }
}
