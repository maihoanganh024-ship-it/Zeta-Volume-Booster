package com.volumebooster.app.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.volumebooster.app.audio.BoostSafetyLevel
import com.volumebooster.app.audio.BoosterState
import com.volumebooster.app.audio.SystemVolumeState
import com.volumebooster.app.audio.VisualizerStyle
import com.volumebooster.app.audio.VisualizerUiState
import com.volumebooster.app.ui.components.GlassCard
import com.volumebooster.app.ui.components.StatusBanner
import com.volumebooster.app.ui.components.StatusPill
import com.volumebooster.app.ui.components.SurfaceTokens
import com.volumebooster.app.ui.components.ZetaIcons
import com.volumebooster.app.ui.theme.BoostAmber
import com.volumebooster.app.ui.theme.BoostGreen
import com.volumebooster.app.ui.theme.BoostRed
import com.volumebooster.app.ui.theme.DarkBackground
import com.volumebooster.app.ui.theme.DarkOutline
import com.volumebooster.app.ui.theme.DarkSurfaceVariant
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
import com.volumebooster.app.ui.theme.TextTertiary
import com.volumebooster.app.ui.theme.ZetaSakuraPink
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BoostTabContent(
    boosterState: BoosterState,
    volumeState: SystemVolumeState,
    visualizerState: VisualizerUiState,
    updateState: UpdateUiState,
    accentColor: Color,
    tokens: SurfaceTokens,
    onToggleBoost: () -> Unit,
    onPresetSelected: (Int) -> Unit,
    onBoostSliderChanged: (Int) -> Unit,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onOpenUpdateTab: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AnimatedVisibility(visible = updateState.availableRelease != null) {
            updateState.availableRelease?.let { release ->
                StatusBanner(
                    title = "Đã có phiên bản mới ${release.tagName}",
                    message = "Chạm để mở tab Cài đặt và cập nhật tự động.",
                    icon = ZetaIcons.Download,
                    accentColor = BoostGreen,
                    onClick = onOpenUpdateTab,
                )
            }
        }

        HeroBoostDialCard(
            boosterState = boosterState,
            visualizerState = visualizerState,
            accentColor = accentColor,
            tokens = tokens,
            onToggleBoost = onToggleBoost,
        )

        AnimatedVisibility(visible = boosterState.errorMessage != null) {
            boosterState.errorMessage?.let { err ->
                StatusBanner(
                    title = "Không thể kích hoạt khuếch đại",
                    message = err,
                    icon = ZetaIcons.Warning,
                    accentColor = BoostRed,
                )
            }
        }

        AnimatedVisibility(visible = boosterState.safetyLevel == BoostSafetyLevel.HIGH) {
            StatusBanner(
                title = "Cảnh báo mức âm lượng rất cao",
                message = "Khuếch đại trên 65% kéo dài có thể gây rè loa hoặc ảnh hưởng thính giác.",
                icon = ZetaIcons.Warning,
                accentColor = BoostAmber,
            )
        }

        BoostControlDeck(
            boosterState = boosterState,
            accentColor = accentColor,
            tokens = tokens,
            onBoostSliderChanged = onBoostSliderChanged,
            onPresetSelected = onPresetSelected,
        )

        SystemVolumeDeck(
            volumeState = volumeState,
            tokens = tokens,
            onSystemVolumeChanged = onSystemVolumeChanged,
            onToggleMute = onToggleMute,
        )
    }
}

