package ar.comunicarte.lafan969.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import ar.comunicarte.lafan969.MainActivity
import ar.comunicarte.lafan969.R
import ar.comunicarte.lafan969.player.RadioPlaybackService

class RadioWidget4x1Provider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        RadioWidgetUpdater.updateAll(context, isPlaying = false, title = "La Fan 96.9 FM", artist = "Tocar para escuchar")
    }
}

class RadioWidget4x2Provider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        RadioWidgetUpdater.updateAll(context, isPlaying = false, title = "La Fan 96.9 FM", artist = "Juan José Castelli, Chaco")
    }
}

object RadioWidgetUpdater {
    fun updateAll(context: Context, isPlaying: Boolean, title: String, artist: String) {
        val manager = AppWidgetManager.getInstance(context)

        val toggleIntent = Intent(context, RadioPlaybackService::class.java).apply {
            action = RadioPlaybackService.ACTION_TOGGLE_PLAY
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val playPendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, 100, toggleIntent, flags)
        } else {
            PendingIntent.getService(context, 100, toggleIntent, flags)
        }

        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            101,
            Intent(context, MainActivity::class.java),
            flags
        )

        fun bind(layoutRes: Int, providerClass: Class<*>) {
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isEmpty()) return
            val views = RemoteViews(context.packageName, layoutRes).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_subtitle, artist)
                setImageViewResource(
                    R.id.widget_play_btn,
                    if (isPlaying) R.drawable.ic_pause_white else R.drawable.ic_play_white
                )
                setOnClickPendingIntent(R.id.widget_play_btn, playPendingIntent)
                setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
            }
            manager.updateAppWidget(ids, views)
        }

        bind(R.layout.widget_radio_4x1, RadioWidget4x1Provider::class.java)
        bind(R.layout.widget_radio_4x2, RadioWidget4x2Provider::class.java)
    }
}
