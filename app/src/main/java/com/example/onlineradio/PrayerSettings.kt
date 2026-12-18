package com.example.onlineradio

import android.content.Context

/**
 * Calculation settings for prayer times, mirroring the options RDM Player offers:
 * method, Asr convention, manual per-prayer offsets, Imsak lead time, Isha interval
 * and custom Fajr/Isha angles.
 */
data class PrayerSettings(
    /** -1 = automatic (Baku uses Muslim World League), otherwise an Aladhan method id. */
    val method: Int = METHOD_AUTO,
    /** 0 = Standard (Shafi'i, Maliki, Hanbali), 1 = Hanafi. */
    val school: Int = 0,
    val fajrAngle: Float = 18f,
    val ishaAngle: Float = 17f,
    /** Imsak is shown this many minutes before the calculated Fajr. */
    val imsakBeforeFajr: Int = 10,
    /** When > 0, Isha is Maghrib + this many minutes instead of an angle. */
    val ishaInterval: Int = 0,
    /** Manual offsets in minutes: Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha. */
    val offsets: List<Int> = List(6) { 0 },
    /** Manual adjustment added to every calculated time (kept for convenience). */
    val generalOffset: Int = 0,
    /** Calculate prayer times from the device's last known GPS position. */
    val useLocation: Boolean = false,
    /** Show a local notification at each prayer time. */
    val notifyPrayers: Boolean = false,
    /** Remind about Imsak and Iftar during Ramadan. */
    val notifyRamadan: Boolean = false,
) {
    val isCustom: Boolean get() = method == METHOD_CUSTOM
    val hasAdjustments: Boolean get() = offsets.any { it != 0 } || generalOffset != 0

    fun offset(index: Int): Int = offsets.getOrElse(index) { 0 }

    fun withOffset(index: Int, minutes: Int): PrayerSettings {
        val updated = offsets.toMutableList()
        if (index in updated.indices) updated[index] = minutes
        return copy(offsets = updated)
    }

    val apiMethod: Int get() = if (method == METHOD_AUTO) METHOD_MWL else method

    companion object {
        const val METHOD_AUTO = -1
        const val METHOD_MWL = 3
        const val METHOD_CUSTOM = 99

        val DEFAULTS = PrayerSettings()

        /** Codes used by the settings UI, in display order. */
        val METHODS: List<Int> = listOf(
            METHOD_AUTO,
            METHOD_MWL,
            2,   // ISNA (North America)
            5,   // Egyptian General Authority of Survey
            1,   // University of Islamic Sciences, Karachi
            4,   // Umm al-Qura, Makkah
            16,  // Dubai
            9,   // Kuwait
            10,  // Qatar
            11,  // Singapore
            13,  // Diyanet, Türkiye
            14,  // SAM, Russia
            METHOD_CUSTOM,
        )

        /** Universal names for methods that do not need localization. */
        fun methodName(method: Int): String? = when (method) {
            2 -> "ISNA (North America)"
            5 -> "Egypt"
            1 -> "Karachi"
            4 -> "Umm al-Qura"
            16 -> "Dubai"
            9 -> "Kuwait"
            10 -> "Qatar"
            11 -> "Singapore"
            13 -> "Türkiye (Diyanet)"
            14 -> "Russia (SAM)"
            3 -> "Muslim World League"
            else -> null
        }
    }
}

class PrayerSettingsStore private constructor(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)

    fun load(): PrayerSettings = PrayerSettings(
        method = sp.getInt(KEY_METHOD, PrayerSettings.METHOD_AUTO),
        school = sp.getInt(KEY_SCHOOL, 0),
        fajrAngle = sp.getFloat(KEY_FAJR_ANGLE, 18f),
        ishaAngle = sp.getFloat(KEY_ISHA_ANGLE, 17f),
        imsakBeforeFajr = sp.getInt(KEY_IMSAK, 10),
        ishaInterval = sp.getInt(KEY_ISHA_INTERVAL, 0),
        offsets = List(6) { sp.getInt("offset_$it", 0) },
        generalOffset = sp.getInt(KEY_GENERAL_OFFSET, 0),
        useLocation = sp.getBoolean(KEY_USE_LOCATION, false),
        notifyPrayers = sp.getBoolean(KEY_NOTIFY_PRAYERS, false),
        notifyRamadan = sp.getBoolean(KEY_NOTIFY_RAMADAN, false),
    )

    fun save(settings: PrayerSettings) {
        sp.edit()
            .putInt(KEY_METHOD, settings.method)
            .putInt(KEY_SCHOOL, settings.school)
            .putFloat(KEY_FAJR_ANGLE, settings.fajrAngle)
            .putFloat(KEY_ISHA_ANGLE, settings.ishaAngle)
            .putInt(KEY_IMSAK, settings.imsakBeforeFajr)
            .putInt(KEY_ISHA_INTERVAL, settings.ishaInterval)
            .putInt(KEY_GENERAL_OFFSET, settings.generalOffset)
            .putBoolean(KEY_USE_LOCATION, settings.useLocation)
            .putBoolean(KEY_NOTIFY_PRAYERS, settings.notifyPrayers)
            .putBoolean(KEY_NOTIFY_RAMADAN, settings.notifyRamadan)
            .apply {
                for (i in 0 until 6) putInt("offset_$i", settings.offset(i))
            }
            .apply()
    }

    fun reset(): PrayerSettings {
        sp.edit().clear().apply()
        return PrayerSettings.DEFAULTS
    }

    companion object {
        private const val KEY_METHOD = "method"
        private const val KEY_SCHOOL = "school"
        private const val KEY_FAJR_ANGLE = "fajr_angle"
        private const val KEY_ISHA_ANGLE = "isha_angle"
        private const val KEY_IMSAK = "imsak_before_fajr"
        private const val KEY_ISHA_INTERVAL = "isha_interval"
        private const val KEY_GENERAL_OFFSET = "general_offset"
        private const val KEY_USE_LOCATION = "use_location"
        private const val KEY_NOTIFY_PRAYERS = "notify_prayers"
        private const val KEY_NOTIFY_RAMADAN = "notify_ramadan"

        @Volatile
        private var instance: PrayerSettingsStore? = null

        fun get(context: Context): PrayerSettingsStore =
            instance ?: synchronized(this) {
                instance ?: PrayerSettingsStore(context).also { instance = it }
            }
    }
}
