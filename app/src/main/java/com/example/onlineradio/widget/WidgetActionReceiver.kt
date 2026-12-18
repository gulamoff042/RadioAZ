package com.example.onlineradio.widget

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.onlineradio.MainActivity
import com.example.onlineradio.PlaybackService
import com.example.onlineradio.Prefs
import com.example.onlineradio.RadioPlayback

/** Handles the widget transport buttons by talking to the media session service. */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()

        future.addListener(
            {
                val controller = try {
                    future.get()
                } catch (t: Throwable) {
                    Log.w("WidgetAction", "controller failed: ${t.javaClass.simpleName}: ${t.message}")
                    null
                }
                Log.d("WidgetAction", "action=$action controller=${controller != null}")
                if (controller != null) {
                    val prefs = Prefs.get(appContext)
                    when (action) {
                        ACTION_TOGGLE -> RadioPlayback.toggle(appContext, controller, prefs)
                        ACTION_NEXT -> RadioPlayback.next(controller)
                        ACTION_PREV -> RadioPlayback.previous(controller)
                    }
                    MediaController.releaseFuture(future)
                } else {
                    MediaController.releaseFuture(future)
                    appContext.startActivity(
                        Intent(appContext, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                pendingResult.finish()
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private companion object {
        const val ACTION_TOGGLE = "com.example.onlineradio.widget.TOGGLE"
        const val ACTION_NEXT = "com.example.onlineradio.widget.NEXT"
        const val ACTION_PREV = "com.example.onlineradio.widget.PREV"
    }
}

