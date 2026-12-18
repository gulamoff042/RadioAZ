package com.example.onlineradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onlineradio.EvRepository
import com.example.onlineradio.EvStatus
import com.example.onlineradio.Strings
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun EvScreen(
    strings: Strings,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf<EvStatus?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAll by remember { mutableStateOf(false) }

    LaunchedEffect(visible, refreshTick) {
        if (!visible) return@LaunchedEffect
        loading = true
        while (true) {
            status = EvRepository.read(context)
            loading = false
            delay(2_000)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CarGlyph(size = 32.dp, color = AppColors.Teal)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = strings.myEv,
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.Text,
                )
                Text(
                    text = strings.evReadOnly,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim,
                )
            }
            CircleIconButton(onClick = { refreshTick += 1 }, size = 40) {
                RefreshGlyph(size = 17.dp, color = AppColors.Teal)
            }
        }

        Spacer(Modifier.height(16.dp))

        val data = status
        if (data == null) {
            EvCard(Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = if (loading) strings.buffering else strings.evNoData,
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.Text,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.evNoDataHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextDim,
                    )
                }
            }
        } else {
            val items = buildList {
                data.soc?.let { add(strings.evBattery to "$it%") }
                data.rangeKm?.let { add(strings.evRange to "$it km") }
                data.odometerKm?.let { add(strings.evOdometer to "$it km") }
                data.speedKmh?.let { add(strings.evSpeed to "$it km/h") }
                data.gear?.let { add(strings.evGear to it) }
                data.outsideTempC?.let { add(strings.evOutsideTemp to "$it °C") }
                data.batteryTempC?.let { add(strings.evBatteryTemp to "$it °C") }
                data.voltage12v?.let { add(strings.ev12v to String.format(Locale.US, "%.1f V", it)) }
                data.charging?.let {
                    add(strings.evCharging to if (it) strings.evCharging else strings.evNotCharging)
                }
                data.chargingPowerKw?.let {
                    add(strings.evChargingPower to String.format(Locale.US, "%.1f kW", it))
                }
                data.powerKw?.let {
                    add(strings.evPower to String.format(Locale.US, "%.1f kW", it))
                }
                data.sohPct?.let { add(strings.evSoh to "$it%") }
                if (data.cellMinV != null && data.cellMaxV != null) {
                    add(
                        strings.evCells to String.format(
                            Locale.US,
                            "%.2f–%.2f V",
                            data.cellMinV,
                            data.cellMaxV,
                        ),
                    )
                }
                data.cabinTempC?.let { add(strings.evCabin to "$it °C") }
                data.chargeState?.let { add(strings.evChargeStatus to chargeStateText(strings, it)) }
                data.chargeType?.let { add(strings.evChargeType to it.trim()) }
                data.chargeCable?.let { add(strings.evChargeCable to cableText(strings, it)) }
                data.chargeTime?.let { add(strings.evChargeTime to durationText(it, strings)) }
                data.chargeEnergy?.let { add(strings.evChargeEnergy to energyText(it)) }
            }

            items.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { (label, value) ->
                        EvStat(label = label, value = value, modifier = Modifier.weight(1f))
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            val doorRows = orderedSlots(data.doors).map { (slot, value) ->
                slotLabel(strings, slot) to openClosedText(strings, value)
            }
            if (doorRows.isNotEmpty()) {
                EvGroupCard(strings.evDoors, doorRows)
                Spacer(Modifier.height(10.dp))
            }

            data.hood?.let { value ->
                EvGroupCard(strings.evHood, listOf(strings.evHood to openClosedText(strings, value)))
                Spacer(Modifier.height(10.dp))
            }
            data.trunk?.let { value ->
                EvGroupCard(strings.evTrunk, listOf(strings.evTrunk to openClosedText(strings, value)))
                Spacer(Modifier.height(10.dp))
            }

            val windowRows = orderedSlots(data.windows).map { (slot, value) ->
                slotLabel(strings, slot) to percentText(value)
            }
            if (windowRows.isNotEmpty()) {
                EvGroupCard(strings.evWindows, windowRows)
                Spacer(Modifier.height(10.dp))
            }

            data.sunroof?.let { value ->
                EvGroupCard(strings.evSunroof, listOf(strings.evSunroof to percentText(value)))
                Spacer(Modifier.height(10.dp))
            }

            val tyreRows = orderedSlots(data.tyres).map { (slot, value) ->
                slotLabel(strings, slot) to tyreText(value)
            }
            if (tyreRows.isNotEmpty()) {
                EvGroupCard(strings.evTyres, tyreRows)
                Spacer(Modifier.height(10.dp))
            }

            if (data.raw.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                EvButton(
                    text = if (showAll) strings.evHideParams else strings.evAllParams,
                    onClick = { showAll = !showAll },
                )
                if (showAll) {
                    Spacer(Modifier.height(10.dp))
                    EvCard(Modifier.fillMaxWidth()) {
                        Column {
                            data.raw.toSortedMap().forEach { (key, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppColors.TextDim,
                                        modifier = Modifier.weight(0.52f),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppColors.Text,
                                        modifier = Modifier.weight(0.48f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EvCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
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
private fun EvStat(label: String, value: String, modifier: Modifier = Modifier) {
    EvCard(modifier) {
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
                color = AppColors.Teal,
                fontSize = 20.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EvButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .tapAction(onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = AppColors.Teal,
        )
    }
}

@Composable
private fun EvGroupCard(title: String, rows: List<Pair<String, String>>) {
    EvCard(Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextDim,
            )
            Spacer(Modifier.height(6.dp))
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextDim,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.Teal,
                    )
                }
            }
        }
    }
}

private fun orderedSlots(values: Map<String, String>): List<Pair<String, String>> =
    listOf("fl", "fr", "rl", "rr").mapNotNull { slot -> values[slot]?.let { slot to it } }

private fun slotLabel(strings: Strings, slot: String): String = when (slot) {
    "fl" -> strings.evFl
    "fr" -> strings.evFr
    "rl" -> strings.evRl
    "rr" -> strings.evRr
    else -> slot
}

private fun openClosedText(strings: Strings, raw: String): String {
    val value = raw.trim().lowercase()
    return when {
        value in setOf("1", "true", "open", "opened", "on", "yes", "ajar") -> strings.evOpen
        value in setOf("0", "false", "closed", "close", "off", "no") -> strings.evClosed
        value.toIntOrNull() != null -> if (value.toInt() > 0) strings.evOpen else strings.evClosed
        else -> raw
    }
}

private fun percentText(raw: String): String {
    val value = raw.trim().toFloatOrNull() ?: return raw
    return if (value in 0f..100f) {
        if (value % 1f == 0f) "${value.toInt()}%" else String.format(Locale.US, "%.1f%%", value)
    } else raw
}

private fun tyreText(raw: String): String {
    val value = raw.trim().toFloatOrNull() ?: return raw
    return if (value > 10f) "${value.toInt()} kPa" else String.format(Locale.US, "%.1f bar", value)
}

private fun cableText(strings: Strings, raw: String): String {
    val value = raw.trim().lowercase()
    return when {
        value.contains("unplug") || value.contains("not") || value in setOf("0", "false", "off", "no") ->
            strings.evUnplugged
        value.contains("plug") || value in setOf("1", "true", "on", "yes") ||
            value.contains("connect") -> strings.evPlugged
        else -> raw
    }
}

private fun chargeStateText(strings: Strings, raw: String): String {
    val value = raw.trim().lowercase()
    return when (value) {
        "0", "idle", "not charging", "false" -> strings.evNotCharging
        "1", "charging", "true", "on" -> strings.evCharging
        "2", "finished", "done", "stopped" -> strings.evFinished
        else -> raw
    }
}

private fun durationText(raw: String, strings: Strings): String {
    val minutes = raw.trim().toIntOrNull() ?: return raw
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} ${strings.minutesShort}"
    else "$minutes ${strings.minutesShort}"
}

private fun energyText(raw: String): String {
    val value = raw.trim().replace(',', '.').toFloatOrNull() ?: return raw
    return String.format(Locale.US, "%.1f kWh", value)
}
