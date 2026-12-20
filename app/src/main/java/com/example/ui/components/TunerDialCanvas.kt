package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RadioStation
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberBright
import com.example.ui.theme.TextMuted
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val MIN_FREQ = 87.5f
private const val MAX_FREQ = 107.9f
private const val FREQ_SPAN = MAX_FREQ - MIN_FREQ

/**
 * Tactile analog-digital horizontal tuning dial with station lock ticks and drag scrubbing.
 */
@Composable
fun AnalogFrequencyDial(
    currentFrequency: Float,
    stationTicks: List<RadioStation>,
    isSignalLocked: Boolean,
    isAutoScanning: Boolean,
    onScrub: (Float) -> Unit,
    onLockRelease: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pulseTransition = rememberInfiniteTransition(label = "dialPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAutoScanning) 550 else 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val labelStyle = TextStyle(
        color = TextMuted,
        fontSize = 10.sp,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(94.dp)
            .pointerInput(stationTicks) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val target = MIN_FREQ + frac * FREQ_SPAN
                    onScrub(target)
                    onLockRelease(target)
                }
            }
            .pointerInput(stationTicks) {
                detectHorizontalDragGestures(
                    onDragEnd = { onLockRelease(currentFrequency) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onScrub(MIN_FREQ + frac * FREQ_SPAN)
                    }
                )
            }
    ) {
        val width = size.width
        val height = size.height
        val centerY = height * 0.56f
        val horizontalPad = 14.dp.toPx()
        val usableWidth = (width - horizontalPad * 2).coerceAtLeast(1f)

        // Subtle recessed dial glass background rail
        drawRoundRect(
            color = BezelHighlight.copy(alpha = 0.45f),
            topLeft = Offset(0f, 0f),
            size = Size(width, height),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )

        // Horizontal etched baseline
        drawLine(
            color = HairlineBorder,
            start = Offset(horizontalPad, centerY + 12.dp.toPx()),
            end = Offset(width - horizontalPad, centerY + 12.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        // Minor and major MHz ticks
        var freqTick = 88
        while (freqTick <= 108) {
            val f = freqTick.toFloat().coerceAtMost(MAX_FREQ)
            val x = horizontalPad + ((f - MIN_FREQ) / FREQ_SPAN) * usableWidth
            val isMajor = freqTick % 4 == 0
            val tickTop = centerY - if (isMajor) 14.dp.toPx() else 7.dp.toPx()
            drawLine(
                color = if (isMajor) TextMuted.copy(alpha = 0.7f) else HairlineBorder.copy(alpha = 0.85f),
                start = Offset(x, tickTop),
                end = Offset(x, centerY + 12.dp.toPx()),
                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
            )
            if (isMajor) {
                val label = textMeasurer.measure(freqTick.toString(), style = labelStyle)
                drawText(
                    textLayoutResult = label,
                    topLeft = Offset(
                        (x - label.size.width / 2f).coerceIn(horizontalPad, width - horizontalPad - label.size.width),
                        8.dp.toPx()
                    )
                )
            }
            freqTick += 1
        }

        // Real station carrier pins along the dial
        stationTicks.forEach { st ->
            val x = horizontalPad + ((st.dialFrequency - MIN_FREQ) / FREQ_SPAN) * usableWidth
            val nearNeedle = abs(st.dialFrequency - currentFrequency) < 0.25f
            drawCircle(
                color = if (nearNeedle) PhosphorMint else PhosphorMint.copy(alpha = 0.55f),
                radius = if (nearNeedle) 4.5.dp.toPx() else 2.5.dp.toPx(),
                center = Offset(x, centerY + 22.dp.toPx())
            )
        }

        // Glowing amber needle indicator
        val needleX = (horizontalPad + ((currentFrequency - MIN_FREQ) / FREQ_SPAN) * usableWidth)
            .coerceIn(horizontalPad, width - horizontalPad)

        val needleGlowColor = if (isSignalLocked && !isAutoScanning) SignalAmber else SignalAmberBright
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    needleGlowColor.copy(alpha = 0.30f * glowAlpha),
                    Color.Transparent
                ),
                startX = needleX - 24.dp.toPx(),
                endX = needleX + 24.dp.toPx()
            ),
            topLeft = Offset(needleX - 24.dp.toPx(), 4.dp.toPx()),
            size = Size(48.dp.toPx(), height - 8.dp.toPx())
        )

        drawLine(
            color = needleGlowColor,
            start = Offset(needleX, 6.dp.toPx()),
            end = Offset(needleX, height - 6.dp.toPx()),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Top jewel indicator on needle
        drawCircle(
            color = if (isSignalLocked) PhosphorMint else needleGlowColor,
            radius = 4.dp.toPx(),
            center = Offset(needleX, 6.dp.toPx())
        )
    }
}

/**
 * Animated oscilloscope / spectrum bars giving tactile live broadcast feedback.
 */
@Composable
fun LiveSignalSpectrum(
    isActive: Boolean,
    isBuffering: Boolean,
    barCount: Int = 28,
    accentColor: Color = PhosphorMint,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrumPhase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBuffering) 900 else 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val spacing = 4.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(norm * PI).toFloat()
            val heightFraction = when {
                isActive -> {
                    val w1 = sin(phase + i * 0.55f)
                    val w2 = sin(phase * 1.7f - i * 0.35f)
                    (0.18f + 0.78f * envelope * ((w1 + w2 + 2f) / 4f)).coerceIn(0.12f, 1f)
                }
                isBuffering -> {
                    val pulse = (sin(phase * 1.6f - i * 0.3f) + 1f) / 2f
                    (0.16f + 0.38f * pulse * envelope).coerceIn(0.12f, 0.65f)
                }
                else -> {
                    0.11f + 0.08f * envelope
                }
            }
            val barH = size.height * heightFraction
            val x = i * (barWidth + spacing)
            val color = when {
                isActive && norm in 0.42f..0.58f -> SignalAmberBright
                isActive -> accentColor
                isBuffering -> SignalAmber.copy(alpha = 0.72f)
                else -> HairlineBorder
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
