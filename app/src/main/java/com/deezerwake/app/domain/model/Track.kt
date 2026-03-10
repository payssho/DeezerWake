package com.deezerwake.app.domain.model

data class Track(
    val id: Long,
    val title: String,
    val previewUrl: String?,
    val artistName: String,
    val albumTitle: String,
    val albumCoverUrl: String?
)
