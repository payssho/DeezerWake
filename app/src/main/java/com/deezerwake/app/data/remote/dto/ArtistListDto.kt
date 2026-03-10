package com.deezerwake.app.data.remote.dto

data class ArtistListDto(
    val data: List<ArtistSimpleDto>,
    val total: Int,
    val next: String?
)
