package com.deezerwake.app.domain.model

import com.deezerwake.app.data.local.db.AlarmEntity
import com.deezerwake.app.data.local.db.AlarmHistoryEntity
import com.deezerwake.app.data.remote.dto.PlaylistDto
import com.deezerwake.app.data.remote.dto.TrackDto
import com.deezerwake.app.data.remote.dto.UserDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

private val gson = Gson()

fun AlarmEntity.toDomain(): Alarm {
    val daysList: List<Int> = if (repeatDays.isBlank()) {
        emptyList()
    } else {
        gson.fromJson(repeatDays, object : TypeToken<List<Int>>() {}.type)
    }
    return Alarm(
        id = id,
        label = label,
        hour = hour,
        minute = minute,
        repeatDays = daysList,
        isEnabled = isEnabled,
        playlistId = playlistId,
        playlistType = playlistType,
        playlistName = playlistName,
        playlistCoverUrl = playlistCoverUrl,
        volumeLevel = volumeLevel,
        snoozeMinutes = snoozeMinutes,
        playMode = playMode,
        playbackMode = playbackMode
    )
}

fun Alarm.toEntity(): AlarmEntity {
    return AlarmEntity(
        id = id,
        label = label,
        hour = hour,
        minute = minute,
        repeatDays = gson.toJson(repeatDays),
        isEnabled = isEnabled,
        playlistId = playlistId,
        playlistType = playlistType,
        playlistName = playlistName,
        playlistCoverUrl = playlistCoverUrl,
        volumeLevel = volumeLevel,
        snoozeMinutes = snoozeMinutes,
        playMode = playMode,
        playbackMode = playbackMode
    )
}

fun TrackDto.toDomain(): Track {
    return Track(
        id = id,
        title = title,
        previewUrl = preview,
        artistName = artist?.name ?: "",
        albumTitle = album?.title ?: "",
        albumCoverUrl = album?.cover_medium
    )
}

fun PlaylistDto.toDomain(): Playlist {
    return Playlist(
        id = id,
        title = title,
        nbTracks = nb_tracks,
        coverUrl = picture_medium
    )
}

fun UserDto.toDomain(): User {
    return User(
        id = id,
        name = name,
        pictureUrl = picture_medium
    )
}

fun AlarmHistoryEntity.toDomain(): AlarmHistory {
    return AlarmHistory(
        id = id,
        alarmId = alarmId,
        triggeredAt = triggeredAt,
        trackTitle = trackTitle,
        trackArtist = trackArtist,
        playlistName = playlistName,
        playMode = playMode,
        wasDeepLinkSuccess = wasDeepLinkSuccess
    )
}

fun AlarmHistory.toEntity(): AlarmHistoryEntity {
    return AlarmHistoryEntity(
        id = id,
        alarmId = alarmId,
        triggeredAt = triggeredAt,
        trackTitle = trackTitle,
        trackArtist = trackArtist,
        playlistName = playlistName,
        playMode = playMode,
        wasDeepLinkSuccess = wasDeepLinkSuccess
    )
}
