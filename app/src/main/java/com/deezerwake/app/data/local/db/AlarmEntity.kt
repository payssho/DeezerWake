package com.deezerwake.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val hour: Int,
    val minute: Int,
    val repeatDays: String,
    val isEnabled: Boolean = true,
    val playlistId: Long? = null,
    val playlistType: String,
    val playlistName: String,
    val playlistCoverUrl: String = "",
    val volumeLevel: Int = 80,
    val snoozeMinutes: Int = 10,
    val playMode: String = "INTERNAL",
    val playbackMode: String = "SHUFFLE"
)
