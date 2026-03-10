package com.deezerwake.app.domain.usecase

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.domain.model.Alarm
import com.deezerwake.app.domain.model.toEntity
import com.deezerwake.app.service.AlarmReceiver
import com.deezerwake.app.service.AlarmService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject

class ScheduleAlarmUseCase @Inject constructor(
    private val alarmRepository: AlarmRepository,
    @ApplicationContext private val context: Context
) {
    suspend operator fun invoke(alarm: Alarm): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return false
        }

        val entity = alarm.toEntity()
        val savedId = alarmRepository.insertAlarm(entity)
        val effectiveAlarm = if (alarm.id == 0L) alarm.copy(id = savedId) else alarm

        val triggerTime = calculateNextTriggerTime(effectiveAlarm.hour, effectiveAlarm.minute, effectiveAlarm.repeatDays)

        val alarmIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_ALARM_ID, effectiveAlarm.id)
        }

        val alarmPendingIntent = PendingIntent.getBroadcast(
            context,
            effectiveAlarm.id.toInt(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            alarmPendingIntent
        )

        val warningTime = triggerTime - 5 * 60 * 1000L
        if (warningTime > System.currentTimeMillis()) {
            val warningIntent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra(AlarmService.EXTRA_ALARM_ID, effectiveAlarm.id)
                putExtra(AlarmReceiver.EXTRA_IS_WARNING, true)
            }

            val warningPendingIntent = PendingIntent.getBroadcast(
                context,
                effectiveAlarm.id.toInt() + AlarmService.WARNING_REQUEST_CODE_OFFSET,
                warningIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                warningTime,
                warningPendingIntent
            )
        }

        return true
    }

    private fun calculateNextTriggerTime(hour: Int, minute: Int, repeatDays: List<Int>): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDays.isEmpty()) {
            if (target.before(now) || target == now) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        val calendarDays = repeatDays.map { domainDayToCalendarDay(it) }.sorted()
        val todayCalDay = now.get(Calendar.DAY_OF_WEEK)

        if (todayCalDay in calendarDays && target.after(now)) {
            return target.timeInMillis
        }

        val nextCalDay = calendarDays.firstOrNull { it > todayCalDay }
        val daysToAdd = if (nextCalDay != null) {
            nextCalDay - todayCalDay
        } else {
            7 - todayCalDay + calendarDays.first()
        }

        target.add(Calendar.DAY_OF_YEAR, daysToAdd)
        return target.timeInMillis
    }

    private fun domainDayToCalendarDay(domainDay: Int): Int {
        return if (domainDay == 7) Calendar.SUNDAY else domainDay + 1
    }
}
