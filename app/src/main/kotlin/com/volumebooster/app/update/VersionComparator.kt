package com.volumebooster.app.update

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

data class ReleaseInfo(
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkAsset: ReleaseAsset,
)

object VersionComparator {
    private val repoSlugRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val leadingVersionRegex = Regex("^(\\d+(?:\\.\\d+)*)")

    /**
     * Accepts "owner/repo", "https://github.com/owner/repo",
     * "https://github.com/owner/repo/releases", or "owner/repo.git".
     */
    fun normalizeRepoSlug(rawInput: String): String? {
        var cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return null

        cleaned = cleaned
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .trim('/')

        val segments = cleaned.split('/').filter { it.isNotBlank() }
        if (segments.size < 2) return null

        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        val candidate = "$owner/$repo"
        return if (repoSlugRegex.matches(candidate)) candidate else null
    }

    fun parseVersionParts(rawVersion: String): List<Int> {
        val trimmed = rawVersion.trim().removePrefix("v").removePrefix("V")
        val match = leadingVersionRegex.find(trimmed) ?: return emptyList()
        return match.groupValues[1]
            .split('.')
            .mapNotNull { it.toIntOrNull() }
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parseVersionParts(remoteVersion)
        val current = parseVersionParts(currentVersion)
        if (remote.isEmpty() || current.isEmpty()) return false

        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun pickBestApkAsset(assets: List<ReleaseAsset>): ReleaseAsset? {
        val apkAssets = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.isNotBlank()
        }
        if (apkAssets.isEmpty()) return null
        return apkAssets.firstOrNull { it.name.contains("release", ignoreCase = true) }
            ?: apkAssets.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
            ?: apkAssets.first()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(java.util.Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes / 1024.0
            String.format(java.util.Locale.US, "%.0f KB", kb)
        }
    }
}
