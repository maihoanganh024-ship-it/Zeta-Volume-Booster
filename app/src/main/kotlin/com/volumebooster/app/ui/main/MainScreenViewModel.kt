package com.volumebooster.app.ui.main

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.volumebooster.app.BuildConfig
import com.volumebooster.app.audio.AudioVisualizerEngine
import com.volumebooster.app.audio.BoosterCalculator
import com.volumebooster.app.audio.BoosterState
import com.volumebooster.app.audio.BoosterStateHolder
import com.volumebooster.app.audio.SystemVolumeController
import com.volumebooster.app.audio.SystemVolumeState
import com.volumebooster.app.audio.VisualizerStyle
import com.volumebooster.app.audio.VisualizerUiState
import com.volumebooster.app.service.VolumeBoosterService
import com.volumebooster.app.ui.theme.AccentPreset
import com.volumebooster.app.ui.theme.BackgroundMode
import com.volumebooster.app.ui.theme.CustomThemeRepository
import com.volumebooster.app.ui.theme.CustomThemeState
import com.volumebooster.app.update.GitHubUpdateManager
import com.volumebooster.app.update.ReleaseInfo
import com.volumebooster.app.update.UpdateCheckResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val configuredRepo: String = "",
    val autoCheckEnabled: Boolean = true,
    val isChecking: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val downloadProgress: Int? = null,
    val downloadedApkPath: String? = null,
    val needsInstallPermission: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class VolumeBoosterViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val volumeController = SystemVolumeController(appContext)
    private val visualizerEngine = AudioVisualizerEngine(appContext)
    private val updateManager = GitHubUpdateManager(appContext)
    private val themeRepository = CustomThemeRepository(appContext)

    val boosterState: StateFlow<BoosterState> = BoosterStateHolder.state
    val systemVolumeState: StateFlow<SystemVolumeState> = volumeController.volumeState
    val visualizerState: StateFlow<VisualizerUiState> = visualizerEngine.uiState

    private val _themeState = MutableStateFlow(themeRepository.loadState())
    val themeState: StateFlow<CustomThemeState> = _themeState.asStateFlow()

    private val _themeError = MutableStateFlow<String?>(null)
    val themeError: StateFlow<String?> = _themeError.asStateFlow()

    private val _updateState = MutableStateFlow(
        UpdateUiState(
            currentVersion = BuildConfig.VERSION_NAME,
            configuredRepo = updateManager.getConfiguredRepo(),
            autoCheckEnabled = updateManager.isAutoCheckEnabled(),
        ),
    )
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private var downloadJob: Job? = null

    init {
        BoosterStateHolder.init(appContext)
        volumeController.startObserving()

        val initial = _updateState.value
        if (initial.autoCheckEnabled && initial.configuredRepo.isNotBlank()) {
            checkForUpdates(silent = true)
        }
    }

    fun toggleBoost() {
        val current = boosterState.value
        if (current.isEnabled) {
            disableBoost()
        } else {
            val targetPercent = if (current.boostPercent <= 0) 25 else current.boostPercent
            enableOrUpdateBoost(targetPercent)
        }
    }

    fun enableOrUpdateBoost(boostPercent: Int) {
        val clamped = BoosterCalculator.clampPercent(boostPercent, boosterState.value.maxBoostLimit)
        if (clamped <= 0) {
            BoosterStateHolder.updateBoostPercentDraft(appContext, 0)
            disableBoost()
            return
        }
        BoosterStateHolder.updateBoostPercentDraft(appContext, clamped)
        VolumeBoosterService.startOrUpdate(appContext, clamped)
    }

    fun onBoostSliderChange(boostPercent: Int) {
        val clamped = BoosterCalculator.clampPercent(boostPercent, boosterState.value.maxBoostLimit)
        if (boosterState.value.isEnabled) {
            if (clamped == 0) {
                BoosterStateHolder.updateBoostPercentDraft(appContext, 0)
                VolumeBoosterService.startOrUpdate(appContext, 0)
            } else {
                VolumeBoosterService.startOrUpdate(appContext, clamped)
            }
        } else {
            BoosterStateHolder.updateBoostPercentDraft(appContext, clamped)
        }
    }

    fun disableBoost() {
        VolumeBoosterService.stop(appContext)
        BoosterStateHolder.updateActiveState(
            context = appContext,
            isEnabled = false,
            boostPercent = boosterState.value.boostPercent,
            isServiceRunning = false,
            errorMessage = null,
        )
    }

    fun setMaxBoostLimit(limitPercent: Int) {
        BoosterStateHolder.updateMaxBoostLimit(appContext, limitPercent)
        val updated = boosterState.value
        if (updated.isEnabled) {
            VolumeBoosterService.startOrUpdate(appContext, updated.boostPercent)
        }
    }

    fun acknowledgeWarning() {
        BoosterStateHolder.acknowledgeWarning(appContext)
    }

    fun setSystemVolumePercent(percent: Int) {
        volumeController.setVolumePercent(percent)
    }

    fun toggleMute() {
        volumeController.toggleMute()
    }

    fun refreshSystemVolume() {
        volumeController.refresh()
    }

    fun onScreenStarted() {
        visualizerEngine.onForegroundStart()
    }

    fun onScreenStopped() {
        visualizerEngine.onForegroundStop()
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        visualizerEngine.setEnabled(enabled)
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        visualizerEngine.setStyle(style)
    }

    fun onVisualizerPermissionChanged() {
        visualizerEngine.onPermissionChanged()
    }

    fun setBackgroundMode(mode: BackgroundMode) {
        _themeError.value = null
        val updated = _themeState.value.copy(backgroundMode = mode)
        _themeState.value = updated
        themeRepository.saveState(updated)
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            _themeError.value = null
            themeRepository.importCustomWallpaper(uri)
                .onSuccess { savedPath ->
                    val updated = _themeState.value.copy(
                        backgroundMode = BackgroundMode.CUSTOM_PHOTO,
                        customImagePath = savedPath,
                        customImageVersion = System.currentTimeMillis(),
                    )
                    _themeState.value = updated
                    themeRepository.saveState(updated)
                }
                .onFailure { err ->
                    _themeError.value = err.localizedMessage ?: "Không thể nhập ảnh từ điện thoại."
                }
        }
    }

    fun setDimAlpha(value: Float) {
        val updated = _themeState.value.copy(dimAlpha = CustomThemeState.clampDim(value))
        _themeState.value = updated
        themeRepository.saveState(updated)
    }

    fun setBlurRadiusDp(value: Float) {
        val updated = _themeState.value.copy(blurRadiusDp = CustomThemeState.clampBlur(value))
        _themeState.value = updated
        themeRepository.saveState(updated)
    }

    fun setCardOpacity(value: Float) {
        val updated = _themeState.value.copy(cardOpacity = CustomThemeState.clampCardOpacity(value))
        _themeState.value = updated
        themeRepository.saveState(updated)
    }

    fun setAccentPreset(preset: AccentPreset) {
        val updated = _themeState.value.copy(accentPreset = preset)
        _themeState.value = updated
        themeRepository.saveState(updated)
    }

    fun resetTheme() {
        _themeError.value = null
        _themeState.value = themeRepository.resetToDefault()
    }

    fun setAutoCheckEnabled(enabled: Boolean) {
        updateManager.setAutoCheckEnabled(enabled)
        _updateState.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun saveRepoAndCheck(rawRepoInput: String) {
        if (rawRepoInput.isBlank()) {
            updateManager.saveConfiguredRepo("")
            _updateState.update {
                it.copy(
                    configuredRepo = "",
                    availableRelease = null,
                    downloadedApkPath = null,
                    statusMessage = "Đã xóa cấu hình repo cập nhật.",
                    errorMessage = null,
                )
            }
            return
        }

        val normalized = updateManager.saveConfiguredRepo(rawRepoInput)
        if (normalized == null) {
            _updateState.update {
                it.copy(
                    errorMessage = "Định dạng không hợp lệ. Hãy nhập dạng ten-tai-khoan/ten-repo hoặc dán link GitHub.",
                    statusMessage = null,
                )
            }
            return
        }

        _updateState.update {
            it.copy(
                configuredRepo = normalized,
                errorMessage = null,
                statusMessage = null,
            )
        }
        checkForUpdates(silent = false)
    }

    fun checkForUpdates(silent: Boolean = false) {
        val repo = _updateState.value.configuredRepo
        if (repo.isBlank()) {
            if (!silent) {
                _updateState.update {
                    it.copy(
                        errorMessage = "Vui lòng nhập GitHub repo (ví dụ: ten-ban/zeta-volume-booster) trước khi kiểm tra.",
                        statusMessage = null,
                    )
                }
            }
            return
        }

        if (_updateState.value.isChecking) return

        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isChecking = true,
                    errorMessage = if (silent) it.errorMessage else null,
                    statusMessage = if (silent) it.statusMessage else "Đang kiểm tra phiên bản mới trên GitHub...",
                )
            }

            when (val result = updateManager.checkLatestRelease(repo, BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = result.release,
                            statusMessage = "Đã tìm thấy bản mới ${result.release.tagName}.",
                            errorMessage = null,
                        )
                    }
                }

                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = null,
                            statusMessage = if (silent) null else "Bạn đang dùng phiên bản mới nhất (v${result.currentVersion}).",
                            errorMessage = null,
                        )
                    }
                }

                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = null,
                            errorMessage = if (silent) null else result.message,
                        )
                    }
                }
            }
        }
    }

    fun startDownloadAndInstall(onLaunchIntent: (Intent) -> Unit) {
        val release = _updateState.value.availableRelease ?: return
        if (_updateState.value.downloadProgress != null) return

        val existingPath = _updateState.value.downloadedApkPath
        if (existingPath != null && File(existingPath).exists()) {
            proceedToInstall(File(existingPath), onLaunchIntent)
            return
        }

        downloadJob = viewModelScope.launch {
            _updateState.update {
                it.copy(
                    downloadProgress = 0,
                    errorMessage = null,
                    statusMessage = "Đang tải ${release.apkAsset.name}...",
                    needsInstallPermission = false,
                )
            }
            try {
                val apkFile = updateManager.downloadApk(release.apkAsset.downloadUrl) { progress ->
                    _updateState.update { it.copy(downloadProgress = progress) }
                }
                _updateState.update {
                    it.copy(
                        downloadProgress = null,
                        downloadedApkPath = apkFile.absolutePath,
                        statusMessage = "Tải xong! Đang mở trình cài đặt Android...",
                    )
                }
                proceedToInstall(apkFile, onLaunchIntent)
            } catch (t: Throwable) {
                _updateState.update {
                    it.copy(
                        downloadProgress = null,
                        errorMessage = "Không thể tải file APK: ${t.localizedMessage ?: "Lỗi kết nối."}",
                        statusMessage = null,
                    )
                }
            }
        }
    }

    fun onResumeCheckPendingInstall(onLaunchIntent: (Intent) -> Unit) {
        val state = _updateState.value
        val path = state.downloadedApkPath ?: return
        if (!state.needsInstallPermission) return

        val file = File(path)
        if (file.exists() && updateManager.canRequestPackageInstalls()) {
            _updateState.update {
                it.copy(
                    needsInstallPermission = false,
                    statusMessage = "Đã có quyền cài đặt. Đang mở bản cập nhật...",
                )
            }
            onLaunchIntent(updateManager.createInstallApkIntent(file))
        }
    }

    fun createUnknownSourcesIntent(): Intent = updateManager.createUnknownSourcesSettingsIntent()

    private fun proceedToInstall(apkFile: File, onLaunchIntent: (Intent) -> Unit) {
        if (updateManager.canRequestPackageInstalls()) {
            _updateState.update { it.copy(needsInstallPermission = false) }
            onLaunchIntent(updateManager.createInstallApkIntent(apkFile))
        } else {
            _updateState.update {
                it.copy(
                    needsInstallPermission = true,
                    statusMessage = "Vui lòng bật \"Cho phép từ nguồn này\" để Android cài đè bản cập nhật.",
                )
            }
        }
    }

    override fun onCleared() {
        downloadJob?.cancel()
        visualizerEngine.release()
        volumeController.stopObserving()
        super.onCleared()
    }
}
