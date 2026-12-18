package com.example.onlineradio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onlineradio.EqPreset
import com.example.onlineradio.RadioEqualizer
import com.example.onlineradio.Strings

@Composable
fun EqualizerScreen(
    strings: Strings,
    visible: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val bandCount = remember { RadioEqualizer.bandCount() }
    val minLevel = remember { RadioEqualizer.minLevel() }
    val maxLevel = remember { RadioEqualizer.maxLevel() }
    val levels = remember {
        mutableStateListOf<Int>().apply {
            for (i in 0 until bandCount) add(RadioEqualizer.level(i))
        }
    }
    var enabled by remember { mutableStateOf(RadioEqualizer.isEnabled(context)) }
    var preset by remember { mutableStateOf<EqPreset?>(null) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B2237), Color(0xFF071320)))),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(onClick = onBack, size = 42) {
                        BackGlyph(size = 20.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(strings.equalizer, style = MaterialTheme.typography.titleLarge, color = AppColors.Text)
                        Text(
                            text = if (enabled) "ON · ±12 dB" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enabled) AppColors.Teal else AppColors.TextDim,
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            RadioEqualizer.setEnabled(context, it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF03211F),
                            checkedTrackColor = AppColors.Teal,
                            uncheckedThumbColor = AppColors.TextDim,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EqPreset.entries.forEach { p ->
                        val selected = preset == p
                        Text(
                            text = presetLabel(strings, p),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color(0xFF03211F) else AppColors.Text,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) AppColors.Teal else Color.White.copy(alpha = 0.06f))
                                .tapAction {
                                    preset = p
                                    RadioEqualizer.applyPreset(context, p)
                                    if (!enabled) {
                                        enabled = true
                                        RadioEqualizer.setEnabled(context, true)
                                    }
                                    for (i in 0 until bandCount) levels[i] = RadioEqualizer.level(i)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.03f))
                        .padding(horizontal = 4.dp, vertical = 16.dp),
                ) {
                    if (bandCount == 0) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Audio effect is not available on this device",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppColors.TextDim,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                    }
                    for (band in 0 until bandCount) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = gainLabel(levels.getOrElse(band) { 0 }),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (enabled) AppColors.Teal else AppColors.TextDim,
                                textAlign = TextAlign.Center,
                            )
                            BandSlider(
                                value = levels.getOrElse(band) { 0 },
                                minLevel = minLevel,
                                maxLevel = maxLevel,
                                enabled = enabled,
                                onChange = { value ->
                                    levels[band] = value
                                    RadioEqualizer.setLevel(context, band, value)
                                    preset = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                            )
                            Text(
                                text = bandLabel(RadioEqualizer.centerFreqHz(band)),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = AppColors.TextDim,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "±12 dB · 10 bands",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextDim,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = strings.resetEq,
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.Teal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppColors.Teal.copy(alpha = 0.12f))
                            .tapAction {
                                RadioEqualizer.reset(context)
                                for (i in 0 until bandCount) levels[i] = RadioEqualizer.level(i)
                                preset = EqPreset.Flat
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun BandSlider(
    value: Int,
    minLevel: Int,
    maxLevel: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val padTop = with(density) { 12.dp.toPx() }
    val padBottom = with(density) { 12.dp.toPx() }
    val thumbRadius = with(density) { 9.dp.toPx() }
    val trackWidth = with(density) { 5.dp.toPx() }

    Box(
        modifier = modifier
            .pointerInput(enabled, minLevel, maxLevel) {
                if (!enabled) return@pointerInput
                detectDragGestures { change, _ ->
                    change.consume()
                    onChange(valueAt(change.position.y, size.height, padTop, padBottom, minLevel, maxLevel))
                }
            }
            .pointerInput(enabled, minLevel, maxLevel) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onChange(valueAt(offset.y, size.height, padTop, padBottom, minLevel, maxLevel))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val usable = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val ratio = (value - minLevel).toFloat() / (maxLevel - minLevel).coerceAtLeast(1)
            val centerY = padTop + (1f - ratio) * usable
            val x = size.width / 2f
            val active = if (enabled) AppColors.Teal else AppColors.TextDim.copy(alpha = 0.4f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(x - trackWidth / 2, padTop),
                size = Size(trackWidth, usable),
                cornerRadius = CornerRadius(trackWidth / 2),
            )
            drawRoundRect(
                color = active.copy(alpha = 0.85f),
                topLeft = Offset(x - trackWidth / 2, centerY),
                size = Size(trackWidth, (padTop + usable) - centerY),
                cornerRadius = CornerRadius(trackWidth / 2),
            )
            drawCircle(color = Color(0xFF0A1B2A), radius = thumbRadius + 2.5.dp.toPx(), center = Offset(x, centerY))
            drawCircle(color = active, radius = thumbRadius, center = Offset(x, centerY))
            drawCircle(color = Color(0xFF071320), radius = thumbRadius * 0.34f, center = Offset(x, centerY))
        }
    }
}

private fun valueAt(
    y: Float,
    height: Int,
    padTop: Float,
    padBottom: Float,
    minLevel: Int,
    maxLevel: Int,
): Int {
    val usable = (height - padTop - padBottom).coerceAtLeast(1f)
    val ratio = (1f - ((y - padTop) / usable)).coerceIn(0f, 1f)
    return (minLevel + ratio * (maxLevel - minLevel)).toInt()
}

private fun presetLabel(strings: Strings, preset: EqPreset): String = when (preset) {
    EqPreset.Flat -> strings.presetFlat
    EqPreset.Rock -> strings.presetRock
    EqPreset.Pop -> strings.presetPop
    EqPreset.Jazz -> strings.presetJazz
    EqPreset.Bass -> strings.presetBass
}

private fun bandLabel(hz: Int): String = when {
    hz <= 0 -> "—"
    hz >= 1000 -> "%d.%dk".format(hz / 1000, (hz % 1000) / 100)
    else -> "$hz"
}

private fun gainLabel(mb: Int): String {
    val db = mb / 100f
    return when {
        db > 0.05f -> String.format(java.util.Locale.US, "+%.1f", db)
        db < -0.05f -> String.format(java.util.Locale.US, "%.1f", db)
        else -> "0"
    }
}



