package com.example.onlineradio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.onlineradio.AudioSpectrum
import com.example.onlineradio.resampleBands
import kotlin.math.cos
import kotlin.math.sin

/** Hand-drawn vector glyphs (no icon-font dependency, keys consistently crisp). */

@Composable
fun PlayGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.30f, h * 0.17f)
            lineTo(w * 0.83f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.83f)
            close()
        }
        drawPath(path, color, style = Fill)
    }
}

@Composable
fun PauseGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.22f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.26f, h * 0.16f),
            size = Size(barW, h * 0.68f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.35f),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.52f, h * 0.16f),
            size = Size(barW, h * 0.68f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.35f),
        )
    }
}

@Composable
fun NextGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.20f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.20f, h * 0.80f)
            close()
        }
        drawPath(path, color)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.70f, h * 0.20f),
            size = Size(w * 0.11f, h * 0.60f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
        )
    }
}

@Composable
fun PrevGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.80f, h * 0.20f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.80f, h * 0.80f)
            close()
        }
        drawPath(path, color)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.19f, h * 0.20f),
            size = Size(w * 0.11f, h * 0.60f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f),
        )
    }
}

@Composable
fun HeartGlyph(
    size: Dp = 22.dp,
    color: Color = Color.White,
    filled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.92f)
            cubicTo(w * 0.08f, h * 0.64f, w * 0.00f, h * 0.30f, w * 0.235f, h * 0.16f)
            cubicTo(w * 0.37f, h * 0.075f, w * 0.455f, h * 0.15f, w * 0.50f, h * 0.245f)
            cubicTo(w * 0.545f, h * 0.15f, w * 0.63f, h * 0.075f, w * 0.765f, h * 0.16f)
            cubicTo(w * 1.00f, h * 0.30f, w * 0.92f, h * 0.64f, w * 0.50f, h * 0.92f)
            close()
        }
        if (filled) {
            drawPath(path, color)
        } else {
            drawPath(path, color, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun SearchGlyph(size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(
            color = color,
            radius = w * 0.29f,
            center = Offset(w * 0.44f, h * 0.42f),
            style = Stroke(width = w * 0.09f),
        )
        drawLine(
            color = color,
            start = Offset(w * 0.64f, h * 0.62f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun EqGlyph(size: Dp = 22.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val xs = listOf(0.20f, 0.50f, 0.80f)
        val ks = listOf(0.62f, 0.34f, 0.70f)
        xs.forEachIndexed { i, x ->
            drawLine(
                color = color.copy(alpha = 0.45f),
                start = Offset(w * x, h * 0.12f),
                end = Offset(w * x, h * 0.88f),
                strokeWidth = w * 0.06f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = color, radius = w * 0.115f, center = Offset(w * x, h * ks[i]))
        }
    }
}

@Composable
fun CloseGlyph(size: Dp = 22.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), w * 0.09f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), w * 0.09f, StrokeCap.Round)
    }
}

@Composable
fun BackGlyph(size: Dp = 22.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(color, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.30f, h * 0.50f), w * 0.09f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.62f, h * 0.80f), w * 0.09f, StrokeCap.Round)
    }
}

@Composable
fun RadioGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.30f),
            size = Size(w * 0.84f, h * 0.52f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
            style = Stroke(width = w * 0.075f),
        )
        drawCircle(color = color, radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.56f))
        drawLine(color, Offset(w * 0.52f, h * 0.30f), Offset(w * 0.78f, h * 0.10f), w * 0.06f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.80f, h * 0.52f), w * 0.06f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.72f, h * 0.66f), w * 0.06f, StrokeCap.Round)
    }
}

@Composable
fun TvGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.06f, h * 0.32f),
            size = Size(w * 0.88f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
            style = Stroke(width = w * 0.075f),
        )
        drawLine(color, Offset(w * 0.34f, h * 0.24f), Offset(w * 0.50f, h * 0.06f), w * 0.065f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.66f, h * 0.24f), Offset(w * 0.50f, h * 0.06f), w * 0.065f, StrokeCap.Round)
    }
}

@Composable
fun PrayerGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Crescent moon: a thick arc opens to the upper right.
        drawArc(
            color = color,
            startAngle = 55f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.12f),
            size = Size(w * 0.62f, h * 0.76f),
            style = Stroke(width = w * 0.13f, cap = StrokeCap.Round),
        )
        drawCircle(color = color, radius = w * 0.055f, center = Offset(w * 0.76f, h * 0.30f))
    }
}

@Composable
fun NavGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.90f)
            lineTo(w * 0.50f, h * 0.70f)
            lineTo(w * 0.12f, h * 0.90f)
            close()
        }
        drawPath(path, color, style = Fill)
    }
}

