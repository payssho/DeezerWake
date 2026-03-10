package com.deezerwake.app.data.repository

import com.deezerwake.app.data.local.datastore.TokenDataStore
import com.deezerwake.app.data.remote.api.DeezerApiService
import com.deezerwake.app.data.remote.dto.PlaylistDto
import com.deezerwake.app.data.remote.dto.TrackDto
import com.deezerwake.app.data.remote.dto.TrackListDto
import com.deezerwake.app.data.remote.dto.UserDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeezerRepository @Inject constructor(
    private val apiService: DeezerApiService,
    private val dataStore: TokenDataStore
) {

    suspend fun searchUsers(query: String): Result<List<UserDto>> = try {
        val response = apiService.searchUsers(query)
        Result.success(response.data)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getUserProfile(userId: Long): Result<UserDto> = try {
        val user = apiService.getUserProfile(userId)
        Result.success(user)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun saveUserProfile(id: Long, name: String, pictureUrl: String?) {
        dataStore.saveUserProfile(id, name, pictureUrl)
    }

    suspend fun getUserPlaylists(): Result<List<PlaylistDto>> = try {
        val userId = requireUserId()
        val allPlaylists = mutableListOf<PlaylistDto>()
        var index = 0
        val limit = 100

        do {
            val response = apiService.getUserPlaylists(userId, index, limit)
            allPlaylists.addAll(response.data)
            index += limit
        } while (response.next != null)

        Result.success(allPlaylists)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getUserFavoriteTracks(index: Int = 0, limit: Int = 100): Result<TrackListDto> = try {
        val userId = requireUserId()
        val playlists = apiService.getUserPlaylists(userId, 0, 100)
        val lovedPlaylist = playlists.data.firstOrNull { it.is_loved_track }
        if (lovedPlaylist != null) {
            val tracks = apiService.getPlaylistTracks(lovedPlaylist.id, index, limit)
            Result.success(tracks)
        } else {
            Result.success(TrackListDto(data = emptyList(), total = 0, next = null))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getAllFavoriteTracks(): Result<List<TrackDto>> = try {
        val userId = requireUserId()
        val playlists = apiService.getUserPlaylists(userId, 0, 100)
        val lovedPlaylist = playlists.data.firstOrNull { it.is_loved_track }
        if (lovedPlaylist != null) {
            val allTracks = fetchAllPlaylistTracks(lovedPlaylist.id)
            Result.success(allTracks)
        } else {
            Result.success(emptyList())
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getPlaylistTracks(playlistId: Long): Result<List<TrackDto>> = try {
        val allTracks = fetchAllPlaylistTracks(playlistId)
        Result.success(allTracks)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getUserArtistsCount(): Result<Int> = try {
        val userId = requireUserId()
        val response = apiService.getUserArtists(userId, index = 0, limit = 1)
        Result.success(response.total)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun getUserId(): Long? = dataStore.getUserId()

    fun isLoggedIn(): Boolean = dataStore.isLoggedIn()

    fun clearSession() = dataStore.clearSession()

    private fun requireUserId(): Long {
        return dataStore.getUserId()
            ?: throw IllegalStateException("Aucun profil Deezer configuré.")
    }

    private suspend fun fetchAllPlaylistTracks(playlistId: Long): List<TrackDto> {
        val allTracks = mutableListOf<TrackDto>()
        var index = 0
        val limit = 100

        do {
            val response = apiService.getPlaylistTracks(playlistId, index, limit)
            allTracks.addAll(response.data)
            index += limit
        } while (response.next != null)

        return allTracks
    }
}
