package com.volumebooster.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.volumebooster.app.ui.components.ZetaIcons
import com.volumebooster.app.ui.components.defaultSurfaceTokens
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
import com.volumebooster.app.ui.theme.DarkSurface
import com.volumebooster.app.ui.theme.DarkSurfaceElevated
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
import com.volumebooster.app.ui.theme.ZetaSakuraPink
import kotlin.math.roundToInt

enum class ZetaTab(val label: String, val icon: ImageVector) {
    BOOST("Boost", ZetaIcons.Gauge),
    VISUALIZER("Sóng nhạc", ZetaIcons.Waveform),
    SETTINGS("Cài đặt", ZetaIcons.Sliders),
}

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
        themeError = themeError,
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
        onSelectThemeMode = viewModel::setBackgroundMode,
        onPickWallpaper = {
            wallpaperPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
        onDimChanged = viewModel::setDimAlpha,
        onBlurChanged = viewModel::setBlurRadiusDp,
        onCardOpacityChanged = viewModel::setCardOpacity,
        onAccentSelected = viewModel::setAccentPreset,
        onResetTheme = viewModel::resetTheme,
        onSelectMaxBoostLimit = viewModel::setMaxBoostLimit,
        onSaveAndCheckRepo = viewModel::saveRepoAndCheck,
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
}

