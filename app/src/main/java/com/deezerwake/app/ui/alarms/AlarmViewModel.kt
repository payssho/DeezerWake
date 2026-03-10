package com.deezerwake.app.ui.alarms

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deezerwake.app.data.remote.dto.TrackListDto
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.data.repository.DeezerRepository
import com.deezerwake.app.domain.model.Alarm
import com.deezerwake.app.domain.model.Playlist
import com.deezerwake.app.domain.model.toDomain
import com.deezerwake.app.domain.model.toEntity
import com.deezerwake.app.domain.usecase.CancelAlarmUseCase
import com.deezerwake.app.domain.usecase.ScheduleAlarmUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val deezerRepository: DeezerRepository,
    private val scheduleAlarmUseCase: ScheduleAlarmUseCase,
    private val cancelAlarmUseCase: CancelAlarmUseCase,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val alarms: StateFlow<List<Alarm>> = alarmRepository.getAllAlarms()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _favoriteTracks = MutableStateFlow<TrackListDto?>(null)
    val favoriteTracks: StateFlow<TrackListDto?> = _favoriteTracks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _editingAlarm = MutableStateFlow<Alarm?>(null)
    val editingAlarm: StateFlow<Alarm?> = _editingAlarm.asStateFlow()

    fun loadPlaylists() {
        viewModelScope.launch {
            _isLoading.value = true
            deezerRepository.getUserPlaylists()
                .onSuccess { dtos -> _playlists.value = dtos.map { it.toDomain() } }
            deezerRepository.getUserFavoriteTracks(index = 0, limit = 1)
                .onSuccess { _favoriteTracks.value = it }
            _isLoading.value = false
        }
    }

    fun toggleAlarm(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepository.setAlarmEnabled(id, enabled)
            if (enabled) {
                val entity = alarmRepository.getAlarmById(id) ?: return@launch
                scheduleAlarmUseCase(entity.toDomain())
            } else {
                cancelAlarmUseCase(id)
            }
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            cancelAlarmUseCase(alarm.id)
            alarmRepository.deleteAlarm(alarm.toEntity())
        }
    }

    fun deleteAlarms(ids: List<Long>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val entity = alarmRepository.getAlarmById(id) ?: return@forEach
                cancelAlarmUseCase(id)
                alarmRepository.deleteAlarm(entity)
            }
        }
    }

    fun saveAlarm(alarm: Alarm) {
        viewModelScope.launch {
            if (alarm.id != 0L) {
                cancelAlarmUseCase(alarm.id)
            }
            if (alarm.isEnabled) {
                scheduleAlarmUseCase(alarm)
            } else {
                val entity = alarm.toEntity()
                if (alarm.id == 0L) {
                    alarmRepository.insertAlarm(entity)
                } else {
                    alarmRepository.updateAlarm(entity)
                }
            }
        }
    }

    fun testAlarm(alarm: Alarm) {
        viewModelScope.launch {
            val entity = alarm.toEntity()
            val savedId = if (alarm.id == 0L) {
                alarmRepository.insertAlarm(entity)
            } else {
                alarmRepository.updateAlarm(entity)
                alarm.id
            }

            val serviceIntent = android.content.Intent(
                appContext,
                com.deezerwake.app.service.AlarmService::class.java
            ).apply {
                putExtra(com.deezerwake.app.service.AlarmService.EXTRA_ALARM_ID, savedId)
            }
            androidx.core.content.ContextCompat.startForegroundService(appContext, serviceIntent)
        }
    }

    fun setEditingAlarm(alarm: Alarm?) {
        _editingAlarm.value = alarm
    }

    fun createNewAlarm() {
        _editingAlarm.value = Alarm(
            hour = 7,
            minute = 30,
            isEnabled = true,
            volumeLevel = 80,
            snoozeMinutes = 5,
            playMode = "INTERNAL",
            playbackMode = Alarm.PLAYBACK_SHUFFLE
        )
    }

    fun loadAlarmForEdit(id: Long) {
        viewModelScope.launch {
            val entity = alarmRepository.getAlarmById(id)
            _editingAlarm.value = entity?.toDomain()
        }
    }
}
