package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiScanState
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.data.model.countryCodeToFlag
import com.example.ui.AI_QUICK_PROMPTS
import com.example.ui.RadioUiState
import com.example.ui.components.LiveSignalSpectrum
import com.example.ui.components.StationRowCard
import com.example.ui.theme.BezelElevated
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
import com.example.ui.theme.WorldAzureDim

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScanScreen(
    state: RadioUiState,
    onPromptChange: (String) -> Unit,
    onRunScan: (String?) -> Unit,
    onAutoScanResults: (List<RadioStation>, String) -> Unit,
    onSelectStation: (RadioStation, List<RadioStation>, String) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SignalAmberDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "AI FREQUENCY SCANNER",
                            style = MaterialTheme.typography.labelMedium,
                            color = SignalAmber
                        )
                    }
                    Text(
                        text = "Tune by mood, city, or era",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Describe what you want to hear and WaveScan will map live local and global channels to match.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Prompt Composer Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ReceiverSurface,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.aiPrompt,
                            onValueChange = onPromptChange,
                            placeholder = {
                                Text(
                                    text = "e.g. Late-night Tokyo jazz, rainy London indie, upbeat Lagos Afrobeats…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            },
                            trailingIcon = {
                                if (state.aiPrompt.isNotEmpty()) {
                                    IconButton(onClick = { onPromptChange("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear prompt", tint = TextSecondary)
                                    }
                                }
                            },
                            maxLines = 3,
                            minLines = 2,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                keyboard?.hide()
                                onRunScan(null)
                            }),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SignalAmber,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = ObsidianCanvas.copy(alpha = 0.55f),
                                unfocusedContainerColor = ObsidianCanvas.copy(alpha = 0.55f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = SignalAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        Button(
                            onClick = {
                                keyboard?.hide()
                                onRunScan(null)
                            },
                            enabled = state.aiPrompt.isNotBlank() && state.aiScanState !is AiScanState.Thinking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = ObsidianCanvas,
                                disabledContainerColor = BezelElevated,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("ai_scan_submit_button")
                        ) {
                            if (state.aiScanState is AiScanState.Thinking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = SignalAmber
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scanning frequencies…", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan with AI", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Quick Prompt Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "QUICK DIAL PRESETS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AI_QUICK_PROMPTS.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = BezelElevated,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_preset_${preset.take(12).lowercase().replace(' ', '_')}")
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable {
                                        keyboard?.hide()
                                        onRunScan(preset)
                                    }
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Scan History Chips
            if (state.scanHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                            Text(
                                text = "RECENT SCANS",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.scanHistory.take(6).forEach { past ->
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = ReceiverSurface,
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            keyboard?.hide()
                                            onRunScan(past)
                                        }
                                ) {
                                    Text(
                                        text = past,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Scan Result Area
            when (val scanState = state.aiScanState) {
                is AiScanState.Idle -> {
                    // Clean minimal standby hint
                }

                is AiScanState.Thinking -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ReceiverSurface,
                            border = BorderStroke(1.dp, WorldAzure.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LiveSignalSpectrum(
                                    isActive = false,
                                    isBuffering = true,
                                    accentColor = WorldAzure
                                )
                                Text(
                                    text = "Mapping global radio bands for you…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Selecting regions, genres & live verified streams",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                is AiScanState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = LiveCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = LiveCrimson)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Scan Unavailable",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LiveCrimson
                                    )
                                    Text(
                                        text = scanState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                is AiScanState.Ready -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ReceiverSurface,
                            border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(PhosphorMintDim.copy(alpha = 0.5f), ReceiverSurface)
                                        )
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = PhosphorMintDim
                                    ) {
                                        Text(
                                            text = scanState.plan.moodTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PhosphorMint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (scanState.plan.suggestedCountryCodes.isNotEmpty()) {
                                        Text(
                                            text = scanState.plan.suggestedCountryCodes.joinToString(" ") {
                                                "${countryCodeToFlag(it)} $it"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WorldAzure
                                        )
                                    }
                                }

                                Text(
                                    text = scanState.plan.headline,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = scanState.plan.vibeSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    scanState.plan.suggestedTags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = WorldAzureDim
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WorldAzure,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                if (scanState.stations.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            onAutoScanResults(scanState.stations, "AI · ${scanState.plan.headline}")
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PhosphorMint,
                                            contentColor = ObsidianCanvas
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("ai_autoscan_results_button")
                                    ) {
                                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Auto-Scan ${scanState.stations.size} Curated Channels",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (scanState.stations.isEmpty()) {
                        item {
                            Text(
                                text = "No live stations matched these exact filters. Try a broader genre or region prompt.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(scanState.stations, key = { "ai_${it.stationUuid}" }) { station ->
                            StationRowCard(
                                station = station,
                                isCurrent = station.stationUuid == state.currentStation?.stationUuid,
                                isPlaying = isPlaying,
                                isFavorite = station.stationUuid in state.favoriteIds,
                                onSelect = {
                                    onSelectStation(station, scanState.stations, "AI · ${scanState.plan.headline}")
                                },
                                onToggleFavorite = { onToggleFavorite(station) }
                            )
                        }
                    }
                }
            }
        }
    }
}
