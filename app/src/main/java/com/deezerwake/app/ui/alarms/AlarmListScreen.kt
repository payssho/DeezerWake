package com.deezerwake.app.ui.alarms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.deezerwake.app.domain.model.Alarm
import com.deezerwake.app.ui.theme.CardBackground
import com.deezerwake.app.ui.theme.DarkBackground
import com.deezerwake.app.ui.theme.DarkOutline
import com.deezerwake.app.ui.theme.DarkSurface
import com.deezerwake.app.ui.theme.DeezerPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    onEditAlarm: (Long?) -> Unit,
    viewModel: AlarmViewModel = hiltViewModel()
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    var alarmToDelete by remember { mutableStateOf<Alarm?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val selectionMode = selectedIds.isNotEmpty()

    if (alarmToDelete != null) {
        DeleteAlarmDialog(
            onConfirm = {
                viewModel.deleteAlarm(alarmToDelete!!)
                alarmToDelete = null
            },
            onDismiss = { alarmToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (selectionMode) {
                        Text(
                            text = "${selectedIds.size} sélectionné(s)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Mes réveils",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }
                },
                actions = {
                    if (selectionMode) {
                        androidx.compose.material3.IconButton(
                            onClick = {
                                viewModel.deleteAlarms(selectedIds.toList())
                                selectedIds = emptySet()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Supprimer la sélection",
                                tint = Color(0xFFFF5252)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        },
        floatingActionButton = {
            if (!selectionMode) {
                FloatingActionButton(
                    onClick = { onEditAlarm(null) },
                    containerColor = DeezerPurple,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Créer un réveil"
                    )
                }
            }
        },
        containerColor = DarkBackground
    ) { padding ->
        AnimatedVisibility(
            visible = alarms.isEmpty(),
            enter = fadeIn(tween(400)),
            exit = fadeOut(tween(300))
        ) {
            EmptyAlarmsContent(modifier = Modifier.padding(padding))
        }

        AnimatedVisibility(
            visible = alarms.isNotEmpty(),
            enter = fadeIn(tween(400)),
            exit = fadeOut(tween(300))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = alarms,
                    key = { _, alarm -> alarm.id }
                ) { index, alarm ->
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically(
                            animationSpec = tween(350, delayMillis = index * 60),
                            initialOffsetY = { it / 2 }
                        ) + fadeIn(tween(350, delayMillis = index * 60))
                    ) {
                        SwipeableAlarmCard(
                            alarm = alarm,
                            isSelected = alarm.id in selectedIds,
                            onToggle = { enabled ->
                                viewModel.toggleAlarm(alarm.id, enabled)
                            },
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (alarm.id in selectedIds) {
                                        selectedIds - alarm.id
                                    } else {
                                        selectedIds + alarm.id
                                    }
                                } else {
                                    onEditAlarm(alarm.id)
                                }
                            },
                            onLongClick = {
                                selectedIds = selectedIds + alarm.id
                            },
                            onDelete = { alarmToDelete = alarm }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyAlarmsContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = DarkOutline
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Aucun réveil configuré",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Appuyez sur + pour créer votre premier réveil",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkOutline
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SwipeableAlarmCard(
    alarm: Alarm,
    isSelected: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                false
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.EndToStart -> Color(0xFFD32F2F)
                    else -> Color.Transparent
                },
                animationSpec = tween(200),
                label = "swipeBg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Supprimer",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) {
        AlarmCard(
            alarm = alarm,
            isSelected = isSelected,
            onToggle = onToggle,
            onClick = onClick,
            onLongClick = onLongClick
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmCard(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val borderColor = if (isSelected) DeezerPurple else Color.Transparent
    val backgroundColor = if (isSelected) CardBackground.copy(alpha = 0.9f) else CardBackground

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (alarm.playlistCoverUrl.isNotBlank()) {
                AsyncImage(
                    model = alarm.playlistCoverUrl,
                    contentDescription = alarm.playlistName,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = DeezerPurple,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (alarm.label.isNotBlank()) {
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = alarm.timeFormatted,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = alarm.repeatDaysFormatted,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkOutline
                )
                if (alarm.playlistName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (alarm.playlistType == "FAVORITES") "❤️ Coups de cœur"
                        else "🎵 ${alarm.playlistName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DeezerPurple,
                    uncheckedThumbColor = DarkOutline,
                    uncheckedTrackColor = DarkSurface,
                    uncheckedBorderColor = DarkOutline
                )
            )
        }
    }
}

@Composable
private fun DeleteAlarmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        titleContentColor = Color.White,
        textContentColor = DarkOutline,
        title = { Text("Supprimer le réveil") },
        text = { Text("Voulez-vous vraiment supprimer ce réveil ?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Supprimer", color = Color(0xFFFF5252))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = DarkOutline)
            }
        }
    )
}
