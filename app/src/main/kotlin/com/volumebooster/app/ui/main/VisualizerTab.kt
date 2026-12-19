package com.volumebooster.app.ui.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.volumebooster.app.R
import com.volumebooster.app.audio.VisualizerStyle
import com.volumebooster.app.audio.VisualizerUiState
import com.volumebooster.app.ui.components.GlassCard
import com.volumebooster.app.ui.components.StatusBanner
import com.volumebooster.app.ui.components.StatusPill
import com.volumebooster.app.ui.components.SurfaceTokens
import com.volumebooster.app.ui.components.ZetaIcons
import com.volumebooster.app.ui.theme.BoostAmber
import com.volumebooster.app.ui.theme.BoostCyan
import com.volumebooster.app.ui.theme.DarkBackground
import com.volumebooster.app.ui.theme.TextPrimary
import com.volumebooster.app.ui.theme.TextSecondary
import com.volumebooster.app.ui.theme.ZetaSakuraPink
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VisualizerTabContent(
    visualizerState: VisualizerUiState,
    accentColor: Color,
    tokens: SurfaceTokens,
    onToggleVisualizer: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onSelectStyle: (VisualizerStyle) -> Unit,
) {
    val frame = visualizerState.frame
    val bassPct = (frame.bassEnergy * 100f).roundToInt().coerceIn(0, 100)
    val energyPct = (frame.overallEnergy * 100f).roundToInt().coerceIn(0, 100)
    val isActive = visualizerState.isEnabled && visualizerState.isCapturing

    val stageScale by animateFloatAsState(
        targetValue = if (isActive) 1f + (frame.bassEnergy * 0.2f) else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "stageAvatarScale",
    )
    val tiltSign = if (frame.beatTick % 2L == 0L) 1f else -1f
    val stageTilt by animateFloatAsState(
        targetValue = if (isActive && frame.bassEnergy > 0.06f) tiltSign * frame.bassEnergy * 10f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "stageAvatarTilt",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Featured Zeta Bass Stage
        GlassCard(
            tokens = tokens,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(20.dp),
            borderColorOverride = if (isActive && frame.bassEnergy > 0.35f) {
                ZetaSakuraPink.copy(alpha = 0.65f)
            } else {
                null
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sân khấu sóng nhạc Zeta",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = when {
                            !visualizerState.hasAudioPermission -> "Cần quyền đọc tần số âm thanh hệ thống"
                            !visualizerState.isEnabled -> "Đang tắt để tiết kiệm pin"
                            isActive && frame.overallEnergy > 0.02f -> "Đang bắt nhịp âm thanh trực tiếp"
                            else -> "Mở YouTube, Spotify hoặc TikTok để xem nhảy"
                        },
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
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

            Spacer(modifier = Modifier.height(16.dp))

            // Bass-reactive circular avatar stage with radial rays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(216.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = 68.dp.toPx()
                    val bass = if (isActive) frame.bassEnergy else 0f

                    // Concentric pulsing rings
                    drawCircle(
                        color = ZetaSakuraPink.copy(alpha = (0.08f + bass * 0.25f).coerceIn(0.08f, 0.35f)),
                        radius = baseR + 14.dp.toPx() + (bass * 18.dp.toPx()),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = (0.12f + bass * 0.3f).coerceIn(0.12f, 0.4f)),
                        radius = baseR + 4.dp.toPx() + (bass * 9.dp.toPx()),
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )

                    // Radial FFT rays around the avatar
                    if (isActive && frame.bars.isNotEmpty()) {
                        val rayCount = 48
                        val maxLen = 28.dp.toPx()
                        for (i in 0 until rayCount) {
                            val deg = -90f + (360f * i / rayCount)
                            val rad = Math.toRadians(deg.toDouble())
                            val level = frame.bars[i % frame.bars.size]
                            val len = 3.dp.toPx() + level * maxLen
                            val s = Offset(
                                center.x + (baseR * cos(rad)).toFloat(),
                                center.y + (baseR * sin(rad)).toFloat(),
                            )
                            val e = Offset(
                                center.x + ((baseR + len) * cos(rad)).toFloat(),
                                center.y + ((baseR + len) * sin(rad)).toFloat(),
                            )
                            drawLine(
                                color = (if (level > 0.5f) ZetaSakuraPink else accentColor)
                                    .copy(alpha = (0.3f + level * 0.7f).coerceIn(0.3f, 1f)),
                                start = s,
                                end = e,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.zeta_avatar),
                    contentDescription = "Avatar Zeta nhún nhảy theo nhạc",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(118.dp)
                        .graphicsLayer {
                            scaleX = stageScale
                            scaleY = stageScale
                            rotationZ = stageTilt
                        }
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            color = if (bassPct >= 40) ZetaSakuraPink else accentColor,
                            shape = CircleShape,
                        ),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Telemetry pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                StatusPill(label = "BASS $bassPct%", accentColor = ZetaSakuraPink)
                StatusPill(label = "ENERGY $energyPct%", accentColor = accentColor)
            }
        }

        if (!visualizerState.hasAudioPermission) {
            GlassCard(tokens = tokens, cornerRadius = 22.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = ZetaIcons.Shield,
                        contentDescription = null,
                        tint = ZetaSakuraPink,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Cấp quyền đọc tần số âm thanh",
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Android yêu cầu quyền Âm thanh (RECORD_AUDIO) để đọc tần số đầu ra cho sóng nhạc và hiệu ứng Avatar nhún nhảy. Ứng dụng hoàn toàn không ghi âm hay lưu tệp âm thanh.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZetaSakuraPink,
                        contentColor = DarkBackground,
                    ),
                ) {
                    Text(
                        text = "CẤP QUYỀN BẬT SÓNG NHẠC",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        } else {
            visualizerState.errorMessage?.let { err ->
                StatusBanner(
                    title = "Hạn chế thiết bị",
                    message = err,
                    icon = ZetaIcons.Warning,
                    accentColor = BoostAmber,
                )
            }

            // Full 24-bar Spectrum Analyzer Card
            GlassCard(tokens = tokens, cornerRadius = 22.dp) {
                Text(
                    text = "Phổ tần số trực tiếp (24 băng tần)",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.recessedColor)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                ) {
                    val bars = frame.bars
                    val peaks = frame.peaks
                    val count = bars.size.coerceAtLeast(1)
                    val gap = 4.dp.toPx()
                    val totalGap = gap * (count - 1)
                    val barWidth = ((size.width - totalGap) / count).coerceAtLeast(3.dp.toPx())
                    val maxHeight = size.height

                    val barBrush = Brush.verticalGradient(
                        colors = listOf(ZetaSakuraPink, accentColor, BoostCyan.copy(alpha = 0.7f)),
                    )

                    for (i in 0 until count) {
                        val level = if (isActive) bars[i].coerceIn(0f, 1f) else 0f
                        val barHeight = (maxHeight * level).coerceAtLeast(4.dp.toPx())
                        val x = i * (barWidth + gap)
                        val topY = maxHeight - barHeight

                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, topY),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            alpha = if (level > 0.02f) 0.96f else 0.2f,
                        )

                        val peakVal = if (isActive) peaks.getOrElse(i) { 0f } else 0f
                        if (peakVal > 0.04f) {
                            val peakY = (maxHeight - maxHeight * peakVal - 3.dp.toPx()).coerceAtLeast(0f)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.92f),
                                topLeft = Offset(x, peakY),
                                size = Size(barWidth, 2.5.dp.toPx()),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Kiểu hiển thị trên màn hình Boost",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.recessedColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VisualizerStyle.entries.forEach { style ->
                        val selected = visualizerState.style == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ZetaSakuraPink.copy(alpha = 0.2f) else Color.Transparent)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) ZetaSakuraPink else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectStyle(style) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = style.label,
                                color = if (selected) ZetaSakuraPink else TextSecondary,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