@Composable
fun SettingsGlyph(size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)
        drawCircle(color = color, radius = w * 0.16f, center = center, style = Stroke(width = w * 0.08f))
        for (i in 0 until 8) {
            val angle = i * Math.PI / 4.0
            val inner = w * 0.27f
            val outer = w * 0.40f
            drawLine(
                color = color,
                start = Offset(center.x + cos(angle).toFloat() * inner, center.y + sin(angle).toFloat() * inner),
                end = Offset(center.x + cos(angle).toFloat() * outer, center.y + sin(angle).toFloat() * outer),
                strokeWidth = w * 0.10f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun CarGlyph(size: Dp = 24.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.44f),
            size = Size(w * 0.84f, h * 0.26f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
            style = Stroke(width = stroke),
        )
        drawLine(color, Offset(w * 0.26f, h * 0.44f), Offset(w * 0.36f, h * 0.26f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.36f, h * 0.26f), Offset(w * 0.64f, h * 0.26f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.64f, h * 0.26f), Offset(w * 0.74f, h * 0.44f), stroke, StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.10f, center = Offset(w * 0.29f, h * 0.74f))
        drawCircle(color = color, radius = w * 0.10f, center = Offset(w * 0.71f, h * 0.74f))
    }
}

@Composable
fun VolumeGlyph(
    size: Dp = 20.dp,
    color: Color = Color.White,
    waves: Int = 2,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cone = Path().apply {
            moveTo(w * 0.10f, h * 0.38f)
            lineTo(w * 0.30f, h * 0.38f)
            lineTo(w * 0.52f, h * 0.16f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.30f, h * 0.62f)
            lineTo(w * 0.10f, h * 0.62f)
            close()
        }
        drawPath(cone, color)
        for (i in 0 until waves) {
            val r = w * (0.26f + i * 0.18f)
            drawArc(
                color = color,
                startAngle = -46f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(w * 0.46f - r, h * 0.5f - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = w * 0.07f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun TimerGlyph(size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(
            color = color,
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.55f),
            style = Stroke(width = w * 0.075f),
        )
        drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.33f), w * 0.07f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.64f, h * 0.62f), w * 0.07f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.2f), w * 0.07f, StrokeCap.Round)
    }
}

@Composable
fun WidgetGlyph(size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.34f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f),
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.52f, h * 0.14f),
            size = Size(w * 0.34f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f),
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.52f),
            size = Size(w * 0.34f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f),
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.52f, h * 0.52f),
            size = Size(w * 0.34f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f),
            style = Stroke(width = stroke),
        )
    }
}

/** Three animated bars used as the "now playing" indicator. */
@Composable
fun PlayingBars(
    color: Color = AppColors.Teal,
    modifier: Modifier = Modifier,
    barWidth: Dp = 3.dp,
    height: Dp = 14.dp,
) {
    val transition = rememberInfiniteTransition(label = "bars")
    val durations = listOf(620, 840, 700)
    val states = durations.mapIndexed { index, duration ->
        transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar$index",
        )
    }
    val hues = listOf(172f, 205f, 288f)
    // Real playback loudness nudges the indicator, so it breathes with the music.
    var level by remember { mutableStateOf(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            level = if (AudioSpectrum.isReady) {
                (0.35f + AudioSpectrum.currentLevel() * 1.65f).coerceIn(0.2f, 1f)
            } else {
                1f
            }
            kotlinx.coroutines.delay(100)
        }
    }
    Canvas(modifier = Modifier.size(width = barWidth * 5, height = height)) {
        val totalW = this.size.width
        val h = this.size.height
        val slot = totalW / 3f
        states.forEachIndexed { i, state ->
            val barH = h * (state.value * level).coerceIn(0.18f, 1f)
            val barColor = if (color == AppColors.Teal) {
                Color.hsv(hues[i], 0.62f, 1f)
            } else {
                color
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(slot * i, h - barH),
                size = Size(slot * 0.45f, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(slot * 0.25f),
            )
        }
    }
}


/**
 * Rainbow audio spectrum that follows the music.
 *
 * When [AudioSpectrum] has a live tap on the player session the bar heights are the
 * real frequency magnitudes; otherwise the same shape is driven by a smooth
 * synthetic animation so the screen never looks dead.
 */
