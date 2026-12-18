package com.example.onlineradio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** One hour of the forecast strip. */
data class HourlyWeather(
    val time: String,
    val tempC: Double,
    val code: Int,
    val precipProb: Int,
)

/** One day of the 10-day forecast. */
data class DayWeather(
    val date: String,
    val code: Int,
    val maxC: Double,
    val minC: Double,
    val precipProb: Int?,
)

/** Everything the weather screen shows, from the free, key-less Open-Meteo API. */
data class Weather(
    val tempC: Double,
    val feelsC: Double,
    val code: Int,
    val isDay: Boolean,
    val windKph: Double,
    val windDeg: Int,
    val gustKph: Double,
    val humidity: Int,
    val pressureHpa: Double,
    val precipMm: Double,
    val cloudPct: Int,
    val maxC: Double?,
    val minC: Double?,
    val sunrise: String?,
    val sunset: String?,
    val uvIndex: Double?,
    val precipProbToday: Int?,
    val precipSumToday: Double?,
    val hourly: List<HourlyWeather>,
    val daily: List<DayWeather>,
    val updatedAt: Long = System.currentTimeMillis(),
)

object WeatherRepository {

    private const val BAKU_LAT = 40.4093
    private const val BAKU_LON = 49.8671

    private const val ENDPOINT =
        "https://api.open-meteo.com/v1/forecast?latitude=$BAKU_LAT&longitude=$BAKU_LON" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation," +
            "weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
            "&hourly=temperature_2m,weather_code,precipitation_probability" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset," +
            "uv_index_max,precipitation_sum,precipitation_probability_max" +
            "&timezone=auto&forecast_days=10&wind_speed_unit=kmh"

    suspend fun current(): Weather? = fetch()

    private suspend fun fetch(): Weather? = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "RadioAZ/2.2")
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            connection.disconnect()
            parse(text)
        } catch (_: Throwable) {
            null
        }
    }

    private fun parse(text: String): Weather? = try {
        val root = JSONObject(text)
        val cur = root.getJSONObject("current")
        val daily = root.optJSONObject("daily")
        val hourlyJson = root.optJSONObject("hourly")

        fun doubleArray(obj: JSONObject?, key: String): List<Double> {
            val arr = obj?.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                if (arr.isNull(i)) null else arr.optDouble(i)
            }
        }

        fun stringArray(obj: JSONObject?, key: String): List<String> {
            val arr = obj?.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                if (arr.isNull(i)) null else arr.optString(i)
            }
        }

        val times = stringArray(hourlyJson, "time")
        val temps = doubleArray(hourlyJson, "temperature_2m")
        val codes = doubleArray(hourlyJson, "weather_code")
        val probs = doubleArray(hourlyJson, "precipitation_probability")

        // Skip the hours that have already passed, keep the next 12.
        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:00"))
        val start = times.indexOfFirst { it >= nowIso }.let { if (it < 0) 0 else it }
        val hourly = (start until minOf(start + 12, times.size)).mapNotNull { i ->
            val temp = temps.getOrNull(i) ?: return@mapNotNull null
            HourlyWeather(
                time = times[i],
                tempC = temp,
                code = codes.getOrNull(i)?.toInt() ?: 0,
                precipProb = probs.getOrNull(i)?.toInt() ?: 0,
            )
        }

        val dayDates = stringArray(daily, "time")
        val dayCodes = doubleArray(daily, "weather_code")
        val dayMax = doubleArray(daily, "temperature_2m_max")
        val dayMin = doubleArray(daily, "temperature_2m_min")
        val dayProbs = doubleArray(daily, "precipitation_probability_max")
        val dailyList = dayDates.indices.mapNotNull { i ->
            val max = dayMax.getOrNull(i) ?: return@mapNotNull null
            val min = dayMin.getOrNull(i) ?: return@mapNotNull null
            DayWeather(
                date = dayDates[i],
                code = dayCodes.getOrNull(i)?.toInt() ?: 0,
                maxC = max,
                minC = min,
                precipProb = dayProbs.getOrNull(i)?.toInt(),
            )
        }

        Weather(
            tempC = cur.optDouble("temperature_2m", 0.0),
            feelsC = cur.optDouble("apparent_temperature", cur.optDouble("temperature_2m", 0.0)),
            code = cur.optInt("weather_code", 0),
            isDay = cur.optInt("is_day", 1) == 1,
            windKph = cur.optDouble("wind_speed_10m", 0.0),
            windDeg = cur.optInt("wind_direction_10m", 0),
            gustKph = cur.optDouble("wind_gusts_10m", 0.0),
            humidity = cur.optInt("relative_humidity_2m", 0),
            pressureHpa = cur.optDouble("pressure_msl", 0.0),
            precipMm = cur.optDouble("precipitation", 0.0),
            cloudPct = cur.optInt("cloud_cover", 0),
            maxC = doubleArray(daily, "temperature_2m_max").firstOrNull(),
            minC = doubleArray(daily, "temperature_2m_min").firstOrNull(),
            sunrise = stringArray(daily, "sunrise").firstOrNull()?.takeLast(5),
            sunset = stringArray(daily, "sunset").firstOrNull()?.takeLast(5),
            uvIndex = doubleArray(daily, "uv_index_max").firstOrNull(),
            precipProbToday = doubleArray(daily, "precipitation_probability_max").firstOrNull()?.toInt(),
            precipSumToday = doubleArray(daily, "precipitation_sum").firstOrNull(),
            hourly = hourly,
            daily = dailyList,
        )
    } catch (_: Throwable) {
        null
    }

    /** Localized weather-code description (WMO 4677 groups). */
    fun describe(strings: Strings, code: Int): String = when (code) {
        0 -> strings.wmoClear
        1 -> strings.wmoMostlyClear
        2 -> strings.wmoPartly
        3 -> strings.wmoCloudy
        45, 48 -> strings.wmoFog
        51, 53, 55, 56, 57 -> strings.wmoDrizzle
        61, 63, 65, 66, 67, 80, 81, 82 -> strings.wmoRain
        71, 73, 75, 77, 85, 86 -> strings.wmoSnow
        95, 96, 99 -> strings.wmoStorm
        else -> strings.wmoCloudy
    }
}

