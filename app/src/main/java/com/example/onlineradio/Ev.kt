package com.example.onlineradio

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Read-only vehicle values exposed by the BYD DiLink car status provider. */
data class EvStatus(
    val soc: Int? = null,
    val rangeKm: Int? = null,
    val odometerKm: Int? = null,
    val speedKmh: Int? = null,
    val powerKw: Float? = null,
    val outsideTempC: Int? = null,
    val batteryTempC: Int? = null,
    val voltage12v: Float? = null,
    val charging: Boolean? = null,
    val chargingPowerKw: Float? = null,
    val gear: String? = null,
    val sohPct: Int? = null,
    val cellMinV: Float? = null,
    val cellMaxV: Float? = null,
    val cabinTempC: Int? = null,
    val doors: Map<String, String> = emptyMap(),
    val hood: String? = null,
    val trunk: String? = null,
    val windows: Map<String, String> = emptyMap(),
    val sunroof: String? = null,
    val tyres: Map<String, String> = emptyMap(),
    val chargeState: String? = null,
    val chargeType: String? = null,
    val chargeCable: String? = null,
    val chargeTime: String? = null,
    val chargeEnergy: String? = null,
    val raw: Map<String, String> = emptyMap(),
) {
    val hasAnything: Boolean
        get() = soc != null || rangeKm != null || odometerKm != null || speedKmh != null ||
            powerKw != null || outsideTempC != null || batteryTempC != null || voltage12v != null ||
            charging != null || chargingPowerKw != null || gear != null || sohPct != null ||
            cellMinV != null || cellMaxV != null || cabinTempC != null || doors.isNotEmpty() ||
            hood != null || trunk != null || windows.isNotEmpty() || sunroof != null ||
            tyres.isNotEmpty() || chargeState != null || chargeType != null || chargeCable != null ||
            chargeTime != null || chargeEnergy != null
}

/**
 * Reads the BYD car status provider, the same source BYD dash/launcher widgets use.
 * On a phone (or a firmware without the provider) this simply returns null.
 */
object EvRepository {

    private const val URI_STRING = "content://com.byd.carStatusProvider/car_status"

    suspend fun read(context: Context): EvStatus? = withContext(Dispatchers.IO) {
        val signal = CancellationSignal()
        try {
            withTimeout(1_500) {
                val values = LinkedHashMap<String, String>()
                context.contentResolver.query(
                    Uri.parse(URI_STRING),
                    null,
                    null,
                    null,
                    null,
                    signal,
                )?.use { cursor ->
                    val keyIndex = cursor.columnNames.indexOfFirst { it.equals("key", true) }
                    val valueIndex = cursor.columnNames.indexOfFirst { it.equals("value", true) }
                    if (keyIndex >= 0 && valueIndex >= 0) {
                        while (cursor.moveToNext()) {
                            val key = cursor.getString(keyIndex) ?: continue
                            values[key] = cursor.getString(valueIndex) ?: ""
                        }
                    }
                }
                if (values.isEmpty()) return@withTimeout null
                parse(values).takeIf { it.hasAnything }
            }
        } catch (_: Throwable) {
            null
        } finally {
            signal.cancel()
        }
    }

