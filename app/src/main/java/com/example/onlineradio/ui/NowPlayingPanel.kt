package com.example.onlineradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.onlineradio.Station
import com.example.onlineradio.Strings

/**
 * Side panel used in landscape: artwork, song title and compact transport,
 * laid out horizontally so it fits a short (car) screen.
 */
@Composable
fun NowPlayingPanel(
    station: Station?,
    strings: Strings,
    isPlaying: Boolean,
    status: String,
    songTitle: String?,
    favorite: Boolean,
    volume: Int,
    maxVolume: Int,
    muted: Boolean,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onFavorite: () -> Unit,
    onMute: () -> Unit,
    onVolume: (Int) -> Unit,
    onEqualizer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (station == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = strings.chooseChannel,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextDim,
            )
        }
        return
    }

    Box(modifier.fillMaxSize()) {
        if (isPlaying) {
            SpectrumVisualizer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.94f)
                    .height(52.dp),
                barCount = 36,
                alpha = 0.55f,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StationArtwork(
                station = station,
            modifier = Modifier.size(112.dp),
            corner = 18,
            logoFraction = 0.84f,
        )

        Spacer(Modifier.width(16.dp))

        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = AppColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = songTitle ?: status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPlaying) AppColors.Teal else AppColors.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CircleIconButton(onClick = onFavorite, size = 34) {
                    HeartGlyph(
                        size = 15.dp,
                        color = if (favorite) AppColors.FlagRed else AppColors.TextDim,
                        filled = favorite,
                    )
                }
                Spacer(Modifier.width(6.dp))
                CircleIconButton(onClick = onEqualizer, size = 34) {
                    EqGlyph(size = 15.dp, color = AppColors.TextDim)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(onClick = onPrev, size = 38) {
                    PrevGlyph(size = 16.dp)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(AppColors.Teal)
                        .tapAction(onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isPlaying) PauseGlyph(size = 22.dp, color = Color(0xFF03211F))
                    else PlayGlyph(size = 22.dp, color = Color(0xFF03211F))
                }
                Spacer(Modifier.width(10.dp))
                CircleIconButton(onClick = onNext, size = 38) {
                    NextGlyph(size = 16.dp)
                }
                Spacer(Modifier.weight(1f))
                CircleIconButton(
                    onClick = onMute,
                    size = 36,
                    background = if (muted) AppColors.FlagRed.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                ) {
                    VolumeGlyph(
                        size = 15.dp,
                        color = if (muted) AppColors.FlagRed else AppColors.TextDim,
                        waves = if (muted) 0 else 1,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            VolumeSlider(
                value = volume,
                max = maxVolume,
                onChange = onVolume,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        }
    }
}

/** Rounded translucent surface used behind landscape panes. */
@Composable
fun PanelSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.03f)),
    ) {
        content()
    }
}
