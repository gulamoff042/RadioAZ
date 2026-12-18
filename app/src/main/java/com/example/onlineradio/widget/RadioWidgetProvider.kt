package com.example.onlineradio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.onlineradio.MainActivity
import com.example.onlineradio.Prefs
import com.example.onlineradio.R

class RadioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        RadioWidget.update(context)
    }
}

object RadioWidget {

    private const val ACTION_TOGGLE = "com.example.onlineradio.widget.TOGGLE"
    private const val ACTION_NEXT = "com.example.onlineradio.widget.NEXT"
    private const val ACTION_PREV = "com.example.onlineradio.widget.PREV"

    fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, RadioWidgetProvider::class.java))
        if (ids.isEmpty()) return
        manager.updateAppWidget(ids, buildViews(context))
    }

    private fun buildViews(context: Context): RemoteViews {
        val prefs = Prefs.get(context)
        val views = RemoteViews(context.packageName, R.layout.widget_radio)

        views.setTextViewText(R.id.widget_title, prefs.widgetTitle ?: "Radio.TV")
        views.setTextViewText(
            R.id.widget_status,
            prefs.widgetSubtitle ?: context.getString(R.string.app_name),
        )

        val logo = prefs.widgetLogo
        if (logo != 0) {
            views.setImageViewResource(R.id.widget_logo, logo)
        } else {
            views.setImageViewResource(R.id.widget_logo, R.mipmap.ic_launcher)
        }

        views.setImageViewResource(
            R.id.widget_play,
            if (prefs.widgetPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play,
        )

        views.setOnClickPendingIntent(R.id.widget_play, broadcast(context, ACTION_TOGGLE, 1))
        views.setOnClickPendingIntent(R.id.widget_next, broadcast(context, ACTION_NEXT, 2))
        views.setOnClickPendingIntent(R.id.widget_prev, broadcast(context, ACTION_PREV, 3))
        views.setOnClickPendingIntent(R.id.widget_logo, openApp(context, 4))
        views.setOnClickPendingIntent(R.id.widget_title, openApp(context, 5))
        views.setOnClickPendingIntent(R.id.widget_status, openApp(context, 6))
        return views
    }

    private fun broadcast(context: Context, action: String, code: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openApp(context: Context, code: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Asks the launcher to place the widget; supported from Android 8. */
    fun requestPin(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, RadioWidgetProvider::class.java)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return manager.requestPinAppWidget(provider, null, null)
    }
}