    private fun parse(raw: Map<String, String>): EvStatus {
        fun numeric(vararg needles: String, exclude: List<String> = emptyList()): Float? {
            for ((key, value) in raw) {
                val lower = key.lowercase()
                if (needles.any { lower.contains(it) } && exclude.none { lower.contains(it) }) {
                    value.trim().toFloatOrNull()?.let { return it }
                }
            }
            return null
        }

        fun entry(predicate: (String, String) -> Boolean): String? =
            raw.entries.firstOrNull { predicate(it.key.lowercase(), it.value) }?.value

        fun slotOf(lower: String): String? = when {
            lower.contains("front_left") || lower.contains("frontleft") || lower.contains("_fl") ||
                lower.endsWith("fl") || lower.contains("driver") -> "fl"
            lower.contains("front_right") || lower.contains("frontright") || lower.contains("_fr") ||
                lower.endsWith("fr") || lower.contains("passenger") -> "fr"
            lower.contains("rear_left") || lower.contains("rearleft") || lower.contains("_rl") ||
                lower.endsWith("rl") -> "rl"
            lower.contains("rear_right") || lower.contains("rearright") || lower.contains("_rr") ||
                lower.endsWith("rr") -> "rr"
            else -> null
        }

        val soc = numeric("soc", "elec_percent", "battery_percent", "power_percent")
            ?.toInt()?.coerceIn(0, 100)
        val range = numeric("remain_range", "ev_range", "endurance", "remain_km", "range")
            ?.toInt()?.takeIf { it in 0..2_000 }
        val odometer = numeric("odo", "odometer", "total_mile", "total_km")
            ?.toInt()?.takeIf { it in 0..2_000_000 }
        val speed = numeric("speed", "veh_spd", "vehicle_speed")
            ?.toInt()?.takeIf { it in 0..400 }
        val outside = numeric("out_temp", "outside_temp", "env_temp")
            ?.toInt()?.takeIf { it in -60..70 }
        val batteryTemp = numeric("battery_temp", "batt_temp", "bat_temp")
            ?.toInt()?.takeIf { it in -40..100 }
        val cabinTemp = numeric("cabin_temp", "cabin_temperature")
            ?.toInt()?.takeIf { it in -40..80 }
        val voltage12v = numeric("12v", "12_v", "low_voltage", "lv_voltage")
            ?.takeIf { it in 5f..20f }
        val power = numeric(
            "power", "kw_", "motor_power",
            exclude = listOf("percent", "battery", "capacity", "charg", "soc"),
        )?.takeIf { it in -500f..500f }
        val chargingPower = numeric("charge_power", "charging_power", "charg_power", "charge_kw", "charging_kw")
            ?.takeIf { it in 0f..400f }
        val soh = numeric("soh", "battery_health", "battery_soh", "health")
            ?.toInt()?.takeIf { it in 0..100 }

        val cellVoltages = LinkedHashMap<String, Float>()
        for ((key, value) in raw) {
            val lower = key.lowercase()
            if (lower.contains("cell") && (lower.contains("volt") || lower.contains("mv"))) {
                value.trim().toFloatOrNull()?.let { rawValue ->
                    cellVoltages[key] = if (rawValue > 100f) rawValue / 1000f else rawValue
                }
            }
        }
        val cellMin = cellVoltages.values.minOrNull()
        val cellMax = cellVoltages.values.maxOrNull()

        val doors = LinkedHashMap<String, String>()
        val windows = LinkedHashMap<String, String>()
        val tyres = LinkedHashMap<String, String>()
        for ((key, value) in raw) {
            val lower = key.lowercase()
            if (lower.contains("door") && !lower.contains("lock")) {
                slotOf(lower)?.let { doors[it] = value }
            }
            if (lower.contains("window") && !lower.contains("lock")) {
                slotOf(lower)?.let { windows[it] = value }
            }
            if ((lower.contains("tyre") || lower.contains("tire")) && !lower.contains("temp")) {
                slotOf(lower)?.let { tyres[it] = value }
            }
        }
        val hood = entry { key, _ -> key.contains("hood") || key.contains("bonnet") }
        val trunk = entry { key, _ -> key.contains("trunk") || key.contains("tailgate") || key.contains("boot") }
        val sunroof = entry { key, _ -> key.contains("sunroof") || key.contains("sun_roof") }

        fun looksBoolean(value: String): Boolean {
            val lower = value.trim().lowercase()
            return lower in setOf("0", "1", "true", "false", "on", "off", "yes", "no") ||
                lower.contains("charg") || lower.contains("plug")
        }

        val charging = raw.entries.firstOrNull { (key, value) ->
            val lower = key.lowercase()
            lower.contains("charg") &&
                !lower.contains("power") && !lower.contains("time") && !lower.contains("energy") &&
                !lower.contains("km") && !lower.contains("cable") && !lower.contains("plug") &&
                !lower.contains("type") && !lower.contains("state") && !lower.contains("status") &&
                looksBoolean(value)
        }?.value?.let { value ->
            val lower = value.trim().lowercase()
            lower == "1" || lower == "true" || lower == "on" || lower == "yes" || lower.contains("charg")
        }

        val chargeState = entry { key, _ ->
            key.contains("charg") && (key.contains("state") || key.contains("status"))
        }
        val chargeType = entry { key, _ ->
            key.contains("charg") && (key.contains("type") || key.contains("ac_dc") || key.contains("dc_"))
        }
        val chargeCable = entry { key, value ->
            (key.contains("plug") || (key.contains("cable") && key.contains("charg"))) &&
                looksBoolean(value)
        }
        val chargeTime = entry { key, _ ->
            key.contains("charg") && (key.contains("time") || key.contains("remain"))
        }
        val chargeEnergy = entry { key, _ ->
            key.contains("charg") && (key.contains("energy") || key.contains("kwh") || key.contains("session"))
        }
        val gear = raw.entries.firstOrNull { (key, value) ->
            val lower = key.lowercase()
            (lower.contains("gear") || lower == "shift") &&
                value.trim().length in 1..3 && value.trim().toFloatOrNull() == null
        }?.value?.trim()

        return EvStatus(
            soc = soc,
            rangeKm = range,
            odometerKm = odometer,
            speedKmh = speed,
            powerKw = power,
            outsideTempC = outside,
            batteryTempC = batteryTemp,
            voltage12v = voltage12v,
            charging = charging,
            chargingPowerKw = chargingPower,
            gear = gear,
            sohPct = soh,
            cellMinV = cellMin,
            cellMaxV = cellMax,
            cabinTempC = cabinTemp,
            doors = doors,
            hood = hood,
            trunk = trunk,
            windows = windows,
            sunroof = sunroof,
            tyres = tyres,
            chargeState = chargeState,
            chargeType = chargeType,
            chargeCable = chargeCable,
            chargeTime = chargeTime,
            chargeEnergy = chargeEnergy,
            raw = raw,
        )
    }
}