@Composable
fun SpectrumVisualizer(
    modifier: Modifier = Modifier,
    color: Color = AppColors.Teal,
    barCount: Int = 28,
    rainbow: Boolean = true,
    alpha: Float = 1f,
) {
    val live = AudioSpectrum.isReady
    var bands by remember(barCount) { mutableStateOf(FloatArray(barCount)) }
    var peaks by remember(barCount) { mutableStateOf(FloatArray(barCount)) }

    if (live) {
        LaunchedEffect(barCount) {
            val raw = FloatArray(AudioSpectrum.BAND_COUNT)
            val rawPeaks = FloatArray(AudioSpectrum.BAND_COUNT)
            while (true) {
                withFrameMillis { }
                AudioSpectrum.snapshot(raw)
                AudioSpectrum.snapshotPeaks(rawPeaks)
                bands = resampleBands(raw, barCount)
                peaks = resampleBands(rawPeaks, barCount)
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "spectrum")
    val fallback by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val hueShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hue",
    )

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || barCount <= 0) return@Canvas
        val slot = w / barCount
        val barW = (slot * 0.58f).coerceAtLeast(1f)
        val capH = (h * 0.035f).coerceIn(1f, 3.dp.toPx())
        val t = fallback * (2f * kotlin.math.PI.toFloat())

        for (i in 0 until barCount) {
            val value = if (live) {
                bands.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            } else {
                val a = 0.5f + 0.5f * kotlin.math.sin(t * 1.7f + i * 0.85f)
                val b = 0.5f + 0.5f * kotlin.math.sin(t * 0.6f - i * 1.3f)
                (a * 0.62f + b * 0.38f).coerceIn(0.05f, 1f)
            }
            val peakValue = if (live) peaks.getOrElse(i) { value } else value
            val barH = h * (0.06f + 0.94f * value)
            val x = slot * i + (slot - barW) / 2f
            val top = h - barH

            val base = if (rainbow) {
                Color.hsv((i * 300f / barCount + hueShift) % 360f, 0.66f, 1f)
            } else {
                color
            }

            // Soft glow behind the bar.
            drawRoundRect(
                color = base.copy(alpha = (0.10f + 0.22f * value) * alpha),
                topLeft = Offset(x, top),
                size = Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.5f),
            )
            // Core bar with a vertical fade.
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        base.copy(alpha = 0.98f * alpha),
                        base.copy(alpha = 0.32f * alpha),
                    ),
                    startY = top,
                    endY = h,
                ),
                topLeft = Offset(x, top),
                size = Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.5f),
            )
            // Decaying peak cap.
            val capTop = (h - h * (0.06f + 0.94f * peakValue.coerceIn(0f, 1f)) - capH * 1.6f)
                .coerceIn(0f, h - capH)
            drawRoundRect(
                color = Color.White.copy(alpha = (0.28f + 0.5f * value) * alpha),
                topLeft = Offset(x, capTop),
                size = Size(barW, capH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(capH * 0.5f),
            )
        }
    }
}

@Composable
fun FullscreenGlyph(size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        val l = w * 0.26f
        // four corner brackets
        drawLine(color, Offset(w * 0.14f, h * 0.14f + l), Offset(w * 0.14f, h * 0.14f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.14f, h * 0.14f), Offset(w * 0.14f + l, h * 0.14f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.86f - l, h * 0.14f), Offset(w * 0.86f, h * 0.14f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.86f, h * 0.14f), Offset(w * 0.86f, h * 0.14f + l), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.14f, h * 0.86f - l), Offset(w * 0.14f, h * 0.86f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.14f + l, h * 0.86f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.86f - l, h * 0.86f), Offset(w * 0.86f, h * 0.86f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.86f, h * 0.86f - l), Offset(w * 0.86f, h * 0.86f), s, StrokeCap.Round)
    }
}

