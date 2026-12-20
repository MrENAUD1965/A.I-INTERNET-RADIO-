package com.example.ai

import android.util.Log
import com.example.data.model.AiScanPlan
import com.example.data.model.AiStationBrief
import com.example.data.model.RadioStation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "RadioAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val scanPlanSchema = Schema.obj(
    properties = mapOf(
        "headline" to Schema.string(description = "Short punchy broadcast headline, 3-6 words"),
        "vibeSummary" to Schema.string(description = "One warm concise sentence describing the radio stations curated"),
        "moodTag" to Schema.string(description = "1-2 word mood label like LATE NIGHT or GLOBAL GROOVE"),
        "suggestedCountryCodes" to Schema.array(
            items = Schema.string(description = "Two-letter ISO-3166 country code, e.g. JP, GB, US, NG, BR"),
            description = "Up to 3 ISO country codes matching the prompt, or empty list for global"
        ),
        "suggestedTags" to Schema.array(
            items = Schema.string(description = "Lowercase single-word Radio Browser genre tag like jazz, ambient, indie, news, lofi, rock, afrobeats, electronic, classical, salsa"),
            description = "2 to 4 effective Radio Browser search tags"
        ),
        "searchKeywords" to Schema.array(
            items = Schema.string(description = "Optional short station name keyword like tokyo, bbc, radio, fip, npr, jazz"),
            description = "0 to 3 helpful station name keywords"
        )
    )
)

private val stationBriefSchema = Schema.obj(
    properties = mapOf(
        "sceneTitle" to Schema.string(description = "Evocative 2-5 word title for this station's broadcast vibe"),
        "description" to Schema.string(description = "2 concise sentences on the station's likely sound, regional character, and appeal"),
        "bestTimeToListen" to Schema.string(description = "Short ideal moment, e.g. Rainy midnight drives"),
        "soundProfile" to Schema.array(
            items = Schema.string(),
            description = "3 short descriptive sound attributes"
        ),
        "nextScanPrompts" to Schema.array(
            items = Schema.string(),
            description = "3 short follow-up AI scan prompts the listener might enjoy next"
        )
    )
)

class RadioAiRepository {

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemInstructionText)
        }
    )

    private val primaryScanModel by lazy {
        createJsonModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            schema = scanPlanSchema,
            systemInstructionText = "You are WaveScan's expert international radio dial curator. " +
                "Translate listener requests into accurate Radio Browser API search filters (two-letter ISO country codes, clean lowercase single-word genre tags, and optional station keywords). " +
                "Never invent fake URLs. Prioritize real discoverable genres like jazz, ambient, indie, news, lofi, soul, funk, rock, classical, reggae, afrobeats, techno, house, salsa, bossa, blues, folk, pop, electronic, hiphop."
        )
    }

    private val fallbackScanModel by lazy {
        createJsonModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            schema = scanPlanSchema,
            systemInstructionText = "You are WaveScan's expert international radio dial curator. " +
                "Translate listener requests into accurate Radio Browser API search filters (two-letter ISO country codes, clean lowercase single-word genre tags, and optional station keywords). " +
                "Prioritize real discoverable genres."
        )
    }

    private val primaryBriefModel by lazy {
        createJsonModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            schema = stationBriefSchema,
            systemInstructionText = "You are a crisp, knowledgeable radio host writing short Signal Insight cards about live internet radio stations. Keep tone refined, warm, and factual without hallucinating specific DJ schedules."
        )
    }

    private val fallbackBriefModel by lazy {
        createJsonModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            schema = stationBriefSchema,
            systemInstructionText = "You are a crisp, knowledgeable radio host writing short Signal Insight cards about live internet radio stations. Keep tone refined, warm, and factual."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun planAiChannelScan(
        userPrompt: String,
        localCountryCode: String,
        localCountryName: String
    ): AiScanPlan {
        val prompt = buildString {
            append("Listener request: \"").append(userPrompt.trim()).append("\"\n")
            append("Listener's local region: ").append(localCountryName)
            append(" (").append(localCountryCode).append(")\n")
            append("If the request mentions 'local', 'near me', or 'my country', use country code ").append(localCountryCode).append(".")
            append(" Return JSON matching the schema.")
        }

        val jsonText = runWithFallback(primaryScanModel, fallbackScanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty scan plan.")
        }

        val json = JSONObject(jsonText)
        val countries = json.optJSONArray("suggestedCountryCodes")?.let { arr ->
            (0 until arr.length())
                .map { arr.optString(it).trim().uppercase() }
                .filter { it.length == 2 }
                .distinct()
                .take(3)
        }.orEmpty()

        val tags = json.optJSONArray("suggestedTags")?.let { arr ->
            (0 until arr.length())
                .map { arr.optString(it).trim().lowercase() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(4)
        }.orEmpty()

        val keywords = json.optJSONArray("searchKeywords")?.let { arr ->
            (0 until arr.length())
                .map { arr.optString(it).trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(3)
        }.orEmpty()

        return AiScanPlan(
            headline = json.optString("headline", "Curated Frequency Band"),
            vibeSummary = json.optString("vibeSummary", "Scanning live stations matching your request."),
            moodTag = json.optString("moodTag", "CURATED").uppercase(),
            suggestedCountryCodes = countries,
            suggestedTags = tags.ifEmpty { listOf("jazz") },
            searchKeywords = keywords
        )
    }

    suspend fun generateStationBrief(
        station: RadioStation,
        nowPlayingTitle: String?
    ): AiStationBrief {
        val prompt = buildString {
            append("Station name: ").append(station.name).append('\n')
            append("Country / Region: ").append(station.locationSubtitle).append('\n')
            if (station.language.isNotBlank()) append("Language: ").append(station.language).append('\n')
            if (station.tags.isNotEmpty()) append("Tags: ").append(station.tags.joinToString(", ")).append('\n')
            if (station.bitrate > 0) append("Stream: ").append(station.techBadge).append('\n')
            if (!nowPlayingTitle.isNullOrBlank()) append("Live now playing metadata: ").append(nowPlayingTitle).append('\n')
            append("Create a concise Signal Insight card for this live broadcast.")
        }

        val jsonText = runWithFallback(primaryBriefModel, fallbackBriefModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty station insight.")
        }

        val json = JSONObject(jsonText)
        val profile = json.optJSONArray("soundProfile")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.take(3)
        }.orEmpty()
        val nextPrompts = json.optJSONArray("nextScanPrompts")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.take(3)
        }.orEmpty()

        return AiStationBrief(
            stationUuid = station.stationUuid,
            sceneTitle = json.optString("sceneTitle", station.primaryTag + " Broadcast"),
            description = json.optString("description", "A live broadcast streaming directly from ${station.locationSubtitle}."),
            bestTimeToListen = json.optString("bestTimeToListen", "Anytime live"),
            soundProfile = profile.ifEmpty { listOf(station.primaryTag, station.country.ifBlank { "Global" }, "Live Stream") },
            nextScanPrompts = nextPrompts.ifEmpty {
                listOf("Late-night ${station.primaryTag}", "More from ${station.country.ifBlank { "World" }}", "Calm instrumental radio")
            }
        )
    }
}
