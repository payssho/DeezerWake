package com.deezerwake.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.data.repository.DeezerRepository
import com.deezerwake.app.domain.model.AlarmHistory
import com.deezerwake.app.domain.model.toDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class StatsUiState(
    val totalFavoriteTracks: Int = 0,
    val totalPlaylists: Int = 0,
    val totalArtists: Int = 0,
    val alarmHistory: List<AlarmHistory> = emptyList(),
    val alarmsPerDay: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val deezerRepository: DeezerRepository,
    private val alarmRepository: AlarmRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val tracksDeferred = async { deezerRepository.getUserFavoriteTracks(limit = 1) }
            val playlistsDeferred = async { deezerRepository.getUserPlaylists() }
            val artistsDeferred = async { deezerRepository.getUserArtistsCount() }

            val tracksResult = tracksDeferred.await()
            val playlistsResult = playlistsDeferred.await()
            val artistsResult = artistsDeferred.await()

            _uiState.update { state ->
                state.copy(
                    totalFavoriteTracks = tracksResult.getOrNull()?.total ?: 0,
                    totalPlaylists = playlistsResult.getOrNull()?.size ?: 0,
                    totalArtists = artistsResult.getOrNull() ?: 0,
                    isLoading = false
                )
            }

            tracksResult.onFailure { Timber.e(it, "Failed to fetch favorite tracks count") }
            playlistsResult.onFailure { Timber.e(it, "Failed to fetch playlists count") }
            artistsResult.onFailure { Timber.e(it, "Failed to fetch artists count") }

            alarmRepository.getAllHistory().collect { entities ->
                val history = entities.map { it.toDomain() }
                val perDay = computeAlarmsPerDay(history)
                _uiState.update { state ->
                    state.copy(
                        alarmHistory = history,
                        alarmsPerDay = perDay
                    )
                }
            }
        }
    }

    private fun computeAlarmsPerDay(history: List<AlarmHistory>): Map<String, Int> {
        val dayNames = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
        val counts = linkedMapOf<String, Int>()
        dayNames.forEach { counts[it] = 0 }

        history.forEach { item ->
            val dayOfWeek = Instant.ofEpochMilli(item.triggeredAt)
                .atZone(ZoneId.systemDefault())
                .dayOfWeek
            val dayName = when (dayOfWeek) {
                DayOfWeek.MONDAY -> "Lun"
                DayOfWeek.TUESDAY -> "Mar"
                DayOfWeek.WEDNESDAY -> "Mer"
                DayOfWeek.THURSDAY -> "Jeu"
                DayOfWeek.FRIDAY -> "Ven"
                DayOfWeek.SATURDAY -> "Sam"
                DayOfWeek.SUNDAY -> "Dim"
            }
            counts[dayName] = (counts[dayName] ?: 0) + 1
        }

        return counts
    }
}
