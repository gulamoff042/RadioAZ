package com.example.onlineradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onlineradio.Station
import com.example.onlineradio.StationCountries
import com.example.onlineradio.Strings

@Composable
fun RadioScreen(
    strings: Strings,
    stations: List<Station>,
    favorites: Set<String>,
    currentId: String?,
    isPlaying: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    showFavorites: Boolean,
    onShowFavorites: (Boolean) -> Unit,
    onSelect: (Station) -> Unit,
    onToggleFavorite: (Station) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    countryFilter: String? = null,
    onCountryFilter: (String?) -> Unit = {},
) {
    val visible = remember(stations, query, showFavorites, favorites, countryFilter) {
        stations
            .filter { !showFavorites || favorites.contains(it.id) }
            .filter { countryFilter == null || it.country == countryFilter }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true) }
    }
    val sidePadding = if (compact) 14.dp else 20.dp

    Box(modifier.fillMaxSize()) {
        if (isPlaying && !compact) {
            SpectrumVisualizer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(130.dp),
                barCount = 40,
                alpha = 0.34f,
            )
        }
        Column(Modifier.fillMaxSize()) {
        if (!compact) {
            StationHeader(strings = strings, total = stations.size, favoriteCount = favorites.size)
        }

        SearchField(
            value = query,
            onValueChange = onQueryChange,
            hint = strings.searchStations,
            compact = compact,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sidePadding)
                .padding(top = if (compact) 0.dp else 4.dp),
        )

        if (compact) {
            // Landscape is short on height: filters share one scrollable row.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sidePadding)
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillTab(
                    text = strings.all,
                    selected = !showFavorites,
                    onClick = { onShowFavorites(false) },
                )
                PillTab(
                    text = strings.favorites,
                    selected = showFavorites,
                    onClick = { onShowFavorites(true) },
                )
                CountryPills(
                    strings = strings,
                    countryFilter = countryFilter,
                    onCountryFilter = onCountryFilter,
                )
                Text(
                    text = strings.stations(visible.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sidePadding)
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PillTab(
                    text = strings.all,
                    selected = !showFavorites,
                    onClick = { onShowFavorites(false) },
                )
                PillTab(
                    text = strings.favorites,
                    selected = showFavorites,
                    onClick = { onShowFavorites(true) },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = strings.stations(visible.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }

            // Country filter: tap a country to narrow the list, tap it again to clear.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sidePadding)
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CountryPills(
                    strings = strings,
                    countryFilter = countryFilter,
                    onCountryFilter = onCountryFilter,
                )
            }
        }

        if (visible.isEmpty()) {
            EmptyState(
                text = if (showFavorites && query.isBlank()) strings.emptyFavorites else strings.noResults,
                modifier = Modifier.weight(1f),
            )
        } else if (compact) {
            LazyColumn(
                state = rememberLazyListState(),
                contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(visible, key = { it.id }) { station ->
                    StationRow(
                        station = station,
                        favorite = favorites.contains(station.id),
                        active = station.id == currentId,
                        isPlaying = isPlaying && station.id == currentId,
                        onClick = { onSelect(station) },
                        onToggleFavorite = { onToggleFavorite(station) },
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = rememberLazyGridState(),
                contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 16.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                gridItems(visible, key = { it.id }) { station ->
                    StationCard(
                        station = station,
                        favorite = favorites.contains(station.id),
                        active = station.id == currentId,
                        isPlaying = isPlaying && station.id == currentId,
                        onClick = { onSelect(station) },
                        onToggleFavorite = { onToggleFavorite(station) },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun RowScope.CountryPills(
    strings: Strings,
    countryFilter: String?,
    onCountryFilter: (String?) -> Unit,
) {
    CountryPill(
        text = strings.countryAz,
        selected = countryFilter == StationCountries.AZ,
        onClick = {
            onCountryFilter(if (countryFilter == StationCountries.AZ) null else StationCountries.AZ)
        },
    )
    CountryPill(
        text = strings.countryTr,
        selected = countryFilter == StationCountries.TR,
        onClick = {
            onCountryFilter(if (countryFilter == StationCountries.TR) null else StationCountries.TR)
        },
    )
    CountryPill(
        text = strings.countryRu,
        selected = countryFilter == StationCountries.RU,
        onClick = {
            onCountryFilter(if (countryFilter == StationCountries.RU) null else StationCountries.RU)
        },
    )
    if (countryFilter != null) {
        CountryPill(
            text = strings.all,
            selected = false,
            onClick = { onCountryFilter(null) },
        )
    }
}

@Composable
private fun CountryPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AppColors.Teal.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (selected) AppColors.Teal.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(50),
            )
            .tapAction(onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) AppColors.Teal else AppColors.TextDim,
            maxLines = 1,
        )
    }
}

@Composable
private fun StationHeader(strings: Strings, total: Int, favoriteCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10365A).copy(alpha = 0.85f), Color.Transparent),
                ),
            )
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 18.dp),
    ) {
        Column {
            Text(
                text = strings.radioTitle,
                style = MaterialTheme.typography.displaySmall,
                color = AppColors.Text,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.radioSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextDim,
            )
        }
    }
}

/** One-line station entry used in landscape, where vertical space is limited. */
@Composable
private fun StationRow(
    station: Station,
    favorite: Boolean,
    active: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.Card.copy(alpha = if (active) 0.95f else 0.55f))
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) AppColors.Teal.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(16.dp),
            )
            .tapAction(onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArtwork(
            station = station,
            modifier = Modifier.size(50.dp),
            corner = 12,
            logoFraction = 0.86f,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (active) AppColors.Teal else AppColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = station.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) {
            if (isPlaying) {
                PlayingBars(color = AppColors.Teal, barWidth = 2.5.dp, height = 12.dp)
            } else {
                PauseGlyph(size = 11.dp, color = AppColors.Teal)
            }
            Spacer(Modifier.width(8.dp))
        }
        FavoriteButton(favorite = favorite, onClick = onToggleFavorite, size = 30)
    }
}

@Composable
private fun StationCard(
    station: Station,
    favorite: Boolean,
    active: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card.copy(alpha = if (active) 0.95f else 0.7f))
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) AppColors.Teal.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(20.dp),
            )
            .tapAction(onClick)
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.55f),
        ) {
            StationArtwork(
                station = station,
                modifier = Modifier.fillMaxSize(),
                corner = 14,
            )
            FavoriteButton(
                favorite = favorite,
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            )
            if (active) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE60A1A28))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPlaying) {
                        PlayingBars(
                            color = AppColors.Teal,
                            barWidth = 2.5.dp,
                            height = 11.dp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = AppColors.Teal,
                        )
                    } else {
                        PauseGlyph(size = 10.dp, color = AppColors.Teal)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = station.name,
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = station.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
fun MiniPlayer(
    station: Station,
    isPlaying: Boolean,
    status: String,
    onExpand: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AppColors.CardHigh.copy(alpha = 0.97f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .tapAction(onExpand)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArtwork(
            station = station,
            modifier = Modifier.size(46.dp),
            corner = 12,
            logoFraction = 0.86f,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPlaying) {
                    PlayingBars(color = AppColors.Teal, barWidth = 2.dp, height = 9.dp)
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        CircleIconButton(
            onClick = onToggle,
            size = 44,
            background = AppColors.Teal,
        ) {
            if (isPlaying) PauseGlyph(size = 18.dp, color = Color(0xFF03211F))
            else PlayGlyph(size = 18.dp, color = Color(0xFF03211F))
        }
    }
}

