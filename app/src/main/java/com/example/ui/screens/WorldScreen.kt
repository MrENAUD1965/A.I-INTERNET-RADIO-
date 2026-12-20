package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CountrySummary
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.data.model.WorldRegion
import com.example.ui.RadioUiState
import com.example.ui.components.StationRowCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ReceiverSurface
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WorldAzure
import com.example.ui.theme.WorldAzureDim

@Composable
fun WorldScreen(
    state: RadioUiState,
    onSearchChange: (String) -> Unit,
    onSelectRegion: (WorldRegion) -> Unit,
    onOpenCountry: (CountrySummary) -> Unit,
    onCloseCountry: () -> Unit,
    onAutoScanList: (List<RadioStation>, String) -> Unit,
    onSelectStation: (RadioStation, List<RadioStation>, String) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCountry = state.selectedCountry
    if (selectedCountry != null) {
        BackHandler(onBack = onCloseCountry)
        CountryStationsDrilldown(
            country = selectedCountry,
            stations = state.selectedCountryStations,
            isLoading = state.selectedCountryLoading,
            currentStationId = state.currentStation?.stationUuid,
            isPlaying = state.playbackState is PlaybackState.Playing,
            favoriteIds = state.favoriteIds,
            onBack = onCloseCountry,
            onAutoScan = { onAutoScanList(state.selectedCountryStations, "${selectedCountry.name} Band") },
            onSelectStation = { st ->
                onSelectStation(st, state.selectedCountryStations, "${selectedCountry.name} Band")
            },
            onToggleFavorite = onToggleFavorite,
            modifier = modifier
        )
        return
    }

    val isPlaying = state.playbackState is PlaybackState.Playing
    val filteredCountries = remember(state.countries, state.worldRegion, state.worldSearchQuery) {
        val q = state.worldSearchQuery.trim().lowercase()
        state.countries.filter { c ->
            val regionOk = state.worldRegion == WorldRegion.ALL || c.region == state.worldRegion
            val queryOk = q.isEmpty() || c.name.lowercase().contains(q) || c.isoCode.lowercase() == q
            regionOk && queryOk
        }.take(24)
    }

    val displayedStations = if (state.worldSearchQuery.trim().length >= 2) {
        state.worldSearchResults
    } else {
        state.worldTrending.filter { st ->
            state.worldRegion == WorldRegion.ALL ||
                com.example.data.model.mapIsoToRegion(st.countryCode) == state.worldRegion
        }.ifEmpty { state.worldTrending }
    }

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
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // World Band Shortwave Globe Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_world_band_1797740943219),
                        contentDescription = "World shortwave radio banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianCanvas.copy(alpha = 0.94f),
                                        ObsidianCanvas.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianCanvas.copy(alpha = 0.2f),
                                        ObsidianCanvas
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
                        Text(
                            text = "WORLD BAND",
                            style = MaterialTheme.typography.labelMedium,
                            color = WorldAzure
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Global Channels",
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.countries.isNotEmpty()) {
                                    "${state.countries.size} countries · Live shortwave directory"
                                } else {
                                    "Live international broadcasts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = state.worldSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Search countries, cities, world stations…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted)
                    },
                    trailingIcon = {
                        if (state.worldSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("world_clear_search")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorldAzure,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = ReceiverSurface,
                        unfocusedContainerColor = ReceiverSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = WorldAzure
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("world_search_input")
                )
            }

            // Region Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WorldRegion.entries) { region ->
                        val selected = state.worldRegion == region
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRegion(region) },
                            label = {
                                Text(text = region.label, style = MaterialTheme.typography.labelMedium)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WorldAzureDim,
                                selectedLabelColor = WorldAzure,
                                containerColor = ReceiverSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = HairlineBorder,
                                selectedBorderColor = WorldAzure.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.testTag("world_region_${region.name.lowercase()}")
                        )
                    }
                }
            }

            // Countries horizontal carousel
            if (filteredCountries.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BROADCAST REGIONS",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Text(
                            text = "${filteredCountries.size} MARKETS",
                            style = MaterialTheme.typography.labelSmall,
                            color = WorldAzure
                        )
                    }
                }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredCountries, key = { it.isoCode }) { country ->
                            Surface(
                                modifier = Modifier
                                    .width(136.dp)
                                    .testTag("country_card_${country.isoCode}")
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenCountry(country) },
                                shape = RoundedCornerShape(16.dp),
                                color = ReceiverSurface,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = country.flagEmoji, fontSize = 22.sp)
                                    Text(
                                        text = country.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${country.stationCount} live",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WorldAzure
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Global Trending / Search Results header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.worldSearchQuery.trim().length >= 2) "GLOBAL MATCHES" else "TRENDING WORLDWIDE",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    if (displayedStations.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = WorldAzureDim,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("world_autoscan_button")
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    onAutoScanList(
                                        displayedStations,
                                        if (state.worldRegion == WorldRegion.ALL) "World Band" else state.worldRegion.label
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Radar,
                                    contentDescription = null,
                                    tint = WorldAzure,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Scan Band",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WorldAzure
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.worldLoading && displayedStations.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = WorldAzure)
                        }
                    }
                }

                state.worldError != null && displayedStations.isEmpty() -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                            Text(
                                text = state.worldError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SignalAmber,
                                    contentColor = ObsidianCanvas
                                )
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                else -> {
                    items(displayedStations, key = { "world_${it.stationUuid}" }) { station ->
                        StationRowCard(
                            station = station,
                            isCurrent = station.stationUuid == state.currentStation?.stationUuid,
                            isPlaying = isPlaying,
                            isFavorite = station.stationUuid in state.favoriteIds,
                            onSelect = {
                                onSelectStation(station, displayedStations, "World Band")
                            },
                            onToggleFavorite = { onToggleFavorite(station) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryStationsDrilldown(
    country: CountrySummary,
    stations: List<RadioStation>,
    isLoading: Boolean,
    currentStationId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onAutoScan: () -> Unit,
    onSelectStation: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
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
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("country_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to World Band",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${country.flagEmoji} ${country.name}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${country.stationCount} broadcasts worldwide",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (stations.isNotEmpty()) {
                        Button(
                            onClick = onAutoScan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WorldAzureDim,
                                contentColor = WorldAzure
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("country_autoscan_button")
                        ) {
                            Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = WorldAzure)
                    }
                }
            } else {
                items(stations, key = { "cc_${it.stationUuid}" }) { station ->
                    StationRowCard(
                        station = station,
                        isCurrent = station.stationUuid == currentStationId,
                        isPlaying = isPlaying,
                        isFavorite = station.stationUuid in favoriteIds,
                        onSelect = { onSelectStation(station) },
                        onToggleFavorite = { onToggleFavorite(station) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
