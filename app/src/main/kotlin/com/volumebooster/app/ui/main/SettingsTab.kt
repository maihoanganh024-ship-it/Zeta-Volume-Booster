package com.volumebooster.app.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.volumebooster.app.ui.components.GlassCard
import com.volumebooster.app.ui.components.StatusPill
import com.volumebooster.app.ui.components.SurfaceTokens
import com.volumebooster.app.ui.components.ZetaIcons
import com.volumebooster.app.ui.theme.AccentPreset
import com.volumebooster.app.ui.theme.BackgroundMode
import com.volumebooster.app.ui.theme.BoostAmber
import com.volumebooster.app.ui.theme.BoostCyan
import com.volumebooster.app.ui.theme.BoostGreen
import com.volumebooster.app.ui.theme.BoostRed
import com.volumebooster.app.ui.theme.CustomThemeState
import com.volumebooster.app.ui.theme.DarkBackground
import com.volumebooster.app.ui.theme.DarkOutline
import com.volumebooster.app.ui.theme.NeonPurple
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
import com.volumebooster.app.ui.theme.ZetaSakuraPink
import com.volumebooster.app.update.VersionComparator
import kotlin.math.roundToInt

@Composable
fun SettingsTabContent(
    themeState: CustomThemeState,
    themeError: String?,
    maxBoostLimit: Int,
    updateState: UpdateUiState,
    accentColor: Color,
    tokens: SurfaceTokens,
    onSelectMode: (BackgroundMode) -> Unit,
    onPickPhoto: () -> Unit,
    onDimChanged: (Float) -> Unit,
    onBlurChanged: (Float) -> Unit,
    onCardOpacityChanged: (Float) -> Unit,
    onAccentSelected: (AccentPreset) -> Unit,
    onResetTheme: () -> Unit,
    onSelectMaxBoostLimit: (Int) -> Unit,
    onSaveAndCheckRepo: (String) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Inline Custom Theme Studio (live preview directly against wallpaper!)
        GlassCard(tokens = tokens, cornerRadius = 24.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = ZetaIcons.Photo,
                        contentDescription = null,
                        tint = ZetaSakuraPink,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Giao diện & Hình nền",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                TextButton(onClick = onResetTheme) {
                    Text("Đặt lại", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode segmented bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.recessedColor)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeModeChip(
                    label = "Mặc định",
                    selected = themeState.backgroundMode == BackgroundMode.DEFAULT_DARK,
                    accentColor = accentColor,
                    onClick = { onSelectMode(BackgroundMode.DEFAULT_DARK) },
                    modifier = Modifier.weight(1f),
                )
                ThemeModeChip(
                    label = "Ảnh Zeta",
                    selected = themeState.backgroundMode == BackgroundMode.ZETA_PRESET,
                    accentColor = accentColor,
                    onClick = { onSelectMode(BackgroundMode.ZETA_PRESET) },
                    modifier = Modifier.weight(1f),
                )
                ThemeModeChip(
                    label = "Ảnh máy",
                    selected = themeState.backgroundMode == BackgroundMode.CUSTOM_PHOTO,
                    accentColor = accentColor,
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

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZetaSakuraPink,
                    contentColor = DarkBackground,
                ),
            ) {
                Icon(
                    imageVector = ZetaIcons.Photo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (themeState.customImagePath != null) "Đổi ảnh nền từ điện thoại" else "Chọn ảnh nền từ điện thoại",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            themeError?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = err, color = BoostRed, style = MaterialTheme.typography.bodySmall)
            }

            if (themeState.hasWallpaper) {
                Spacer(modifier = Modifier.height(14.dp))
                LabeledSliderRow(
                    label = "Độ tối lớp phủ",
                    valueText = "${(themeState.dimAlpha * 100).roundToInt()}%",
                    value = themeState.dimAlpha,
                    range = CustomThemeState.MIN_DIM_ALPHA..CustomThemeState.MAX_DIM_ALPHA,
                    accentColor = accentColor,
                    trackColor = tokens.recessedColor,
                    onValueChange = onDimChanged,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LabeledSliderRow(
                    label = "Độ mờ nền (Blur)",
                    valueText = "${themeState.blurRadiusDp.roundToInt()} dp",
                    value = themeState.blurRadiusDp,
                    range = CustomThemeState.MIN_BLUR_DP..CustomThemeState.MAX_BLUR_DP,
                    accentColor = accentColor,
                    trackColor = tokens.recessedColor,
                    onValueChange = onBlurChanged,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LabeledSliderRow(
                    label = "Độ đục thẻ kính",
                    valueText = "${(themeState.cardOpacity * 100).roundToInt()}%",
                    value = themeState.cardOpacity,
                    range = CustomThemeState.MIN_CARD_OPACITY..CustomThemeState.MAX_CARD_OPACITY,
                    accentColor = accentColor,
                    trackColor = tokens.recessedColor,
                    onValueChange = onCardOpacityChanged,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Màu nhấn giao diện",
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccentPreset.entries.forEach { preset ->
                    val selected = themeState.accentPreset == preset
                    val swatch = themeSwatchColor(preset)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) swatch.copy(alpha = 0.16f) else tokens.recessedColor)
                            .border(
                                1.dp,
                                if (selected) swatch else tokens.borderColor,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { onAccentSelected(preset) }
                            .padding(vertical = 10.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = ZetaIcons.Check,
                                    contentDescription = null,
                                    tint = DarkBackground,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                        Text(
                            text = preset.label.split(' ').first(),
                            color = if (selected) swatch else TextSecondary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Max Boost Safety Limit Card
        GlassCard(tokens = tokens, cornerRadius = 24.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = ZetaIcons.Shield,
                    contentDescription = null,
                    tint = BoostCyan,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Giới hạn an toàn Boost",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tránh vô tình kéo âm lượng quá cao làm rè loa hoặc ảnh hưởng thính giác.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(12.dp))

            val limits = listOf(
                60 to "An toàn (+60%)",
                80 to "Mạnh (+80%)",
                100 to "Tối đa (+100%)",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.recessedColor)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                limits.forEach { (limit, label) ->
                    val selected = maxBoostLimit == limit
                    ThemeModeChip(
                        label = label,
                        selected = selected,
                        accentColor = accentColor,
                        onClick = { onSelectMaxBoostLimit(limit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Inline GitHub Releases Updater Card
        UpdaterSettingsCard(
            updateState = updateState,
            tokens = tokens,
            onSaveAndCheck = onSaveAndCheckRepo,
            onToggleAutoCheck = onToggleAutoCheck,
            onCheckNow = onCheckNow,
            onDownloadAndInstall = onDownloadAndInstall,
            onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
        )
    }
}

@Composable
private fun UpdaterSettingsCard(
    updateState: UpdateUiState,
    tokens: SurfaceTokens,
    onSaveAndCheck: (String) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
) {
    var repoInput by remember(updateState.configuredRepo) {
        mutableStateOf(updateState.configuredRepo)
    }
    val hasUpdate = updateState.availableRelease != null

    GlassCard(
        tokens = tokens,
        cornerRadius = 24.dp,
        borderColorOverride = if (hasUpdate) BoostGreen.copy(alpha = 0.65f) else null,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = ZetaIcons.Download,
                    contentDescription = null,
                    tint = if (hasUpdate) BoostGreen else BoostCyan,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Cập nhật ứng dụng",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            StatusPill(
                label = "v${updateState.currentVersion}",
                accentColor = if (hasUpdate) BoostGreen else BoostCyan,
                showDot = hasUpdate,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = repoInput,
            onValueChange = { repoInput = it },
            label = { Text("GitHub Repo (owner/repo)") },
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tự kiểm tra bản mới khi mở app",
                color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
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
            Spacer(modifier = Modifier.height(10.dp))
            val sizeText = VersionComparator.formatFileSize(release.apkAsset.sizeBytes)
            Surface(
                shape = RoundedCornerShape(14.dp),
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
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = buildString {
                            append(release.apkAsset.name)
                            if (sizeText.isNotEmpty()) append(" • $sizeText")
                        },
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (release.releaseNotes.isNotBlank()) {
                        Text(
                            text = release.releaseNotes.take(260),
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        updateState.downloadProgress?.let { progress ->
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = BoostGreen,
                trackColor = tokens.recessedColor,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Đang tải bản cập nhật: $progress%",
                color = BoostGreen,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        updateState.statusMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = msg, color = BoostCyan, style = MaterialTheme.typography.bodySmall)
        }

        updateState.errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = err, color = BoostRed, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (updateState.needsInstallPermission) {
            Button(
                onClick = onOpenUnknownSourcesSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BoostAmber,
                    contentColor = DarkBackground,
                ),
            ) {
                Text("Mở Cài đặt cấp quyền cài APK", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val isBusy = updateState.isChecking || updateState.downloadProgress != null
            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    if (repoInput.trim() != updateState.configuredRepo) {
                        onSaveAndCheck(repoInput)
                    } else {
                        onCheckNow()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tokens.borderColor),
            ) {
                Text(
                    text = if (updateState.isChecking) "Đang kiểm tra..." else "Kiểm tra",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (hasUpdate && updateState.downloadProgress == null) {
                Button(
                    onClick = onDownloadAndInstall,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoostGreen,
                        contentColor = DarkBackground,
                    ),
                ) {
                    Text(
                        text = if (updateState.downloadedApkPath != null) "Cài ngay" else "Tải & Cài",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    trackColor: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                color = accentColor,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = trackColor,
            ),
        )
    }
}

@Composable
private fun ThemeModeChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accentColor.copy(alpha = 0.2f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accentColor.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) accentColor else TextSecondary,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

fun themeSwatchColor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.AUTO -> BoostCyan
    AccentPreset.ZETA_SAKURA -> ZetaSakuraPink
    AccentPreset.CYBER_CYAN -> BoostCyan
    AccentPreset.NEON_PURPLE -> NeonPurple
    AccentPreset.EMERALD -> BoostGreen
}
