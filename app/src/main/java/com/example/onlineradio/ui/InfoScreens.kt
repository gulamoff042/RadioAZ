package com.example.onlineradio.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.onlineradio.StationCatalog
import com.example.onlineradio.Strings
import com.example.onlineradio.TrafficStore
import com.example.onlineradio.PrayerDay
import com.example.onlineradio.PrayerSettings
import com.example.onlineradio.PrayerSettingsStore
import com.example.onlineradio.Weather
import com.example.onlineradio.WeatherRepository
import java.time.LocalDate
import kotlin.math.roundToInt

private val OverlayBrush = Brush.verticalGradient(listOf(Color(0xFF0B2237), Color(0xFF071320), Color(0xFF040C14)))

@Composable
private fun ScreenShell(
    visible: Boolean,
    onBack: () -> Unit,
    title: String,
    subtitle: String,
    onRefresh: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        Box(Modifier.fillMaxSize().background(OverlayBrush)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(onClick = onBack, size = 42) { BackGlyph(size = 20.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = AppColors.Text)
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.TextDim,
                            )
                        }
                    }
                    if (onSettings != null) {
                        CircleIconButton(onClick = onSettings, size = 40) {
                            SettingsGlyph(size = 18.dp, color = AppColors.Teal)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (onRefresh != null) {
                        CircleIconButton(onClick = onRefresh, size = 40) {
                            RefreshGlyph(size = 17.dp, color = AppColors.Teal)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    content()
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun PanelCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: Color = AppColors.Teal, modifier: Modifier = Modifier) {
    PanelCard(modifier) {
        Column {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextDim,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

/* ------------------------------------------------------------------ weather */

@Composable
fun WeatherScreen(
    strings: Strings,
    weather: Weather?,
    loading: Boolean,
    visible: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenShell(
        visible = visible,
        onBack = onBack,
        title = strings.weather,
        subtitle = strings.cityName,
        onRefresh = onRefresh,
    ) {
        val data = weather
        if (data == null) {
            PanelCard(Modifier.fillMaxWidth()) {
                Text(
                    text = if (loading) strings.buffering else strings.noResults,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextDim,
                )
            }
            return@ScreenShell
        }

        PanelCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(code = data.code, size = 62.dp, color = AppColors.FlagBlue)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${data.tempC.roundToInt()}°",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 46.sp),
                        color = AppColors.Text,
                    )
                    Text(
                        text = WeatherRepository.describe(strings, data.code),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.Teal,
                    )
                    Text(
                        text = "${strings.feelsLike} ${data.feelsC.roundToInt()}°",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextDim,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (data.maxC != null && data.minC != null) {
                        Text(
                            text = "↑ ${data.maxC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.FlagRed,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "↓ ${data.minC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.FlagBlue,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.humidity,
                value = "${data.humidity}%",
                accent = AppColors.FlagBlue,
                modifier = Modifier.weight(1f),
            )
            StatTile(label = strings.clouds, value = "${data.cloudPct}%", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PanelCard(Modifier.weight(1f)) {
                Column {
                    Text(
                        text = strings.wind.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextDim,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WindArrow(deg = data.windDeg, size = 16.dp, color = AppColors.Teal)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${data.windKph.roundToInt()} km/h",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AppColors.Teal,
                        )
                    }
                    Text(
                        text = "max ${data.gustKph.roundToInt()} km/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextDim,
                    )
                }
            }
            StatTile(
                label = strings.pressure,
                value = "${data.pressureHpa.roundToInt()} hPa",
                accent = AppColors.Text,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.precipitation,
                value = String.format(java.util.Locale.US, "%.1f mm", data.precipMm),
                accent = AppColors.FlagBlue,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.uvIndex,
                value = data.uvIndex?.let { String.format(java.util.Locale.US, "%.1f", it) } ?: "—",
                accent = AppColors.FlagRed,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.sunrise,
                value = data.sunrise ?: "—",
                accent = AppColors.FlagGreen,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.sunset,
                value = data.sunset ?: "—",
                accent = AppColors.FlagRed,
                modifier = Modifier.weight(1f),
            )
        }

        if (data.precipProbToday != null) {
            Spacer(Modifier.height(10.dp))
            StatTile(
                label = "${strings.precipitation} · ${strings.today}",
                value = "${data.precipProbToday}% · ${String.format(java.util.Locale.US, "%.1f mm", data.precipSumToday ?: 0.0)}",
                accent = AppColors.FlagBlue,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (data.hourly.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.nextHours.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextDim,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                data.hourly.forEach { hour ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = hour.time.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextDim,
                        )
                        Spacer(Modifier.height(6.dp))
                        WeatherGlyph(code = hour.code, size = 22.dp, color = AppColors.FlagBlue)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${hour.tempC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.Text,
                        )
                        Text(
                            text = "${hour.precipProb}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hour.precipProb > 40) AppColors.FlagBlue else AppColors.TextDim,
                        )
                    }
                }
            }
        }

        if (data.daily.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.nextDays.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextDim,
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                data.daily.forEachIndexed { index, day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (index == 0) strings.today else shortDay(day.date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (index == 0) AppColors.Teal else AppColors.Text,
                            modifier = Modifier.width(84.dp),
                        )
                        WeatherGlyph(code = day.code, size = 22.dp, color = AppColors.FlagBlue)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = WeatherRepository.describe(strings, day.code),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextDim,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        day.precipProb?.takeIf { it > 0 }?.let { probability ->
                            Text(
                                text = "$probability%",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.FlagBlue,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = "${day.maxC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.FlagRed,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${day.minC.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.FlagBlue,
                        )
                    }
                }
            }
        }
    }
}

/** "18.12" from an ISO date, with a safe fallback. */
private fun shortDay(iso: String): String = try {
    val date = LocalDate.parse(iso)
    "%02d.%02d".format(date.dayOfMonth, date.monthValue)
} catch (_: Throwable) {
    iso.takeLast(5)
}

/* ------------------------------------------------------------------- prayer */

@Composable
fun PrayerScreen(
    strings: Strings,
    prayer: PrayerDay?,
    loading: Boolean,
    visible: Boolean,
    onRefresh: () -> Unit,
    onSettingsChanged: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val store = remember { PrayerSettingsStore.get(context) }
    var settings by remember { mutableStateOf(store.load()) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) settings = store.load() else showSettings = false
    }
    BackHandler(enabled = visible && showSettings) { showSettings = false }

    fun apply(newSettings: PrayerSettings) {
        settings = newSettings
        store.save(newSettings)
        onSettingsChanged()
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            apply(store.load().copy(useLocation = true))
        }
    }

    val subtitle = if (showSettings) {
        strings.prayerCalcSub
    } else if (prayer?.usedLocation == true) {
        prayer.place ?: strings.navMyPosition
    } else {
        strings.cityName
    }

    ScreenShell(
        visible = visible,
        onBack = onBack,
        title = if (showSettings) strings.prayerSettings else strings.prayer,
        subtitle = subtitle,
        onRefresh = if (showSettings) null else onRefresh,
        onSettings = { showSettings = !showSettings },
    ) {
        if (showSettings) {
            PrayerSettingsPanel(
                strings = strings,
                settings = settings,
                onApply = { apply(it) },
                onReset = { apply(store.reset()) },
                onUseLocationChange = { enabled ->
                    if (!enabled) {
                        apply(settings.copy(useLocation = false))
                    } else {
                        val fine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) {
                            apply(settings.copy(useLocation = true))
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        }
                    }
                },
            )
            return@ScreenShell
        }

        val data = prayer
        if (data == null) {
            PanelCard(Modifier.fillMaxWidth()) {
                Text(
                    text = if (loading) strings.buffering else strings.prayerUnavailable,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextDim,
                )
            }
            return@ScreenShell
        }

        val nextKey = data.nextKey()

        PanelCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrayerGlyph(size = 52.dp, color = AppColors.Teal)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    val ramadanText = when {
                        data.ramadanDay != null -> strings.ramadanDayNumber(data.ramadanDay)
                        data.daysToRamadan != null -> strings.daysUntilRamadan(data.daysToRamadan)
                        else -> strings.ramadan
                    }
                    Text(
                        text = ramadanText,
                        style = MaterialTheme.typography.titleLarge,
                        color = AppColors.Teal,
                    )
                    Spacer(Modifier.height(4.dp))
                    val detail = when {
                        data.ramadanDay != null ->
                            "${strings.suhoor} ${data.imsak} · ${strings.iftar} ${data.maghrib}"
                        data.ramadanStart != null ->
                            "${strings.ramadan}: ${shortDay(data.ramadanStart)}"
                        else -> ""
                    }
                    if (detail.isNotEmpty()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextDim,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.nextPrayer,
                value = prayerName(strings, nextKey),
                accent = AppColors.Teal,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.time,
                value = data.timeOf(nextKey),
                accent = AppColors.FlagBlue,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            data.ordered.forEach { (key, time) ->
                val isNext = key == nextKey
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isNext) AppColors.Teal.copy(alpha = 0.14f)
                            else Color.White.copy(alpha = 0.04f),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = prayerName(strings, key),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isNext) AppColors.Teal else AppColors.Text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = time,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isNext) AppColors.Teal else AppColors.Text,
                    )
                }
            }
        }
    }
}

