package com.deezerwake.app.data.remote.dto

data class UserDto(
    val id: Long,
    val name: String,
    val picture_medium: String?,
    val picture_big: String?
)

data class UserSearchResultDto(
    val data: List<UserDto>,
    val total: Int,
    val next: String?
)
