package com.example.onlineradio

import android.content.Context

/** Small persistence layer: language, favorites, last station, custom playlists. */
class Prefs private constructor(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences("radio_az", Context.MODE_PRIVATE)

    var lang: Lang
        get() = Lang.fromCode(sp.getString(KEY_LANG, Lang.AZ.code))
        set(value) = sp.edit().putString(KEY_LANG, value.code).apply()

    var lastStationId: String?
        get() = sp.getString(KEY_LAST_STATION, null)
        set(value) = sp.edit().putString(KEY_LAST_STATION, value).apply()

    var lastPlaylistUrl: String?
        get() = sp.getString(KEY_LAST_PLAYLIST, null)
        set(value) = sp.edit().putString(KEY_LAST_PLAYLIST, value).apply()

    fun favorites(): Set<String> = sp.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(id: String): Boolean = favorites().contains(id)

    fun toggleFavorite(id: String): Boolean {
        val current = favorites().toMutableSet()
        val nowFavorite = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        sp.edit().putStringSet(KEY_FAVORITES, current).apply()
        return nowFavorite
    }

    fun customPlaylists(): List<TvPlaylist> =
        sp.getStringSet(KEY_PLAYLISTS, emptySet())
            ?.mapNotNull { raw ->
                val parts = raw.split(SEP)
                if (parts.size >= 3) TvPlaylist(parts[0], parts[1], parts[2]) else null
            }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()

    fun addPlaylist(name: String, url: String): TvPlaylist {
        val playlist = TvPlaylist("u" + System.currentTimeMillis(), name, url)
        val all = customPlaylists().toMutableSet()
        all.add(playlist)
        sp.edit().putStringSet(KEY_PLAYLISTS, all.map { "${it.id}$SEP${it.name}$SEP${it.url}" }.toSet()).apply()
        return playlist
    }

    fun removePlaylist(playlist: TvPlaylist) {
        val all = customPlaylists().filterNot { it.id == playlist.id }
        sp.edit().putStringSet(KEY_PLAYLISTS, all.map { "${it.id}$SEP${it.name}$SEP${it.url}" }.toSet()).apply()
    }

    /** Snapshot of playback state used by the home screen widget. */
    var widgetTitle: String?
        get() = sp.getString(KEY_WIDGET_TITLE, null)
        set(value) = sp.edit().putString(KEY_WIDGET_TITLE, value).apply()

    var widgetSubtitle: String?
        get() = sp.getString(KEY_WIDGET_SUBTITLE, null)
        set(value) = sp.edit().putString(KEY_WIDGET_SUBTITLE, value).apply()

    var widgetPlaying: Boolean
        get() = sp.getBoolean(KEY_WIDGET_PLAYING, false)
        set(value) = sp.edit().putBoolean(KEY_WIDGET_PLAYING, value).apply()

    var widgetLogo: Int
        get() = sp.getInt(KEY_WIDGET_LOGO, 0)
        set(value) = sp.edit().putInt(KEY_WIDGET_LOGO, value).apply()

    companion object {
        private const val KEY_LANG = "lang"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_LAST_STATION = "last_station"
        private const val KEY_LAST_PLAYLIST = "last_playlist"
        private const val KEY_PLAYLISTS = "custom_playlists"
        private const val KEY_WIDGET_TITLE = "widget_title"
        private const val KEY_WIDGET_SUBTITLE = "widget_subtitle"
        private const val KEY_WIDGET_PLAYING = "widget_playing"
        private const val KEY_WIDGET_LOGO = "widget_logo"
        private const val SEP = "\u0001"

        @Volatile
        private var instance: Prefs? = null

        fun get(context: Context): Prefs =
            instance ?: synchronized(this) {
                instance ?: Prefs(context).also { instance = it }
            }
    }
}
