package com.deezerwake.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.deezerwake.app.R

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive called, action=${intent.action}, extras=${intent.extras}")

        val alarmId = intent.getLongExtra(AlarmService.EXTRA_ALARM_ID, -1L)
        if (alarmId == -1L) {
            Log.w(TAG, "No alarm ID in intent, ignoring")
            return
        }

        val isWarning = intent.getBooleanExtra(EXTRA_IS_WARNING, false)

        if (isWarning) {
            Log.d(TAG, "Showing warning notification for alarm $alarmId")
            showWarningNotification(context)
        } else {
            Log.d(TAG, "Starting AlarmService for alarm $alarmId")
            try {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
                Log.d(TAG, "startForegroundService called successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start AlarmService", e)
            }
        }
    }

    private fun showWarningNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                AlarmService.CHANNEL_ID_WARNING,
                "Rappel de réveil",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, AlarmService.CHANNEL_ID_WARNING)
            .setContentTitle("Réveil dans 5 minutes")
            .setContentText("Prépare-toi, ton réveil DeezerWake va sonner !")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(AlarmService.NOTIFICATION_ID_WARNING, notification)
    }

    companion object {
        private const val TAG = "DW_AlarmReceiver"
        const val EXTRA_IS_WARNING = "IS_WARNING"
    }
}
