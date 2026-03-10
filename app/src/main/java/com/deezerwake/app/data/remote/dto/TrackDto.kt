package com.deezerwake.app.data.remote.dto

data class TrackListDto(
    val data: List<TrackDto>,
    val total: Int,
    val next: String?
)

data class TrackDto(
    val id: Long,
    val title: String,
    val preview: String?,
    val artist: ArtistSimpleDto?,
    val album: AlbumSimpleDto?
)

data class ArtistSimpleDto(
    val id: Long,
    val name: String,
    val picture_medium: String?
)

data class AlbumSimpleDto(
    val id: Long,
    val title: String,
    val cover_medium: String?,
    val cover_big: String?
)
