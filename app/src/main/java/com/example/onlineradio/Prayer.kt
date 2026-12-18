package com.example.onlineradio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

/** Prayer times for one day plus Hijri (Ramadan) information. */
data class PrayerDay(
    val fajr: String,
    val imsak: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val ramadanDay: Int?,
    val daysToRamadan: Int?,
    val ramadanStart: String?,
    val place: String? = null,
    val usedLocation: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    /** All times in chronological order: key -> "HH:mm". */
    val ordered: List<Pair<String, String>>
        get() = listOf(
            "imsak" to imsak,
            "fajr" to fajr,
            "sunrise" to sunrise,
            "dhuhr" to dhuhr,
            "asr" to asr,
            "maghrib" to maghrib,
            "isha" to isha,
        )

    /** Key of the next prayer after [now], or Fajr when the day is over. */
    fun nextKey(now: LocalTime = LocalTime.now()): String {
        val prayers = listOf("fajr" to fajr, "dhuhr" to dhuhr, "asr" to asr, "maghrib" to maghrib, "isha" to isha)
        return prayers.firstOrNull { (_, time) ->
            val t = parseTime(time)
            t != null && t.isAfter(now)
        }?.first ?: "fajr"
    }

    fun timeOf(key: String): String = when (key) {
        "imsak" -> imsak
        "fajr" -> fajr
        "sunrise" -> sunrise
        "dhuhr" -> dhuhr
        "asr" -> asr
        "maghrib" -> maghrib
        "isha" -> isha
        else -> ""
    }
}

private fun parseTime(raw: String): LocalTime? = try {
    LocalTime.parse(raw.take(5), DateTimeFormatter.ofPattern("HH:mm"))
} catch (_: Throwable) {
    null
}

/** Last known position + reverse-geocoded place name for prayer calculation. */
object PrayerLocation {
    fun lastKnown(context: Context): GeoPoint? {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val locations = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }
        val best = locations.maxByOrNull { it.time } ?: return null
        if (abs(best.latitude) > 90.0 || abs(best.longitude) > 180.0) return null
        if (System.currentTimeMillis() - best.time > 24L * 60L * 60L * 1000L) return null
        return GeoPoint(best.latitude, best.longitude)
    }

    fun placeName(context: Context, latitude: Double, longitude: Double): String? = try {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
        val address = addresses?.firstOrNull()
        address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: address?.countryName
    } catch (_: Throwable) {
        null
    }
}

object PrayerRepository {

    private const val BAKU_LAT = 40.4093
    private const val BAKU_LON = 49.8671
    private const val USER_AGENT = "RadioAZ/2.6"

    private fun timingsEndpoint(date: LocalDate, lat: Double, lon: Double): String {
        val dateText = date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        return "https://api.aladhan.com/v1/timings/$dateText?latitude=$lat&longitude=$lon"
    }

    private fun ramadanCalendarEndpoint(hijriYear: Int, lat: Double, lon: Double) =
        "https://api.aladhan.com/v1/hijriCalendar?month=9&year=$hijriYear" +
            "&latitude=$lat&longitude=$lon"

    suspend fun current(context: Context): PrayerDay? =
        fetch(context, LocalDate.now(), includePlace = true)

