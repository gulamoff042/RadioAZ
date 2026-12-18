package com.example.onlineradio.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.example.onlineradio.Lang
import com.example.onlineradio.NowPlaying
import com.example.onlineradio.PrayerDay
import com.example.onlineradio.PrayerNotifier
import com.example.onlineradio.PrayerRepository
import com.example.onlineradio.TrafficStore
import com.example.onlineradio.Weather
import com.example.onlineradio.WeatherRepository
import kotlin.math.roundToInt
import com.example.onlineradio.Prefs
import com.example.onlineradio.R
import com.example.onlineradio.RadioPlayback
import com.example.onlineradio.Station
import com.example.onlineradio.StationCatalog
import com.example.onlineradio.Strings
import com.example.onlineradio.stationArtwork
import com.example.onlineradio.stringsFor
import com.example.onlineradio.widget.RadioWidget

@Composable
fun RadioAzApp(controller: MediaController?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { Prefs.get(context) }
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var lang by remember { mutableStateOf(prefs.lang) }
    val strings: Strings = remember(lang) { stringsFor(lang) }
    var favorites by remember { mutableStateOf(prefs.favorites()) }
    var tab by remember { mutableIntStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var showEq by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showFavorites by remember { mutableStateOf(false) }
    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }

    var isPlaying by remember(controller) { mutableStateOf(controller?.isPlaying == true) }
    var playbackState by remember(controller) { mutableIntStateOf(controller?.playbackState ?: Player.STATE_IDLE) }
    var currentId by remember(controller) { mutableStateOf(controller?.currentMediaItem?.mediaId) }
    var failed by remember(controller) { mutableStateOf(false) }
    var muted by remember(controller) { mutableStateOf(false) }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }
    var sleepRemaining by remember { mutableIntStateOf(0) }

    DisposableEffect(controller) {
        if (controller == null) return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) failed = false
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentId = mediaItem?.mediaId
                mediaItem?.mediaId?.let { prefs.lastStationId = it }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                failed = true
            }
        }
        controller.addListener(listener)
        if (controller.availableCommands.contains(Player.COMMAND_SET_REPEAT_MODE)) {
            controller.repeatMode = Player.REPEAT_MODE_ALL
        }
        currentId = controller.currentMediaItem?.mediaId
        RadioPlayback.restoreLast(context, controller, prefs)
        currentId = controller.currentMediaItem?.mediaId
        onDispose { controller.removeListener(listener) }
    }

    // Sleep timer: counts down and pauses playback when it reaches zero.
    LaunchedEffect(sleepMinutes, controller) {
        val minutes = sleepMinutes
        if (minutes == null) {
            sleepRemaining = 0
            return@LaunchedEffect
        }
        var left = minutes * 60
        sleepRemaining = left
        while (left > 0) {
            kotlinx.coroutines.delay(1000)
            left -= 1
            sleepRemaining = left
        }
        controller?.pause()
        sleepMinutes = null
        sleepRemaining = 0
    }

    val currentStation = StationCatalog.byId(currentId)

    val status = when {
        failed -> strings.error
        isPlaying -> strings.playing
        playbackState == Player.STATE_BUFFERING -> strings.buffering
        playbackState == Player.STATE_IDLE -> strings.connecting
        else -> strings.paused
    }

    val songTitle by NowPlaying.title.collectAsState()

    var weather by remember { mutableStateOf<Weather?>(null) }
    var weatherLoading by remember { mutableStateOf(false) }
    var weatherTick by remember { mutableIntStateOf(0) }
    var prayer by remember { mutableStateOf<PrayerDay?>(null) }
    var prayerLoading by remember { mutableStateOf(false) }
    var prayerTick by remember { mutableIntStateOf(0) }
    var trafficUsed by remember { mutableStateOf(0L) }
    var trafficMonth by remember { mutableStateOf(0L) }
    var trafficWeek by remember { mutableStateOf(0L) }
    var trafficYesterday by remember { mutableStateOf(0L) }
    var trafficTotal by remember { mutableStateOf(0L) }
    var trafficSession by remember { mutableStateOf(0L) }
    var trafficSpeed by remember { mutableStateOf(0L) }
    var trafficTop by remember { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    var showWeather by remember { mutableStateOf(false) }
    var showPrayer by remember { mutableStateOf(false) }
    var showTraffic by remember { mutableStateOf(false) }
    var countryFilter by remember { mutableStateOf<String?>(null) }
    var tvFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(weatherTick) {
        weatherLoading = true
        weather = WeatherRepository.current()
        weatherLoading = false
        // Refresh every 15 minutes while the app stays open.
        kotlinx.coroutines.delay(15 * 60 * 1000)
        weatherTick += 1
    }
    LaunchedEffect(prayerTick) {
        prayerLoading = true
        prayer = PrayerRepository.current(context)
        prayerLoading = false
        try {
            PrayerNotifier.reschedule(context)
        } catch (_: Throwable) {
            // Notifications will be rescheduled on the next refresh.
        }
        // Prayer times change once a day; refresh every 30 minutes.
        kotlinx.coroutines.delay(30 * 60 * 1000)
        prayerTick += 1
    }
    LaunchedEffect(Unit) {
        while (true) {
            val store = TrafficStore.get(context)
            store.sample(store.overrideSource ?: currentId)
            trafficUsed = store.today()
            trafficMonth = store.month()
            trafficWeek = store.week()
            trafficYesterday = store.yesterday()
            trafficTotal = store.total()
            trafficSession = store.session()
            trafficSpeed = store.sampleSpeed()
            trafficTop = store.topStations(4)
            kotlinx.coroutines.delay(2000)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                if (!tvFullscreen) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        if (tab == 0 && currentStation != null && !landscape) {
                            MiniPlayer(
                                station = currentStation,
                                isPlaying = isPlaying,
                                status = songTitle ?: status,
                                onExpand = { showPlayer = true },
                                onToggle = {
                                    if (isPlaying) controller?.pause() else {
                                        controller?.play()
                                    }
                                },
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        BottomBar(
                            strings = strings,
                            tab = tab,
                            onSelect = {
                                tab = it
                                if (it != 1) tvFullscreen = false
                            },
                        )
                    }
                }
            },
        ) { padding ->
        AppBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
            ) {
                if (!tvFullscreen) {
                    TopBar(
                        strings = strings,
                        lang = lang,
                        onLangChange = {
                            lang = it
                            prefs.lang = it
                        },
                        onEqualizer = { showEq = true },
                        compact = landscape,
                    )
                }
                if (!tvFullscreen && tab != 2 && tab != 3) {
                    InfoStrip(
                        weather = weather,
                        prayer = prayer,
                        trafficToday = trafficUsed,
                        trafficSpeed = trafficSpeed,
                        onWeather = { showWeather = true },
                        onPrayer = { showPrayer = true },
                        onTraffic = { showTraffic = true },
                        strings = strings,
                        compact = landscape,
                    )
                }
                if (tab == 0 && landscape) {
                    Row(modifier = Modifier.weight(1f)) {
                        RadioScreen(
                            strings = strings,
                            stations = StationCatalog.stations,
                            favorites = favorites,
                            currentId = currentId,
                            isPlaying = isPlaying,
                            query = query,
                            onQueryChange = { query = it },
                            showFavorites = showFavorites,
                            onShowFavorites = { showFavorites = it },
                            countryFilter = countryFilter,
                            onCountryFilter = { countryFilter = it },
                            onSelect = { station ->
                                controller?.let { RadioPlayback.play(context, it, station) }
                            },
                            onToggleFavorite = { station ->
                                prefs.toggleFavorite(station.id)
                                favorites = prefs.favorites()
                            },
                            compact = true,
                            modifier = Modifier.weight(0.56f),
                        )
                        NowPlayingPanel(
                            station = currentStation,
                            strings = strings,
                            isPlaying = isPlaying,
                            status = status,
                            songTitle = songTitle,
                            favorite = currentStation?.let { favorites.contains(it.id) } ?: false,
                            volume = volume,
                            maxVolume = maxVolume,
                            muted = muted,
                            onToggle = { if (isPlaying) controller?.pause() else controller?.play() },
                            onNext = { controller?.let { RadioPlayback.next(it) } },
                            onPrev = { controller?.let { RadioPlayback.previous(it) } },
                            onFavorite = {
                                currentStation?.let {
                                    prefs.toggleFavorite(it.id)
                                    favorites = prefs.favorites()
                                }
                            },
                            onMute = {
                                muted = !muted
                                if (muted) {
                                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                                    volume = 0
                                } else {
                                    val restored = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    volume = restored
                                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, restored, 0)
                                }
                            },
                            onVolume = { value ->
                                muted = false
                                volume = value.coerceIn(0, maxVolume)
                                audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                            },
                            onEqualizer = { showEq = true },
                            modifier = Modifier.weight(0.44f),
                        )
                    }
                } else if (tab == 0) {
                    RadioScreen(
                        strings = strings,
                        stations = StationCatalog.stations,
                        favorites = favorites,
                        currentId = currentId,
                        isPlaying = isPlaying,
                        query = query,
                        onQueryChange = { query = it },
                        showFavorites = showFavorites,
                        onShowFavorites = { showFavorites = it },
                        countryFilter = countryFilter,
                        onCountryFilter = { countryFilter = it },
                        onSelect = { station ->
                            controller?.let { RadioPlayback.play(context, it, station) }
                        },
                        onToggleFavorite = { station ->
                            prefs.toggleFavorite(station.id)
                            favorites = prefs.favorites()
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else if (tab == 1) {
                    TvScreen(
                        strings = strings,
                        onBeforePlay = { controller?.pause() },
                        landscape = landscape,
                        fullscreen = tvFullscreen,
                        onFullscreenToggle = { tvFullscreen = !tvFullscreen },
                        modifier = Modifier.weight(1f),
                    )
                } else if (tab == 2) {
                    NavigationScreen(
                        strings = strings,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    EvScreen(
                        strings = strings,
                        visible = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    }

    val stationForPlayer = currentStation ?: StationCatalog.stations.first()

    PlayerScreen(
        station = stationForPlayer,
        strings = strings,
        isPlaying = isPlaying,
        status = status,
        songTitle = songTitle,
        favorite = favorites.contains(stationForPlayer.id),
        volume = volume,
        maxVolume = maxVolume,
        muted = muted,
        sleepMinutes = sleepMinutes,
        sleepRemaining = sleepRemaining,
        visible = showPlayer && currentStation != null,
        onBack = { showPlayer = false },
        onToggle = { if (isPlaying) controller?.pause() else controller?.play() },
        onNext = { controller?.let { RadioPlayback.next(it) } },
        onPrev = { controller?.let { RadioPlayback.previous(it) } },
        onFavorite = {
            prefs.toggleFavorite(stationForPlayer.id)
            favorites = prefs.favorites()
        },
        onMute = {
            muted = !muted
            if (muted) {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                volume = 0
            } else {
                val restored = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                volume = restored
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, restored, 0)
            }
        },
        onVolume = { value ->
            muted = false
            volume = value.coerceIn(0, maxVolume)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
        },
        onSleepTimer = { sleepMinutes = it },
        onAddWidget = {
            RadioWidget.requestPin(context)
        },
        onEqualizer = {
            showPlayer = false
            showEq = true
        },
    )

    EqualizerScreen(
        strings = strings,
        visible = showEq,
        onBack = { showEq = false },
    )

    WeatherScreen(
        strings = strings,
        weather = weather,
        loading = weatherLoading,
        visible = showWeather,
        onRefresh = { weatherTick += 1 },
        onBack = { showWeather = false },
    )

    PrayerScreen(
        strings = strings,
        prayer = prayer,
        loading = prayerLoading,
        visible = showPrayer,
        onRefresh = { prayerTick += 1 },
        onSettingsChanged = { prayerTick += 1 },
        onBack = { showPrayer = false },
    )

    TrafficScreen(
        strings = strings,
        today = trafficUsed,
        yesterday = trafficYesterday,
        week = trafficWeek,
        month = trafficMonth,
        total = trafficTotal,
        session = trafficSession,
        speed = trafficSpeed,
        topStations = trafficTop,
        visible = showTraffic,
        onRefresh = {
            val store = TrafficStore.get(context)
            store.sample(store.overrideSource ?: currentId)
            trafficUsed = store.today()
            trafficYesterday = store.yesterday()
            trafficWeek = store.week()
            trafficMonth = store.month()
            trafficTotal = store.total()
            trafficSession = store.session()
            trafficSpeed = store.sampleSpeed()
            trafficTop = store.topStations(4)
        },
        onClear = {
            TrafficStore.get(context).clear()
            trafficUsed = 0
            trafficYesterday = 0
            trafficWeek = 0
            trafficMonth = 0
            trafficTotal = 0
            trafficSession = 0
            trafficTop = emptyList()
        },
        onBack = { showTraffic = false },
    )

    BackHandler(enabled = showPlayer || showEq || tvFullscreen || showWeather || showTraffic || showPrayer) {
        when {
            showWeather -> showWeather = false
            showTraffic -> showTraffic = false
            showPrayer -> showPrayer = false
            showEq -> showEq = false
            showPlayer -> showPlayer = false
            tvFullscreen -> tvFullscreen = false
        }
    }
}


@Composable
private fun TopBar(
    strings: Strings,
    lang: Lang,
    onLangChange: (Lang) -> Unit,
    onEqualizer: () -> Unit,
    compact: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = if (compact) 4.dp else 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.Teal.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(if (compact) 32.dp else 38.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "Radio.TV",
                style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = AppColors.Text,
            )
            FlagStripe(
                modifier = Modifier
                    .width(56.dp)
                    .padding(top = 3.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = onEqualizer, size = if (compact) 32 else 38) {
            EqGlyph(size = 18.dp, color = AppColors.Text)
        }
        Spacer(Modifier.width(8.dp))
        LanguageSwitcher(current = lang, onChange = onLangChange)
    }
}

@Composable
private fun BottomBar(strings: Strings, tab: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Surface.copy(alpha = 0.95f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BottomItem(
            label = strings.tabRadio,
            selected = tab == 0,
            onClick = { onSelect(0) },
            modifier = Modifier.weight(1f),
        ) { color ->
            RadioGlyph(size = 20.dp, color = color)
        }
        BottomItem(
            label = strings.tabTv,
            selected = tab == 1,
            onClick = { onSelect(1) },
            modifier = Modifier.weight(1f),
        ) { color ->
            TvGlyph(size = 20.dp, color = color)
        }
        BottomItem(
            label = strings.navTab,
            selected = tab == 2,
            onClick = { onSelect(2) },
            modifier = Modifier.weight(1f),
        ) { color ->
            NavGlyph(size = 20.dp, color = color)
        }
        BottomItem(
            label = strings.myEv,
            selected = tab == 3,
            onClick = { onSelect(3) },
            modifier = Modifier.weight(1f),
        ) { color ->
            CarGlyph(size = 20.dp, color = color)
        }
    }
}

@Composable
private fun BottomItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AppColors.Teal.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        icon(if (selected) AppColors.Teal else AppColors.TextDim)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AppColors.Teal else AppColors.TextDim,
            maxLines = 1,
        )
    }
}








@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoStrip(
    weather: Weather?,
    prayer: PrayerDay?,
    trafficToday: Long,
    trafficSpeed: Long,
    onWeather: () -> Unit,
    onPrayer: () -> Unit,
    onTraffic: () -> Unit,
    strings: Strings,
    compact: Boolean = false,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 16.dp else 20.dp)
            .padding(bottom = if (compact) 4.dp else 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        InfoPill(onClick = onWeather, compact = compact) {
            WeatherGlyph(
                code = weather?.code ?: 3,
                size = if (compact) 20.dp else 17.dp,
                color = AppColors.FlagBlue,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = weather?.let { "${it.tempC.roundToInt()}°C" } ?: "—",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = AppColors.Text,
            )
            if (weather != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = WeatherRepository.describe(strings, weather.code),
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                    color = AppColors.TextDim,
                    maxLines = 1,
                )
                weather.maxC?.let { max ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "↑${max.roundToInt()}°",
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                        color = AppColors.FlagRed,
                    )
                }
                weather.minC?.let { min ->
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "↓${min.roundToInt()}°",
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                        color = AppColors.FlagBlue,
                    )
                }
                // Landscape has plenty of width: surface humidity and wind as well.
                if (compact) {
                    Spacer(Modifier.width(12.dp))
                    DropGlyph(size = 15.dp, color = AppColors.FlagBlue)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${weather.humidity}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.Text,
                    )
                    Spacer(Modifier.width(12.dp))
                    WindArrow(deg = weather.windDeg, size = 15.dp, color = AppColors.Teal)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${weather.windKph.roundToInt()} km/h",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.Text,
                    )
                }
            }
        }
        InfoPill(onClick = onPrayer, compact = compact) {
            PrayerGlyph(size = if (compact) 18.dp else 15.dp, color = AppColors.Teal)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (prayer?.ramadanDay != null) strings.ramadan else strings.prayer,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = AppColors.Text,
            )
            if (prayer != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = prayer.timeOf(prayer.nextKey()),
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                    color = AppColors.Teal,
                )
            }
        }
        InfoPill(onClick = onTraffic, compact = compact) {
            DataGlyph(size = if (compact) 17.dp else 15.dp, color = AppColors.Teal)
            Spacer(Modifier.width(6.dp))
            Text(
                text = TrafficStore.format(trafficToday),
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = AppColors.Text,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = TrafficStore.formatSpeed(trafficSpeed),
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                color = AppColors.Teal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InfoPill(
    onClick: (() -> Unit)? = null,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.tapAction(onClick) else Modifier)
            .padding(horizontal = if (compact) 14.dp else 12.dp, vertical = if (compact) 7.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
