package com.deezerwake.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Query("SELECT * FROM alarm_history ORDER BY triggeredAt DESC")
    fun getAll(): Flow<List<AlarmHistoryEntity>>

    @Query("SELECT * FROM alarm_history WHERE alarmId = :alarmId ORDER BY triggeredAt DESC")
    suspend fun getByAlarmId(alarmId: Long): List<AlarmHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: AlarmHistoryEntity)

    @Query("SELECT COUNT(*) FROM alarm_history")
    fun getCount(): Flow<Int>
}
