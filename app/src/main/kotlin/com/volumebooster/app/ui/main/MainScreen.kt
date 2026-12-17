package com.volumebooster.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.volumebooster.app.ui.theme.BoostAmber
import com.volumebooster.app.ui.theme.BoostCyan
import com.volumebooster.app.ui.theme.BoostGreen
import com.volumebooster.app.ui.theme.BoostOffColor
import com.volumebooster.app.ui.theme.BoostRed
import com.volumebooster.app.ui.theme.DarkBackground
import com.volumebooster.app.ui.theme.DarkOutline
import com.volumebooster.app.ui.theme.DarkSurface
import com.volumebooster.app.ui.theme.DarkSurfaceVariant
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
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
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showWarningDialog by remember { mutableStateOf(false) }
    var pendingBoostPercent by remember { mutableStateOf<Int?>(null) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemVolume()
                viewModel.onResumeCheckPendingInstall { intent ->
                    runCatching { context.startActivity(intent) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
        updateState = updateState,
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
        onOpenLimitSettings = { showLimitDialog = true },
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
    updateState: UpdateUiState = UpdateUiState(),
    onToggleBoost: () -> Unit,
    onPresetSelected: (Int) -> Unit,
    onBoostSliderChanged: (Int) -> Unit,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onOpenLimitSettings: () -> Unit,
    onOpenUpdateDialog: () -> Unit = {},
) {
    val targetAccent = when (boosterState.safetyLevel) {
        BoostSafetyLevel.OFF -> BoostOffColor
        BoostSafetyLevel.NORMAL -> BoostCyan
        BoostSafetyLevel.CAUTION -> BoostAmber
        BoostSafetyLevel.HIGH -> BoostRed
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "accentColor",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TopHeader(
            isRunning = boosterState.isEnabled && boosterState.isServiceRunning,
            maxLimit = boosterState.maxBoostLimit,
            accentColor = accentColor,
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
            accentColor = accentColor,
            onToggleBoost = onToggleBoost,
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
            onBoostSliderChanged = onBoostSliderChanged,
            onPresetSelected = onPresetSelected,
        )

        SystemVolumeCard(
            volumeState = volumeState,
            onSystemVolumeChanged = onSystemVolumeChanged,
            onToggleMute = onToggleMute,
        )

        UpdateCard(
            updateState = updateState,
            onOpenUpdateDialog = onOpenUpdateDialog,
        )

        BackgroundServiceHintCard(isServiceRunning = boosterState.isServiceRunning)

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TopHeader(
    isRunning: Boolean,
    maxLimit: Int,
    accentColor: Color,
    onOpenLimitSettings: () -> Unit,
) {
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
            Image(
                painter = painterResource(id = R.drawable.zeta_avatar),
                contentDescription = "Zeta Volume Booster Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(2.dp, accentColor, CircleShape),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Zeta Volume Booster",
                    color = TextPrimary,
                    fontSize = 19.sp,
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
                        text = if (isRunning) "Đang chạy nền toàn hệ thống" else "Đang tắt",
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

        Surface(
            onClick = onOpenLimitSettings,
            shape = RoundedCornerShape(12.dp),
            color = DarkSurface,
            border = BorderStroke(1.dp, DarkOutline),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "Giới hạn",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Max +$maxLimit%",
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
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
        color = BoostGreen.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, BoostGreen.copy(alpha = 0.55f)),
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
                    color = TextPrimary.copy(alpha = 0.85f),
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
    onOpenUpdateDialog: () -> Unit,
) {
    val hasUpdate = updateState.availableRelease != null
    Card(
        onClick = onOpenUpdateDialog,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, if (hasUpdate) BoostGreen.copy(alpha = 0.7f) else DarkOutline),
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
                        updateState.availableRelease != null -> "Có bản mới ${updateState.availableRelease.tagName} (hiện tại v${updateState.currentVersion})"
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
                border = BorderStroke(1.dp, if (hasUpdate) BoostGreen else DarkOutline),
            ) {
                Text(
                    text = if (hasUpdate) "Cài ngay" else "Thiết lập",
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
    accentColor: Color,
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkOutline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(224.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val inset = strokeWidth / 2f + 12.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 135f
                    val maxSweep = 270f

                    val center = Offset(size.width / 2f, size.height / 2f)
                    val tickOuterRadius = size.minDimension / 2f - 2.dp.toPx()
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

                    drawArc(
                        color = DarkSurfaceVariant,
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
                                    BoostCyan,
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
                    containerColor = if (boosterState.isEnabled) accentColor else DarkSurfaceVariant,
                    contentColor = if (boosterState.isEnabled) DarkBackground else TextPrimary,
                ),
                border = if (boosterState.isEnabled) null else BorderStroke(1.dp, DarkOutline),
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
private fun BoostControlCard(
    boosterState: BoosterState,
    accentColor: Color,
    onBoostSliderChanged: (Int) -> Unit,
    onPresetSelected: (Int) -> Unit,
) {
    val presets = listOf(0, 25, 50, 75, 100)
    val displayedPercent = boosterState.boostPercent.coerceAtMost(boosterState.maxBoostLimit)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkOutline),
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
        selected -> accentColor.copy(alpha = 0.2f)
        else -> DarkSurfaceVariant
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
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkOutline),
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
                    border = BorderStroke(1.dp, if (volumeState.isMuted) BoostRed else DarkOutline),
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
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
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
                color = TextPrimary.copy(alpha = 0.9f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun BackgroundServiceHintCard(isServiceRunning: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, DarkOutline.copy(alpha = 0.7f)),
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
