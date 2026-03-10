package com.deezerwake.app.ui.ringing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.service.AlarmService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class RingingUiState(
    val alarmId: Long = 0L,
    val label: String = "",
    val playlistName: String = "",
    val currentTrackTitle: String = "",
    val currentTrackArtist: String = "",
    val currentTrackCoverUrl: String? = null,
    val currentTime: String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    val snoozeMinutes: Int = 10,
    val isRinging: Boolean = true
)

@HiltViewModel
class RingingViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RingingUiState())
    val uiState: StateFlow<RingingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            AlarmService.currentTrackInfo.collect { trackInfo ->
                _uiState.update { state ->
                    state.copy(
                        currentTrackTitle = trackInfo.title,
                        currentTrackArtist = trackInfo.artist,
                        currentTrackCoverUrl = trackInfo.coverUrl
                    )
                }
            }
        }

        viewModelScope.launch {
            AlarmService.isRinging.collect { ringing ->
                _uiState.update { it.copy(isRinging = ringing) }
            }
        }
    }

    fun loadAlarm(alarmId: Long) {
        viewModelScope.launch {
            val entity = alarmRepository.getAlarmById(alarmId) ?: return@launch
            _uiState.update { state ->
                state.copy(
                    alarmId = entity.id,
                    label = entity.label,
                    playlistName = entity.playlistName,
                    snoozeMinutes = entity.snoozeMinutes
                )
            }
        }
    }
}
