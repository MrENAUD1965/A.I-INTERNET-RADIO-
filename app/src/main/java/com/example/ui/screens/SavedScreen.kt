package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.ui.RadioUiState
import com.example.ui.components.StationRowCard
import com.example.ui.theme.BezelElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.ReceiverSurface
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SavedScreen(
    state: RadioUiState,
    onSelectStation: (RadioStation, List<RadioStation>, String) -> Unit,
    onAutoScanFavorites: () -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onClearRecents: () -> Unit,
    onExploreLocal: () -> Unit,
    onExploreWorld: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val isPlaying = state.playbackState is PlaybackState.Playing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PRESET MEMORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalAmber
                    )
                    Text(
                        text = "Saved & Recent",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary
                    )
                }
            }

            // Segmented Switcher
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ReceiverSurface,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentPill(
                            label = "Presets (${state.favorites.size})",
                            selected = selectedSection == 0,
                            onClick = { selectedSection = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("saved_tab_presets")
                        )
                        SegmentPill(
                            label = "Recent (${state.recents.size})",
                            selected = selectedSection == 1,
                            onClick = { selectedSection = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("saved_tab_recents")
                        )
                    }
                }
            }

            if (selectedSection == 0) {
                if (state.favorites.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            icon = Icons.Filled.Bookmark,
                            title = "No Saved Stations Yet",
                            subtitle = "Tap the bookmark icon on any local, world, or AI-scanned station to lock it into your preset deck.",
                            primaryLabel = "Browse Local",
                            secondaryLabel = "Browse World",
                            onPrimary = onExploreLocal,
                            onSecondary = onExploreWorld
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LOCKED PRESETS",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                            Button(
                                onClick = onAutoScanFavorites,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SignalAmberDim,
                                    contentColor = SignalAmber
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("saved_autoscan_button")
                            ) {
                                Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Presets", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    items(state.favorites, key = { "fav_${it.stationUuid}" }) { station ->
                        StationRowCard(
                            station = station,
                            isCurrent = station.stationUuid == state.currentStation?.stationUuid,
                            isPlaying = isPlaying,
                            isFavorite = true,
                            onSelect = { onSelectStation(station, state.favorites, "Saved Presets") },
                            onToggleFavorite = { onToggleFavorite(station) }
                        )
                    }
                }
            } else {
                if (state.recents.isEmpty()) {
                    item {
                        EmptyLibraryCard(
                            icon = Icons.Filled.History,
                            title = "No Recent Signals",
                            subtitle = "Stations you listen to will be logged here automatically for one-tap recall.",
                            primaryLabel = "Browse Local",
                            secondaryLabel = "Browse World",
                            onPrimary = onExploreLocal,
                            onSecondary = onExploreWorld
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENTLY TUNED",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                            TextButton(
                                onClick = onClearRecents,
                                modifier = Modifier.testTag("clear_recents_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear", color = TextSecondary)
                            }
                        }
                    }

                    items(state.recents, key = { "rec_${it.stationUuid}" }) { station ->
                        StationRowCard(
                            station = station,
                            isCurrent = station.stationUuid == state.currentStation?.stationUuid,
                            isPlaying = isPlaying,
                            isFavorite = station.stationUuid in state.favoriteIds,
                            onSelect = { onSelectStation(station, state.recents, "Recent Signals") },
                            onToggleFavorite = { onToggleFavorite(station) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BezelElevated else ObsidianCanvas.copy(alpha = 0f),
        border = if (selected) BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)) else null,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) SignalAmber else TextSecondary
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    secondaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ReceiverSurface,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SignalAmber,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPrimary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhosphorMint,
                        contentColor = ObsidianCanvas
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onSecondary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BezelElevated,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(secondaryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
