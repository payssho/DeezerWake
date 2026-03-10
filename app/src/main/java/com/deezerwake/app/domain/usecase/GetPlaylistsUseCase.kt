package com.deezerwake.app.domain.usecase

import com.deezerwake.app.data.repository.DeezerRepository
import com.deezerwake.app.domain.model.Playlist
import com.deezerwake.app.domain.model.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetPlaylistsUseCase @Inject constructor(
    private val deezerRepository: DeezerRepository
) {
    operator fun invoke(): Flow<Result<List<Playlist>>> = flow {
        try {
            val result = deezerRepository.getUserPlaylists()
            val playlists = result.getOrThrow().map { it.toDomain() }
            emit(Result.success(playlists))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
