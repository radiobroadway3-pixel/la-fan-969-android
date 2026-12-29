package ar.comunicarte.lafan969.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ar.comunicarte.lafan969.MainActivity

class RadioAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        context.startActivity(launch)
    }
}
