package com.volumebooster.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class GitHubUpdateManager(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getConfiguredRepo(): String {
        return prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO).orEmpty()
    }

    fun saveConfiguredRepo(rawInput: String): String? {
        if (rawInput.isBlank()) {
            prefs.edit().putString(KEY_GITHUB_REPO, "").apply()
            return ""
        }
        val normalized = VersionComparator.normalizeRepoSlug(rawInput) ?: return null
        prefs.edit().putString(KEY_GITHUB_REPO, normalized).apply()
        return normalized
    }

    fun isAutoCheckEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUTO_CHECK, true)
    }

    fun setAutoCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersion: String,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val normalized = VersionComparator.normalizeRepoSlug(repoSlug)
            ?: return@withContext UpdateCheckResult.Error(
                "Tên repo GitHub không hợp lệ. Vui lòng nhập dạng ten-tai-khoan/ten-repo.",
            )

        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$normalized/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ZetaVolumeBooster-Android/$currentVersion")
            }

            val code = connection.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.Error(
                    "Không tìm thấy bản phát hành (Release) nào tại github.com/$normalized. Hãy kiểm tra tên repo và đảm bảo repo ở chế độ Public đã có ít nhất 1 Release.",
                )
            }
            if (code == 403) {
                return@withContext UpdateCheckResult.Error(
                    "GitHub tạm giới hạn lượt kiểm tra API. Vui lòng thử lại sau ít phút.",
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Không thể kiểm tra cập nhật (HTTP $code).",
                )
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val title = json.optString("name", "").trim().ifBlank { tagName }
            val notes = json.optString("body", "").trim()

            val assetsArray = json.optJSONArray("assets")
            val assets = buildList {
                if (assetsArray != null) {
                    for (i in 0 until assetsArray.length()) {
                        val item = assetsArray.optJSONObject(i) ?: continue
                        add(
                            ReleaseAsset(
                                name = item.optString("name", ""),
                                downloadUrl = item.optString("browser_download_url", ""),
                                sizeBytes = item.optLong("size", 0L),
                            ),
                        )
                    }
                }
            }

            val apkAsset = VersionComparator.pickBestApkAsset(assets)
                ?: return@withContext UpdateCheckResult.Error(
                    "Bản phát hành $tagName chưa đính kèm file .apk nào.",
                )

            if (VersionComparator.isNewerVersion(tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        tagName = tagName,
                        releaseTitle = title,
                        releaseNotes = notes,
                        apkAsset = apkAsset,
                    ),
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Error(
                "Lỗi kết nối mạng: ${t.localizedMessage ?: "Không thể kết nối GitHub."}",
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        onProgress: (Int) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
        }
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val targetFile = File(updatesDir, "zeta-update.apk")
        var currentUrl = downloadUrl
        var redirects = 0
        var connection: HttpURLConnection? = null

        try {
            while (true) {
                connection?.disconnect()
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "ZetaVolumeBooster-Android")
                }

                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect thiếu địa chỉ tải file.")
                    redirects++
                    if (redirects > 5) {
                        throw IllegalStateException("Quá nhiều chuyển hướng khi tải file APK.")
                    }
                    currentUrl = location
                    continue
                }

                if (code !in 200..299) {
                    throw IllegalStateException("Tải file APK thất bại (HTTP $code).")
                }

                val totalBytes = connection.contentLengthLong
                onProgress(0)

                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReported = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(100)
                break
            }
            targetFile
        } catch (t: Throwable) {
            runCatching { targetFile.delete() }
            throw t
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "zeta_updater_prefs"
        private const val KEY_GITHUB_REPO = "github_repo"
        private const val KEY_AUTO_CHECK = "auto_check_updates"

        /**
         * Default GitHub Releases repository for Zeta Volume Booster auto-updates.
         */
        const val DEFAULT_GITHUB_REPO = "maihoanganh024-ship-it/Zeta-Volume-Booster"
    }
}
