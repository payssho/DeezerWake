package com.deezerwake.app.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.deezerwake.app.R
import com.deezerwake.app.data.local.db.AlarmHistoryEntity
import com.deezerwake.app.data.local.db.HistoryDao
import com.deezerwake.app.data.remote.dto.TrackDto
import com.deezerwake.app.data.repository.AlarmRepository
import com.deezerwake.app.data.repository.DeezerRepository
import com.deezerwake.app.domain.model.Alarm
import com.deezerwake.app.domain.model.toDomain
import com.deezerwake.app.ui.ringing.AlarmRingingActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrackInfo(
    val title: String = "",
    val artist: String = "",
    val coverUrl: String? = null
)

@AndroidEntryPoint
class AlarmService : Service() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var deezerRepository: DeezerRepository
    @Inject lateinit var historyDao: HistoryDao

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var fadeJob: Job? = null
    private var currentAlarm: Alarm? = null
    private var currentTracks: List<TrackDto> = emptyList()
    private var targetVolume: Float = 0.8f
    private var hasFadedIn = false

    private val lastTrackPrefs by lazy {
        getSharedPreferences("last_tracks", Context.MODE_PRIVATE)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        _isRinging.value = false
        _currentTrackInfo.value = TrackInfo()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: action=${intent?.action}, extras=${intent?.extras}")

        when (intent?.action) {
            ACTION_STOP -> {
                _isRinging.value = false
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                _isRinging.value = false
                val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, currentAlarm?.snoozeMinutes ?: 5)
                currentAlarm?.let { scheduleSnooze(it, minutes) }
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId == -1L) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        createNotificationChannels()

        val initialNotification = buildRingingNotification(alarmId, null, null).build()
        startForeground(NOTIFICATION_ID, initialNotification)
        _isRinging.value = true

        serviceScope.launch {
            try {
                val entity = alarmRepository.getAlarmById(alarmId)
                if (entity == null) {
                    Log.w(TAG, "Alarm $alarmId not found in database")
                    _isRinging.value = false
                    stopSelf()
                    return@launch
                }
                val alarm = entity.toDomain()
                currentAlarm = alarm

                Log.d(TAG, "Alarm loaded: id=${alarm.id}, playMode=${alarm.playMode}, playbackMode=${alarm.playbackMode}, playlist=${alarm.playlistName}")

                when (alarm.playMode) {
                    "DEEPLINK" -> handleDeepLinkMode(alarm)
                    else -> startInternalPlayback(alarm)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error starting alarm", e)
                _isRinging.value = false
                stopSelf()
            }
        }

        return START_STICKY
    }

    private suspend fun handleDeepLinkMode(alarm: Alarm) {
        val deezerInstalled = try {
            packageManager.getLaunchIntentForPackage(DEEZER_PACKAGE) != null
        } catch (e: Exception) {
            false
        }

        if (!deezerInstalled) {
            startInternalPlayback(alarm)
            return
        }

        try {
            val deepLinkUri = when (alarm.playlistType) {
                "FAVORITES" -> {
                    val userId = deezerRepository.getUserId()
                    if (userId != null) Uri.parse("deezer://user/$userId/tracks") else null
                }
                else -> {
                    val playlistId = alarm.playlistId
                    if (playlistId != null) Uri.parse("deezer://playlist/$playlistId") else null
                }
            }

            if (deepLinkUri != null) {
                val deepLinkIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(deepLinkIntent)
                recordHistory(alarm, trackTitle = "", trackArtist = "", wasDeepLink = true)
            } else {
                startInternalPlayback(alarm)
            }
        } catch (e: Exception) {
            Log.e(TAG, "DeepLink failed, falling back to internal playback", e)
            startInternalPlayback(alarm)
        }
    }

    private suspend fun startInternalPlayback(alarm: Alarm) {
        val tracks = fetchTracks(alarm)
        if (tracks.isEmpty()) {
            Log.w(TAG, "No tracks available for alarm ${alarm.id}")
            stopSelf()
            return
        }

        currentTracks = tracks
        targetVolume = alarm.volumeLevel / 100f
        hasFadedIn = false
        requestAudioFocus()

        val track = pickNewTrack(alarm.id, tracks)
        onTrackSelected(alarm, track)

        when (alarm.playbackMode) {
            Alarm.PLAYBACK_LOOP -> playTrackLooping(track.preview)
            else -> playTrackOnce(track.preview)
        }
    }

    private fun onTrackSelected(alarm: Alarm, track: TrackDto) {
        broadcastTrackInfo(track)
        updateRingingNotification(track.title, track.artist?.name ?: "")

        serviceScope.launch {
            recordHistory(
                alarm,
                trackTitle = track.title,
                trackArtist = track.artist?.name ?: "",
                wasDeepLink = false
            )
        }
    }

    private suspend fun fetchTracks(alarm: Alarm): List<TrackDto> {
        return try {
            val result = when (alarm.playlistType) {
                "FAVORITES" -> deezerRepository.getAllFavoriteTracks()
                else -> {
                    val playlistId = alarm.playlistId ?: return emptyList()
                    deezerRepository.getPlaylistTracks(playlistId)
                }
            }
            result.getOrDefault(emptyList()).filter { !it.preview.isNullOrBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch tracks", e)
            emptyList()
        }
    }

    private fun pickNewTrack(alarmId: Long, tracks: List<TrackDto>): TrackDto {
        val lastTrackId = lastTrackPrefs.getLong("alarm_$alarmId", -1L)
        val candidates = if (tracks.size > 1) {
            tracks.filter { it.id != lastTrackId }
        } else {
            tracks
        }
        val chosen = candidates.random()
        lastTrackPrefs.edit().putLong("alarm_$alarmId", chosen.id).apply()
        return chosen
    }

    private fun broadcastTrackInfo(track: TrackDto) {
        _currentTrackInfo.value = TrackInfo(
            title = track.title,
            artist = track.artist?.name ?: "",
            coverUrl = track.album?.cover_big ?: track.album?.cover_medium
        )
    }

    // ── Mode LOOP : 1 morceau en boucle infinie ──

    private fun playTrackLooping(previewUrl: String?) {
        if (previewUrl.isNullOrBlank()) {
            stopSelf()
            return
        }

        stopMediaPlayer()

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                setDataSource(previewUrl)
                isLooping = true
                setVolume(0f, 0f)
                setOnPreparedListener { mp ->
                    try {
                        mp.seekTo(0)
                    } catch (_: Exception) {}
                    mp.start()
                    fadeInVolume(mp)
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating MediaPlayer", e)
        }
    }

    // ── Mode SHUFFLE : morceaux différents à la suite ──

    private fun playTrackOnce(previewUrl: String?) {
        if (previewUrl.isNullOrBlank()) {
            playNextShuffleTrack()
            return
        }

        stopMediaPlayer()

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                setDataSource(previewUrl)
                isLooping = false
                setVolume(if (hasFadedIn) targetVolume else 0f, if (hasFadedIn) targetVolume else 0f)
                setOnPreparedListener { mp ->
                    try {
                        mp.seekTo(0)
                    } catch (_: Exception) {}
                    mp.start()
                    if (!hasFadedIn) {
                        fadeInVolume(mp)
                        hasFadedIn = true
                    }
                }
                setOnCompletionListener {
                    playNextShuffleTrack()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                    playNextShuffleTrack()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating MediaPlayer", e)
            playNextShuffleTrack()
        }
    }

    private fun playNextShuffleTrack() {
        val alarm = currentAlarm ?: return
        if (currentTracks.isEmpty()) return

        serviceScope.launch {
            delay(300)
            val track = currentTracks.random()
            onTrackSelected(alarm, track)
            playTrackOnce(track.preview)
        }
    }

    // ── Audio ──

    private fun alarmAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun fadeInVolume(mediaPlayer: MediaPlayer, durationMs: Long = 10_000L) {
        fadeJob?.cancel()
        fadeJob = serviceScope.launch {
            val steps = (durationMs / FADE_STEP_INTERVAL_MS).toInt()
            val volumeStep = targetVolume / steps

            for (i in 1..steps) {
                val volume = (volumeStep * i).coerceAtMost(targetVolume)
                try {
                    mediaPlayer.setVolume(volume, volume)
                } catch (e: IllegalStateException) {
                    break
                }
                delay(FADE_STEP_INTERVAL_MS)
            }

            try {
                mediaPlayer.setVolume(targetVolume, targetVolume)
            } catch (_: IllegalStateException) {}

            hasFadedIn = true
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return

        val attrs = alarmAudioAttributes()

        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { }
            .build()

        am.requestAudioFocus(audioFocusRequest!!)
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
    }

    // ── WakeLock ──

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "DeezerWake::AlarmWakeLock"
        ).apply {
            acquire(10 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        wakeLock = null
    }

    // ── Notifications ──

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val alarmChannel = NotificationChannel(
                CHANNEL_ID_ALARM,
                "Réveil DeezerWake",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications du réveil"
                setSound(null, null)
            }
            manager.createNotificationChannel(alarmChannel)

            val warningChannel = NotificationChannel(
                CHANNEL_ID_WARNING,
                "Rappel de réveil",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notification 5 min avant le réveil"
            }
            manager.createNotificationChannel(warningChannel)
        }
    }

    private fun buildRingingNotification(
        alarmId: Long,
        trackTitle: String?,
        trackArtist: String?
    ): NotificationCompat.Builder {
        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 2, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_SNOOZE_MINUTES, currentAlarm?.snoozeMinutes ?: 5)
        }
        val snoozePendingIntent = PendingIntent.getService(
            this, 1, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (!trackTitle.isNullOrBlank()) {
            val artist = if (!trackArtist.isNullOrBlank()) " — $trackArtist" else ""
            "$trackTitle$artist"
        } else {
            "Réveil en cours..."
        }

        return NotificationCompat.Builder(this, CHANNEL_ID_ALARM)
            .setContentTitle("DeezerWake")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.ic_launcher_foreground, "Arrêter", stopPendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Répéter ${currentAlarm?.snoozeMinutes ?: 5} min", snoozePendingIntent)
    }

    private fun updateRingingNotification(trackTitle: String, trackArtist: String) {
        val alarm = currentAlarm ?: return
        val notification = buildRingingNotification(alarm.id, trackTitle, trackArtist).build()
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update notification", e)
        }
    }

    // ── History ──

    private suspend fun recordHistory(
        alarm: Alarm,
        trackTitle: String,
        trackArtist: String,
        wasDeepLink: Boolean
    ) {
        try {
            historyDao.insert(
                AlarmHistoryEntity(
                    alarmId = alarm.id,
                    triggeredAt = System.currentTimeMillis(),
                    trackTitle = trackTitle,
                    trackArtist = trackArtist,
                    playlistName = alarm.playlistName,
                    playMode = alarm.playMode,
                    wasDeepLinkSuccess = wasDeepLink
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record alarm history", e)
        }
    }

    // ── Snooze ──

    private fun scheduleSnooze(alarm: Alarm, minutes: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60 * 1000L

        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarm.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            alarm.id.toInt() + SNOOZE_REQUEST_CODE_OFFSET,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule snooze alarm", e)
        }
    }

    // ── Cleanup ──

    private fun stopPlayback() {
        fadeJob?.cancel()
        stopMediaPlayer()
        abandonAudioFocus()
    }

    private fun stopMediaPlayer() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    override fun onDestroy() {
        _isRinging.value = false
        _currentTrackInfo.value = TrackInfo()
        stopPlayback()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmService"
        const val ACTION_STOP = "com.deezerwake.app.ACTION_STOP"
        const val ACTION_SNOOZE = "com.deezerwake.app.ACTION_SNOOZE"
        const val EXTRA_ALARM_ID = "ALARM_ID"
        const val EXTRA_SNOOZE_MINUTES = "SNOOZE_MINUTES"
        const val CHANNEL_ID_ALARM = "alarm_channel"
        const val CHANNEL_ID_WARNING = "warning_channel"
        private const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_ID_WARNING = 1002
        private const val SNOOZE_REQUEST_CODE_OFFSET = 10_000
        const val WARNING_REQUEST_CODE_OFFSET = 20_000
        private const val FADE_STEP_INTERVAL_MS = 100L
        private const val DEEZER_PACKAGE = "deezer.android.app"

        private val _isRinging = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

        private val _currentTrackInfo = MutableStateFlow(TrackInfo())
        val currentTrackInfo: StateFlow<TrackInfo> = _currentTrackInfo.asStateFlow()
    }
}
