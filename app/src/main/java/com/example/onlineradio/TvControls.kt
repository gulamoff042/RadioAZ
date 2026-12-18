package com.example.onlineradio

import android.view.KeyEvent

/**
 * Bridge between the TV player (Compose screen) and hardware media keys
 * (steering wheel buttons, headset buttons). The keys are delivered either to
 * the Activity window or — much more often on head units — to the media
 * session of [PlaybackService]; both paths go through [handleKeyEvent].
 */
object TvControls {

    @Volatile
    var active: Boolean = false

    /** While the channel search field is focused, arrow keys must edit the text. */
    @Volatile
    var searchFocused: Boolean = false

    @Volatile
    var onNext: (() -> Unit)? = null

    @Volatile
    var onPrev: (() -> Unit)? = null

    @Volatile
    var onToggle: (() -> Unit)? = null

    private const val ACTION_NEXT = 1
    private const val ACTION_PREV = 2
    private const val ACTION_TOGGLE = 3

    /**
     * Routes a key press to the TV player while the TV tab is on screen.
     * Returns true when the event was consumed by the TV and must not reach
     * the radio media session (or the focused text field).
     */
    fun handleKeyEvent(keyCode: Int, action: Int): Boolean {
        if (!active) return false
        val command = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_CHANNEL_UP,
            -> ACTION_NEXT

            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_CHANNEL_DOWN,
            -> ACTION_PREV

            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            -> ACTION_TOGGLE

            KeyEvent.KEYCODE_DPAD_RIGHT -> if (searchFocused) return false else ACTION_NEXT
            KeyEvent.KEYCODE_DPAD_LEFT -> if (searchFocused) return false else ACTION_PREV

            else -> return false
        }
        // Swallow the matching ACTION_UP too, otherwise the default media session
        // handling would still fire and change the radio station.
        if (action == KeyEvent.ACTION_DOWN) {
            when (command) {
                ACTION_NEXT -> { onNext?.invoke(); return true }
                ACTION_PREV -> { onPrev?.invoke(); return true }
                ACTION_TOGGLE -> { onToggle?.invoke(); return true }
                else -> return false
            }
        }
        return true
    }

    fun clear() {
        active = false
        searchFocused = false
        onNext = null
        onPrev = null
        onToggle = null
    }
}
