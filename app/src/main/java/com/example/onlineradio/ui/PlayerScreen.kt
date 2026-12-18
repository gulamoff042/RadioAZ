package com.example.onlineradio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.onlineradio.Station
import com.example.onlineradio.Strings

@Composable
fun PlayerScreen(
    station: Station,
    strings: Strings,
    isPlaying: Boolean,
    status: String,
    songTitle: String?,
    favorite: Boolean,
    volume: Int,
    maxVolume: Int,
    muted: Boolean,
    sleepMinutes: Int?,
    sleepRemaining: Int,
    visible: Boolean,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onFavorite: () -> Unit,
    onMute: () -> Unit,
    onVolume: (Int) -> Unit,
    onSleepTimer: (Int?) -> Unit,
    onAddWidget: () -> Unit,
    onEqualizer: () -> Unit,
) {
    var showSleepDialog by remember { mutableStateOf(false) }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B2237), Color(0xFF071320), Color(0xFF040C14)),
                    ),
                ),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(AppColors.Teal.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.28f),
                        radius = size.width * 0.75f,
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width / 2f, size.height * 0.28f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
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
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.nowPlaying.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextDim,
                        )
                        Spacer(Modifier.height(3.dp))
                        FlagStripe(Modifier.width(28.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    CircleIconButton(onClick = onEqualizer, size = 42) {
                        EqGlyph(size = 19.dp, color = AppColors.Text)
                    }
                }

                Spacer(Modifier.weight(1f))

                StationArtwork(
                    station = station,
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(1.5f),
                    corner = 26,
                    logoFraction = 0.68f,
                )

                Spacer(Modifier.height(28.dp))

                Text(
                    text = station.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppColors.Text,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = songTitle ?: strings.chooseChannel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (songTitle != null) AppColors.Text else AppColors.TextDim,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.9f),
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPlaying) {
                        PlayingBars(color = AppColors.Teal, barWidth = 2.5.dp, height = 12.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isPlaying) AppColors.Teal else AppColors.TextDim,
                    )
                    Text(
                        text = "  ·  ${station.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextDim,
                    )
                }

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(onClick = onPrev, size = 54) {
                        PrevGlyph(size = 22.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(AppColors.Teal)
                            .tapAction(onToggle),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isPlaying) {
                            PauseGlyph(size = 32.dp, color = Color(0xFF03211F))
                        } else {
                            PlayGlyph(size = 32.dp, color = Color(0xFF03211F))
                        }
                    }
                    CircleIconButton(onClick = onNext, size = 54) {
                        NextGlyph(size = 22.dp)
                    }
                }

                Spacer(Modifier.height(26.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(
                        onClick = onMute,
                        size = 38,
                        background = if (muted) AppColors.FlagRed.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                    ) {
                        VolumeGlyph(
                            size = 18.dp,
                            color = if (muted) AppColors.FlagRed else AppColors.TextDim,
                            waves = if (muted) 0 else 1,
                        )
                    }
                    VolumeSlider(
                        value = volume,
                        max = maxVolume,
                        onChange = onVolume,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp),
                    )
                    VolumeGlyph(size = 20.dp, color = AppColors.TextDim, waves = 2)
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlayerAction(
                        text = if (favorite) strings.shortInFavorite else strings.shortAddFavorite,
                        active = favorite,
                        onClick = onFavorite,
                        modifier = Modifier.weight(1f),
                    ) {
                        HeartGlyph(
                            size = 18.dp,
                            color = if (favorite) AppColors.FlagRed else AppColors.Text,
                            filled = favorite,
                        )
                    }
                    PlayerAction(
                        text = strings.equalizer,
                        active = false,
                        onClick = onEqualizer,
                        modifier = Modifier.weight(1f),
                    ) {
                        EqGlyph(size = 19.dp, color = AppColors.Text)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlayerAction(
                        text = if (sleepMinutes != null) formatRemaining(sleepRemaining) else strings.sleepTimer,
                        active = sleepMinutes != null,
                        activeColor = AppColors.Teal,
                        onClick = { showSleepDialog = true },
                        modifier = Modifier.weight(1.25f),
                    ) {
                        TimerGlyph(
                            size = 18.dp,
                            color = if (sleepMinutes != null) AppColors.Teal else AppColors.Text,
                        )
                    }
                    PlayerAction(
                        text = strings.widget,
                        active = false,
                        onClick = onAddWidget,
                        modifier = Modifier.weight(0.95f),
                    ) {
                        WidgetGlyph(size = 18.dp, color = AppColors.Text)
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (isPlaying) {
                    SpectrumVisualizer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        barCount = 46,
                        alpha = 0.95f,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            strings = strings,
            current = sleepMinutes,
            onPick = { minutes ->
                onSleepTimer(minutes)
                showSleepDialog = false
            },
            onDismiss = { showSleepDialog = false },
        )
    }
}

@Composable
private fun PlayerAction(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = AppColors.FlagRed,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeColor.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
            .tapAction(onClick)
            .padding(horizontal = 10.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VolumeSlider(
    value: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun valueAt(x: Float, width: Int): Int {
        val ratio = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        return (ratio * max).toInt()
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .pointerInput(max) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onChange(valueAt(change.position.x, size.width))
                }
            }
            .pointerInput(max) {
                detectTapGestures { offset -> onChange(valueAt(offset.x, size.width)) }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackH = 5.dp.toPx()
            val cy = size.height / 2f
            val ratio = (value.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)
            val thumbX = (size.width * ratio).coerceIn(trackH, size.width - trackH)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(0f, cy - trackH / 2),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2),
            )
            if (thumbX > 1f) {
                drawRoundRect(
                    color = AppColors.Teal,
                    topLeft = Offset(0f, cy - trackH / 2),
                    size = Size(thumbX, trackH),
                    cornerRadius = CornerRadius(trackH / 2),
                )
            }
            drawCircle(color = Color(0xFF071320), radius = 11.dp.toPx(), center = Offset(thumbX, cy))
            drawCircle(color = AppColors.Teal, radius = 8.dp.toPx(), center = Offset(thumbX, cy))
            drawCircle(color = Color(0xFF03211F), radius = 3.dp.toPx(), center = Offset(thumbX, cy))
        }
    }
}




@Composable
private fun SleepTimerDialog(
    strings: Strings,
    current: Int?,
    onPick: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = { Text(strings.sleepTimer, color = AppColors.Text) },
        text = {
            Column {
                listOf(15, 30, 45, 60, 90).forEach { minutes ->
                    val selected = current == minutes
                    Text(
                        text = "$minutes ${strings.minutesShort}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) AppColors.Teal else AppColors.Text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .tapAction { onPick(minutes) }
                            .padding(vertical = 11.dp, horizontal = 8.dp),
                    )
                }
                Text(
                    text = strings.sleepOff,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Danger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .tapAction { onPick(null) }
                        .padding(vertical = 11.dp, horizontal = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = AppColors.TextDim)
            }
        },
    )
}

private fun formatRemaining(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}



