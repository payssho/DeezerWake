package com.deezerwake.app.domain.model

data class AlarmHistory(
    val id: Long = 0,
    val alarmId: Long,
    val triggeredAt: Long,
    val trackTitle: String,
    val trackArtist: String,
    val playlistName: String,
    val playMode: String,
    val wasDeepLinkSuccess: Boolean
)