@Composable
fun VolumeBoosterContent(
    boosterState: BoosterState,
    volumeState: SystemVolumeState,
    visualizerState: VisualizerUiState = VisualizerUiState(),
    updateState: UpdateUiState = UpdateUiState(),
    themeState: CustomThemeState = CustomThemeState(),
    themeError: String? = null,
    onToggleBoost: () -> Unit,
    onPresetSelected: (Int) -> Unit,
    onBoostSliderChanged: (Int) -> Unit,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onRequestVisualizerPermission: () -> Unit = {},
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit = {},
    onSelectThemeMode: (BackgroundMode) -> Unit = {},
    onPickWallpaper: () -> Unit = {},
    onDimChanged: (Float) -> Unit = {},
    onBlurChanged: (Float) -> Unit = {},
    onCardOpacityChanged: (Float) -> Unit = {},
    onAccentSelected: (AccentPreset) -> Unit = {},
    onResetTheme: () -> Unit = {},
    onSelectMaxBoostLimit: (Int) -> Unit = {},
    onSaveAndCheckRepo: (String) -> Unit = {},
    onToggleAutoCheck: (Boolean) -> Unit = {},
    onCheckNow: () -> Unit = {},
    onDownloadAndInstall: () -> Unit = {},
    onOpenUnknownSourcesSettings: () -> Unit = {},
    onOpenLimitSettings: () -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(ZetaTab.BOOST) }

    val targetAccent = resolveAccentColor(boosterState.safetyLevel, themeState.accentPreset)
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "accentColor",
    )
    val tokens = defaultSurfaceTokens(
        hasWallpaper = themeState.hasWallpaper,
        cardOpacity = themeState.cardOpacity,
    )

    val bassEnergy = if (visualizerState.isEnabled && visualizerState.isCapturing) {
        visualizerState.frame.bassEnergy
    } else {
        0f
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
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ZetaTopBar(
                isRunning = boosterState.isEnabled && boosterState.isServiceRunning,
                accentColor = accentColor,
                bassEnergy = bassEnergy,
                beatTick = visualizerState.frame.beatTick,
                onAvatarClick = { activeTab = ZetaTab.SETTINGS },
                maxLimit = boosterState.maxBoostLimit,
                onLimitClick = {
                    onOpenLimitSettings()
                    activeTab = ZetaTab.SETTINGS
                },
                tokens = tokens,
            )

            Crossfade(
                targetState = activeTab,
                animationSpec = tween(durationMillis = 200),
                label = "tabCrossfade",
            ) { tab ->
                when (tab) {
                    ZetaTab.BOOST -> BoostTabContent(
                        boosterState = boosterState,
                        volumeState = volumeState,
                        visualizerState = visualizerState,
                        updateState = updateState,
                        accentColor = accentColor,
                        tokens = tokens,
                        onToggleBoost = onToggleBoost,
                        onPresetSelected = onPresetSelected,
                        onBoostSliderChanged = onBoostSliderChanged,
                        onSystemVolumeChanged = onSystemVolumeChanged,
                        onToggleMute = onToggleMute,
                        onOpenUpdateTab = { activeTab = ZetaTab.SETTINGS },
                    )

                    ZetaTab.VISUALIZER -> VisualizerTabContent(
                        visualizerState = visualizerState,
                        accentColor = accentColor,
                        tokens = tokens,
                        onToggleVisualizer = onToggleVisualizer,
                        onRequestPermission = onRequestVisualizerPermission,
                        onSelectStyle = onSelectVisualizerStyle,
                    )

                    ZetaTab.SETTINGS -> SettingsTabContent(
                        themeState = themeState,
                        themeError = themeError,
                        maxBoostLimit = boosterState.maxBoostLimit,
                        updateState = updateState,
                        accentColor = accentColor,
                        tokens = tokens,
                        onSelectMode = onSelectThemeMode,
                        onPickPhoto = onPickWallpaper,
                        onDimChanged = onDimChanged,
                        onBlurChanged = onBlurChanged,
                        onCardOpacityChanged = onCardOpacityChanged,
                        onAccentSelected = onAccentSelected,
                        onResetTheme = onResetTheme,
                        onSelectMaxBoostLimit = onSelectMaxBoostLimit,
                        onSaveAndCheckRepo = onSaveAndCheckRepo,
                        onToggleAutoCheck = onToggleAutoCheck,
                        onCheckNow = onCheckNow,
                        onDownloadAndInstall = onDownloadAndInstall,
                        onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                    )
                }
            }
        }

        // Floating Pill Bottom Navigation Bar
        FloatingBottomNavBar(
            activeTab = activeTab,
            accentColor = accentColor,
            hasUpdateBadge = updateState.availableRelease != null,
            tokens = tokens,
            onSelectTab = { activeTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun ZetaTopBar(
    isRunning: Boolean,
    accentColor: Color,
    bassEnergy: Float,
    beatTick: Long,
    maxLimit: Int,
    tokens: com.volumebooster.app.ui.components.SurfaceTokens,
    onAvatarClick: () -> Unit,
    onLimitClick: () -> Unit,
) {
    val avatarScale by animateFloatAsState(
        targetValue = 1f + (bassEnergy * 0.16f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "headerAvatarBounce",
    )
    val tiltDir = if (beatTick % 2L == 0L) 1f else -1f
    val avatarTilt by animateFloatAsState(
        targetValue = if (bassEnergy > 0.08f) tiltDir * bassEnergy * 8f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "headerAvatarTilt",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (bassEnergy > 0.04f) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .graphicsLayer {
                                val s = 1f + bassEnergy * 0.25f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ZetaSakuraPink.copy(alpha = (bassEnergy * 0.55f).coerceIn(0f, 0.55f)),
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
                        .clickable(onClick = onAvatarClick),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Zeta Volume Booster",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) BoostGreen else BoostOffColor),
                    )
                    Text(
                        text = if (isRunning) "Đang chạy nền" else "Sẵn sàng",
                        color = if (isRunning) BoostGreen else TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            onClick = onLimitClick,
            shape = RoundedCornerShape(14.dp),
            color = tokens.cardColor,
            border = BorderStroke(1.dp, tokens.borderColor),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ZetaIcons.Shield,
                    contentDescription = "Giới hạn Boost",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Max +$maxLimit%",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    activeTab: ZetaTab,
    accentColor: Color,
    hasUpdateBadge: Boolean,
    tokens: com.volumebooster.app.ui.components.SurfaceTokens,
    onSelectTab: (ZetaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = DarkSurfaceElevated.copy(alpha = if (tokens.hasWallpaper) 0.90f else 0.96f),
        border = BorderStroke(1.dp, tokens.borderColor),
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ZetaTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val contentColor by animateColorAsState(
                    targetValue = if (selected) accentColor else TextSecondary,
                    animationSpec = tween(durationMillis = 180),
                    label = "navColor",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            if (tab == ZetaTab.SETTINGS && hasUpdateBadge) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(BoostGreen),
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            color = contentColor,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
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
    val swatch = themeSwatchColor(accentPreset)
    return if (safetyLevel == BoostSafetyLevel.OFF) swatch.copy(alpha = 0.72f) else swatch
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = ZetaIcons.Warning,
                    contentDescription = null,
                    tint = BoostAmber,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Bảo vệ thính giác & loa",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Text(
                text = "Phát âm thanh ở mức khuếch đại quá lớn trong thời gian dài có thể gây hại cho thính giác hoặc làm hỏng loa điện thoại. Hãy tăng mức Boost từ từ và dừng lại nếu nghe thấy tiếng rè.",
                style = MaterialTheme.typography.bodyMedium,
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
                Text("Tôi đã hiểu, bật Boost", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = TextSecondary)
            }
        },
    )
}