/** Simplified WMO weather-code icon: sun / cloud / rain / snow / storm. */
@Composable
fun WeatherGlyph(code: Int, size: Dp = 20.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        fun sun(cx: Float, cy: Float, r: Float) {
            drawCircle(color, r, Offset(cx, cy))
            for (k in 0 until 8) {
                val ang = kotlin.math.PI * 2 * k / 8.0
                val x1 = cx + kotlin.math.cos(ang).toFloat() * r * 1.6f
                val y1 = cy + kotlin.math.sin(ang).toFloat() * r * 1.6f
                val x2 = cx + kotlin.math.cos(ang).toFloat() * r * 2.2f
                val y2 = cy + kotlin.math.sin(ang).toFloat() * r * 2.2f
                drawLine(color, Offset(x1, y1), Offset(x2, y2), w * 0.07f, StrokeCap.Round)
            }
        }
        fun cloud(cx: Float, cy: Float, r: Float) {
            drawCircle(color, r, Offset(cx - r * 0.5f, cy + r * 0.1f))
            drawCircle(color, r * 0.85f, Offset(cx, cy - r * 0.15f))
            drawCircle(color, r * 0.7f, Offset(cx + r * 0.55f, cy + r * 0.1f))
            drawRect(color, Offset(cx - r, cy + r * 0.1f), Size(r * 2f, r * 0.55f))
        }
        fun drops(cx: Float, cy: Float, r: Float) {
            drawLine(color, Offset(cx - r * 0.5f, cy), Offset(cx - r * 0.5f, cy + r * 0.8f), w * 0.07f, StrokeCap.Round)
            drawLine(color, Offset(cx + r * 0.5f, cy), Offset(cx + r * 0.5f, cy + r * 0.8f), w * 0.07f, StrokeCap.Round)
        }
        when {
            code == 0 -> sun(w * 0.5f, h * 0.5f, w * 0.22f)
            code in 1..2 -> { sun(w * 0.38f, h * 0.42f, w * 0.17f); cloud(w * 0.58f, h * 0.55f, w * 0.20f) }
            code in 51..67 || code in 80..82 -> { cloud(w * 0.5f, h * 0.42f, w * 0.22f); drops(w * 0.5f, h * 0.72f, w * 0.2f) }
            code in 71..77 || code in 85..86 -> { cloud(w * 0.5f, h * 0.42f, w * 0.22f); drawCircle(color, w * 0.05f, Offset(w * 0.42f, h * 0.78f)); drawCircle(color, w * 0.05f, Offset(w * 0.58f, h * 0.78f)) }
            code >= 95 -> { cloud(w * 0.5f, h * 0.40f, w * 0.22f); drawLine(color, Offset(w * 0.5f, h * 0.6f), Offset(w * 0.44f, h * 0.78f), w * 0.09f, StrokeCap.Round) }
            else -> cloud(w * 0.5f, h * 0.5f, w * 0.24f)
        }
    }
}

/** Water drop used for humidity. */
@Composable
fun DropGlyph(size: Dp = 16.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.10f)
            cubicTo(w * 0.78f, h * 0.42f, w * 0.86f, h * 0.56f, w * 0.86f, h * 0.66f)
            cubicTo(w * 0.86f, h * 0.86f, w * 0.70f, h * 0.94f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.30f, h * 0.94f, w * 0.14f, h * 0.86f, w * 0.14f, h * 0.66f)
            cubicTo(w * 0.14f, h * 0.56f, w * 0.22f, h * 0.42f, w * 0.5f, h * 0.10f)
            close()
        }
        drawPath(path, color, style = Fill)
    }
}

/** Arrow pointing where the wind blows to, rotated by [deg] (meteorological). */
@Composable
fun WindArrow(deg: Int, size: Dp = 18.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        val cx = w / 2f
        val cy = h / 2f
        val angle = Math.toRadians(deg.toDouble())
        val dx = kotlin.math.sin(angle).toFloat()
        val dy = -kotlin.math.cos(angle).toFloat()
        val tailX = cx - dx * w * 0.34f
        val tailY = cy - dy * h * 0.34f
        val headX = cx + dx * w * 0.30f
        val headY = cy + dy * h * 0.30f
        drawLine(color, Offset(tailX, tailY), Offset(headX, headY), stroke, StrokeCap.Round)
        // Arrow head.
        val left = Math.toRadians(deg - 145.0)
        val right = Math.toRadians(deg + 145.0)
        for (a in listOf(left, right)) {
            drawLine(
                color,
                Offset(headX, headY),
                Offset(headX + kotlin.math.sin(a).toFloat() * w * 0.28f, headY - kotlin.math.cos(a).toFloat() * h * 0.28f),
                stroke,
                StrokeCap.Round,
            )
        }
    }
}

/** Signal/database glyph used by the traffic pill. */
@Composable
fun DataGlyph(size: Dp = 18.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.16f
        val base = h * 0.86f
        val heights = listOf(0.32f, 0.54f, 0.76f)
        heights.forEachIndexed { i, frac ->
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.18f + i * barW * 1.5f, base - h * frac),
                size = Size(barW, h * frac),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.45f),
            )
        }
        // Download arrow.
        drawLine(color, Offset(w * 0.82f, h * 0.22f), Offset(w * 0.82f, h * 0.62f), w * 0.08f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.70f, h * 0.50f), Offset(w * 0.82f, h * 0.64f), w * 0.08f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.94f, h * 0.50f), Offset(w * 0.82f, h * 0.64f), w * 0.08f, StrokeCap.Round)
    }
}

/** Circular refresh arrow. */
@Composable
fun RefreshGlyph(size: Dp = 18.dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.10f
        drawArc(
            color = color,
            startAngle = -60f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val tipX = w * 0.16f + w * 0.34f
        val tipY = h * 0.16f
        drawLine(color, Offset(tipX, tipY), Offset(tipX - w * 0.06f, tipY + h * 0.20f), stroke, StrokeCap.Round)
        drawLine(color, Offset(tipX, tipY), Offset(tipX + w * 0.20f, tipY + h * 0.04f), stroke, StrokeCap.Round)
    }
}
