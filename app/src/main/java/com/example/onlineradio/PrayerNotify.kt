package com.example.onlineradio

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Schedules prayer-time notifications with AlarmManager and posts them. */
object PrayerNotifier {

    const val ACTION_PRAYER = "com.example.onlineradio.action.PRAYER"
    private const val CHANNEL_ID = "prayer_times"
    private const val REQUEST_BASE = 7100
    private const val NOTIFICATION_BASE = 7200
    private val SLOTS = listOf("imsak", "fajr", "dhuhr", "asr", "maghrib", "isha")

    suspend fun reschedule(context: Context) {
        val settings = PrayerSettingsStore.get(context).load()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAll(context, manager)
        if (!settings.notifyPrayers && !settings.notifyRamadan) return

        val today = LocalDate.now()
        val days = listOf(today, today.plusDays(1))
        val now = LocalDateTime.now()
        val exact = exactAllowed(manager)

        for (dayIndex in days.indices) {
            val date = days[dayIndex]
            val day = PrayerRepository.fetch(context, date, includePlace = true) ?: continue
            val isRamadan = day.ramadanDay != null
            for (slotIndex in SLOTS.indices) {
                val slot = SLOTS[slotIndex]
                val ramadanSlot = isRamadan && (slot == "imsak" || slot == "maghrib")
                if (!settings.notifyPrayers && !(settings.notifyRamadan && ramadanSlot)) continue
                if (slot == "imsak" && !(settings.notifyRamadan && isRamadan)) continue

                val time = day.timeOf(slot)
                val localTime = parseTime(time) ?: continue
                val dateTime = LocalDateTime.of(date, localTime)
                if (!dateTime.isAfter(now.plusSeconds(5))) continue

                val requestCode = REQUEST_BASE + dayIndex * SLOTS.size + slotIndex
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = ACTION_PRAYER
                    putExtra("slot", slot)
                    putExtra("ramadan", isRamadan)
                    putExtra("time", time)
                    putExtra("place", day.place)
                    putExtra("usedLocation", day.usedLocation)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val triggerAt = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                if (exact) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                } else {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
            }
        }
    }

    private fun cancelAll(context: Context, manager: AlarmManager) {
        for (index in 0 until 2 * SLOTS.size) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply { action = ACTION_PRAYER }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_BASE + index,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: continue
            manager.cancel(pending)
        }
    }

    private fun exactAllowed(manager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    private fun parseTime(raw: String): LocalTime? = try {
        LocalTime.parse(raw.take(5), DateTimeFormatter.ofPattern("HH:mm"))
    } catch (_: Throwable) {
        null
    }

    fun show(context: Context, slot: String, ramadan: Boolean, time: String, place: String?, usedLocation: Boolean) {
        val strings = stringsFor(Prefs.get(context).lang)
        val title = when {
            slot == "imsak" -> strings.notifImsakTitle
            slot == "maghrib" && ramadan -> strings.notifIftarTitle
            else -> strings.notifPrayerTitle.format(prayerLabel(strings, slot))
        }
        val where = when {
            !usedLocation -> strings.cityName
            !place.isNullOrBlank() -> place
            else -> strings.navMyPosition
        }
        val text = if (time.isBlank()) where else "$time · $where"

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, strings.notifChannel, NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
        }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val id = NOTIFICATION_BASE + SLOTS.indexOf(slot).coerceAtLeast(0)
        try {
            manager.notify(id, notification)
        } catch (_: Throwable) {
            // Notification permission may not be granted.
        }
    }

    private fun prayerLabel(strings: Strings, slot: String): String = when (slot) {
        "fajr" -> strings.fajr
        "dhuhr" -> strings.dhuhr
        "asr" -> strings.asr
        "maghrib" -> strings.maghrib
        "isha" -> strings.isha
        else -> slot
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getStringExtra("slot") ?: return
        PrayerNotifier.show(
            context = context,
            slot = slot,
            ramadan = intent.getBooleanExtra("ramadan", false),
            time = intent.getStringExtra("time").orEmpty(),
            place = intent.getStringExtra("place"),
            usedLocation = intent.getBooleanExtra("usedLocation", false),
        )
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(9_000) { PrayerNotifier.reschedule(context) }
            } catch (_: Throwable) {
                // Next app start will reschedule.
            } finally {
                pending.finish()
            }
        }
    }
}

class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(9_000) { PrayerNotifier.reschedule(context) }
            } catch (_: Throwable) {
                // Next app start will reschedule.
            } finally {
                pending.finish()
            }
        }
    }
}
