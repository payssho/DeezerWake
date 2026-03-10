package com.deezerwake.app.domain.usecase

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.deezerwake.app.service.AlarmReceiver
import com.deezerwake.app.service.AlarmService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class CancelAlarmUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    operator fun invoke(alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val alarmIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
        }
        val alarmPendingIntent = PendingIntent.getBroadcast(
            context, alarmId.toInt(), alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(alarmPendingIntent)
        alarmPendingIntent.cancel()

        val warningIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_WARNING, true)
        }
        val warningPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + AlarmService.WARNING_REQUEST_CODE_OFFSET,
            warningIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(warningPendingIntent)
        warningPendingIntent.cancel()
    }
}
