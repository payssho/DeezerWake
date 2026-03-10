package com.deezerwake.app.data.remote.api

import com.deezerwake.app.data.remote.dto.ArtistListDto
import com.deezerwake.app.data.remote.dto.PlaylistListDto
import com.deezerwake.app.data.remote.dto.TrackListDto
import com.deezerwake.app.data.remote.dto.UserDto
import com.deezerwake.app.data.remote.dto.UserSearchResultDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface DeezerApiService {

    @GET("user/{id}")
    suspend fun getUserProfile(@Path("id") userId: Long): UserDto

    @GET("user/{id}/playlists")
    suspend fun getUserPlaylists(
        @Path("id") userId: Long,
        @Query("index") index: Int = 0,
        @Query("limit") limit: Int = 100
    ): PlaylistListDto

    @GET("playlist/{id}/tracks")
    suspend fun getPlaylistTracks(
        @Path("id") playlistId: Long,
        @Query("index") index: Int = 0,
        @Query("limit") limit: Int = 100
    ): TrackListDto

    @GET("user/{id}/artists")
    suspend fun getUserArtists(
        @Path("id") userId: Long,
        @Query("index") index: Int = 0,
        @Query("limit") limit: Int = 25
    ): ArtistListDto

    @GET("search/user")
    suspend fun searchUsers(@Query("q") query: String): UserSearchResultDto
}
