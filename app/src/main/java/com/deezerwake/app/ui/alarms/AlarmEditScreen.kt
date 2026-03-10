package com.deezerwake.app.ui.alarms

import android.widget.NumberPicker
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.deezerwake.app.domain.model.Alarm
import com.deezerwake.app.ui.theme.CardBackground
import com.deezerwake.app.ui.theme.DarkBackground
import com.deezerwake.app.ui.theme.DarkOutline
import com.deezerwake.app.ui.theme.DarkSurface
import com.deezerwake.app.ui.theme.DarkSurfaceVariant
import com.deezerwake.app.ui.theme.DeezerPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    alarmId: Long?,
    onBack: () -> Unit,
    viewModel: AlarmViewModel = hiltViewModel()
) {
    val editingAlarm by viewModel.editingAlarm.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    LaunchedEffect(alarmId) {
        if (alarmId != null && alarmId > 0L) {
            viewModel.loadAlarmForEdit(alarmId)
        } else {
            viewModel.createNewAlarm()
        }
        viewModel.loadPlaylists()
    }

    val alarm = editingAlarm
    if (alarm == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DeezerPurple)
        }
        return
    }

    val isNew = alarm.id == 0L

    AlarmEditContent(
        alarm = alarm,
        isNew = isNew,
        playlists = playlists,
        favoritesTotal = favoriteTracks?.total,
        isLoadingPlaylists = isLoading,
        onSave = { updatedAlarm ->
            viewModel.saveAlarm(updatedAlarm)
            onBack()
        },
        onTestAlarm = { testAlarm ->
            viewModel.testAlarm(testAlarm)
        },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditContent(
    alarm: Alarm,
    isNew: Boolean,
    playlists: List<com.deezerwake.app.domain.model.Playlist>,
    favoritesTotal: Int?,
    isLoadingPlaylists: Boolean,
    onSave: (Alarm) -> Unit,
    onTestAlarm: (Alarm) -> Unit,
    onBack: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(alarm.hour) }
    var selectedMinute by remember { mutableIntStateOf(alarm.minute) }
    var selectedDays by remember { mutableStateOf(alarm.repeatDays.toSet()) }
    var playlistId by remember { mutableStateOf(alarm.playlistId) }
    var playlistType by remember { mutableStateOf(alarm.playlistType) }
    var playlistName by remember { mutableStateOf(alarm.playlistName) }
    var playlistCoverUrl by remember { mutableStateOf(alarm.playlistCoverUrl) }
    var label by remember { mutableStateOf(alarm.label) }
    var volume by remember { mutableFloatStateOf(alarm.volumeLevel.toFloat()) }
    var snoozeMinutes by remember { mutableIntStateOf(alarm.snoozeMinutes) }

    var showPlaylistSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (showPlaylistSheet) {
        PlaylistBottomSheet(
            sheetState = sheetState,
            playlists = playlists,
            favoritesTotal = favoritesTotal,
            isLoading = isLoadingPlaylists,
            onDismiss = { showPlaylistSheet = false },
            onSelectFavorites = {
                playlistType = "FAVORITES"
                playlistId = null
                playlistName = "Coups de cœur"
                playlistCoverUrl = ""
                showPlaylistSheet = false
            },
            onSelectPlaylist = { pl ->
                playlistType = "PLAYLIST"
                playlistId = pl.id
                playlistName = pl.title
                playlistCoverUrl = pl.coverUrl ?: ""
                showPlaylistSheet = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isNew) "Nouveau réveil" else "Modifier le réveil",
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ── Section 0 : Nom du réveil ──
            SectionTitle("Nom du réveil")
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                modifier = Modifier
                    .fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Ex: Réveil boulot, Week-end...") },
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = DeezerPurple,
                    unfocusedBorderColor = DarkOutline.copy(alpha = 0.5f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = DeezerPurple,
                    focusedPlaceholderColor = DarkOutline,
                    unfocusedPlaceholderColor = DarkOutline
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Section 1 : Heure ──
            SectionTitle("Heure")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NumericTimePicker(
                        hour = selectedHour,
                        minute = selectedMinute,
                        onHourChanged = { selectedHour = it },
                        onMinuteChanged = { selectedMinute = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Section 2 : Jours de répétition ──
            SectionTitle("Jours de répétition")
            val dayLabels = listOf(
                1 to "Lun", 2 to "Mar", 3 to "Mer", 4 to "Jeu",
                5 to "Ven", 6 to "Sam", 7 to "Dim"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayLabels.forEach { (dayNum, label) ->
                    FilterChip(
                        selected = dayNum in selectedDays,
                        onClick = {
                            selectedDays = if (dayNum in selectedDays) {
                                selectedDays - dayNum
                            } else {
                                selectedDays + dayNum
                            }
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeezerPurple,
                            selectedLabelColor = Color.White,
                            containerColor = DarkSurfaceVariant,
                            labelColor = DarkOutline
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = Color.Transparent,
                            selectedBorderColor = Color.Transparent,
                            enabled = true,
                            selected = dayNum in selectedDays
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Section 3 : Source musicale ──
            SectionTitle("Source musicale")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPlaylistSheet = true },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (playlistCoverUrl.isNotBlank()) {
                        AsyncImage(
                            model = playlistCoverUrl,
                            contentDescription = playlistName,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DarkSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = DeezerPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        if (playlistName.isNotBlank()) {
                            Text(
                                text = if (playlistType == "FAVORITES") "❤️ Coups de cœur"
                                else playlistName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = "Aucune source sélectionnée",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkOutline
                            )
                        }
                        Text(
                            text = "Appuyez pour choisir",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkOutline
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val hasSource = playlistType == "FAVORITES" || playlistId != null

            Spacer(modifier = Modifier.height(24.dp))

            // ── Section 5 : Volume ──
            SectionTitle("Volume du réveil")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Slider(
                    value = volume,
                    onValueChange = { volume = it },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = DeezerPurple,
                        activeTrackColor = DeezerPurple,
                        inactiveTrackColor = DarkSurfaceVariant
                    )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${volume.toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Section 6 : Snooze ──
            SectionTitle("Snooze")
            val snoozeOptions = listOf(5, 10, 15, 20)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                snoozeOptions.forEach { mins ->
                    FilterChip(
                        selected = snoozeMinutes == mins,
                        onClick = { snoozeMinutes = mins },
                        label = { Text("${mins} min") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeezerPurple,
                            selectedLabelColor = Color.White,
                            containerColor = DarkSurfaceVariant,
                            labelColor = DarkOutline
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = Color.Transparent,
                            selectedBorderColor = Color.Transparent,
                            enabled = true,
                            selected = snoozeMinutes == mins
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ── Section 7 : Tester ──
            OutlinedButton(
                onClick = {
                    if (!hasSource) return@OutlinedButton
                    val testAlarm = Alarm(
                        id = alarm.id,
                        label = alarm.label,
                        hour = selectedHour,
                        minute = selectedMinute,
                        repeatDays = selectedDays.toList().sorted(),
                        isEnabled = true,
                        playlistId = playlistId,
                        playlistType = playlistType,
                        playlistName = playlistName,
                        playlistCoverUrl = playlistCoverUrl,
                        volumeLevel = volume.toInt(),
                        snoozeMinutes = snoozeMinutes,
                        playMode = alarm.playMode,
                        playbackMode = alarm.playbackMode
                    )
                    onTestAlarm(testAlarm)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = DeezerPurple
                ),
                border = BorderStroke(1.dp, DeezerPurple),
                enabled = hasSource
            ) {
                Text(
                    text = "Tester ce réveil",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Section 8 : Enregistrer ──
            Button(
                onClick = {
                    if (!hasSource) return@Button
                    val updatedAlarm = Alarm(
                        id = alarm.id,
                        label = alarm.label,
                        hour = selectedHour,
                        minute = selectedMinute,
                        repeatDays = selectedDays.toList().sorted(),
                        isEnabled = true,
                        playlistId = playlistId,
                        playlistType = playlistType,
                        playlistName = playlistName,
                        playlistCoverUrl = playlistCoverUrl,
                        volumeLevel = volume.toInt(),
                        snoozeMinutes = snoozeMinutes,
                        playMode = alarm.playMode,
                        playbackMode = alarm.playbackMode
                    )
                    onSave(updatedAlarm)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeezerPurple,
                    contentColor = Color.White
                ),
                enabled = hasSource
            ) {
                Text(
                    text = "Enregistrer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = DarkOutline,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun NumericTimePicker(
    hour: Int,
    minute: Int,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        AndroidView(
            factory = { context ->
                NumberPicker(context).apply {
                    minValue = 0
                    maxValue = 23
                    wrapSelectorWheel = true
                    value = hour.coerceIn(0, 23)
                    setOnValueChangedListener { _, _, newVal ->
                        onHourChanged(newVal)
                    }
                }
            },
            update = { picker ->
                if (picker.value != hour) {
                    picker.value = hour.coerceIn(0, 23)
                }
            }
        )

        Text(
            text = ":",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        AndroidView(
            factory = { context ->
                NumberPicker(context).apply {
                    minValue = 0
                    maxValue = 59
                    wrapSelectorWheel = true
                    value = minute.coerceIn(0, 59)
                    setFormatter { String.format("%02d", it) }
                    setOnValueChangedListener { _, _, newVal ->
                        onMinuteChanged(newVal)
                    }
                }
            },
            update = { picker ->
                if (picker.value != minute) {
                    picker.value = minute.coerceIn(0, 59)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistBottomSheet(
    sheetState: androidx.compose.material3.SheetState,
    playlists: List<com.deezerwake.app.domain.model.Playlist>,
    favoritesTotal: Int?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSelectFavorites: () -> Unit,
    onSelectPlaylist: (com.deezerwake.app.domain.model.Playlist) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DarkOutline)
            )
        }
    ) {
        Text(
            text = "Choisir une source musicale",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                ListItem(
                    headlineContent = {
                        Text("❤️ Coups de cœur", color = Color.White)
                    },
                    supportingContent = {
                        if (favoritesTotal != null) {
                            Text("$favoritesTotal titres", color = DarkOutline)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(onClick = onSelectFavorites)
                )
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DeezerPurple)
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = playlist.title,
                                color = Color.White,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = {
                            Text("${playlist.nbTracks} titres", color = DarkOutline)
                        },
                        leadingContent = {
                            if (playlist.coverUrl != null) {
                                AsyncImage(
                                    model = playlist.coverUrl,
                                    contentDescription = playlist.title,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkSurfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = DeezerPurple
                                    )
                                }
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onSelectPlaylist(playlist) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}
