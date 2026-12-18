package com.example.onlineradio.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onlineradio.Lang
import com.example.onlineradio.Station
import kotlin.math.abs

private val MonogramColors = listOf(
    Color(0xFF1565C0), Color(0xFF00897B), Color(0xFF6A1B9A), Color(0xFFAD1457),
    Color(0xFF2E7D32), Color(0xFFEF6C00), Color(0xFF00838F), Color(0xFF4527A0),
)

fun accentFor(id: String): Color = MonogramColors[abs(id.hashCode()) % MonogramColors.size]

/** Clickable without the ripple: the UI relies on press-state animations instead. */
@Composable
fun Modifier.tapAction(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** Deep navy gradient used behind every screen. */
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1C2E), AppColors.Ink, Color(0xFF050D16)),
                ),
            ),
    ) {
        content()
    }
}

/** Thin Azerbaijani flag accent used in headers. */
@Composable
fun FlagStripe(modifier: Modifier = Modifier) {
    Row(modifier.height(3.dp).clip(RoundedCornerShape(2.dp))) {
        Box(Modifier.weight(1f).fillMaxSize().background(AppColors.FlagBlue))
        Box(Modifier.weight(1f).fillMaxSize().background(AppColors.FlagRed))
        Box(Modifier.weight(1f).fillMaxSize().background(AppColors.FlagGreen))
    }
}

@Composable
fun LanguageSwitcher(
    current: Lang,
    onChange: (Lang) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
    ) {
        Lang.entries.forEach { lang ->
            val selected = lang == current
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) AppColors.Teal else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        onChange(lang)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = lang.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) Color(0xFF03211F) else AppColors.TextDim,
                )
            }
        }
    }
}

fun monogram(name: String): String {
    val words = name.replace("FM", " ").replace("Radio", " ", ignoreCase = true)
        .split(' ', '-', '_')
        .filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> name.take(2).uppercase()
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/** White "logo plate" keeps every station artwork readable on the dark UI. */
@Composable
fun StationArtwork(
    station: Station,
    modifier: Modifier = Modifier,
    corner: Int = 18,
    logoFraction: Float = 0.74f,
    showMonogram: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(Color(0xFFF7FAFC)),
        contentAlignment = Alignment.Center,
    ) {
        if (station.logo != null) {
            Image(
                painter = painterResource(station.logo),
                contentDescription = station.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(logoFraction)
                    .aspectRatio(1.6f),
            )
        } else if (showMonogram) {
            val accent = accentFor(station.id)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.14f), accent.copy(alpha = 0.02f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = monogram(station.name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                    ),
                    color = accent,
                )
            }
        }
    }
}

@Composable
fun FavoriteButton(
    favorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 30,
) {
    val scale by animateFloatAsState(if (favorite) 1.08f else 1f, tween(160), label = "fav")
    val color by animateColorAsState(if (favorite) AppColors.FlagRed else Color(0xFF5A7186), tween(160), label = "favColor")
    Box(
        modifier = modifier
            .size(size.dp)
            .scale(scale)
            .tapAction(onClick),
        contentAlignment = Alignment.Center,
    ) {
        HeartGlyph(size = (size * 0.92f).dp, color = color, filled = favorite)
    }
}

@Composable
fun PillTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) Color.Transparent else Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(50),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color(0xFF0A1A2A) else AppColors.Text,
        )
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onFocusChange: (Boolean) -> Unit = {},
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchGlyph(size = 18.dp, color = AppColors.TextDim)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextDim)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = AppColors.Text, fontSize = 15.sp),
                cursorBrush = SolidColor(AppColors.Teal),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChange(it.isFocused) },
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyph(size = 12.dp, color = AppColors.TextDim)
            }
        }
    }
}

@Composable
fun CircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 44,
    background: Color = Color.White.copy(alpha = 0.07f),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextDim,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.TextDim,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
