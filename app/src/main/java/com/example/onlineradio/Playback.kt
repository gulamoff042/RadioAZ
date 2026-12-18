package com.example.onlineradio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController

/** Builds the media queue and applies it to the controller (app UI and widget share this). */
object RadioPlayback {

    fun toMediaItem(context: Context, station: Station): MediaItem {
        val artwork = stationArtwork(context, station)
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(station.subtitle)
            .setAlbumTitle("Radio.TV")
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .apply {
                if (artwork != null) {
                    setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(station.url)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun queue(context: Context): List<MediaItem> =
        StationCatalog.stations.map { toMediaItem(context, it) }

    fun play(context: Context, controller: MediaController, station: Station) {
        val index = StationCatalog.indexOf(station).coerceAtLeast(0)
        controller.setMediaItems(queue(context), index, 0L)
        controller.prepare()
        controller.play()
    }

    /**
     * Restores the last played station as a prepared-but-paused queue,
     * so the mini player is ready right after launch.
     */
    fun restoreLast(context: Context, controller: MediaController, prefs: Prefs) {
        if (controller.mediaItemCount > 0) return
        val station = StationCatalog.byId(prefs.lastStationId) ?: return
        val index = StationCatalog.indexOf(station).coerceAtLeast(0)
        controller.setMediaItems(queue(context), index, 0L)
        controller.prepare()
    }

    /** Widget entry point: plays the last station if the queue is empty. */
    fun toggle(context: Context, controller: MediaController, prefs: Prefs) {
        if (controller.mediaItemCount == 0) {
            val station = StationCatalog.byId(prefs.lastStationId) ?: StationCatalog.stations.first()
            play(context, controller, station)
            return
        }
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun next(controller: MediaController) {
        if (controller.mediaItemCount == 0) return
        controller.seekToNextMediaItem()
        controller.play()
    }

    fun previous(controller: MediaController) {
        if (controller.mediaItemCount == 0) return
        controller.seekToPreviousMediaItem()
        controller.play()
    }
}

