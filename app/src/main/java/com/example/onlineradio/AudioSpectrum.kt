package com.example.onlineradio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Live spectrum of the audio that is actually playing.
 *
 * Uses the platform [Visualizer] attached to the player audio session, so the bars
 * move with the music instead of following a fixed animation. Requires the
 * RECORD_AUDIO permission (Android exposes the audio tap only under that
 * permission); the UI silently falls back to a synthetic animation when the tap
 * is unavailable.
 */
object AudioSpectrum {

    private const val TAG = "RadioViz"

    /** Number of frequency bands published to the UI. */
    const val BAND_COUNT = 36

    private var visualizer: Visualizer? = null

    private val bands = FloatArray(BAND_COUNT)
    private val peaks = FloatArray(BAND_COUNT)
    private val lock = Any()

    @Volatile
    private var ready = false

    @Volatile
    private var level = 0f

    /** Centre frequencies (Hz) of every published band, log-spaced 45 Hz … 15 kHz. */
    private val bandEdges: IntArray = run {
        val edges = IntArray(BAND_COUNT + 1)
        val low = 45.0
        val high = 15_000.0
        for (i in 0..BAND_COUNT) {
            val f = low * (high / low).pow(i.toDouble() / BAND_COUNT)
            edges[i] = f.toInt()
        }
        edges
    }

    val isReady: Boolean get() = ready

    fun hasPermission(context: Context): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    fun attach(context: Context, sessionId: Int) {
        if (!hasPermission(context)) {
            Log.d(TAG, "no RECORD_AUDIO permission, using fallback animation")
            return
        }
        release()
        try {
            val visualizer = createVisualizer(sessionId)
            val captureSize = min(Visualizer.getCaptureSizeRange()[1], 1024)
            visualizer.captureSize = captureSize
            visualizer.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft != null) publish(fft, captureSize)
                    }
                },
                Visualizer.getMaxCaptureRate() / 2,
                false,
                true,
            )
            visualizer.enabled = true
            this.visualizer = visualizer
            ready = true
            Log.d(TAG, "attached to session $sessionId, fft=$captureSize")
        } catch (t: Throwable) {
            Log.w(TAG, "visualizer unavailable: ${t.javaClass.simpleName}: ${t.message}")
            ready = false
        }
    }

    /**
     * The two-argument constructor was removed from the public SDK but still exists on
     * Android 8–11 devices, which are within our minSdk range, hence the reflection path.
     */
    private fun createVisualizer(sessionId: Int): Visualizer =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Visualizer(sessionId)
        } else {
            Visualizer::class.java
                .getConstructor(Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                .newInstance(0, sessionId) as Visualizer
        }

    fun setEnabled(enabled: Boolean) {        try {
            visualizer?.enabled = enabled
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Throwable) {
        }
        visualizer = null
        ready = false
        synchronized(lock) {
            bands.fill(0f)
            peaks.fill(0f)
            level = 0f
        }
    }

    /** Copies the current smoothed band magnitudes (0..1) into [out]. */
    fun snapshot(out: FloatArray) {
        synchronized(lock) {
            val count = min(out.size, BAND_COUNT)
            for (i in 0 until count) out[i] = bands[i]
            for (i in count until out.size) out[i] = 0f
        }
    }

    /** Copies the slowly decaying peak markers (0..1) into [out]. */
    fun snapshotPeaks(out: FloatArray) {
        synchronized(lock) {
            val count = min(out.size, BAND_COUNT)
            for (i in 0 until count) out[i] = peaks[i]
            for (i in count until out.size) out[i] = 0f
        }
    }

    /** Overall loudness 0..1, used for pulses and small indicators. */
    fun currentLevel(): Float = level

    /**
     * FFT bytes arrive as signed magnitudes with the spectrum split in two halves:
     * [0 .. captureSize/2) real values, [captureSize/2 .. captureSize) imaginary ones.
     */
    private fun publish(fft: ByteArray, captureSize: Int) {
        val bins = min(captureSize / 2, fft.size / 2)
        if (bins <= 0) return
        val sampleRate = 44_100
        val hzPerBin = sampleRate.toFloat() / captureSize

        val raw = FloatArray(BAND_COUNT)
        var peak = 0.001f
        for (band in 0 until BAND_COUNT) {
            val from = (bandEdges[band] / hzPerBin).toInt().coerceIn(0, bins - 1)
            val to = (bandEdges[band + 1] / hzPerBin).toInt().coerceIn(from + 1, bins)
            var sum = 0f
            for (bin in from until to) sum += abs(fft[bin].toInt())
            val magnitude = sum / (to - from) / 127f
            val value = magnitude.coerceIn(0f, 1f)
            raw[band] = value
            if (value > peak) peak = value
        }

        synchronized(lock) {
            var total = 0f
            for (band in 0 until BAND_COUNT) {
                // Adaptive normalisation keeps quiet stations lively while preserving dynamics.
                val target = (raw[band] / peak).pow(0.75f).coerceIn(0f, 1f)
                val current = bands[band]
                val next = if (target > current) current + (target - current) * 0.62f
                else current + (target - current) * 0.24f
                bands[band] = next
                peaks[band] = max(next, peaks[band] * 0.94f)
                total += next
            }
            level = (total / BAND_COUNT).coerceIn(0f, 1f)
        }
    }
}

/** Resamples [source] to [count] values with a light smoothing pass. */
fun resampleBands(source: FloatArray, count: Int): FloatArray {
    val out = FloatArray(count)
    if (source.isEmpty() || count <= 0) return out
    val step = source.size.toFloat() / count
    for (i in 0 until count) {
        val start = (i * step).toInt().coerceIn(0, source.size - 1)
        val end = ((i + 1) * step).toInt().coerceIn(start + 1, source.size)
        var sum = 0f
        for (j in start until end) sum += source[j]
        out[i] = (sum / (end - start)).coerceIn(0f, 1f)
    }
    return out
}
