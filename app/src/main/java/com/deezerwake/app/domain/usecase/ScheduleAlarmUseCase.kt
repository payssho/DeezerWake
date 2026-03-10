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

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("ALARM_ID", effectiveAlarm.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            effectiveAlarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            pendingIntent
        )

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

        // repeatDays uses 1=Monday..7=Sunday; Calendar uses 2=Monday..7=Saturday,1=Sunday
        val calendarDays = repeatDays.map { domainDayToCalendarDay(it) }.sorted()
        val todayCalDay = now.get(Calendar.DAY_OF_WEEK)

        // Check if today is a repeat day and the time hasn't passed yet
        if (todayCalDay in calendarDays && target.after(now)) {
            return target.timeInMillis
        }

        // Find next matching day
        val nextCalDay = calendarDays.firstOrNull { it > todayCalDay }
        val daysToAdd = if (nextCalDay != null) {
            nextCalDay - todayCalDay
        } else {
            7 - todayCalDay + calendarDays.first()
        }

        target.add(Calendar.DAY_OF_YEAR, daysToAdd)
        return target.timeInMillis
    }

    /** Converts domain day (1=Mon..7=Sun) to Calendar day (Calendar.MONDAY=2..Calendar.SUNDAY=1). */
    private fun domainDayToCalendarDay(domainDay: Int): Int {
        return if (domainDay == 7) Calendar.SUNDAY else domainDay + 1
    }
}
