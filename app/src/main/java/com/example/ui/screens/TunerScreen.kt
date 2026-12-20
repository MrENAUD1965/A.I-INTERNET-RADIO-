package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.data.model.SleepTimerOption
import com.example.ui.RadioUiState
import com.example.ui.components.AnalogFrequencyDial
import com.example.ui.components.LiveSignalSpectrum
import com.example.ui.components.SignalStatusPill
import com.example.ui.components.StationArtwork
import com.example.ui.theme.BezelElevated
import com.example.ui.theme.BezelHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.PhosphorMintDim
import com.example.ui.theme.ReceiverSurface
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WorldAzure
import java.util.Locale

@Composable
fun TunerScreen(
    state: RadioUiState,
    onTogglePlayPause: () -> Unit,
    onPrevStation: () -> Unit,
    onNextStation: () -> Unit,
    onToggleAutoScan: () -> Unit,
    onCycleScanDwell: () -> Unit,
    onScrubDial: (Float) -> Unit,
    onLockDial: (Float) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onOpenAiBrief: (RadioStation) -> Unit,
    onOpenAiScan: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSelectStation: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = state.currentStation
    val isFav = current != null && current.stationUuid in state.favoriteIds
    val isPlaying = state.playbackState is PlaybackState.Playing
    val isBuffering = state.playbackState is PlaybackState.Buffering
    val formattedDial = String.format(Locale.US, "%.1f", state.dialFrequency)

    val queueList = state.activeQueue.ifEmpty { state.localStations.ifEmpty { state.worldTrending } }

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
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Hero Broadcast Console Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(222.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_radio_hero_1797740943967),
                        contentDescription = "WaveScan radio tuner console",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianCanvas.copy(alpha = 0.55f),
                                        ObsidianCanvas.copy(alpha = 0.30f),
                                        ObsidianCanvas
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianCanvas.copy(alpha = 0.88f),
                                        ObsidianCanvas.copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "WAVESCAN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalAmber,
                                    letterSpacing = 2.4.sp
                                )
                                Text(
                                    text = state.activeQueueLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            SignalStatusPill(
                                playbackState = state.playbackState,
                                isAutoScanning = state.isAutoScanning
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formattedDial,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                                color = TextPrimary
                            )
                            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                                Text(
                                    text = "FM · LIVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PhosphorMint
                                )
                                Text(
                                    text = current?.techBadge ?: "READY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Active Station Card + Oscilloscope
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ReceiverSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isPlaying) SignalAmber.copy(alpha = 0.45f) else HairlineBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (current != null) {
                                    StationArtwork(station = current, size = 56.dp)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(BezelElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Radar,
                                            contentDescription = null,
                                            tint = SignalAmber
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = current?.name ?: if (state.localLoading) "Scanning frequencies…" else "Select a station",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = current?.let { "${it.flagEmoji} ${it.locationSubtitle}" }
                                            ?: "Local & worldwide live streams",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!state.nowPlayingTitle.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "♪ ${state.nowPlayingTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PhosphorMint,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (state.playbackState is PlaybackState.Error) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = state.playbackState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LiveCrimson,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (current != null) {
                                    IconButton(
                                        onClick = { onToggleFavorite(current) },
                                        modifier = Modifier.testTag("tuner_favorite_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = if (isFav) "Remove saved station" else "Save station",
                                            tint = if (isFav) SignalAmber else TextSecondary
                                        )
                                    }
                                }
                            }

                            // Oscilloscope waveform feedback
                            LiveSignalSpectrum(
                                isActive = isPlaying,
                                isBuffering = isBuffering,
                                barCount = 30
                            )

                            // Interactive scrubbable horizontal tuning dial
                            AnalogFrequencyDial(
                                currentFrequency = state.dialFrequency,
                                stationTicks = queueList,
                                isSignalLocked = isPlaying,
                                isAutoScanning = state.isAutoScanning,
                                onScrub = onScrubDial,
                                onLockRelease = onLockDial,
                                modifier = Modifier.testTag("analog_frequency_dial")
                            )

                            AnimatedVisibility(visible = state.isAutoScanning) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "AUTO-SCANNING · ${state.scanDwellSeconds}s DWELL",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalAmber
                                        )
                                        Text(
                                            text = "${((1f - state.autoScanProgress) * state.scanDwellSeconds).toInt() + 1}s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { state.autoScanProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = SignalAmber,
                                        trackColor = HairlineBorder
                                    )
                                }
                            }

                            // Primary tactile transport hardware controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = onPrevStation,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = BezelElevated,
                                        contentColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("tuner_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = "Previous station",
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = SignalAmber,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .testTag("tuner_play_pause_button")
                                        .clip(CircleShape)
                                        .clickable(onClick = onTogglePlayPause)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isBuffering) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 3.dp,
                                                color = ObsidianCanvas
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = ObsidianCanvas,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = onNextStation,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = BezelElevated,
                                        contentColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("tuner_next_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = "Next station",
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Auto-Scan & AI Insight action row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onToggleAutoScan,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (state.isAutoScanning) LiveCrimson else PhosphorMintDim,
                                        contentColor = if (state.isAutoScanning) ObsidianCanvas else PhosphorMint
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tuner_auto_scan_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.isAutoScanning) Icons.Filled.Stop else Icons.Filled.Radar,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.isAutoScanning) "Lock" else "Auto Scan",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (current != null) onOpenAiBrief(current) else onOpenAiScan()
                                    },
                                    border = BorderStroke(1.dp, WorldAzure.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tuner_ai_insight_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = WorldAzure,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (current != null) "AI Insight" else "AI Scan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WorldAzure
                                    )
                                }
                            }
                        }
                    }

                    // Compact utility pills: Dwell Time, Sleep Timer, AI Prompt launcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TunerUtilityPill(
                            icon = Icons.Filled.Timer,
                            label = "Dwell ${state.scanDwellSeconds}s",
                            active = state.isAutoScanning,
                            onClick = onCycleScanDwell,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dwell_pill_button")
                        )

                        val sleepLabel = state.sleepRemainingSeconds?.let { rem ->
                            val m = rem / 60
                            val s = rem % 60
                            String.format(Locale.US, "%d:%02d", m, s)
                        } ?: if (state.sleepTimerOption == SleepTimerOption.OFF) "Sleep Off" else state.sleepTimerOption.label

                        TunerUtilityPill(
                            icon = Icons.Filled.Bedtime,
                            label = sleepLabel,
                            active = state.sleepTimerOption != SleepTimerOption.OFF,
                            onClick = onCycleSleepTimer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sleep_timer_button")
                        )
                    }

                    // AI Quick Launch Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tuner_ai_banner")
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenAiScan),
                        shape = RoundedCornerShape(18.dp),
                        color = BezelElevated,
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SignalAmberDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ask AI to scan the globe",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Try \"Late-night Tokyo jazz\" or \"Local news\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Active Band Strip
                    if (queueList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ON THIS BAND",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                            Text(
                                text = "${queueList.size} CH",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorMint
                            )
                        }
                    }
                }
            }

            if (queueList.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(queueList.take(14), key = { "band_${it.stationUuid}" }) { st ->
                            val selected = st.stationUuid == current?.stationUuid
                            Surface(
                                modifier = Modifier
                                    .width(146.dp)
                                    .testTag("band_chip_${st.stationUuid}")
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectStation(st) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) BezelHighlight else ReceiverSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SignalAmber else HairlineBorder.copy(alpha = 0.7f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = st.dialLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) SignalAmber else PhosphorMint
                                        )
                                        Text(
                                            text = st.flagEmoji,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = st.primaryTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TunerUtilityPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) SignalAmberDim else ReceiverSurface,
        border = BorderStroke(1.dp, if (active) SignalAmber.copy(alpha = 0.55f) else HairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) SignalAmber else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) SignalAmber else TextSecondary,
                maxLines = 1
            )
        }
    }
}
