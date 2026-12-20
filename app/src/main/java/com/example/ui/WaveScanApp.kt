package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.example.data.model.AiBriefState
import com.example.data.model.CountrySummary
import com.example.data.model.NavTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.WaveScanBottomBar
import com.example.ui.components.WaveScanNavigationRail
import com.example.ui.screens.AiScanScreen
import com.example.ui.screens.LocalScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.TunerScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.theme.BezelElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.PhosphorMintDim
import com.example.ui.theme.ReceiverSurface
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WorldAzure
import com.example.ui.theme.WorldAzureDim
import com.example.util.RegionLocator

@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun WaveScanApp(
    viewModel: RadioViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Detect using GPS when granted, otherwise smoothly falls back to locale region.
        viewModel.detectCurrentRegion()
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Back from secondary tabs returns to Tuner first
    if (state.activeTab != NavTab.TUNER && state.selectedCountry == null && !state.showAiBriefSheet && !state.showCountryPicker) {
        BackHandler {
            viewModel.selectTab(NavTab.TUNER)
        }
    }

    val requestRegionDetect: () -> Unit = {
        if (RegionLocator.hasCoarseLocationPermission(context)) {
            viewModel.detectCurrentRegion()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        val isExpanded = maxWidth >= 640.dp

        val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tabSwitch",
                modifier = contentModifier
            ) { tab ->
                when (tab) {
                    NavTab.TUNER -> TunerScreen(
                        state = state,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onPrevStation = viewModel::tunePreviousStation,
                        onNextStation = { viewModel.tuneNextStation(false) },
                        onToggleAutoScan = viewModel::toggleAutoScan,
                        onCycleScanDwell = viewModel::cycleScanDwell,
                        onScrubDial = viewModel::scrubDialToFrequency,
                        onLockDial = viewModel::lockDialToNearestStation,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenAiBrief = { viewModel.openStationBrief(it) },
                        onOpenAiScan = { viewModel.selectTab(NavTab.AI_SCAN) },
                        onCycleSleepTimer = viewModel::cycleSleepTimer,
                        onSelectStation = { st -> viewModel.playStation(st) }
                    )

                    NavTab.LOCAL -> LocalScreen(
                        state = state,
                        onSearchChange = viewModel::setLocalSearchQuery,
                        onSelectGenre = viewModel::setLocalGenre,
                        onRequestLocationDetect = requestRegionDetect,
                        onOpenCountryPicker = { viewModel.setShowCountryPicker(true) },
                        onRetry = { viewModel.loadLocalStations() },
                        onAutoScanLocal = {
                            viewModel.startAutoScan(state.localStations, "${state.localCountryName} Local")
                            viewModel.selectTab(NavTab.TUNER)
                        },
                        onSelectStation = { st ->
                            viewModel.playStation(st, state.localStations, "${state.localCountryName} Local")
                        },
                        onToggleFavorite = viewModel::toggleFavorite
                    )

                    NavTab.WORLD -> WorldScreen(
                        state = state,
                        onSearchChange = viewModel::setWorldSearchQuery,
                        onSelectRegion = viewModel::setWorldRegion,
                        onOpenCountry = viewModel::openCountryStations,
                        onCloseCountry = viewModel::closeCountryStations,
                        onAutoScanList = { list, label ->
                            viewModel.startAutoScan(list, label)
                            viewModel.selectTab(NavTab.TUNER)
                        },
                        onSelectStation = { st, list, label ->
                            viewModel.playStation(st, list, label)
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRetry = viewModel::loadWorldFeed
                    )

                    NavTab.AI_SCAN -> AiScanScreen(
                        state = state,
                        onPromptChange = viewModel::updateAiPrompt,
                        onRunScan = viewModel::runAiChannelScan,
                        onAutoScanResults = { list, label ->
                            viewModel.startAutoScan(list, label)
                            viewModel.selectTab(NavTab.TUNER)
                        },
                        onSelectStation = { st, list, label ->
                            viewModel.playStation(st, list, label)
                        },
                        onToggleFavorite = viewModel::toggleFavorite
                    )

                    NavTab.SAVED -> SavedScreen(
                        state = state,
                        onSelectStation = { st, list, label ->
                            viewModel.playStation(st, list, label)
                        },
                        onAutoScanFavorites = {
                            viewModel.startAutoScan(state.favorites, "Saved Presets")
                            viewModel.selectTab(NavTab.TUNER)
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onClearRecents = viewModel::clearRecents,
                        onExploreLocal = { viewModel.selectTab(NavTab.LOCAL) },
                        onExploreWorld = { viewModel.selectTab(NavTab.WORLD) }
                    )
                }
            }
        }

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                WaveScanNavigationRail(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent(Modifier.weight(1f).fillMaxWidth())
                    if (state.activeTab != NavTab.TUNER && state.currentStation != null) {
                        MiniPlayerBar(
                            station = state.currentStation!!,
                            playbackState = state.playbackState,
                            nowPlayingTitle = state.nowPlayingTitle,
                            isAutoScanning = state.isAutoScanning,
                            autoScanProgress = state.autoScanProgress,
                            onOpenTuner = { viewModel.selectTab(NavTab.TUNER) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onScanNext = { viewModel.tuneNextStation(false) }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    Column(modifier = Modifier.background(ObsidianCanvas)) {
                        if (state.activeTab != NavTab.TUNER && state.currentStation != null) {
                            MiniPlayerBar(
                                station = state.currentStation!!,
                                playbackState = state.playbackState,
                                nowPlayingTitle = state.nowPlayingTitle,
                                isAutoScanning = state.isAutoScanning,
                                autoScanProgress = state.autoScanProgress,
                                onOpenTuner = { viewModel.selectTab(NavTab.TUNER) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onScanNext = { viewModel.tuneNextStation(false) }
                            )
                        }
                        WaveScanBottomBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                ) {
                    // Apply top status bar inset cleanly inside content so hero artwork bleeds behind status bar edge
                    mainContent(
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (state.activeTab == NavTab.AI_SCAN || state.activeTab == NavTab.SAVED) {
                                    Modifier.statusBarsPadding()
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }
        }
    }

    // Manual Local Country Picker Sheet
    if (state.showCountryPicker) {
        CountryPickerSheet(
            countries = state.countries,
            selectedCode = state.localCountryCode,
            onSelect = viewModel::selectLocalCountry,
            onDismiss = { viewModel.setShowCountryPicker(false) }
        )
    }

    // AI Signal Insight Bottom Sheet
    if (state.showAiBriefSheet && state.currentStation != null) {
        AiBriefSheet(
            stationName = state.currentStation!!.name,
            briefState = state.aiBriefState,
            onPromptSelected = { prompt ->
                viewModel.dismissAiBriefSheet()
                viewModel.runAiChannelScan(prompt)
            },
            onDismiss = viewModel::dismissAiBriefSheet
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryPickerSheet(
    countries: List<CountrySummary>,
    selectedCode: String,
    onSelect: (CountrySummary) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val filtered = remember(countries, search) {
        val q = search.trim().lowercase()
        countries.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.isoCode.lowercase() == q }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ReceiverSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Select Local Band Region",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter countries…", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PhosphorMint,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = ObsidianCanvas,
                    unfocusedContainerColor = ObsidianCanvas,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.isoCode }) { country ->
                    val selected = country.isoCode == selectedCode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(country) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PhosphorMintDim else BezelElevated.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = country.flagEmoji, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = country.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(text = "${country.stationCount} channels", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = PhosphorMint)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AiBriefSheet(
    stationName: String,
    briefState: AiBriefState,
    onPromptSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ReceiverSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = WorldAzure)
                Text(
                    text = "SIGNAL INSIGHT · $stationName",
                    style = MaterialTheme.typography.labelMedium,
                    color = WorldAzure
                )
            }

            when (briefState) {
                is AiBriefState.Idle, is AiBriefState.Loading, is AiBriefState.Streaming -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = WorldAzure
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Analyzing station vibe & scene…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                is AiBriefState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiveCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = LiveCrimson)
                            Text(
                                text = briefState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                is AiBriefState.Ready -> {
                    val brief = briefState.brief
                    Text(
                        text = brief.sceneTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = brief.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BezelElevated,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "BEST MOMENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = brief.bestTimeToListen,
                                style = MaterialTheme.typography.labelMedium,
                                color = SignalAmber
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brief.soundProfile.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = PhosphorMintDim
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhosphorMint,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "SCAN NEXT WITH AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brief.nextScanPrompts.forEach { nextPrompt ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = WorldAzureDim,
                                border = BorderStroke(1.dp, WorldAzure.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .testTag("brief_next_prompt")
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onPromptSelected(nextPrompt) }
                            ) {
                                Text(
                                    text = nextPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WorldAzure,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