    /** Fetches one day (today or tomorrow) applying all calculation settings. */
    suspend fun fetch(
        context: Context,
        date: LocalDate,
        includePlace: Boolean = false,
    ): PrayerDay? = withContext(Dispatchers.IO) {
        try {
            val settings = PrayerSettingsStore.get(context).load()
            val gps = if (settings.useLocation) PrayerLocation.lastKnown(context) else null
            val lat = gps?.lat ?: BAKU_LAT
            val lon = gps?.lon ?: BAKU_LON
            val usedLocation = gps != null

            // The custom method only changes Fajr and Isha; those two are calculated locally
            // (the public API does not reliably apply both custom angles), all other times
            // come from the regular MWL request.
            val method = if (settings.isCustom) PrayerSettings.METHOD_MWL else settings.apiMethod
            // Aladhan tune order: Imsak, Fajr, Sunrise, Dhuhr, Asr, Maghrib, Sunset, Isha, Midnight.
            // Imsak is calculated locally, so its position is always 0. Fajr and Isha are
            // also local for the custom method, so their tune slots stay 0 then.
            val tune = listOf(
                0,
                if (settings.isCustom) 0 else settings.offset(0) + settings.generalOffset,
                settings.offset(1) + settings.generalOffset,
                settings.offset(2) + settings.generalOffset,
                settings.offset(3) + settings.generalOffset,
                settings.offset(4) + settings.generalOffset,
                0,
                if (settings.isCustom) 0 else settings.offset(5) + settings.generalOffset,
                0,
            ).joinToString(",")
            val endpoint = "${timingsEndpoint(date, lat, lon)}&method=$method&school=${settings.school}&tune=$tune"
            val root = JSONObject(download(endpoint))
            val data = root.getJSONObject("data")
            val t = data.getJSONObject("timings")
            val hijri = data.getJSONObject("date").getJSONObject("hijri")
            val hijriDay = hijri.optString("day", "1").toIntOrNull() ?: 1
            val hijriMonth = hijri.optJSONObject("month")?.optInt("number", 1) ?: 1
            val hijriYear = hijri.optString("year", "1448").toIntOrNull() ?: 1448

            var ramadanDay: Int? = null
            var daysToRamadan: Int? = null
            var ramadanStart: String? = null

            if (hijriMonth == 9) {
                ramadanDay = hijriDay
            } else {
                var start = ramadanStart(hijriYear, lat, lon)
                if (start == null || start.isBefore(date)) {
                    start = ramadanStart(hijriYear + 1, lat, lon)
                }
                if (start != null) {
                    ramadanStart = start.toString()
                    daysToRamadan = ChronoUnit.DAYS.between(date, start).toInt().coerceAtLeast(0)
                }
            }

            var fajr = clean(t.optString("Fajr"))
            var isha = clean(t.optString("Isha"))
            val maghrib = clean(t.optString("Maghrib"))
            if (settings.isCustom) {
                val (localFajr, localIsha) = SolarTimes.fajrIsha(
                    date = date,
                    latitude = lat,
                    longitude = lon,
                    fajrAngle = settings.fajrAngle.toDouble(),
                    ishaAngle = settings.ishaAngle.toDouble(),
                    zone = ZoneId.systemDefault(),
                )
                val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
                localFajr?.let { fajr = addMinutes(it.format(timeFormat), settings.offset(0) + settings.generalOffset) }
                localIsha?.let { isha = addMinutes(it.format(timeFormat), settings.offset(5) + settings.generalOffset) }
            }
            if (settings.ishaInterval > 0) {
                isha = addMinutes(maghrib, settings.ishaInterval)
            }
            val imsak = addMinutes(fajr, -settings.imsakBeforeFajr)
            val place = if (includePlace && usedLocation) PrayerLocation.placeName(context, lat, lon) else null

            PrayerDay(
                fajr = fajr,
                imsak = imsak,
                sunrise = clean(t.optString("Sunrise")),
                dhuhr = clean(t.optString("Dhuhr")),
                asr = clean(t.optString("Asr")),
                maghrib = maghrib,
                isha = isha,
                hijriDay = hijriDay,
                hijriMonth = hijriMonth,
                hijriYear = hijriYear,
                ramadanDay = ramadanDay,
                daysToRamadan = daysToRamadan,
                ramadanStart = ramadanStart,
                place = place,
                usedLocation = usedLocation,
            )
        } catch (_: Throwable) {
            null
        }
    }

    /** First day of Ramadan for a Hijri year (Gregorian), from Aladhan's calendar. */
    private fun ramadanStart(hijriYear: Int, lat: Double, lon: Double): LocalDate? = try {
        val root = JSONObject(download(ramadanCalendarEndpoint(hijriYear, lat, lon)))
        val first = root.getJSONArray("data").getJSONObject(0)
        val date = first.getJSONObject("date").getJSONObject("gregorian").optString("date")
        // Aladhan returns DD-MM-YYYY.
        val parts = date.split("-")
        if (parts.size == 3) LocalDate.of(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) else null
    } catch (_: Throwable) {
        null
    }

    private fun clean(raw: String): String = raw.trim().take(5)

    private fun addMinutes(time: String, minutes: Int): String = try {
        LocalTime.parse(time.take(5), DateTimeFormatter.ofPattern("HH:mm"))
            .plusMinutes(minutes.toLong())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    } catch (_: Throwable) {
        time
    }

    private fun download(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

/** Local solar calculation for the custom Fajr/Isha angles and arbitrary coordinates. */
private object SolarTimes {

    fun fajrIsha(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        fajrAngle: Double,
        ishaAngle: Double,
        zone: ZoneId,
    ): Pair<LocalTime?, LocalTime?> {
        val dayOfYear = date.dayOfYear.toDouble()
        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1.0 + 0.5)
        val declination = 0.006918 -
            0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)
        val equationOfTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma)
            )
        val offsetHours = zone.rules
            .getOffset(date.atStartOfDay(zone).toInstant())
            .totalSeconds / 3600.0
        val noonMinutes = 720.0 - 4.0 * longitude - equationOfTime + offsetHours * 60.0
        val latRad = Math.toRadians(latitude)

        fun time(angle: Double, afterNoon: Boolean): LocalTime? {
            val cosHourAngle = (
                -sin(Math.toRadians(angle)) - sin(latRad) * sin(declination)
                ) / (cos(latRad) * cos(declination))
            if (cosHourAngle < -1.0 || cosHourAngle > 1.0) return null
            val minutes = Math.toDegrees(acos(cosHourAngle)) / 15.0 * 60.0
            val local = noonMinutes + if (afterNoon) minutes else -minutes
            val roundedMinutes = local.roundToLong()
            val seconds = (roundedMinutes * 60L % 86_400L + 86_400L) % 86_400L
            return LocalTime.ofSecondOfDay(seconds)
        }

        return time(fajrAngle, afterNoon = false) to time(ishaAngle, afterNoon = true)
    }
}