private fun prayerName(strings: Strings, key: String): String = when (key) {
    "imsak" -> strings.imsak
    "fajr" -> strings.fajr
    "sunrise" -> strings.sunrise
    "dhuhr" -> strings.dhuhr
    "asr" -> strings.asr
    "maghrib" -> strings.maghrib
    "isha" -> strings.isha
    else -> key
}

@Composable
private fun PrayerSettingsPanel(
    strings: Strings,
    settings: PrayerSettings,
    onApply: (PrayerSettings) -> Unit,
    onReset: () -> Unit,
    onUseLocationChange: (Boolean) -> Unit,
) {
    PanelCard(Modifier.fillMaxWidth()) {
        SwitchRow(
            label = strings.useLocation,
            checked = settings.useLocation,
            hint = strings.useLocationHint,
            onChange = onUseLocationChange,
        )
    }
    Spacer(Modifier.height(14.dp))

    Text(
        text = strings.calculationMethod.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.TextDim,
    )
    Spacer(Modifier.height(6.dp))
    PanelCard(Modifier.fillMaxWidth()) {
        Column {
            PrayerSettings.METHODS.forEach { id ->
                val label = when (id) {
                    PrayerSettings.METHOD_AUTO -> strings.methodAuto
                    PrayerSettings.METHOD_CUSTOM -> strings.methodCustom
                    else -> PrayerSettings.methodName(id) ?: id.toString()
                }
                ChoiceRow(
                    text = label,
                    selected = settings.method == id,
                    onClick = { onApply(settings.copy(method = id)) },
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(
        text = strings.asrConvention.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.TextDim,
    )
    Spacer(Modifier.height(6.dp))
    PanelCard(Modifier.fillMaxWidth()) {
        Column {
            ChoiceRow(
                text = strings.asrStandard,
                selected = settings.school == 0,
                onClick = { onApply(settings.copy(school = 0)) },
            )
            ChoiceRow(
                text = strings.asrHanafi,
                selected = settings.school == 1,
                onClick = { onApply(settings.copy(school = 1)) },
            )
        }
    }

    if (settings.isCustom) {
        Spacer(Modifier.height(14.dp))
        PanelCard(Modifier.fillMaxWidth()) {
            Column {
                StepperRow(
                    label = strings.fajrAngle,
                    value = formatAngle(settings.fajrAngle),
                    onDecrement = { onApply(settings.copy(fajrAngle = (settings.fajrAngle - 0.5f).coerceAtLeast(10f))) },
                    onIncrement = { onApply(settings.copy(fajrAngle = (settings.fajrAngle + 0.5f).coerceAtMost(25f))) },
                )
                Spacer(Modifier.height(4.dp))
                StepperRow(
                    label = strings.ishaAngle,
                    value = formatAngle(settings.ishaAngle),
                    onDecrement = { onApply(settings.copy(ishaAngle = (settings.ishaAngle - 0.5f).coerceAtLeast(10f))) },
                    onIncrement = { onApply(settings.copy(ishaAngle = (settings.ishaAngle + 0.5f).coerceAtMost(25f))) },
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(
        text = strings.manualAdjustments.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.TextDim,
    )
    Spacer(Modifier.height(6.dp))
    PanelCard(Modifier.fillMaxWidth()) {
        Column {
            if (!settings.hasAdjustments) {
                Text(
                    text = strings.noAdjustments,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                )
                Spacer(Modifier.height(6.dp))
            }
            val labels = listOf(
                strings.fajr,
                strings.sunrise,
                strings.dhuhr,
                strings.asr,
                strings.maghrib,
                strings.isha,
            )
            labels.forEachIndexed { index, label ->
                StepperRow(
                    label = label,
                    value = "${formatSigned(settings.offset(index))} ${strings.minutesShort}",
                    onDecrement = {
                        onApply(settings.withOffset(index, (settings.offset(index) - 1).coerceAtLeast(-30)))
                    },
                    onIncrement = {
                        onApply(settings.withOffset(index, (settings.offset(index) + 1).coerceAtMost(30)))
                    },
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    PanelCard(Modifier.fillMaxWidth()) {
        Column {
            StepperRow(
                label = strings.imsakBeforeFajr,
                value = "${settings.imsakBeforeFajr} ${strings.minutesShort}",
                onDecrement = { onApply(settings.copy(imsakBeforeFajr = (settings.imsakBeforeFajr - 1).coerceAtLeast(0))) },
                onIncrement = { onApply(settings.copy(imsakBeforeFajr = (settings.imsakBeforeFajr + 1).coerceAtMost(60))) },
            )
            Spacer(Modifier.height(4.dp))
            StepperRow(
                label = strings.ishaInterval,
                value = if (settings.ishaInterval == 0) strings.ishaByAngle
                else "${settings.ishaInterval} ${strings.minutesShort}",
                onDecrement = { onApply(settings.copy(ishaInterval = (settings.ishaInterval - 1).coerceAtLeast(0))) },
                onIncrement = { onApply(settings.copy(ishaInterval = if (settings.ishaInterval == 0) 60 else (settings.ishaInterval + 1).coerceAtMost(180))) },
            )
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(
        text = strings.notifications.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppColors.TextDim,
    )
    Spacer(Modifier.height(6.dp))
    PanelCard(Modifier.fillMaxWidth()) {
        Column {
            SwitchRow(
                label = strings.prayerNotifications,
                checked = settings.notifyPrayers,
                hint = strings.prayerNotificationsHint,
                onChange = { onApply(settings.copy(notifyPrayers = it)) },
            )
            SwitchRow(
                label = strings.ramadanNotifications,
                checked = settings.notifyRamadan,
                onChange = { onApply(settings.copy(notifyRamadan = it)) },
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .tapAction { onReset() }
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = strings.resetDefaults,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.FlagRed,
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    hint: String? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.Text,
            )
            if (hint != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) AppColors.Teal.copy(alpha = 0.14f) else Color.Transparent)
            .tapAction(onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) AppColors.Teal else AppColors.Text,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.Teal,
            )
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Text,
            modifier = Modifier.weight(1f),
            maxLines = 2,
        )
        CircleIconButton(onClick = onDecrement, size = 34) {
            Text(text = "−", style = MaterialTheme.typography.titleMedium, color = AppColors.Text)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Teal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(96.dp),
        )
        CircleIconButton(onClick = onIncrement, size = 34) {
            Text(text = "+", style = MaterialTheme.typography.titleMedium, color = AppColors.Text)
        }
    }
}

private fun formatSigned(minutes: Int): String = if (minutes > 0) "+$minutes" else minutes.toString()

private fun formatAngle(angle: Float): String =
    if (angle % 1f == 0f) "${angle.toInt()}°" else String.format(java.util.Locale.US, "%.1f°", angle)

/* ------------------------------------------------------------------- traffic */

@Composable
fun TrafficScreen(
    strings: Strings,
    today: Long,
    yesterday: Long,
    week: Long,
    month: Long,
    total: Long,
    session: Long,
    speed: Long,
    topStations: List<Pair<String, Long>>,
    visible: Boolean,
    onRefresh: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenShell(
        visible = visible,
        onBack = onBack,
        title = strings.dataUsage,
        subtitle = "",
        onRefresh = onRefresh,
    ) {
        PanelCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = strings.today.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextDim,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = TrafficStore.format(today),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                        color = AppColors.Text,
                    )
                    Spacer(Modifier.width(12.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppColors.Teal.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DataGlyph(size = 13.dp, color = AppColors.Teal)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = TrafficStore.formatSpeed(speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = AppColors.Teal,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${strings.live} · ${strings.traffic}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.yesterday,
                value = TrafficStore.format(yesterday),
                modifier = Modifier.weight(1f),
            )
            StatTile(label = strings.week, value = TrafficStore.format(week), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.month,
                value = TrafficStore.format(month),
                accent = AppColors.FlagBlue,
                modifier = Modifier.weight(1f),
            )
            StatTile(label = strings.total, value = TrafficStore.format(total), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                label = strings.session,
                value = TrafficStore.format(session),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = strings.speed,
                value = TrafficStore.formatSpeed(speed),
                accent = AppColors.FlagBlue,
                modifier = Modifier.weight(1f),
            )
        }

        if (topStations.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.byStation.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextDim,
            )
            Spacer(Modifier.height(8.dp))
            val max = topStations.maxOf { it.second }.coerceAtLeast(1L)
            topStations.forEach { (id, bytes) ->
                val name = StationCatalog.byId(id)?.name ?: strings.tabTv
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Text,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        Text(
                            text = TrafficStore.format(bytes),
                            style = MaterialTheme.typography.labelLarge,
                            color = AppColors.TextDim,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(bytes.toFloat() / max)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(AppColors.Teal, AppColors.FlagBlue)),
                                ),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = strings.clearStats,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.FlagRed,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, AppColors.FlagRed.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 9.dp)
                .tapAction(onClear),
        )
    }
}
