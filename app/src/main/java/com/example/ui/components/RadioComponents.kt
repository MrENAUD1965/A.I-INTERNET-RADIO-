package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.NavTab
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.ui.theme.BezelElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.ReceiverSurface
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberDim
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WorldAzure
import kotlin.math.abs

@Composable
fun StationArtwork(
    station: RadioStation,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val initials = station.name
        .split(" ")
        .filter { it.isNotBlank() && it[0].isLetterOrDigit() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "FM" }

    val hueIndex = abs(station.stationUuid.hashCode()) % 4
    val gradient = when (hueIndex) {
        0 -> listOf(Color(0xFF3E1F13), Color(0xFF1A2230))
        1 -> listOf(Color(0xFF0E3A30), Color(0xFF15222E))
        2 -> listOf(Color(0xFF162C4D), Color(0xFF161E2C))
        else -> listOf(Color(0xFF2F223F), Color(0xFF161E2C))
    }

    val accent = when (hueIndex) {
        0 -> SignalAmber
        1 -> PhosphorMint
        2 -> WorldAzure
        else -> Color(0xFFC59BFF)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        if (station.favicon.isNotBlank()) {
            SubcomposeAsyncImage(
                model = station.favicon,
                contentDescription = "${station.name} logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp)),
                error = {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                },
                loading = {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StationRowCard(
    station: RadioStation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("station_row_${station.stationUuid}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) BezelElevated else ReceiverSurface,
        border = BorderStroke(
            width = if (isCurrent) 1.2.dp else 1.dp,
            color = if (isCurrent) SignalAmber.copy(alpha = 0.7f) else HairlineBorder.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StationArtwork(station = station, size = 48.dp)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCurrent && isPlaying) {
                        LiveDot(color = PhosphorMint, size = 7.dp)
                    }
                    Text(
                        text = station.dialLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCurrent) SignalAmber else TextMuted
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = HairlineBorder
                    )
                    Text(
                        text = station.techBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) TextPrimary else TextPrimary.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${station.flagEmoji} ${station.locationSubtitle} · ${station.primaryTag}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_btn_${station.stationUuid}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isFavorite) "Remove saved station" else "Save station",
                    tint = if (isFavorite) SignalAmber else TextMuted,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
fun LiveDot(
    color: Color = PhosphorMint,
    size: Dp = 8.dp
) {
    val pulse = rememberInfiniteTransition(label = "liveDot")
    val alpha by pulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
fun SignalStatusPill(
    playbackState: PlaybackState,
    isAutoScanning: Boolean
) {
    val (label, dotColor, bgColor) = when {
        isAutoScanning -> Triple("SCANNING", SignalAmber, SignalAmberDim)
        playbackState is PlaybackState.Playing -> Triple("ON AIR", PhosphorMint, Color(0xFF0E3A2F))
        playbackState is PlaybackState.Buffering -> Triple("TUNING", SignalAmber, SignalAmberDim)
        playbackState is PlaybackState.Error -> Triple("NO SIGNAL", LiveCrimson, Color(0xFF3E161B))
        else -> Triple("STANDBY", TextMuted, BezelElevated)
    }

    Surface(
        shape = RoundedCornerShape(99.dp),
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (playbackState is PlaybackState.Playing || isAutoScanning || playbackState is PlaybackState.Buffering) {
                LiveDot(color = dotColor, size = 7.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    station: RadioStation,
    playbackState: PlaybackState,
    nowPlayingTitle: String?,
    isAutoScanning: Boolean,
    autoScanProgress: Float,
    onOpenTuner: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onScanNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("mini_player_bar")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenTuner),
        shape = RoundedCornerShape(18.dp),
        color = BezelElevated,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, if (playbackState is PlaybackState.Playing) SignalAmber.copy(alpha = 0.5f) else HairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(visible = isAutoScanning) {
                LinearProgressIndicator(
                    progress = { autoScanProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = SignalAmber,
                    trackColor = HairlineBorder
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StationArtwork(station = station, size = 42.dp)

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (playbackState is PlaybackState.Playing) {
                            LiveDot(color = PhosphorMint, size = 6.dp)
                        }
                        Text(
                            text = "${station.dialLabel} FM · ${station.flagEmoji}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalAmber
                        )
                    }
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            playbackState is PlaybackState.Error -> "Signal dropped — tap Next"
                            !nowPlayingTitle.isNullOrBlank() -> nowPlayingTitle
                            else -> station.locationSubtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (playbackState is PlaybackState.Error) LiveCrimson else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause_button")
                ) {
                    if (playbackState is PlaybackState.Buffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SignalAmber
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState is PlaybackState.Playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState is PlaybackState.Playing) "Pause" else "Play",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onScanNext,
                    modifier = Modifier.testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Scan next station",
                        tint = SignalAmber,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun navIcon(tab: NavTab, selected: Boolean): ImageVector = when (tab) {
    NavTab.TUNER -> if (selected) Icons.Filled.Radio else Icons.Outlined.Radio
    NavTab.LOCAL -> if (selected) Icons.Filled.Radar else Icons.Outlined.Radar
    NavTab.WORLD -> if (selected) Icons.Filled.Public else Icons.Outlined.Public
    NavTab.AI_SCAN -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    NavTab.SAVED -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
}

@Composable
fun WaveScanBottomBar(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    NavigationBar(
        containerColor = ObsidianCanvas,
        contentColor = TextPrimary,
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 0.dp
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = navIcon(tab, selected),
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SignalAmber,
                    selectedTextColor = SignalAmber,
                    indicatorColor = SignalAmberDim,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
fun WaveScanNavigationRail(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    NavigationRail(
        containerColor = ObsidianCanvas,
        contentColor = TextPrimary,
        header = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SignalAmberDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "WaveScan",
                    tint = SignalAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = navIcon(tab, selected),
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = SignalAmber,
                    selectedTextColor = SignalAmber,
                    indicatorColor = SignalAmberDim,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
            )
        }
    }
}