/** Bytes downloaded by this app since the process started (via TrafficStats baseline). */
object TrafficTracker {

    fun uidRxBytes(): Long = try {
        android.net.TrafficStats.getUidRxBytes(android.os.Process.myUid())
    } catch (_: Throwable) {
        -1L
    }

    fun uidTxBytes(): Long = try {
        android.net.TrafficStats.getUidTxBytes(android.os.Process.myUid())
    } catch (_: Throwable) {
        -1L
    }

    fun format(bytes: Long): String = TrafficStore.format(bytes)
}

/**
 * Persistent traffic counters: per day, per month, per station and all-time.
 * Fed by the players' analytics listeners, read by the data-usage screen.
 */
class TrafficStore private constructor(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("traffic_stats", Context.MODE_PRIVATE)

    private val sessionBaseline: Long = TrafficTracker.uidRxBytes()

    @Synchronized
    fun add(bytes: Long) = add(null, bytes)

    @Synchronized
    fun add(stationId: String?, bytes: Long) {
        if (bytes <= 0) return
        val now = LocalDate.now()
        val dayKey = "d_$now"
        val monthKey = "m_${now.year}_${now.monthValue}"
        val editor = sp.edit()
            .putLong(dayKey, sp.getLong(dayKey, 0L) + bytes)
            .putLong(monthKey, sp.getLong(monthKey, 0L) + bytes)
            .putLong("total", sp.getLong("total", 0L) + bytes)
        val id = stationId ?: "other"
        val perMonth = "s_${id}_${now.year}_${now.monthValue}"
        editor.putLong(perMonth, sp.getLong(perMonth, 0L) + bytes)
        val perAll = "s_${id}_all"
        editor.putLong(perAll, sp.getLong(perAll, 0L) + bytes)
        editor.apply()
    }

    fun today(): Long = sp.getLong("d_" + LocalDate.now(), 0L)

    fun yesterday(): Long = sp.getLong("d_" + LocalDate.now().minusDays(1), 0L)

    /** Sum of the last seven days, today included. */
    fun week(): Long {
        val today = LocalDate.now()
        return (0..6).sumOf { sp.getLong("d_" + today.minusDays(it.toLong()), 0L) }
    }

    fun month(): Long {
        val now = LocalDate.now()
        return sp.getLong("m_${now.year}_${now.monthValue}", 0L)
    }

    fun total(): Long {
        val stored = sp.getLong("total", 0L)
        // Older builds only kept monthly counters: seed the all-time value from them.
        val month = month()
        if (stored >= month) return stored
        sp.edit().putLong("total", month).apply()
        return month
    }

    /** Download since this process started. */
    fun session(): Long {
        val now = TrafficTracker.uidRxBytes()
        if (now <= 0 || sessionBaseline <= 0) return 0L
        return (now - sessionBaseline).coerceAtLeast(0L)
    }

    /** Live download speed in bytes/second from the last [sample] call. */
    fun sampleSpeed(): Long = cachedSpeed

    /** Set by the TV player so its bytes are booked against "tv", not the radio station. */
    @Volatile
    var overrideSource: String? = null

    @Volatile
    private var cachedSpeed: Long = 0L

    @Volatile
    private var lastRaw: Long = -1L

    @Volatile
    private var lastRawAt: Long = 0L

    /**
     * Reads the process-wide byte counter and books the difference under [stationId].
     *
     * Live streams never finish a load event, so per-chunk analytics listeners report
     * nothing useful; polling the system counter is the only reliable source. Any
     * number of callers may sample: each byte delta is consumed exactly once.
     */
    @Synchronized
    fun sample(stationId: String? = null) {
        val now = TrafficTracker.uidRxBytes()
        if (now <= 0) return
        val at = System.currentTimeMillis()
        val previous = lastRaw
        val previousAt = lastRawAt
        lastRaw = now
        lastRawAt = at
        if (previous < 0 || previousAt <= 0) return
        val delta = now - previous
        if (delta <= 0) return
        val elapsed = (at - previousAt).coerceAtLeast(1L)
        // Two samplers (service + UI) may interleave; only trust windows long enough
        // to contain a meaningful amount of streamed audio.
        if (elapsed >= 800L) cachedSpeed = delta * 1000L / elapsed
        add(stationId, delta)
    }

    /** Station ids with the heaviest monthly traffic, already sorted. */
    fun topStations(limit: Int = 4): List<Pair<String, Long>> {
        val now = LocalDate.now()
        val monthPrefix = "s_"
        val monthSuffix = "_${now.year}_${now.monthValue}"
        return sp.all.entries
            .asSequence()
            .filter { it.key.startsWith(monthPrefix) && it.key.endsWith(monthSuffix) }
            .mapNotNull { entry ->
                val id = entry.key.removePrefix(monthPrefix).removeSuffix(monthSuffix)
                val value = (entry.value as? Long) ?: 0L
                if (value > 0) id to value else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .toList()
    }

    fun clear() {
        sp.edit().clear().apply()
    }

    companion object {
        @Volatile
        private var instance: TrafficStore? = null

        fun get(context: Context): TrafficStore =
            instance ?: synchronized(this) {
                instance ?: TrafficStore(context).also { instance = it }
            }

        fun format(bytes: Long): String {
            if (bytes <= 0) return "0 MB"
            val mb = bytes / 1024.0 / 1024.0
            return if (mb < 1000) String.format(java.util.Locale.US, "%.1f MB", mb)
            else String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
        }

        /** Compact speed: KB/s or MB/s. */
        fun formatSpeed(bytesPerSec: Long): String {
            val kb = bytesPerSec / 1024.0
            return if (kb < 1000) String.format(java.util.Locale.US, "%.0f KB/s", kb)
            else String.format(java.util.Locale.US, "%.1f MB/s", kb / 1024.0)
        }
    }
}
