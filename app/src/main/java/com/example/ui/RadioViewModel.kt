package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.ai.RadioAiRepository
import com.example.audio.RadioAudioEngine
import com.example.data.local.RadioDatabase
import com.example.data.local.RadioLocalRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AiBriefState
import com.example.data.model.AiScanState
import com.example.data.model.AiStationBrief
import com.example.data.model.CountrySummary
import com.example.data.model.NavTab
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import com.example.data.model.SleepTimerOption
import com.example.data.model.WorldRegion
import com.example.data.remote.RadioDirectoryRepository
import com.example.util.RegionLocator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "RadioViewModel"

val LOCAL_GENRE_CHIPS = listOf("All", "News", "Jazz", "Rock", "Pop", "Indie", "Talk", "Classical", "Electronic", "HipHop")

val AI_QUICK_PROMPTS = listOf(
    "Late-night Tokyo jazz",
    "Rainy London indie rock",
    "Local news & calm talk",
    "Upbeat Lagos Afrobeats",
    "Paris café lo-fi & chill",
    "Classic 80s synth Europe",
    "Rio bossa nova sunset",
    "Deep ambient focus global"
)

data class RadioUiState(
    val activeTab: NavTab = NavTab.TUNER,
    val currentStation: RadioStation? = null,
    val activeQueue: List<RadioStation> = emptyList(),
    val activeQueueLabel: String = "Local Band",
    val playbackState: PlaybackState = PlaybackState.Idle,
    val nowPlayingTitle: String? = null,
    val isAutoScanning: Boolean = false,
    val autoScanProgress: Float = 0f,
    val scanDwellSeconds: Int = 8,
    val dialFrequency: Float = 98.7f,

    // Local Band
    val localCountryCode: String = "US",
    val localCountryName: String = "United States",
    val localCityHint: String = "",
    val localIsGpsDetected: Boolean = false,
    val localGenre: String = "All",
    val localSearchQuery: String = "",
    val localStations: List<RadioStation> = emptyList(),
    val localLoading: Boolean = true,
    val localError: String? = null,

    // World Band
    val worldRegion: WorldRegion = WorldRegion.ALL,
    val worldSearchQuery: String = "",
    val countries: List<CountrySummary> = emptyList(),
    val countriesLoading: Boolean = false,
    val worldTrending: List<RadioStation> = emptyList(),
    val worldSearchResults: List<RadioStation> = emptyList(),
    val worldLoading: Boolean = true,
    val worldError: String? = null,
    val selectedCountry: CountrySummary? = null,
    val selectedCountryStations: List<RadioStation> = emptyList(),
    val selectedCountryLoading: Boolean = false,
    val showCountryPicker: Boolean = false,

    // AI Scanner & Insight
    val aiPrompt: String = "",
    val aiScanState: AiScanState = AiScanState.Idle,
    val aiBriefState: AiBriefState = AiBriefState.Idle,
    val showAiBriefSheet: Boolean = false,
    val scanHistory: List<String> = emptyList(),

    // Saved & Recent
    val favorites: List<RadioStation> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val recents: List<RadioStation> = emptyList(),

    // Sleep timer
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSeconds: Int? = null,

    // Toast / inline message
    val statusBanner: String? = null
)

