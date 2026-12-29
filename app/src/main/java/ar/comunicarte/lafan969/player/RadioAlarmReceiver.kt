package ar.comunicarte.lafan969.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import ar.comunicarte.lafan969.MainActivity
import ar.comunicarte.lafan969.R

class RadioAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_TYPE = "alarm_type"
        const val EXTRA_TITLE = "alarm_title"
        const val TYPE_RADIAL_ALARM = "radial_alarm"
        const val TYPE_SHOW_REMINDER = "show_reminder"
        private const val CHANNEL_ID = "lafan_reminders_channel"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_SHOW_REMINDER
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "La Fan 96.9 FM"

        if (type == TYPE_RADIAL_ALARM) {
            val serviceIntent = Intent(context, RadioPlaybackService::class.java).apply {
                action = RadioPlaybackService.ACTION_START_ALARM
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios y Despertador",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            201,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play_white)
            .setContentTitle(if (type == TYPE_RADIAL_ALARM) "Despertador La Fan 96.9 FM" else "Ya comienza en La Fan 96.9 FM")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        manager.notify(title.hashCode(), notification)
    }
}
