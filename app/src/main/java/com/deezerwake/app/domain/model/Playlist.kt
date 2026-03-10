package com.deezerwake.app.domain.model

data class Playlist(
    val id: Long,
    val title: String,
    val nbTracks: Int,
    val coverUrl: String?
)
