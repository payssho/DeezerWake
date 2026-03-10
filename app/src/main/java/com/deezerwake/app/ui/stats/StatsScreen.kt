package com.deezerwake.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deezerwake.app.domain.model.AlarmHistory
import com.deezerwake.app.ui.theme.CardBackground
import com.deezerwake.app.ui.theme.DarkBackground
import com.deezerwake.app.ui.theme.DarkOutline
import com.deezerwake.app.ui.theme.DeezerPurple
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.component.lineComponent
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.component.shape.Shapes
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Statistiques",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DeezerPurple, strokeWidth = 4.dp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { StatsCardsRow(uiState) }
                item { AlarmsPerDayChart(uiState.alarmsPerDay) }
                item { HistorySectionHeader() }

                if (uiState.alarmHistory.isEmpty()) {
                    item { EmptyHistoryContent() }
                } else {
                    items(
                        items = uiState.alarmHistory.sortedByDescending { it.triggeredAt },
                        key = { it.id }
                    ) { history ->
                        HistoryCard(history)
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun StatsCardsRow(uiState: StatsUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            emoji = "❤️",
            label = "Titres aimés",
            value = uiState.totalFavoriteTracks
        )
        StatCard(
            modifier = Modifier.weight(1f),
            emoji = "🎵",
            label = "Playlists",
            value = uiState.totalPlaylists
        )
        StatCard(
            modifier = Modifier.weight(1f),
            emoji = "🎤",
            label = "Artistes",
            value = uiState.totalArtists
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    emoji: String,
    label: String,
    value: Int
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DarkOutline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlarmsPerDayChart(alarmsPerDay: Map<String, Int>) {
    val dayLabels = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
    val values = dayLabels.map { alarmsPerDay[it] ?: 0 }
    val hasData = values.any { it > 0 }

    Column {
        Text(
            text = "Réveils par jour",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            if (hasData) {
                val entries = remember(alarmsPerDay) {
                    values.mapIndexed { index, value -> entryOf(index.toFloat(), value.toFloat()) }
                }
                val modelProducer = remember(entries) {
                    ChartEntryModelProducer(entries)
                }

                val bottomAxisFormatter = AxisValueFormatter<AxisPosition.Horizontal.Bottom> { x, _ ->
                    dayLabels.getOrElse(x.toInt()) { "" }
                }

                Chart(
                    chart = columnChart(
                        columns = listOf(
                            lineComponent(
                                color = DeezerPurple,
                                thickness = 16.dp,
                                shape = Shapes.roundedCornerShape(topLeftPercent = 25, topRightPercent = 25)
                            )
                        )
                    ),
                    chartModelProducer = modelProducer,
                    startAxis = rememberStartAxis(),
                    bottomAxis = rememberBottomAxis(valueFormatter = bottomAxisFormatter),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(16.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aucune donnée disponible",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkOutline
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySectionHeader() {
    Text(
        text = "Historique",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun EmptyHistoryContent() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Aucun réveil déclenché pour l'instant",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkOutline
            )
        }
    }
}

@Composable
private fun HistoryCard(history: AlarmHistory) {
    val dateFormatter = remember {
        SimpleDateFormat("dd/MM/yyyy à HH:mm", Locale.FRANCE)
    }
    val formattedDate = remember(history.triggeredAt) {
        dateFormatter.format(Date(history.triggeredAt))
    }

    val isDeepLink = history.playMode == "DEEPLINK"
    val modeBadgeLabel = if (isDeepLink) "Deep link" else "Interne"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelMedium,
                color = DarkOutline
            )

            Text(
                text = "${history.trackTitle} — ${history.trackArtist}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "🎵 ${history.playlistName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            text = modeBadgeLabel,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = DeezerPurple.copy(alpha = 0.2f),
                        labelColor = DeezerPurple
                    ),
                    border = null
                )

                if (isDeepLink) {
                    val successColor = if (history.wasDeepLinkSuccess) {
                        Color(0xFF4CAF50)
                    } else {
                        Color(0xFFFF5252)
                    }
                    val successLabel = if (history.wasDeepLinkSuccess) "✓ Succès" else "✗ Échec"

                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(
                                text = successLabel,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = successColor.copy(alpha = 0.15f),
                            labelColor = successColor
                        ),
                        border = null
                    )
                }
            }
        }
    }
}
