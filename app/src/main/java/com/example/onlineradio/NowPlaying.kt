package com.example.onlineradio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Currently playing song, parsed from the stream's ICY metadata. */
object NowPlaying {

    private val _title = MutableStateFlow<String?>(null)
    val title: StateFlow<String?> = _title

    fun set(value: String?) {
        if (_title.value != value) _title.value = value
    }

    fun clear() = set(null)
}
