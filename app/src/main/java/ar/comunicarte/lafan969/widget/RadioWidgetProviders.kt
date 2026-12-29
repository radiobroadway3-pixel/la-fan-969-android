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

object WidgetUpdater {
    fun updateAll(context: Context, title: String, subtitle: String, isPlaying: Boolean) {
        val manager = AppWidgetManager.getInstance(context)
        val ids4x1 = manager.getAppWidgetIds(ComponentName(context, RadioWidget4x1Provider::class.java))
        val ids4x2 = manager.getAppWidgetIds(ComponentName(context, RadioWidget4x2Provider::class.java))
        ids4x1.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, R.layout.widget_radio_4x1, title, subtitle, isPlaying))
        }
        ids4x2.forEach { id ->
            manager.updateAppWidget(id, buildViews(context, R.layout.widget_radio_4x2, title, subtitle, isPlaying))
        }
    }

    fun buildViews(
        context: Context,
        layoutRes: Int,
        title: String,
        subtitle: String,
        isPlaying: Boolean
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextViewText(R.id.widget_subtitle, subtitle)
        views.setImageViewResource(
            R.id.widget_play_btn,
            if (isPlaying) R.drawable.ic_pause_white else R.drawable.ic_play_white
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)

        val toggleIntent = Intent(context, RadioPlaybackService::class.java).apply {
            action = RadioPlaybackService.ACTION_TOGGLE_PLAY
        }
        val togglePending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                context,
                102,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                context,
                102,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        views.setOnClickPendingIntent(R.id.widget_play_btn, togglePending)
        return views
    }
}

class RadioWidget4x1Provider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = WidgetUpdater.buildViews(
                context,
                R.layout.widget_radio_4x1,
                "La Fan 96.9 FM",
                "Juan José Castelli, Chaco",
                false
            )
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

class RadioWidget4x2Provider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = WidgetUpdater.buildViews(
                context,
                R.layout.widget_radio_4x2,
                "La Fan 96.9 FM",
                "Juan José Castelli, Chaco",
                false
            )
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
