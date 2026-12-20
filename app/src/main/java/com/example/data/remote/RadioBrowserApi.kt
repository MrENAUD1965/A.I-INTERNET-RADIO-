package com.example.data.remote

import android.util.Log
import com.example.data.model.CountrySummary
import com.example.data.model.RadioStation
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

private const val TAG = "RadioBrowserApi"

private val RADIO_BROWSER_MIRRORS = listOf(
    "https://de1.api.radio-browser.info/json/",
    "https://at1.api.radio-browser.info/json/",
    "https://nl1.api.radio-browser.info/json/"
)

private val SUPPORTED_CODECS = setOf("mp3", "aac", "aac+", "ogg", "flac", "opus", "")

@JsonClass(generateAdapter = true)
data class StationDto(
    @Json(name = "stationuuid") val stationUuid: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "url_resolved") val urlResolved: String? = null,
    @Json(name = "homepage") val homepage: String? = null,
    @Json(name = "favicon") val favicon: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "countrycode") val countryCode: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "tags") val tags: String? = null,
    @Json(name = "codec") val codec: String? = null,
    @Json(name = "bitrate") val bitrate: Int? = null,
    @Json(name = "votes") val votes: Int? = null,
    @Json(name = "clickcount") val clickCount: Int? = null,
    @Json(name = "hls") val hls: Int? = null,
    @Json(name = "lastcheckok") val lastCheckOk: Int? = null
)

@JsonClass(generateAdapter = true)
data class CountryDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "iso_3166_1") val isoCode: String? = null,
    @Json(name = "stationcount") val stationCount: Int? = null
)

interface RadioBrowserService {
    @GET("stations/search")
    suspend fun searchStations(
        @Query("name") name: String? = null,
        @Query("countrycode") countryCode: String? = null,
        @Query("state") state: String? = null,
        @Query("tag") tag: String? = null,
        @Query("order") order: String = "votes",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 40,
        @Query("hidebroken") hideBroken: Boolean = true
    ): List<StationDto>

    @GET("stations/topvote/{count}")
    suspend fun getTopVoted(
        @Path("count") count: Int = 40
    ): List<StationDto>

    @GET("stations/topclick/{count}")
    suspend fun getTopClicked(
        @Path("count") count: Int = 40
    ): List<StationDto>

    @GET("countries")
    suspend fun getCountries(
        @Query("order") order: String = "stationcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true
    ): List<CountryDto>

    @GET("url/{stationuuid}")
    suspend fun registerClick(
        @Path("stationuuid") stationUuid: String
    ): Map<String, Any>
}

class RadioDirectoryRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "WaveScanRadio/1.0 (Android)")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val services: List<RadioBrowserService> = RADIO_BROWSER_MIRRORS.map { baseUrl ->
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RadioBrowserService::class.java)
    }

    private var preferredMirrorIndex = 0

    private suspend fun <T> withMirrorFailover(call: suspend (RadioBrowserService) -> T): T {
        return withContext(Dispatchers.IO) {
            var lastError: Exception? = null
            for (attempt in services.indices) {
                val idx = (preferredMirrorIndex + attempt) % services.size
                try {
                    val result = call(services[idx])
                    preferredMirrorIndex = idx
                    return@withContext result
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Mirror ${RADIO_BROWSER_MIRRORS[idx]} failed: ${e.message}")
                }
            }
            throw lastError ?: IllegalStateException("All radio directory mirrors unreachable.")
        }
    }

    suspend fun fetchLocalStations(
        countryCode: String,
        tag: String? = null,
        query: String? = null,
        limit: Int = 40
    ): List<RadioStation> {
        val raw = withMirrorFailover { service ->
            service.searchStations(
                name = query?.trim()?.takeIf { it.isNotEmpty() },
                countryCode = countryCode.trim().uppercase().takeIf { it.length == 2 },
                tag = tag?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && it != "all" },
                order = "votes",
                reverse = true,
                limit = limit.coerceAtMost(80),
                hideBroken = true
            )
        }
        return raw.mapNotNull(::toDomainStation)
            .distinctBy { it.streamUrl }
            .sortedWith(
                compareByDescending<RadioStation> { it.isHttps }
                    .thenByDescending { it.votes + (it.clickCount / 5) }
            )
    }

    suspend fun fetchWorldTrending(limit: Int = 40): List<RadioStation> {
        val raw = withMirrorFailover { service ->
            service.getTopVoted(limit)
        }
        return raw.mapNotNull(::toDomainStation)
            .distinctBy { it.streamUrl }
            .sortedWith(
                compareByDescending<RadioStation> { it.isHttps }
                    .thenByDescending { it.votes }
            )
    }

    suspend fun searchGlobalStations(
        query: String? = null,
        tag: String? = null,
        countryCode: String? = null,
        limit: Int = 36
    ): List<RadioStation> {
        val raw = withMirrorFailover { service ->
            service.searchStations(
                name = query?.trim()?.takeIf { it.isNotEmpty() },
                countryCode = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 },
                tag = tag?.trim()?.lowercase()?.takeIf { it.isNotEmpty() && it != "all" },
                order = "clickcount",
                reverse = true,
                limit = limit.coerceAtMost(80),
                hideBroken = true
            )
        }
        return raw.mapNotNull(::toDomainStation)
            .distinctBy { it.streamUrl }
            .sortedWith(
                compareByDescending<RadioStation> { it.isHttps }
                    .thenByDescending { it.clickCount + (it.votes * 2) }
            )
    }

    suspend fun fetchCountries(): List<CountrySummary> {
        val raw = withMirrorFailover { service ->
            service.getCountries(order = "stationcount", reverse = true, hideBroken = true)
        }
        return raw.mapNotNull { dto ->
            val code = dto.isoCode?.trim()?.uppercase().orEmpty()
            val name = dto.name?.trim().orEmpty()
            val count = dto.stationCount ?: 0
            if (code.length != 2 || name.isEmpty() || count < 5) null
            else CountrySummary(name = name, isoCode = code, stationCount = count)
        }.distinctBy { it.isoCode }
            .take(120)
    }

    suspend fun registerStationClick(stationUuid: String) {
        try {
            withMirrorFailover { it.registerClick(stationUuid) }
        } catch (e: Exception) {
            Log.d(TAG, "Click telemetry skipped: ${e.message}")
        }
    }

    private fun toDomainStation(dto: StationDto): RadioStation? {
        val uuid = dto.stationUuid?.trim().orEmpty()
        val rawName = dto.name?.trim().orEmpty()
        val stream = dto.urlResolved?.trim()?.takeIf { it.startsWith("http") }
            ?: dto.url?.trim()?.takeIf { it.startsWith("http") }
            ?: return null
        if (uuid.isEmpty() || rawName.isEmpty()) return null
        if (dto.lastCheckOk == 0) return null

        val codecLower = dto.codec?.trim()?.lowercase().orEmpty()
        if (codecLower !in SUPPORTED_CODECS && !codecLower.contains("aac") && !codecLower.contains("mp3") && dto.hls != 1) {
            return null
        }

        // Clean messy station names with repeated whitespace or leading bullets
        val cleanName = rawName.replace(Regex("\\s+"), " ").trim(' ', '-', '|', '•').ifEmpty { rawName }
        val tagList = dto.tags.orEmpty()
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.length in 2..22 && !it.startsWith("http") }
            .distinct()
            .take(5)

        return RadioStation(
            stationUuid = uuid,
            name = cleanName,
            streamUrl = stream,
            homepage = dto.homepage?.trim().orEmpty(),
            favicon = dto.favicon?.trim()?.takeIf { it.startsWith("http") }.orEmpty(),
            country = dto.country?.trim().orEmpty(),
            countryCode = dto.countryCode?.trim()?.uppercase().orEmpty(),
            state = dto.state?.trim().orEmpty(),
            language = dto.language?.trim().orEmpty(),
            tags = tagList,
            codec = dto.codec?.trim().orEmpty(),
            bitrate = dto.bitrate ?: 0,
            votes = dto.votes ?: 0,
            clickCount = dto.clickCount ?: 0,
            isHls = dto.hls == 1 || stream.contains(".m3u8", ignoreCase = true)
        )
    }
}
