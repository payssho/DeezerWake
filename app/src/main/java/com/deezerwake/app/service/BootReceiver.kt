package com.deezerwake.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.domain.model.toDomain
import com.deezerwake.app.domain.usecase.ScheduleAlarmUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootReceiverEntryPoint {
        fun alarmRepository(): AlarmRepository
        fun scheduleAlarmUseCase(): ScheduleAlarmUseCase
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()

        try {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                BootReceiverEntryPoint::class.java
            )

            val alarmRepository = entryPoint.alarmRepository()
            val scheduleAlarmUseCase = entryPoint.scheduleAlarmUseCase()

            runBlocking(Dispatchers.IO) {
                val enabledAlarms = alarmRepository.getEnabledAlarms()

                for (entity in enabledAlarms) {
                    try {
                        val alarm = entity.toDomain()
                        scheduleAlarmUseCase(alarm)
                        Log.d(TAG, "Rescheduled alarm ${alarm.id} after boot")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to reschedule alarm ${entity.id}", e)
                    }
                }

                Log.d(TAG, "Rescheduled ${enabledAlarms.size} alarms after boot")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error rescheduling alarms on boot", e)
        } finally {
            pendingResult.finish()
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
