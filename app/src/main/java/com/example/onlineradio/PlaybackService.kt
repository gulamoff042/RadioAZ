package com.example.onlineradio

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.common.util.UnstableApi
import com.example.onlineradio.widget.RadioWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Background playback: a media session with automatic notification/lock-screen
 * controls, audio focus handling and a bounded retry loop for flaky streams.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private var retryCount = 0
    private var retryRunnable: Runnable? = null
    private val icyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var icyJob: Job? = null
    private val trafficScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trafficJob: Job? = null

    /** Media id of the playing item, cached on the main thread for the IO sampler. */
    @Volatile
    private var currentStationId: String? = null

    override fun onCreate() {
        super.onCreate()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        RadioEqualizer.attach(this, player.audioSessionId)
        AudioSpectrum.attach(this, player.audioSessionId)

        // Live streams never complete a load event, so traffic is booked by polling the
        // process-wide byte counter while the service is alive.
        trafficJob = trafficScope.launch {
            while (isActive) {
                TrafficStore.get(this@PlaybackService).sample(currentStationId)
                delay(2000)
            }
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                RadioEqualizer.attach(this@PlaybackService, audioSessionId)
                AudioSpectrum.attach(this@PlaybackService, audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                scheduleRetry(player)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    retryCount = 0
                    cancelRetry()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                Prefs.get(this@PlaybackService).widgetPlaying = isPlaying
                RadioWidget.update(this@PlaybackService)
                // The audio tap may arrive later (permission dialog, session change).
                if (isPlaying && !AudioSpectrum.isReady) {
                    AudioSpectrum.attach(this@PlaybackService, player.audioSessionId)
                }
                AudioSpectrum.setEnabled(isPlaying)
                if (isPlaying) startIcy(player.currentMediaItem?.localConfiguration?.uri?.toString())
                else stopIcy(clear = false)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentStationId = mediaItem?.mediaId
                if (player.isPlaying) {
                    startIcy(mediaItem?.localConfiguration?.uri?.toString())
                } else {
                    stopIcy(clear = true)
                }
                val station = StationCatalog.byId(mediaItem?.mediaId) ?: return
                Prefs.get(this@PlaybackService).apply {
                    widgetTitle = station.name
                    widgetSubtitle = station.subtitle
                    widgetLogo = station.logo ?: 0
                }
                RadioWidget.update(this@PlaybackService)
            }
        })

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(object : MediaSession.Callback {
                /**
                 * On car head units the steering-wheel buttons are delivered as
                 * media-button intents to the media session, not to the Activity
                 * window. While the TV tab is open these keys must switch TV
                 * channels instead of radio stations.
                 */
                override fun onMediaButtonEvent(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo,
                    intent: Intent,
                ): Boolean {
                    if (!TvControls.active || intent.action != Intent.ACTION_MEDIA_BUTTON) return false
                    val keyEvent = intent.getParcelableExtra<android.view.KeyEvent>(Intent.EXTRA_KEY_EVENT)
                        ?: return false
                    return TvControls.handleKeyEvent(keyEvent.keyCode, keyEvent.action)
                }
            })
            .build()
    }

    private fun scheduleRetry(player: ExoPlayer) {
        cancelRetry()
        val delay = min((1L shl min(retryCount, 4)) * 1000L, 15_000L)
        retryCount++
        val runnable = Runnable {
            if (player.playerError != null || player.playbackState == Player.STATE_IDLE) {
                try {
                    player.prepare()
                    player.play()
                } catch (_: Exception) {
                }
            }
        }
        retryRunnable = runnable
        handler.postDelayed(runnable, delay)
    }

    private fun cancelRetry() {
        retryRunnable?.let { handler.removeCallbacks(it) }
        retryRunnable = null
    }

    private fun startIcy(url: String?) {
        icyJob?.cancel()
        if (url == null) {
            NowPlaying.clear()
            return
        }
        icyJob = icyScope.launch {
            while (isActive) {
                val title = IcyMetadata.readTitle(url)
                if (title != null) NowPlaying.set(title)
                delay(20_000)
            }
        }
    }

    private fun stopIcy(clear: Boolean) {
        icyJob?.cancel()
        icyJob = null
        if (clear) NowPlaying.clear()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        cancelRetry()
        trafficJob?.cancel()
        RadioEqualizer.release()
        AudioSpectrum.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}