@Composable
private fun HeroBoostDialCard(
    boosterState: BoosterState,
    visualizerState: VisualizerUiState,
    accentColor: Color,
    tokens: SurfaceTokens,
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

    val safetyLabel = when (boosterState.safetyLevel) {
        BoostSafetyLevel.OFF -> "CHẾ ĐỘ GỐC"
        BoostSafetyLevel.NORMAL -> "AN TOÀN"
        BoostSafetyLevel.CAUTION -> "CẢNH BÁO"
        BoostSafetyLevel.HIGH -> "RẤT CAO"
    }

    GlassCard(
        tokens = tokens,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(248.dp),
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

                    // Subtle ambient inner glow matching accent/bass
                    val glowStrength = (if (boosterState.isEnabled) 0.14f else 0.04f) + (bassEnergy * 0.22f)
                    val glowRadius = (size.minDimension * 0.36f) * (1f + bassEnergy * 0.2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (bassEnergy > 0.35f) ZetaSakuraPink else accentColor)
                                    .copy(alpha = glowStrength.coerceIn(0f, 0.36f)),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = glowRadius,
                        ),
                        radius = glowRadius,
                        center = center,
                    )

                    // Outer audio-reactive FFT rays OR precision static ticks
                    if (showRadialRing && spectrumBars.isNotEmpty()) {
                        val rayCount = 40
                        val baseRadius = size.minDimension / 2f - 18.dp.toPx()
                        val maxRayLen = 17.dp.toPx()
                        for (i in 0 until rayCount) {
                            val angleDeg = -90f + (360f * i / rayCount)
                            val angleRad = Math.toRadians(angleDeg.toDouble())
                            val level = spectrumBars[i % spectrumBars.size]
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
                                color = rayColor.copy(alpha = (0.28f + level * 0.72f).coerceIn(0.28f, 1f)),
                                start = start,
                                end = end,
                                strokeWidth = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    } else {
                        val tickOuter = size.minDimension / 2f - 10.dp.toPx()
                        val tickInner = tickOuter - 6.dp.toPx()
                        val totalTicks = 28
                        for (i in 0..totalTicks) {
                            val angleDeg = startAngle + (maxSweep * i / totalTicks)
                            val angleRad = Math.toRadians(angleDeg.toDouble())
                            val isLit = (i.toFloat() / totalTicks) <= animatedFraction && boosterState.isEnabled
                            drawLine(
                                color = if (isLit) accentColor.copy(alpha = 0.85f) else DarkOutline,
                                start = Offset(
                                    x = center.x + (tickInner * cos(angleRad)).toFloat(),
                                    y = center.y + (tickInner * sin(angleRad)).toFloat(),
                                ),
                                end = Offset(
                                    x = center.x + (tickOuter * cos(angleRad)).toFloat(),
                                    y = center.y + (tickOuter * sin(angleRad)).toFloat(),
                                ),
                                strokeWidth = if (i % 7 == 0) 2.5.dp.toPx() else 1.4.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Recessed track arc
                    drawArc(
                        color = DarkSurfaceVariant.copy(alpha = 0.75f),
                        startAngle = startAngle,
                        sweepAngle = maxSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Active boost arc
                    if (animatedFraction > 0.005f) {
                        drawArc(
                            color = accentColor,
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusPill(
                        label = safetyLabel,
                        accentColor = accentColor,
                    )
                    Text(
                        text = "${boosterState.totalPercent}%",
                        color = if (boosterState.isEnabled) TextPrimary else TextSecondary,
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Text(
                        text = if (boosterState.isEnabled) {
                            String.format(
                                Locale.US,
                                "+%d%%  •  +%.1f dB",
                                boosterState.effectiveBoostPercent,
                                boosterState.gainDecibels,
                            )
                        } else {
                            "Mức chờ: +${boosterState.boostPercent}%"
                        },
                        color = accentColor,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onToggleBoost,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (boosterState.isEnabled) accentColor else DarkSurfaceVariant,
                    contentColor = if (boosterState.isEnabled) DarkBackground else TextPrimary,
                ),
                border = if (boosterState.isEnabled) null else BorderStroke(1.dp, tokens.borderColor),
            ) {
                Icon(
                    imageVector = ZetaIcons.Power,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (boosterState.isEnabled) "TẮT TĂNG ÂM LƯỢNG" else "BẬT TĂNG ÂM LƯỢNG",
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}

@Composable
private fun BoostControlDeck(
    boosterState: BoosterState,
    accentColor: Color,
    tokens: SurfaceTokens,
    onBoostSliderChanged: (Int) -> Unit,
    onPresetSelected: (Int) -> Unit,
) {
    val presets = listOf(0, 25, 50, 75, 100)
    val displayedPercent = boosterState.boostPercent.coerceAtMost(boosterState.maxBoostLimit)

    GlassCard(tokens = tokens, cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Mức khuếch đại (Boost)",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Giới hạn hiện tại: +${boosterState.maxBoostLimit}%",
                    color = TextTertiary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = "+$displayedPercent%",
                color = accentColor,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Slider(
            value = displayedPercent.toFloat(),
            onValueChange = { onBoostSliderChanged(it.roundToInt()) },
            valueRange = 0f..boosterState.maxBoostLimit.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = tokens.recessedColor,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Segmented preset rail (44dp+ height for reliable thumb targeting)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.recessedColor)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            presets.forEach { preset ->
                val enabled = preset <= boosterState.maxBoostLimit
                val isSelected = if (preset == 0) {
                    !boosterState.isEnabled || boosterState.effectiveBoostPercent == 0
                } else {
                    boosterState.isEnabled && boosterState.effectiveBoostPercent == preset
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                !enabled -> Color.Transparent
                                isSelected -> accentColor.copy(alpha = 0.22f)
                                else -> Color.Transparent
                            },
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) accentColor.copy(alpha = 0.7f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable(enabled = enabled) { onPresetSelected(preset) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (preset == 0) "Tắt" else "+$preset%",
                        color = when {
                            !enabled -> TextTertiary.copy(alpha = 0.35f)
                            isSelected -> accentColor
                            else -> TextSecondary
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemVolumeDeck(
    volumeState: SystemVolumeState,
    tokens: SurfaceTokens,
    onSystemVolumeChanged: (Int) -> Unit,
    onToggleMute: () -> Unit,
) {
    GlassCard(tokens = tokens, cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Âm lượng Media hệ thống",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Nấc ${volumeState.currentStep}/${volumeState.maxStep} • Đồng bộ nút vật lý",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 48dp minimum accessible touch target icon button
            Surface(
                onClick = onToggleMute,
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = if (volumeState.isMuted) BoostRed.copy(alpha = 0.16f) else tokens.recessedColor,
                border = BorderStroke(
                    1.dp,
                    if (volumeState.isMuted) BoostRed.copy(alpha = 0.6f) else tokens.borderColor,
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (volumeState.isMuted) ZetaIcons.VolumeMute else ZetaIcons.VolumeUp,
                        contentDescription = if (volumeState.isMuted) "Bật tiếng" else "Tắt tiếng",
                        tint = if (volumeState.isMuted) BoostRed else BoostGreen,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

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
                    inactiveTrackColor = tokens.recessedColor,
                ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "${volumeState.percent}%",
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.width(46.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}
