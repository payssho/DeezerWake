package com.deezerwake.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarm_history")
data class AlarmHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val triggeredAt: Long,
    val trackTitle: String,
    val trackArtist: String,
    val playlistName: String,
    val playMode: String,
    val wasDeepLinkSuccess: Boolean
)
