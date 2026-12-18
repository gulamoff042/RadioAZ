package com.example.onlineradio.ui

import android.net.Uri
import android.view.ViewGroup
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.onlineradio.Prefs
import com.example.onlineradio.TrafficStore
import com.example.onlineradio.Strings
import com.example.onlineradio.TvCatalog
import com.example.onlineradio.TvControls
import com.example.onlineradio.TvChannel
import com.example.onlineradio.TvPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun TvScreen(
    strings: Strings,
    onBeforePlay: () -> Unit,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
    fullscreen: Boolean = false,
    onFullscreenToggle: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { Prefs.get(context) }

    var customPlaylists by remember { mutableStateOf(prefs.customPlaylists()) }
    val playlists = remember(customPlaylists) { TvCatalog.builtIn + customPlaylists }

    var selected by remember {
        mutableStateOf(
            playlists.firstOrNull { it.id == prefs.lastPlaylistUrl || it.url == prefs.lastPlaylistUrl }
                ?: playlists.first(),
        )
    }
    var channels by remember { mutableStateOf<List<TvChannel>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var current by remember { mutableStateOf<TvChannel?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf(false) }

    val exo = remember {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true,
            )
            .build()
    }
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) playbackError = false
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackError = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) playbackError = false
            }
        }
        val analytics = object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onLoadCompleted(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                loadEventInfo: androidx.media3.exoplayer.source.LoadEventInfo,
                mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData,
            ) {
                // Live IPTV streams never complete a load; the app-wide sampler books
                // their bytes against "tv" via TrafficStore.overrideSource.
            }
        }
        TrafficStore.get(context).overrideSource = "tv"
        exo.addListener(listener)
        exo.addAnalyticsListener(analytics)
        onDispose {
            TrafficStore.get(context).overrideSource = null
            TvControls.clear()
            exo.removeListener(listener)
            exo.removeAnalyticsListener(analytics)
            playerView?.player = null
            exo.release()
        }
    }

    LaunchedEffect(selected.id) {
        query = ""
        prefs.lastPlaylistUrl = selected.id
        val bundled = selected.channels
        if (bundled != null) {
            loading = false
            failed = false
            channels = bundled
            return@LaunchedEffect
        }
        loading = true
        failed = false
        channels = emptyList()
        val result = if (selected.url.startsWith("asset://")) {
            runCatching { parseM3u(readAsset(context, selected.url.removePrefix("asset://"))) }
        } else {
            runCatching { loadPlaylist(selected.url) }
        }
        channels = result.getOrDefault(emptyList())
        failed = result.isFailure || channels.isEmpty()
        loading = false
    }

    val filtered = remember(channels, query) {
        if (query.isBlank()) channels else channels.filter { it.name.contains(query, ignoreCase = true) }
    }

    fun playChannel(channel: TvChannel) {
        onBeforePlay()
        playbackError = false
        current = channel
        exo.setMediaItem(MediaItem.fromUri(Uri.parse(channel.url)))
        exo.prepare()
        exo.play()
    }

    fun switchChannel(delta: Int) {
        val list = filtered
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.url == current?.url }
        val next = if (index < 0) {
            if (delta > 0) 0 else list.lastIndex
        } else {
            (index + delta + list.size) % list.size
        }
        playChannel(list[next])
    }

    SideEffect {
        TvControls.active = true
        TvControls.onNext = { switchChannel(1) }
        TvControls.onPrev = { switchChannel(-1) }
        TvControls.onToggle = { if (exo.isPlaying) exo.pause() else exo.play() }
    }

    val video: @Composable (Modifier) -> Unit = { videoModifier ->
        Box(
            modifier = videoModifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
                .then(if (landscape) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f)),
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        player = exo
                        playerView = this
                    }
                },
                update = { it.player = exo },
                modifier = Modifier
                    .fillMaxSize()
                    .tapAction {
                        if (exo.isPlaying) exo.pause()
                        else if (exo.playbackState != Player.STATE_IDLE) exo.play()
                    },
            )

            if (current == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    TvGlyph(size = 40.dp, color = Color.White.copy(alpha = 0.35f))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.chooseChannel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = current?.name ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .tapAction { exo.play() },
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayGlyph(size = 26.dp, color = Color.White)
                    }
                }
                if (playbackError) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AppColors.Danger),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = strings.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .tapAction { onFullscreenToggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (fullscreen) CloseGlyph(size = 16.dp, color = Color.White)
                    else FullscreenGlyph(size = 16.dp, color = Color.White)
                }
            }
        }
    }

    val playlistChip: @Composable (TvPlaylist) -> Unit = { playlist ->
        val active = playlist.id == selected.id
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) AppColors.Teal else Color.White.copy(alpha = 0.05f))
                .border(
                    1.dp,
                    if (active) Color.Transparent else Color.White.copy(alpha = 0.08f),
                    RoundedCornerShape(50),
                )
                .tapAction { selected = playlist }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (playlist.id == "movies") strings.movies else playlist.name,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) Color(0xFF03211F) else AppColors.Text,
            )
            if (!playlist.builtIn) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.12f))
                        .tapAction {
                            prefs.removePlaylist(playlist)
                            customPlaylists = prefs.customPlaylists()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyph(size = 10.dp, color = if (active) Color(0xFF03211F) else AppColors.TextDim)
                }
            }
        }
    }

    val channelsPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(paneModifier) {
            if (landscape) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playlists, key = { it.id }) { playlist -> playlistChip(playlist) }
                }
            } else {
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    playlists.forEach { playlist -> playlistChip(playlist) }
                }
            }

            Spacer(Modifier.height(if (landscape) 8.dp else 10.dp))

            SearchField(
                value = query,
                onValueChange = { query = it },
                hint = strings.searchChannels,
                compact = landscape,
                onFocusChange = { TvControls.searchFocused = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (landscape) 0.dp else 16.dp),
            )

            if (!landscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel(strings.channels)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = when {
                            loading -> strings.buffering
                            failed -> strings.error
                            else -> strings.channels(filtered.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (failed) AppColors.Danger else AppColors.TextDim,
                    )
                }
            }

            when {
                loading || failed || filtered.isEmpty() -> {
                    EmptyState(
                        text = when {
                            loading -> strings.buffering
                            failed -> strings.error
                            else -> strings.noResults
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                else -> {
                    LazyColumn(
                        state = rememberLazyListState(),
                        contentPadding = PaddingValues(
                            start = if (landscape) 0.dp else 12.dp,
                            end = if (landscape) 0.dp else 12.dp,
                            bottom = 24.dp,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        itemsIndexed(filtered) { index, channel ->
                            val active = current?.url == channel.url
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) AppColors.Teal.copy(alpha = 0.12f) else Color.Transparent)
                                    .tapAction { playChannel(channel) }

                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "%02d".format(index + 1),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (active) AppColors.Teal else AppColors.TextDim,
                                    modifier = Modifier.width(30.dp),
                                )
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) AppColors.Teal else AppColors.Text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                if (active) {
                                    if (isPlaying) {
                                        PlayingBars(color = AppColors.Teal, barWidth = 2.5.dp, height = 12.dp)
                                    } else {
                                        PlayGlyph(size = 12.dp, color = AppColors.Teal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (fullscreen) {
        video(Modifier.fillMaxSize())
    } else {
        Column(modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.tvTitle,
                    style = if (landscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
                    color = AppColors.Text,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppColors.Teal.copy(alpha = 0.14f))
                        .border(1.dp, AppColors.Teal.copy(alpha = 0.35f), CircleShape)
                        .tapAction { showAddDialog = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", style = MaterialTheme.typography.titleLarge, color = AppColors.Teal)
                }
            }

            if (landscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(Modifier.weight(1.5f)) {
                        video(Modifier.fillMaxSize())
                    }
                    channelsPane(Modifier.weight(1f))
                }
            } else {
                video(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(16.dp))
                channelsPane(Modifier.weight(1f))
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showAddDialog) {
        AddPlaylistDialog(
            strings = strings,
            onDismiss = { showAddDialog = false },
            onSave = { name, url ->
                prefs.addPlaylist(name, url)
                customPlaylists = prefs.customPlaylists()
                showAddDialog = false
                selected = prefs.customPlaylists().firstOrNull { it.url == url } ?: selected
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPlaylistDialog(
    strings: Strings,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val valid = url.startsWith("http", ignoreCase = true) && url.length > 10

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = { Text(strings.addPlaylist, color = AppColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.playlistName) },
                    singleLine = true,
                    colors = dialogFieldColors(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(strings.playlistUrl) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    colors = dialogFieldColors(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onSave(name.ifBlank { strings.addPlaylist }, url.trim()) },
            ) {
                Text(strings.save, color = if (valid) AppColors.Teal else AppColors.TextDim)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = AppColors.TextDim)
            }
        },
    )
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppColors.Text,
    unfocusedTextColor = AppColors.Text,
    focusedBorderColor = AppColors.Teal,
    unfocusedBorderColor = AppColors.Stroke,
    focusedLabelColor = AppColors.Teal,
    unfocusedLabelColor = AppColors.TextDim,
    cursorColor = AppColors.Teal,
)

private suspend fun loadPlaylist(url: String): List<TvChannel> = withContext(Dispatchers.IO) {    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "RadioAZ/1.5 (Android)")
        instanceFollowRedirects = true
    }
    try {
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.let(::parseM3u)
    } finally {
        connection.disconnect()
    }
}

private fun parseM3u(text: String): List<TvChannel> {    val result = ArrayList<TvChannel>()
    var pendingName: String? = null
    text.lineSequence().forEach { rawLine ->
        val line = rawLine.trim().removePrefix("\uFEFF")
        when {
            line.isEmpty() -> Unit
            line.startsWith("#EXTINF", ignoreCase = true) -> {
                val raw = line.substringAfterLast(',', "").trim()
                pendingName = raw
                    .replace(Regex("\\s*\\[[^\\]]*]"), "")
                    .replace(Regex("\\s*[ⓈⓎⒼ]"), "")
                    .trim()
                    .ifBlank { "Channel" }
            }

            line.startsWith("#") -> Unit
            else -> {
                val name = pendingName
                if (name != null) {
                    result.add(TvChannel(name, line))
                    pendingName = null
                }
            }
        }
    }
    return result
}





private fun readAsset(context: Context, name: String): String =
    context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }



