package com.deezerwake.app.data.repository

import com.deezerwake.app.data.local.db.AlarmDao
import com.deezerwake.app.data.local.db.AlarmEntity
import com.deezerwake.app.data.local.db.AlarmHistoryEntity
import com.deezerwake.app.data.local.db.HistoryDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(
    private val alarmDao: AlarmDao,
    private val historyDao: HistoryDao
) {

    fun getAllAlarms(): Flow<List<AlarmEntity>> = alarmDao.getAll()

    suspend fun getAlarmById(id: Long): AlarmEntity? = alarmDao.getById(id)

    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabled()

    suspend fun insertAlarm(alarm: AlarmEntity): Long = alarmDao.insert(alarm)

    suspend fun updateAlarm(alarm: AlarmEntity) = alarmDao.update(alarm)

    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.delete(alarm)

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) = alarmDao.setEnabled(id, enabled)

    suspend fun insertHistory(history: AlarmHistoryEntity) = historyDao.insert(history)

    fun getAllHistory(): Flow<List<AlarmHistoryEntity>> = historyDao.getAll()

    fun getHistoryCount(): Flow<Int> = historyDao.getCount()
}
