package com.deezerwake.app.domain.usecase

import com.deezerwake.app.data.repository.DeezerRepository
import com.deezerwake.app.domain.model.Track
import com.deezerwake.app.domain.model.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetFavoriteTracksUseCase @Inject constructor(
    private val deezerRepository: DeezerRepository
) {
    operator fun invoke(): Flow<Result<List<Track>>> = flow {
        try {
            val result = deezerRepository.getAllFavoriteTracks()
            val tracks = result.getOrThrow().map { it.toDomain() }
            emit(Result.success(tracks))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
