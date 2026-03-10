package com.deezerwake.app.data.remote.dto

data class PlaylistListDto(
    val data: List<PlaylistDto>,
    val total: Int,
    val next: String?
)

data class PlaylistDto(
    val id: Long,
    val title: String,
    val nb_tracks: Int,
    val picture_medium: String?,
    val picture_big: String?,
    val is_loved_track: Boolean = false
)
