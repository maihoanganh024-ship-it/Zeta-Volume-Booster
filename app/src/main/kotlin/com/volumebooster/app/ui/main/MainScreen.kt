package com.volumebooster.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.volumebooster.app.R
import com.volumebooster.app.audio.BoostSafetyLevel
import com.volumebooster.app.audio.BoosterState
import com.volumebooster.app.audio.SystemVolumeState
import com.volumebooster.app.audio.VisualizerStyle
import com.volumebooster.app.audio.VisualizerUiState
import com.volumebooster.app.ui.theme.AccentPreset
import com.volumebooster.app.ui.theme.BackgroundMode
import com.volumebooster.app.ui.theme.BoostAmber
import com.volumebooster.app.ui.theme.BoostCyan
import com.volumebooster.app.ui.theme.BoostGreen
import com.volumebooster.app.ui.theme.BoostOffColor
import com.volumebooster.app.ui.theme.BoostRed
import com.volumebooster.app.ui.theme.CustomThemeRepository
import com.volumebooster.app.ui.theme.CustomThemeState
import com.volumebooster.app.ui.theme.DarkBackground
import com.volumebooster.app.ui.theme.DarkOutline
import com.volumebooster.app.ui.theme.DarkSurface
import com.volumebooster.app.ui.theme.DarkSurfaceVariant
import com.volumebooster.app.ui.theme.NeonPurple
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
import com.volumebooster.app.ui.theme.ZetaSakuraPink
import com.volumebooster.app.update.VersionComparator
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VolumeBoosterScreen(
    viewModel: VolumeBoosterViewModel = viewModel(),
) {
    val boosterState by viewModel.boosterState.collectAsStateWithLifecycle()
    val volumeState by viewModel.systemVolumeState.collectAsStateWithLifecycle()
    val visualizerState by viewModel.visualizerState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val themeState by viewModel.themeState.collectAsStateWithLifecycle()
    val themeError by viewModel.themeError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showWarningDialog by remember { mutableStateOf(false) }
    var pendingBoostPercent by remember { mutableStateOf<Int?>(null) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val pending = pendingBoostPercent
        pendingBoostPercent = null
        if (pending != null) {
            viewModel.enableOrUpdateBoost(pending)
        } else {
            viewModel.toggleBoost()
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(uri)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setVisualizerEnabled(true)
        }
        viewModel.onVisualizerPermissionChanged()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onScreenStarted()
                Lifecycle.Event.ON_STOP -> viewModel.onScreenStopped()
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshSystemVolume()
                    viewModel.onVisualizerPermissionChanged()
                    viewModel.onResumeCheckPendingInstall { intent ->
                        runCatching { context.startActivity(intent) }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.onScreenStopped()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun requestEnableBoost(targetPercent: Int?) {
        if (!boosterState.hasAcknowledgedWarning) {
            pendingBoostPercent = targetPercent ?: boosterState.boostPercent.coerceAtLeast(25)
            showWarningDialog = true
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingBoostPercent = targetPercent ?: boosterState.boostPercent.coerceAtLeast(25)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        if (targetPercent != null) {
            viewModel.enableOrUpdateBoost(targetPercent)
        } else {
            viewModel.toggleBoost()
        }
    }

    VolumeBoosterContent(
        boosterState = boosterState,
        volumeState = volumeState,
        visualizerState = visualizerState,
        updateState = updateState,
        themeState = themeState,
        onToggleBoost = {
            if (boosterState.isEnabled) {
                viewModel.disableBoost()
            } else {
                requestEnableBoost(null)
            }
        },
        onPresetSelected = { preset ->
            if (preset <= 0) {
                viewModel.disableBoost()
            } else {
                requestEnableBoost(preset)
            }
        },
        onBoostSliderChanged = { newPercent ->
            if (!boosterState.isEnabled && newPercent > 0 && boosterState.hasAcknowledgedWarning) {
                viewModel.enableOrUpdateBoost(newPercent)
            } else {
                viewModel.onBoostSliderChange(newPercent)
            }
        },
        onSystemVolumeChanged = viewModel::setSystemVolumePercent,
        onToggleMute = viewModel::toggleMute,
        onToggleVisualizer = { enabled ->
            if (enabled && !visualizerState.hasAudioPermission) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                viewModel.setVisualizerEnabled(enabled)
            }
        },
        onRequestVisualizerPermission = {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onSelectVisualizerStyle = viewModel::setVisualizerStyle,
        onOpenLimitSettings = { showLimitDialog = true },
        onOpenThemeDialog = { showThemeDialog = true },
        onOpenUpdateDialog = { showUpdateDialog = true },
    )

    if (showWarningDialog) {
        SafetyWarningDialog(
            onConfirm = {
                showWarningDialog = false
                viewModel.acknowledgeWarning()
                val target = pendingBoostPercent ?: boosterState.boostPercent.coerceAtLeast(25)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    pendingBoostPercent = null
                    viewModel.enableOrUpdateBoost(target)
                }
            },
            onDismiss = {
                showWarningDialog = false
                pendingBoostPercent = null
            },
        )
    }

    if (showLimitDialog) {
        MaxBoostLimitDialog(
            currentLimit = boosterState.maxBoostLimit,
            onSelectLimit = { limit ->
                viewModel.setMaxBoostLimit(limit)
                showLimitDialog = false
            },
            onDismiss = { showLimitDialog = false },
        )
    }

    if (showThemeDialog) {
        ThemeSettingsDialog(
            themeState = themeState,
            errorMessage = themeError,
            onSelectMode = viewModel::setBackgroundMode,
            onPickPhoto = {
                wallpaperPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onDimChanged = viewModel::setDimAlpha,
            onBlurChanged = viewModel::setBlurRadiusDp,
            onCardOpacityChanged = viewModel::setCardOpacity,
            onAccentSelected = viewModel::setAccentPreset,
            onReset = viewModel::resetTheme,
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showUpdateDialog) {
        UpdateManagerDialog(
            updateState = updateState,
            onSaveAndCheck = viewModel::saveRepoAndCheck,
            onToggleAutoCheck = viewModel::setAutoCheckEnabled,
            onCheckNow = { viewModel.checkForUpdates(silent = false) },
            onDownloadAndInstall = {
                viewModel.startDownloadAndInstall { intent ->
                    runCatching { context.startActivity(intent) }
                }
            },
            onOpenUnknownSourcesSettings = {
                runCatching { context.startActivity(viewModel.createUnknownSourcesIntent()) }
            },
            onDismiss = { showUpdateDialog = false },
        )
    }
}

@Composable
fun VolumeBoosterContent(
    boosterState: BoosterState,
    volumeState: SystemVolumeState,
    visualizerState: VisualizerUiState = VisualizerUiState(),
    updateState: UpdateUiState = UpdateUiState(),
    themeState: CustomThemeState = CustomThemeState(),
    onToggleBoost: () -> Unit,
    onPresetSelected: (Int) -> Unit,
    onBoostSliderChanged: (Int) -> Unit,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onRequestVisualizerPermission: () -> Unit = {},
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit = {},
    onOpenLimitSettings: () -> Unit,
    onOpenThemeDialog: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
) {
    val targetAccent = resolveAccentColor(boosterState.safetyLevel, themeState.accentPreset)
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "accentColor",
    )

    val hasWallpaper = themeState.hasWallpaper
    val cardContainerColor = if (hasWallpaper) {
        DarkSurface.copy(alpha = themeState.cardOpacity)
    } else {
        DarkSurface
    }
    val cardBorderColor = if (hasWallpaper) {
        Color.White.copy(alpha = 0.16f)
    } else {
        DarkOutline
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        ThemeBackgroundLayer(themeState = themeState)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TopHeader(
                isRunning = boosterState.isEnabled && boosterState.isServiceRunning,
                maxLimit = boosterState.maxBoostLimit,
                accentColor = accentColor,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                bassEnergy = if (visualizerState.isEnabled && visualizerState.isCapturing) {
                    visualizerState.frame.bassEnergy
                } else {
                    0f
                },
                beatTick = visualizerState.frame.beatTick,
                onOpenThemeDialog = onOpenThemeDialog,
                onOpenLimitSettings = onOpenLimitSettings,
            )

            AnimatedVisibility(visible = updateState.availableRelease != null) {
                updateState.availableRelease?.let { release ->
                    UpdateAvailableBanner(
                        versionTag = release.tagName,
                        onClick = onOpenUpdateDialog,
                    )
                }
            }

            BoostDialCard(
                boosterState = boosterState,
                visualizerState = visualizerState,
                accentColor = accentColor,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onToggleBoost = onToggleBoost,
            )

            AudioVisualizerCard(
                visualizerState = visualizerState,
                accentColor = accentColor,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onToggleVisualizer = onToggleVisualizer,
                onRequestPermission = onRequestVisualizerPermission,
                onSelectStyle = onSelectVisualizerStyle,
            )

            AnimatedVisibility(visible = boosterState.errorMessage != null) {
                boosterState.errorMessage?.let { error ->
                    StatusBanner(
                        title = "Không thể kích hoạt khuếch đại",
                        message = error,
                        accentColor = BoostRed,
                    )
                }
            }

            AnimatedVisibility(visible = boosterState.safetyLevel == BoostSafetyLevel.HIGH) {
                StatusBanner(
                    title = "Cảnh báo mức âm lượng cao",
                    message = "Khuếch đại trên 65% kéo dài có thể gây rè loa hoặc ảnh hưởng thính giác khi đeo tai nghe.",
                    accentColor = BoostAmber,
                )
            }

            BoostControlCard(
                boosterState = boosterState,
                accentColor = accentColor,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onBoostSliderChanged = onBoostSliderChanged,
                onPresetSelected = onPresetSelected,
            )

            SystemVolumeCard(
                volumeState = volumeState,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onSystemVolumeChanged = onSystemVolumeChanged,
                onToggleMute = onToggleMute,
            )

            ThemeQuickCard(
                themeState = themeState,
                accentColor = accentColor,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onOpenThemeDialog = onOpenThemeDialog,
            )

            UpdateCard(
                updateState = updateState,
                cardColor = cardContainerColor,
                borderColor = cardBorderColor,
                onOpenUpdateDialog = onOpenUpdateDialog,
            )

            BackgroundServiceHintCard(
                isServiceRunning = boosterState.isServiceRunning,
                cardColor = if (hasWallpaper) {
                    DarkSurfaceVariant.copy(alpha = (themeState.cardOpacity * 0.85f).coerceIn(0.35f, 0.9f))
                } else {
                    DarkSurfaceVariant.copy(alpha = 0.65f)
                },
                borderColor = cardBorderColor.copy(alpha = 0.7f),
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun resolveAccentColor(
    safetyLevel: BoostSafetyLevel,
    accentPreset: AccentPreset,
): Color {
    if (safetyLevel == BoostSafetyLevel.HIGH) return BoostRed
    if (accentPreset == AccentPreset.AUTO) {
        return when (safetyLevel) {
            BoostSafetyLevel.OFF -> BoostOffColor
            BoostSafetyLevel.NORMAL -> BoostCyan
            BoostSafetyLevel.CAUTION -> BoostAmber
            BoostSafetyLevel.HIGH -> BoostRed
        }
    }
    val presetColor = presetDisplayColor(accentPreset)
    return if (safetyLevel == BoostSafetyLevel.OFF) {
        presetColor.copy(alpha = 0.65f)
    } else {
        presetColor
    }
}

private fun presetDisplayColor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.AUTO -> BoostCyan
    AccentPreset.ZETA_SAKURA -> ZetaSakuraPink
    AccentPreset.CYBER_CYAN -> BoostCyan
    AccentPreset.NEON_PURPLE -> NeonPurple
    AccentPreset.EMERALD -> BoostGreen
}

@Composable
private fun ThemeBackgroundLayer(themeState: CustomThemeState) {
    if (!themeState.hasWallpaper) return

    val context = LocalContext.current
    val useNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurModifier = if (useNativeBlur && themeState.blurRadiusDp > 0.5f) {
        Modifier.blur(themeState.blurRadiusDp.dp)
    } else {
        Modifier
    }

    val blurBucket = if (useNativeBlur) 0 else themeState.blurRadiusDp.roundToInt()

    val bitmap = remember(
        themeState.backgroundMode,
        themeState.customImagePath,
        themeState.customImageVersion,
        blurBucket,
    ) {
        val raw = when (themeState.backgroundMode) {
            BackgroundMode.ZETA_PRESET -> runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.zeta_wallpaper)
            }.getOrNull()

            BackgroundMode.CUSTOM_PHOTO -> themeState.customImagePath?.let { path ->
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            }

            BackgroundMode.DEFAULT_DARK -> null
        }
        if (raw != null && !useNativeBlur && blurBucket > 0) {
            CustomThemeRepository.createSoftBlurredBitmap(raw, blurBucket.toFloat())
        } else {
            raw
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = themeState.dimAlpha)),
        )
    }
}

@Composable
private fun TopHeader(
    isRunning: Boolean,
    maxLimit: Int,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    bassEnergy: Float,
    beatTick: Long,
    onOpenThemeDialog: () -> Unit,
    onOpenLimitSettings: () -> Unit,
) {
    val avatarScale by animateFloatAsState(
        targetValue = 1f + (bassEnergy * 0.18f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "avatarBounce",
    )
    val tiltDirection = if (beatTick % 2L == 0L) 1f else -1f
    val avatarTilt by animateFloatAsState(
        targetValue = if (bassEnergy > 0.08f) tiltDirection * bassEnergy * 9f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "avatarTilt",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = (bassEnergy * 0.65f).coerceIn(0f, 0.65f),
        animationSpec = tween(durationMillis = 90),
        label = "avatarGlow",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (glowAlpha > 0.02f) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .graphicsLayer {
                                val ringScale = 1f + bassEnergy * 0.28f
                                scaleX = ringScale
                                scaleY = ringScale
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ZetaSakuraPink.copy(alpha = glowAlpha),
                                        accentColor.copy(alpha = glowAlpha * 0.4f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.zeta_avatar),
                    contentDescription = "Zeta Volume Booster Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer {
                            scaleX = avatarScale
                            scaleY = avatarScale
                            rotationZ = avatarTilt
                        }
                        .clip(CircleShape)
                        .border(2.dp, if (bassEnergy > 0.35f) ZetaSakuraPink else accentColor, CircleShape)
                        .clickable(onClick = onOpenThemeDialog),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Zeta Volume Booster",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) BoostGreen else BoostOffColor),
                    )
                    Text(
                        text = if (isRunning) "Đang chạy nền" else "Đang tắt",
                        color = if (isRunning) BoostGreen else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                onClick = onOpenThemeDialog,
                shape = RoundedCornerShape(12.dp),
                color = cardColor,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Theme",
                        color = TextSecondary,
                        fontSize = 10.sp,
                    )
                    Text(
                        text = "Nền",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Surface(
                onClick = onOpenLimitSettings,
                shape = RoundedCornerShape(12.dp),
                color = cardColor,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "Giới hạn",
                        color = TextSecondary,
                        fontSize = 10.sp,
                    )
                    Text(
                        text = "+$maxLimit%",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeQuickCard(
    themeState: CustomThemeState,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    onOpenThemeDialog: () -> Unit,
) {
    val subtitle = when (themeState.backgroundMode) {
        BackgroundMode.DEFAULT_DARK -> "Nền tối mặc định • Nhấn để chọn ảnh nền"
        BackgroundMode.ZETA_PRESET -> "Ảnh nền Zeta • Tối ${(themeState.dimAlpha * 100).roundToInt()}% • Mờ ${themeState.blurRadiusDp.roundToInt()}"
        BackgroundMode.CUSTOM_PHOTO -> "Ảnh từ điện thoại • Tối ${(themeState.dimAlpha * 100).roundToInt()}% • Mờ ${themeState.blurRadiusDp.roundToInt()}"
    }

    Card(
        onClick = onOpenThemeDialog,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "Giao diện & Hình nền",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedButton(
                onClick = onOpenThemeDialog,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
            ) {
                Text(
                    text = "Tùy chỉnh",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ThemeSettingsDialog(
    themeState: CustomThemeState,
    errorMessage: String?,
    onSelectMode: (BackgroundMode) -> Unit,
    onPickPhoto: () -> Unit,
    onDimChanged: (Float) -> Unit,
    onBlurChanged: (Float) -> Unit,
    onCardOpacityChanged: (Float) -> Unit,
    onAccentSelected: (AccentPreset) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface.copy(alpha = 0.94f),
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Tùy chỉnh hình nền & giao diện",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Chọn kiểu hình nền",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeChip(
                        label = "Mặc định",
                        selected = themeState.backgroundMode == BackgroundMode.DEFAULT_DARK,
                        onClick = { onSelectMode(BackgroundMode.DEFAULT_DARK) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeChip(
                        label = "Ảnh Zeta",
                        selected = themeState.backgroundMode == BackgroundMode.ZETA_PRESET,
                        onClick = { onSelectMode(BackgroundMode.ZETA_PRESET) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeChip(
                        label = "Ảnh máy",
                        selected = themeState.backgroundMode == BackgroundMode.CUSTOM_PHOTO,
                        onClick = {
                            if (themeState.customImagePath != null) {
                                onSelectMode(BackgroundMode.CUSTOM_PHOTO)
                            } else {
                                onPickPhoto()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Button(
                    onClick = onPickPhoto,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZetaSakuraPink,
                        contentColor = DarkBackground,
                    ),
                ) {
                    Text(
                        text = if (themeState.customImagePath != null) {
                            "Đổi ảnh khác từ thư viện điện thoại"
                        } else {
                            "Chọn ảnh nền từ điện thoại"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = BoostRed,
                        fontSize = 12.sp,
                    )
                }

                if (themeState.hasWallpaper) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Độ tối lớp phủ", color = TextPrimary, fontSize = 13.sp)
                            Text("${(themeState.dimAlpha * 100).roundToInt()}%", color = BoostCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = themeState.dimAlpha,
                            onValueChange = onDimChanged,
                            valueRange = CustomThemeState.MIN_DIM_ALPHA..CustomThemeState.MAX_DIM_ALPHA,
                            colors = SliderDefaults.colors(
                                thumbColor = BoostCyan,
                                activeTrackColor = BoostCyan,
                                inactiveTrackColor = DarkSurfaceVariant,
                            ),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Độ mờ hình nền (Blur)", color = TextPrimary, fontSize = 13.sp)
                            Text("${themeState.blurRadiusDp.roundToInt()} dp", color = BoostCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = themeState.blurRadiusDp,
                            onValueChange = onBlurChanged,
                            valueRange = CustomThemeState.MIN_BLUR_DP..CustomThemeState.MAX_BLUR_DP,
                            colors = SliderDefaults.colors(
                                thumbColor = BoostCyan,
                                activeTrackColor = BoostCyan,
                                inactiveTrackColor = DarkSurfaceVariant,
                            ),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Độ đục của thẻ (Glass)", color = TextPrimary, fontSize = 13.sp)
                            Text("${(themeState.cardOpacity * 100).roundToInt()}%", color = BoostCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = themeState.cardOpacity,
                            onValueChange = onCardOpacityChanged,
                            valueRange = CustomThemeState.MIN_CARD_OPACITY..CustomThemeState.MAX_CARD_OPACITY,
                            colors = SliderDefaults.colors(
                                thumbColor = BoostCyan,
                                activeTrackColor = BoostCyan,
                                inactiveTrackColor = DarkSurfaceVariant,
                            ),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Màu nhấn giao diện",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = themeState.accentPreset == preset
                            val swatch = presetDisplayColor(preset)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) swatch.copy(alpha = 0.16f) else DarkSurfaceVariant)
                                    .border(
                                        1.dp,
                                        if (selected) swatch else DarkOutline,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onAccentSelected(preset) }
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(swatch),
                                )
                                Text(
                                    text = preset.label.split(' ').first(),
                                    color = if (selected) swatch else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoostCyan,
                    contentColor = DarkBackground,
                ),
            ) {
                Text("Xong", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onReset) {
                Text("Mặc định", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BoostCyan.copy(alpha = 0.2f) else DarkSurfaceVariant)
            .border(1.dp, if (selected) BoostCyan else DarkOutline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) BoostCyan else TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun UpdateAvailableBanner(
    versionTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BoostGreen.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, BoostGreen.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Đã có phiên bản mới $versionTag",
                    color = BoostGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Chạm để tải về và cài đè giữ nguyên cài đặt",
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cập nhật",
                color = DarkBackground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BoostGreen)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun UpdateCard(
    updateState: UpdateUiState,
    cardColor: Color,
    borderColor: Color,
    onOpenUpdateDialog: () -> Unit,
) {
    val release = updateState.availableRelease
    val hasUpdate = release != null
    Card(
        onClick = onOpenUpdateDialog,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, if (hasUpdate) BoostGreen.copy(alpha = 0.7f) else borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Cập nhật ứng dụng",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (hasUpdate) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BoostGreen),
                        )
                    }
                }
                Text(
                    text = when {
                        release != null -> "Có bản mới ${release.tagName} (hiện tại v${updateState.currentVersion})"
                        updateState.configuredRepo.isNotBlank() -> "v${updateState.currentVersion} • GitHub: ${updateState.configuredRepo}"
                        else -> "v${updateState.currentVersion} • Chưa kết nối GitHub Releases"
                    },
                    color = if (hasUpdate) BoostGreen else TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedButton(
                onClick = onOpenUpdateDialog,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (hasUpdate) BoostGreen else borderColor),
            ) {
                Text(
                    text = if (hasUpdate) "Cài ngay" else "Kiểm tra",
                    color = if (hasUpdate) BoostGreen else BoostCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun UpdateManagerDialog(
    updateState: UpdateUiState,
    onSaveAndCheck: (String) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var repoInput by remember(updateState.configuredRepo) {
        mutableStateOf(updateState.configuredRepo)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Cập nhật qua GitHub Releases",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    text = "Phiên bản hiện tại: v${updateState.currentVersion}",
                    color = BoostCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("GitHub Repo (owner/repo)") },
                    placeholder = { Text("vd: myname/zeta-volume-booster") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BoostCyan,
                        unfocusedBorderColor = DarkOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = BoostCyan,
                        unfocusedLabelColor = TextSecondary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Tự kiểm tra khi mở app",
                        color = TextPrimary,
                        fontSize = 13.sp,
                    )
                    Switch(
                        checked = updateState.autoCheckEnabled,
                        onCheckedChange = onToggleAutoCheck,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkBackground,
                            checkedTrackColor = BoostCyan,
                        ),
                    )
                }

                updateState.availableRelease?.let { release ->
                    val sizeText = VersionComparator.formatFileSize(release.apkAsset.sizeBytes)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BoostGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BoostGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Bản mới: ${release.releaseTitle} (${release.tagName})",
                                color = BoostGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildString {
                                    append("File: ${release.apkAsset.name}")
                                    if (sizeText.isNotEmpty()) append(" • $sizeText")
                                },
                                color = TextPrimary,
                                fontSize = 12.sp,
                            )
                            if (release.releaseNotes.isNotBlank()) {
                                Text(
                                    text = release.releaseNotes.take(300),
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                    }
                }

                updateState.downloadProgress?.let { progress ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { (progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = BoostGreen,
                            trackColor = DarkSurfaceVariant,
                        )
                        Text(
                            text = "Đang tải bản cập nhật: $progress%",
                            color = BoostGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                updateState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = BoostCyan,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }

                updateState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = BoostRed,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }

                if (updateState.needsInstallPermission) {
                    Button(
                        onClick = onOpenUnknownSourcesSettings,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BoostAmber,
                            contentColor = DarkBackground,
                        ),
                    ) {
                        Text("Mở Cài đặt cấp quyền cài APK", fontWeight = FontWeight.Bold)
                    }
                }

                if (updateState.availableRelease != null && updateState.downloadProgress == null) {
                    Button(
                        onClick = onDownloadAndInstall,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BoostGreen,
                            contentColor = DarkBackground,
                        ),
                    ) {
                        Text(
                            text = if (updateState.downloadedApkPath != null) "Cài đặt bản đã tải" else "Tải & Cài đặt ngay",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            val isBusy = updateState.isChecking || updateState.downloadProgress != null
            Button(
                enabled = !isBusy,
                onClick = {
                    if (repoInput.trim() != updateState.configuredRepo) {
                        onSaveAndCheck(repoInput)
                    } else {
                        onCheckNow()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoostCyan,
                    contentColor = DarkBackground,
                ),
            ) {
                Text(
                    text = if (updateState.isChecking) "Đang kiểm tra..." else "Lưu & Kiểm tra",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun BoostDialCard(
    boosterState: BoosterState,
    visualizerState: VisualizerUiState,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    onToggleBoost: () -> Unit,
) {
    val targetFraction = if (boosterState.isEnabled) {
        (boosterState.effectiveBoostPercent / 100f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "dialSweep",
    )

    val showRadialRing = visualizerState.isEnabled &&
        visualizerState.isCapturing &&
        visualizerState.style != VisualizerStyle.BARS_ONLY
    val spectrumBars = visualizerState.frame.bars
    val bassEnergy = if (showRadialRing) visualizerState.frame.bassEnergy else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val inset = strokeWidth / 2f + 22.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 135f
                    val maxSweep = 270f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Bass-reactive radial glow behind the dial center
                    if (bassEnergy > 0.04f) {
                        val pulseRadius = (size.minDimension * 0.34f) * (1f + bassEnergy * 0.25f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ZetaSakuraPink.copy(alpha = (bassEnergy * 0.30f).coerceIn(0f, 0.30f)),
                                    accentColor.copy(alpha = (bassEnergy * 0.14f).coerceIn(0f, 0.14f)),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = pulseRadius,
                            ),
                            radius = pulseRadius,
                            center = center,
                        )
                    }

                    // Audio-reactive radial spectrum rays around the outer ring
                    if (showRadialRing && spectrumBars.isNotEmpty()) {
                        val rayCount = 36
                        val baseRadius = size.minDimension / 2f - 18.dp.toPx()
                        val maxRayLen = 17.dp.toPx()
                        for (i in 0 until rayCount) {
                            val angleDeg = -90f + (360f * i / rayCount)
                            val angleRad = Math.toRadians(angleDeg.toDouble())
                            // Mirror spectrum symmetrically around top/bottom
                            val barIdx = (i % spectrumBars.size)
                            val level = spectrumBars[barIdx]
                            val rayLen = 2.dp.toPx() + (level * maxRayLen)
                            val start = Offset(
                                x = center.x + (baseRadius * cos(angleRad)).toFloat(),
                                y = center.y + (baseRadius * sin(angleRad)).toFloat(),
                            )
                            val end = Offset(
                                x = center.x + ((baseRadius + rayLen) * cos(angleRad)).toFloat(),
                                y = center.y + ((baseRadius + rayLen) * sin(angleRad)).toFloat(),
                            )
                            val rayColor = if (level > 0.55f) ZetaSakuraPink else accentColor
                            drawLine(
                                color = rayColor.copy(alpha = (0.25f + level * 0.75f).coerceIn(0.25f, 1f)),
                                start = start,
                                end = end,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    } else {
                        // Static tick marks when radial visualizer is off
                        val tickOuterRadius = size.minDimension / 2f - 12.dp.toPx()
                        val tickInnerRadius = tickOuterRadius - 6.dp.toPx()
                        val totalTicks = 24
                        for (i in 0..totalTicks) {
                            val angleDeg = startAngle + (maxSweep * i / totalTicks)
                            val angleRad = Math.toRadians(angleDeg.toDouble())
                            val isLit = (i.toFloat() / totalTicks) <= animatedFraction && boosterState.isEnabled
                            val start = Offset(
                                x = center.x + (tickInnerRadius * cos(angleRad)).toFloat(),
                                y = center.y + (tickInnerRadius * sin(angleRad)).toFloat(),
                            )
                            val end = Offset(
                                x = center.x + (tickOuterRadius * cos(angleRad)).toFloat(),
                                y = center.y + (tickOuterRadius * sin(angleRad)).toFloat(),
                            )
                            drawLine(
                                color = if (isLit) accentColor.copy(alpha = 0.85f) else DarkOutline,
                                start = start,
                                end = end,
                                strokeWidth = if (i % 6 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    drawArc(
                        color = DarkSurfaceVariant.copy(alpha = 0.8f),
                        startAngle = startAngle,
                        sweepAngle = maxSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    if (animatedFraction > 0.005f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    accentColor,
                                    accentColor,
                                    accentColor,
                                ),
                            ),
                            startAngle = startAngle,
                            sweepAngle = maxSweep * animatedFraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (boosterState.isEnabled) "TỔNG ÂM LƯỢNG" else "CHẾ ĐỘ GỐC",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "${boosterState.totalPercent}%",
                        color = if (boosterState.isEnabled) TextPrimary else TextSecondary,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (boosterState.isEnabled) {
                            String.format(
                                Locale.US,
                                "+%d%% Boost • +%.1f dB",
                                boosterState.effectiveBoostPercent,
                                boosterState.gainDecibels,
                            )
                        } else {
                            "Mức chờ: +${boosterState.boostPercent}%"
                        },
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onToggleBoost,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (boosterState.isEnabled) accentColor else DarkSurfaceVariant.copy(alpha = 0.85f),
                    contentColor = if (boosterState.isEnabled) DarkBackground else TextPrimary,
                ),
                border = if (boosterState.isEnabled) null else BorderStroke(1.dp, borderColor),
            ) {
                Text(
                    text = if (boosterState.isEnabled) "ĐANG BẬT • NHẤN ĐỂ TẮT" else "BẬT TĂNG ÂM LƯỢNG",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                )
            }
        }
    }
}

@Composable
private fun AudioVisualizerCard(
    visualizerState: VisualizerUiState,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    onToggleVisualizer: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onSelectStyle: (VisualizerStyle) -> Unit,
) {
    val frame = visualizerState.frame
    val bassPct = (frame.bassEnergy * 100f).roundToInt().coerceIn(0, 100)
    val showBars = visualizerState.isEnabled &&
        visualizerState.isCapturing &&
        visualizerState.style != VisualizerStyle.RING_ONLY

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(
            1.dp,
            if (visualizerState.isCapturing && frame.bassEnergy > 0.35f) {
                ZetaSakuraPink.copy(alpha = 0.65f)
            } else {
                borderColor
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sóng nhạc theo Bass",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (visualizerState.isCapturing) {
                            Text(
                                text = "BASS $bassPct%",
                                color = if (bassPct >= 45) ZetaSakuraPink else accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        (if (bassPct >= 45) ZetaSakuraPink else accentColor).copy(alpha = 0.16f),
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = when {
                            !visualizerState.hasAudioPermission -> "Cấp quyền để sóng nhạc & Avatar Zeta nhảy theo nhạc"
                            !visualizerState.isEnabled -> "Đang tắt • Bật để Avatar & sóng nhảy theo nhạc"
                            visualizerState.errorMessage != null -> "Không thể kết nối bộ đọc sóng nhạc"
                            frame.overallEnergy > 0.02f -> "Đang bắt nhịp âm thanh trực tiếp"
                            else -> "Mở YouTube / Spotify / TikTok để xem sóng nhảy"
                        },
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Switch(
                    checked = visualizerState.isEnabled && visualizerState.hasAudioPermission,
                    onCheckedChange = onToggleVisualizer,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DarkBackground,
                        checkedTrackColor = ZetaSakuraPink,
                    ),
                )
            }

            if (!visualizerState.hasAudioPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DarkSurfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Android yêu cầu quyền Âm thanh (RECORD_AUDIO) để đọc tần số nhạc đang phát cho hiệu ứng sóng và Avatar nhún nhảy. Ứng dụng hoàn toàn không ghi âm hay lưu tiếng.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZetaSakuraPink,
                                contentColor = DarkBackground,
                            ),
                        ) {
                            Text("Cấp quyền bật sóng nhạc & Avatar nhảy", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            } else if (visualizerState.errorMessage != null && visualizerState.isEnabled) {
                Text(
                    text = visualizerState.errorMessage,
                    color = BoostAmber,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            } else if (visualizerState.isEnabled) {
                if (showBars) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkBackground.copy(alpha = 0.45f))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        val bars = frame.bars
                        val peaks = frame.peaks
                        val count = bars.size.coerceAtLeast(1)
                        val gap = 4.dp.toPx()
                        val totalGap = gap * (count - 1)
                        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(3.dp.toPx())
                        val maxHeight = size.height

                        val barBrush = Brush.verticalGradient(
                            colors = listOf(
                                ZetaSakuraPink,
                                accentColor,
                                BoostCyan.copy(alpha = 0.7f),
                            ),
                        )

                        for (i in 0 until count) {
                            val level = bars[i].coerceIn(0f, 1f)
                            val barHeight = (maxHeight * level).coerceAtLeast(3.dp.toPx())
                            val x = i * (barWidth + gap)
                            val topY = maxHeight - barHeight

                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(x, topY),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                                alpha = if (level > 0.02f) 0.95f else 0.22f,
                            )

                            val peakVal = peaks.getOrElse(i) { 0f }
                            if (peakVal > 0.04f) {
                                val peakY = (maxHeight - maxHeight * peakVal - 3.dp.toPx()).coerceAtLeast(0f)
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.9f),
                                    topLeft = Offset(x, peakY),
                                    size = Size(barWidth, 2.5.dp.toPx()),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisualizerStyle.entries.forEach { style ->
                        val selected = visualizerState.style == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) ZetaSakuraPink.copy(alpha = 0.2f) else DarkSurfaceVariant.copy(alpha = 0.8f),
                                )
                                .border(
                                    1.dp,
                                    if (selected) ZetaSakuraPink else DarkOutline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectStyle(style) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = style.label,
                                color = if (selected) ZetaSakuraPink else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoostControlCard(
    boosterState: BoosterState,
    accentColor: Color,
    cardColor: Color,
    borderColor: Color,
    onBoostSliderChanged: (Int) -> Unit,
    onPresetSelected: (Int) -> Unit,
) {
    val presets = listOf(0, 25, 50, 75, 100)
    val displayedPercent = boosterState.boostPercent.coerceAtMost(boosterState.maxBoostLimit)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Mức khuếch đại (Boost)",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "+$displayedPercent%",
                    color = accentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Slider(
                value = displayedPercent.toFloat(),
                onValueChange = { onBoostSliderChanged(it.roundToInt()) },
                valueRange = 0f..boosterState.maxBoostLimit.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = DarkSurfaceVariant,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val enabled = preset <= boosterState.maxBoostLimit
                    val isSelected = if (preset == 0) {
                        !boosterState.isEnabled || boosterState.effectiveBoostPercent == 0
                    } else {
                        boosterState.isEnabled && boosterState.effectiveBoostPercent == preset
                    }

                    PresetChip(
                        label = if (preset == 0) "Tắt" else "+$preset%",
                        selected = isSelected,
                        enabled = enabled,
                        accentColor = accentColor,
                        onClick = { onPresetSelected(preset) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        !enabled -> DarkBackground.copy(alpha = 0.4f)
        selected -> accentColor.copy(alpha = 0.22f)
        else -> DarkSurfaceVariant.copy(alpha = 0.85f)
    }
    val borderColor = when {
        !enabled -> DarkOutline.copy(alpha = 0.35f)
        selected -> accentColor
        else -> DarkOutline
    }
    val textColor = when {
        !enabled -> TextSecondary.copy(alpha = 0.35f)
        selected -> accentColor
        else -> TextPrimary
    }

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SystemVolumeCard(
    volumeState: SystemVolumeState,
    cardColor: Color,
    borderColor: Color,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Âm lượng Media hệ thống",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Nấc ${volumeState.currentStep}/${volumeState.maxStep} • Đồng bộ nút vật lý",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }

                OutlinedButton(
                    onClick = onToggleMute,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (volumeState.isMuted) BoostRed else borderColor),
                ) {
                    Text(
                        text = if (volumeState.isMuted) "Bật tiếng" else "Tắt tiếng",
                        color = if (volumeState.isMuted) BoostRed else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Slider(
                    value = volumeState.percent.toFloat(),
                    onValueChange = { onSystemVolumeChanged(it.roundToInt()) },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = BoostGreen,
                        activeTrackColor = BoostGreen,
                        inactiveTrackColor = DarkSurfaceVariant,
                    ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${volumeState.percent}%",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(42.dp),
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun StatusBanner(
    title: String,
    message: String,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = message,
                color = TextPrimary.copy(alpha = 0.92f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun BackgroundServiceHintCard(
    isServiceRunning: Boolean,
    cardColor: Color,
    borderColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (isServiceRunning) "Hoạt động khi thoát ứng dụng" else "Mẹo sử dụng hiệu quả",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isServiceRunning) {
                    "Bạn có thể chuyển sang YouTube, Spotify, TikTok hoặc tắt màn hình — mức khuếch đại vẫn được duy trì. Kéo thanh thông báo để tắt nhanh bất cứ lúc nào."
                } else {
                    "Tăng âm lượng Media lên 80–100% trước, sau đó bật Boost ở mức +25% đến +50% để đạt âm lượng lớn và trong trẻo nhất."
                },
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun SafetyWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Lưu ý bảo vệ thính giác & loa",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                text = "Phát âm thanh ở mức khuếch đại quá lớn trong thời gian dài có thể gây hại cho thính giác hoặc làm hỏng loa điện thoại. Hãy tăng mức Boost từ từ và dừng lại nếu nghe thấy tiếng rè.",
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoostCyan,
                    contentColor = DarkBackground,
                ),
            ) {
                Text("Tôi đã hiểu, bật Boost", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun MaxBoostLimitDialog(
    currentLimit: Int,
    onSelectLimit: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(
        60 to "An toàn (+60% • Tối đa 160%)",
        80 to "Mạnh (+80% • Tối đa 180%)",
        100 to "Tối đa (+100% • Tối đa 200%)",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Giới hạn mức Boost tối đa",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Chọn giới hạn an toàn để tránh vô tình kéo âm lượng quá cao:",
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                options.forEach { (limit, label) ->
                    val selected = currentLimit == limit
                    Surface(
                        onClick = { onSelectLimit(limit) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) BoostCyan.copy(alpha = 0.16f) else DarkSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) BoostCyan else DarkOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = label,
                            color = if (selected) BoostCyan else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = TextSecondary)
            }
        },
    )
}
