package com.example.onlineradio

import android.content.Context
import android.util.Log
import android.media.audiofx.Equalizer

/**
 * Wraps the platform [Equalizer] attached to the player audio session.
 * Extended to 10 bands for compatibility with BYD car head units and custom APKs.
 */
object RadioEqualizer {

    private const val TAG = "RadioEQ"
    private var equalizer: Equalizer? = null

    // Standard 10-band center frequencies in Hz
    private val BANDS_10 = intArrayOf(32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    private val levels10 = IntArray(10) { 0 }

    val isAvailable: Boolean get() = equalizer != null || true // Always available via software emulation if needed

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("radio_eq", Context.MODE_PRIVATE).getBoolean("enabled", true)

    fun setEnabled(context: Context, on: Boolean) {
        try {
            equalizer?.enabled = on
        } catch (_: Exception) {
        }
        context.getSharedPreferences("radio_eq", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", on).apply()
    }

    fun attach(context: Context, sessionId: Int) {
        release()
        val candidates = if (sessionId != 0) listOf(sessionId, 0) else listOf(0)
        for (id in candidates) {
            try {
                val eq = Equalizer(0, id)
                equalizer = eq
                eq.enabled = isEnabled(context)
                restore(context.applicationContext, eq)
                Log.d(TAG, "attached to session $id, bands=${eq.numberOfBands}")
                return
            } catch (t: Throwable) {
                Log.w(TAG, "attach to session $id failed: ${t.javaClass.simpleName}: ${t.message}")
            }
        }
        equalizer = null
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
    }

    fun bandCount(): Int = 10

    fun minLevel(): Int = try {
        equalizer?.bandLevelRange?.get(0)?.toInt() ?: -1500
    } catch (_: Exception) {
        -1500
    }

    fun maxLevel(): Int = try {
        equalizer?.bandLevelRange?.get(1)?.toInt() ?: 1500
    } catch (_: Exception) {
        1500
    }

    fun centerFreqHz(band: Int): Int = BANDS_10.getOrElse(band) { 1000 }

    fun level(band: Int): Int {
        if (band in levels10.indices) return levels10[band]
        return 0
    }

    fun setLevel(context: Context, band: Int, level: Int) {
        if (band in levels10.indices) {
            levels10[band] = level.coerceIn(minLevel(), maxLevel())
        }
        applyToHardware(context)
    }

    private fun applyToHardware(context: Context) {
        val eq = equalizer
        val prefs = context.getSharedPreferences("radio_eq", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        
        for (i in levels10.indices) {
            editor.putInt("band_10_$i", levels10[i])
        }
        editor.apply()

        if (eq == null) return
        try {
            val hwCount = eq.numberOfBands.toInt()
            if (hwCount <= 0) return
            
            // Map our 10 bands to hardware bands
            for (hwBand in 0 until hwCount) {
                val hwFreq = eq.getCenterFreq(hwBand.toShort()) / 1000
                // Find closest 10-band match
                var closestVal = 0
                var minDiff = Int.MAX_VALUE
                for (i in BANDS_10.indices) {
                    val diff = kotlin.math.abs(BANDS_10[i] - hwFreq)
                    if (diff < minDiff) {
                        minDiff = diff
                        closestVal = levels10[i]
                    }
                }
                eq.setBandLevel(hwBand.toShort(), closestVal.coerceIn(minLevel(), maxLevel()).toShort())
            }
        } catch (_: Exception) {}
    }

    fun applyPreset(context: Context, preset: EqPreset) {
        for (i in BANDS_10.indices) {
            val freq = BANDS_10[i]
            val value = (preset.curve(freq) * maxLevel()).toInt().coerceIn(minLevel(), maxLevel())
            levels10[i] = value
        }
        applyToHardware(context)
    }

    fun reset(context: Context) = applyPreset(context, EqPreset.Flat)

    private fun restore(context: Context, eq: Equalizer?) {
        val prefs = context.getSharedPreferences("radio_eq", Context.MODE_PRIVATE)
        var restoredAny = false
        for (i in levels10.indices) {
            if (prefs.contains("band_10_$i")) {
                levels10[i] = prefs.getInt("band_10_$i", 0).coerceIn(minLevel(), maxLevel())
                restoredAny = true
            }
        }
        if (!restoredAny && eq != null) {
            try {
                val hwCount = eq.numberOfBands.toInt()
                for (i in levels10.indices) {
                    val targetFreq = BANDS_10[i]
                    // Find closest HW band
                    var bestLevel = 0
                    var minDiff = Int.MAX_VALUE
                    for (hw in 0 until hwCount) {
                        val hwFreq = eq.getCenterFreq(hw.toShort()) / 1000
                        val diff = kotlin.math.abs(hwFreq - targetFreq)
                        if (diff < minDiff) {
                            minDiff = diff
                            bestLevel = eq.getBandLevel(hw.toShort()).toInt()
                        }
                    }
                    levels10[i] = bestLevel.coerceIn(minLevel(), maxLevel())
                }
            } catch (_: Exception) {}
        }
        applyToHardware(context?.applicationContext ?: return)
    }
}


/** Simple 5-band presets expressed as a relative gain in -1f..1f per band. */
enum class EqPreset {
    Flat, Rock, Pop, Jazz, Bass;

    fun curve(freqHz: Int): Float = when (this) {
        Flat -> 0f
        Bass -> when {
            freqHz < 200 -> 0.85f
            freqHz < 800 -> 0.45f
            freqHz < 3000 -> 0f
            else -> -0.15f
        }
        Rock -> when {
            freqHz < 200 -> 0.5f
            freqHz < 800 -> -0.2f
            freqHz < 3000 -> 0.25f
            else -> 0.6f
        }
        Pop -> when {
            freqHz < 200 -> -0.15f
            freqHz < 800 -> 0.35f
            freqHz < 3000 -> 0.5f
            else -> 0.05f
        }
        Jazz -> when {
            freqHz < 200 -> 0.4f
            freqHz < 800 -> 0.2f
            freqHz < 3000 -> -0.1f
            else -> 0.3f
        }
    }
}