@UnstableApi
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val directoryRepo = RadioDirectoryRepository()
    private val aiRepo = RadioAiRepository()
    private val localRepo = RadioLocalRepository(RadioDatabase.getInstance(application).radioDao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val audioEngine = RadioAudioEngine(application)

    private val _uiState = MutableStateFlow(RadioUiState())
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private val briefCache = mutableMapOf<String, AiStationBrief>()
    private var autoScanJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var localSearchJob: Job? = null
    private var worldSearchJob: Job? = null
    private var lastErrorCounter = 0

    init {
        observeEngineAndDb()
        initializeRegionAndFeeds()
    }

    private fun observeEngineAndDb() {
        viewModelScope.launch {
            audioEngine.playbackState.collect { pbState ->
                _uiState.update { it.copy(playbackState = pbState) }
            }
        }
        viewModelScope.launch {
            audioEngine.nowPlayingTitle.collect { title ->
                _uiState.update { it.copy(nowPlayingTitle = title) }
            }
        }
        viewModelScope.launch {
            audioEngine.errorSignalCounter.collect { counter ->
                if (counter > lastErrorCounter) {
                    lastErrorCounter = counter
                    if (_uiState.value.isAutoScanning) {
                        delay(1100L)
                        if (_uiState.value.isAutoScanning) {
                            tuneNextStation(fromAutoScan = true)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            localRepo.favorites.collect { favs ->
                _uiState.update { it.copy(favorites = favs) }
            }
        }
        viewModelScope.launch {
            localRepo.favoriteIds.collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
            }
        }
        viewModelScope.launch {
            localRepo.recents.collect { recs ->
                _uiState.update { it.copy(recents = recs) }
            }
        }
        viewModelScope.launch {
            localRepo.scanHistory.collect { history ->
                _uiState.update { it.copy(scanHistory = history) }
            }
        }
    }

    private fun initializeRegionAndFeeds() {
        viewModelScope.launch {
            val savedPrefs = prefsRepo.prefs.first()
            val fallback = RegionLocator.getLocaleFallbackRegion()
            val code = savedPrefs.localCountryCode.ifBlank { fallback.countryCode }
            val name = savedPrefs.localCountryName.ifBlank { fallback.countryName }
            _uiState.update {
                it.copy(
                    localCountryCode = code,
                    localCountryName = name,
                    scanDwellSeconds = savedPrefs.scanDwellSeconds
                )
            }
            launch { loadLocalStations(autoSelectFirstIfIdle = true) }
            launch { loadWorldFeed() }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setShowCountryPicker(show: Boolean) {
        _uiState.update { it.copy(showCountryPicker = show) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun detectCurrentRegion() {
        viewModelScope.launch {
            val detected = RegionLocator.detectRegion(getApplication())
            prefsRepo.setLocalRegion(detected.countryCode, detected.countryName)
            _uiState.update {
                it.copy(
                    localCountryCode = detected.countryCode,
                    localCountryName = detected.countryName,
                    localCityHint = detected.cityHint,
                    localIsGpsDetected = detected.fromGps,
                    statusBanner = "Region locked: ${detected.cityHint.ifBlank { detected.countryName }}"
                )
            }
            loadLocalStations(autoSelectFirstIfIdle = false)
        }
    }

    fun selectLocalCountry(country: CountrySummary) {
        viewModelScope.launch {
            prefsRepo.setLocalRegion(country.isoCode, country.name)
            _uiState.update {
                it.copy(
                    localCountryCode = country.isoCode,
                    localCountryName = country.name,
                    localCityHint = "",
                    localIsGpsDetected = false,
                    showCountryPicker = false,
                    statusBanner = "Local band set to ${country.name}"
                )
            }
            loadLocalStations(autoSelectFirstIfIdle = false)
        }
    }

    fun loadLocalStations(autoSelectFirstIfIdle: Boolean = false) {
        val state = _uiState.value
        localSearchJob?.cancel()
        localSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(localLoading = true, localError = null) }
            try {
                val stations = directoryRepo.fetchLocalStations(
                    countryCode = state.localCountryCode,
                    tag = state.localGenre,
                    query = state.localSearchQuery,
                    limit = 45
                )
                val current = _uiState.value.currentStation
                val shouldPreload = autoSelectFirstIfIdle && current == null && stations.isNotEmpty()
                _uiState.update {
                    it.copy(
                        localStations = stations,
                        localLoading = false,
                        localError = if (stations.isEmpty()) "No local stations matched this filter." else null,
                        currentStation = if (shouldPreload) stations.first() else it.currentStation,
                        dialFrequency = if (shouldPreload) stations.first().dialFrequency else it.dialFrequency,
                        activeQueue = if (it.activeQueue.isEmpty() && stations.isNotEmpty()) stations else it.activeQueue,
                        activeQueueLabel = if (it.activeQueue.isEmpty()) "${state.localCountryName} Local" else it.activeQueueLabel
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load local stations", e)
                _uiState.update {
                    it.copy(
                        localLoading = false,
                        localError = "Unable to reach the radio directory. Check connection and retry."
                    )
                }
            }
        }
    }

    fun setLocalGenre(genre: String) {
        _uiState.update { it.copy(localGenre = genre) }
        loadLocalStations()
    }

    fun setLocalSearchQuery(query: String) {
        _uiState.update { it.copy(localSearchQuery = query) }
        localSearchJob?.cancel()
        localSearchJob = viewModelScope.launch {
            delay(320L)
            loadLocalStations()
        }
    }

    fun loadWorldFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(worldLoading = true, countriesLoading = true, worldError = null) }
            try {
                coroutineScope {
                    val trendingDeferred = async { directoryRepo.fetchWorldTrending(40) }
                    val countriesDeferred = async { directoryRepo.fetchCountries() }
                    val trending = trendingDeferred.await()
                    val countries = countriesDeferred.await()
                    _uiState.update {
                        it.copy(
                            worldTrending = trending,
                            countries = countries,
                            worldLoading = false,
                            countriesLoading = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load world radio feed", e)
                _uiState.update {
                    it.copy(
                        worldLoading = false,
                        countriesLoading = false,
                        worldError = "Could not load world channels. Tap Retry."
                    )
                }
            }
        }
    }

    fun setWorldRegion(region: WorldRegion) {
        _uiState.update { it.copy(worldRegion = region) }
    }

    fun setWorldSearchQuery(query: String) {
        _uiState.update { it.copy(worldSearchQuery = query) }
        worldSearchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(worldSearchResults = emptyList()) }
            return
        }
        worldSearchJob = viewModelScope.launch {
            delay(340L)
            _uiState.update { it.copy(worldLoading = true) }
            try {
                val results = directoryRepo.searchGlobalStations(query = query.trim(), limit = 40)
                _uiState.update { it.copy(worldSearchResults = results, worldLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "World search failed", e)
                _uiState.update { it.copy(worldLoading = false) }
            }
        }
    }

    fun openCountryStations(country: CountrySummary) {
        _uiState.update {
            it.copy(
                selectedCountry = country,
                selectedCountryStations = emptyList(),
                selectedCountryLoading = true
            )
        }
        viewModelScope.launch {
            try {
                val stations = directoryRepo.fetchLocalStations(countryCode = country.isoCode, limit = 45)
                _uiState.update {
                    it.copy(
                        selectedCountryStations = stations,
                        selectedCountryLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Country stations load failed", e)
                _uiState.update { it.copy(selectedCountryLoading = false) }
            }
        }
    }

    fun closeCountryStations() {
        _uiState.update { it.copy(selectedCountry = null, selectedCountryStations = emptyList()) }
    }

    // Playback & Dial Control
    fun playStation(
        station: RadioStation,
        queue: List<RadioStation>? = null,
        queueLabel: String? = null,
        keepAutoScan: Boolean = false
    ) {
        if (!keepAutoScan && _uiState.value.isAutoScanning) {
            stopAutoScan()
        }
        _uiState.update { state ->
            state.copy(
                currentStation = station,
                dialFrequency = station.dialFrequency,
                activeQueue = queue?.takeIf { it.isNotEmpty() } ?: state.activeQueue.ifEmpty { listOf(station) },
                activeQueueLabel = queueLabel ?: state.activeQueueLabel
            )
        }
        audioEngine.playStation(station)
        viewModelScope.launch {
            localRepo.recordRecent(station)
            directoryRepo.registerStationClick(station.stationUuid)
        }
    }

    fun togglePlayPause() {
        val current = _uiState.value.currentStation
        if (current != null && _uiState.value.playbackState is PlaybackState.Idle) {
            playStation(current)
        } else {
            audioEngine.togglePlayPause()
        }
    }

    fun tuneNextStation(fromAutoScan: Boolean = false) {
        val state = _uiState.value
        val queue = state.activeQueue.ifEmpty { state.localStations.ifEmpty { state.worldTrending } }
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.stationUuid == state.currentStation?.stationUuid }
        val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % queue.size else 0
        playStation(queue[nextIdx], queue = queue, queueLabel = state.activeQueueLabel, keepAutoScan = fromAutoScan)
        if (fromAutoScan) {
            _uiState.update { it.copy(autoScanProgress = 0f) }
        }
    }

    fun tunePreviousStation() {
        val state = _uiState.value
        val queue = state.activeQueue.ifEmpty { state.localStations.ifEmpty { state.worldTrending } }
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.stationUuid == state.currentStation?.stationUuid }
        val prevIdx = if (currentIdx > 0) currentIdx - 1 else queue.lastIndex
        playStation(queue[prevIdx], queue = queue, queueLabel = state.activeQueueLabel)
    }

    fun scrubDialToFrequency(freq: Float) {
        val clamped = freq.coerceIn(87.5f, 107.9f)
        _uiState.update { it.copy(dialFrequency = clamped) }
    }

    fun lockDialToNearestStation(freq: Float) {
        val state = _uiState.value
        val pool = state.activeQueue.ifEmpty { state.localStations + state.worldTrending }
        if (pool.isEmpty()) return
        val nearest = pool.minByOrNull { kotlin.math.abs(it.dialFrequency - freq) } ?: return
        if (nearest.stationUuid != state.currentStation?.stationUuid) {
            playStation(nearest, queue = pool, queueLabel = state.activeQueueLabel)
        } else {
            _uiState.update { it.copy(dialFrequency = nearest.dialFrequency) }
        }
    }

    fun toggleAutoScan() {
        if (_uiState.value.isAutoScanning) {
            stopAutoScan()
        } else {
            startAutoScan()
        }
    }

    fun startAutoScan(queueOverride: List<RadioStation>? = null, labelOverride: String? = null) {
        val state = _uiState.value
        val queue = queueOverride?.takeIf { it.isNotEmpty() }
            ?: state.activeQueue.ifEmpty { state.localStations.ifEmpty { state.worldTrending } }
        if (queue.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "No stations loaded to scan yet.") }
            return
        }
        autoScanJob?.cancel()
        _uiState.update {
            it.copy(
                isAutoScanning = true,
                autoScanProgress = 0f,
                activeQueue = queue,
                activeQueueLabel = labelOverride ?: it.activeQueueLabel
            )
        }
        if (state.playbackState !is PlaybackState.Playing || queueOverride != null) {
            val first = if (queueOverride != null) queue.first() else (state.currentStation ?: queue.first())
            playStation(first, queue = queue, queueLabel = labelOverride ?: state.activeQueueLabel, keepAutoScan = true)
        }
        autoScanJob = viewModelScope.launch {
            while (_uiState.value.isAutoScanning) {
                val dwellMs = (_uiState.value.scanDwellSeconds * 1000L).coerceIn(5000L, 20000L)
                val tickMs = 100L
                var elapsed = 0L
                while (elapsed < dwellMs && _uiState.value.isAutoScanning) {
                    delay(tickMs)
                    elapsed += tickMs
                    _uiState.update { it.copy(autoScanProgress = (elapsed.toFloat() / dwellMs).coerceIn(0f, 1f)) }
                }
                if (_uiState.value.isAutoScanning) {
                    tuneNextStation(fromAutoScan = true)
                }
            }
        }
    }

    fun stopAutoScan() {
        autoScanJob?.cancel()
        autoScanJob = null
        _uiState.update { it.copy(isAutoScanning = false, autoScanProgress = 0f) }
    }

    fun cycleScanDwell() {
        val options = listOf(5, 8, 12, 15)
        val current = _uiState.value.scanDwellSeconds
        val next = options[(options.indexOf(current) + 1) % options.size]
        _uiState.update { it.copy(scanDwellSeconds = next) }
        viewModelScope.launch { prefsRepo.setScanDwellSeconds(next) }
    }

    fun toggleFavorite(station: RadioStation) {
        val isFav = station.stationUuid in _uiState.value.favoriteIds
        viewModelScope.launch {
            localRepo.toggleFavorite(station, isFav)
        }
    }

    fun clearRecents() {
        viewModelScope.launch { localRepo.clearRecents() }
    }

    fun cycleSleepTimer() {
        val all = SleepTimerOption.entries
        val next = all[(all.indexOf(_uiState.value.sleepTimerOption) + 1) % all.size]
        sleepTimerJob?.cancel()
        if (next.minutes == null) {
            _uiState.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepRemainingSeconds = null) }
            return
        }
        val totalSeconds = next.minutes * 60
        _uiState.update { it.copy(sleepTimerOption = next, sleepRemainingSeconds = totalSeconds) }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            audioEngine.pause()
            stopAutoScan()
            _uiState.update {
                it.copy(
                    sleepTimerOption = SleepTimerOption.OFF,
                    sleepRemainingSeconds = null,
                    statusBanner = "Sleep timer paused playback"
                )
            }
        }
    }

    // AI Channel Scanner
    fun updateAiPrompt(text: String) {
        _uiState.update { it.copy(aiPrompt = text) }
    }

    fun runAiChannelScan(promptOverride: String? = null) {
        val query = (promptOverride ?: _uiState.value.aiPrompt).trim()
        if (query.isEmpty()) return
        _uiState.update {
            it.copy(
                aiPrompt = query,
                activeTab = NavTab.AI_SCAN,
                aiScanState = AiScanState.Thinking,
                showAiBriefSheet = false
            )
        }
        viewModelScope.launch {
            localRepo.recordScanQuery(query)
            try {
                val state = _uiState.value
                val plan = aiRepo.planAiChannelScan(
                    userPrompt = query,
                    localCountryCode = state.localCountryCode,
                    localCountryName = state.localCountryName
                )

                // Query Radio Browser in parallel across AI-suggested countries & tags
                val matchedStations = coroutineScope {
                    val jobs = mutableListOf<kotlinx.coroutines.Deferred<List<RadioStation>>>()
                    val tags = plan.suggestedTags.take(3)
                    val countries = plan.suggestedCountryCodes.take(2)

                    if (countries.isNotEmpty() && tags.isNotEmpty()) {
                        countries.forEach { cc ->
                            jobs.add(async {
                                runCatching { directoryRepo.searchGlobalStations(tag = tags.first(), countryCode = cc, limit = 16) }.getOrDefault(emptyList())
                            })
                        }
                    }
                    tags.forEach { tag ->
                        jobs.add(async {
                            runCatching { directoryRepo.searchGlobalStations(tag = tag, limit = 16) }.getOrDefault(emptyList())
                        })
                    }
                    plan.searchKeywords.take(2).forEach { kw ->
                        jobs.add(async {
                            runCatching { directoryRepo.searchGlobalStations(query = kw, limit = 12) }.getOrDefault(emptyList())
                        })
                    }

                    jobs.awaitAll().flatten()
                        .distinctBy { it.streamUrl }
                        .sortedWith(
                            compareByDescending<RadioStation> { st ->
                                val countryBonus = if (st.countryCode in plan.suggestedCountryCodes) 2 else 0
                                val tagBonus = st.tags.count { it in plan.suggestedTags }
                                countryBonus + tagBonus
                            }.thenByDescending { it.isHttps }
                                .thenByDescending { it.votes }
                        )
                        .take(28)
                }

                _uiState.update {
                    it.copy(
                        aiScanState = AiScanState.Ready(
                            plan = plan,
                            stations = matchedStations,
                            userPrompt = query
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI channel scan timed out", e)
                _uiState.update {
                    it.copy(aiScanState = AiScanState.Error("AI frequency scan timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI channel scan failed", e)
                _uiState.update {
                    it.copy(
                        aiScanState = AiScanState.Error(
                            e.localizedMessage ?: "AI scan could not complete. Check connection and try again."
                        )
                    )
                }
            }
        }
    }

    // AI Station Brief Sheet
    fun openStationBrief(station: RadioStation? = _uiState.value.currentStation) {
        val target = station ?: return
        _uiState.update { it.copy(showAiBriefSheet = true) }

        val cached = briefCache[target.stationUuid]
        if (cached != null) {
            _uiState.update { it.copy(aiBriefState = AiBriefState.Ready(cached)) }
            return
        }

        _uiState.update { it.copy(aiBriefState = AiBriefState.Loading) }
        viewModelScope.launch {
            try {
                val brief = aiRepo.generateStationBrief(
                    station = target,
                    nowPlayingTitle = if (target.stationUuid == _uiState.value.currentStation?.stationUuid) {
                        _uiState.value.nowPlayingTitle
                    } else null
                )
                briefCache[target.stationUuid] = brief
                _uiState.update { it.copy(aiBriefState = AiBriefState.Ready(brief)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Station brief timed out", e)
                _uiState.update { it.copy(aiBriefState = AiBriefState.Error("Signal insight timed out. Try again.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Station brief failed", e)
                _uiState.update {
                    it.copy(aiBriefState = AiBriefState.Error(e.localizedMessage ?: "Could not analyze this station right now."))
                }
            }
        }
    }

    fun dismissAiBriefSheet() {
        _uiState.update { it.copy(showAiBriefSheet = false) }
    }

    override fun onCleared() {
        super.onCleared()
        autoScanJob?.cancel()
        sleepTimerJob?.cancel()
        audioEngine.release()
    }
}
