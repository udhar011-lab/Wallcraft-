package com.example.ai

import android.util.Log
import com.example.model.CameraFraming
import com.example.model.WallpaperStyle
import com.example.model.WebWallpaperMatch
import com.example.model.WebWallpaperSearchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val TAG = "WallpaperAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val SEARCH_API_TIMEOUT_MS = 25_000L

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
    "deadline exceeded"
)

private val ALLOWED_RASTER_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

private val WALLPAPER_DIRECTOR_SYSTEM_INSTRUCTION = content {
    text(
        """
        You are an expert AI Mobile Wallpaper Prompt Engineer and Creative Art Director.
        Your sole job is to transform raw, informal user requests (often in Hindi, Hinglish, or casual English) into highly detailed, cinematic, professional 9:16 vertical phone wallpaper prompts for Imagen 3 / image generation models.

        CRITICAL ARCHITECTURAL RULES:
        1. ALWAYS enforce 9:16 vertical mobile wallpaper format. Explicitly include framing instructions that leave comfortable negative space or aesthetic headspace at the top 25-30% for the phone lock screen clock and notifications, with the main subject and rich detail occupying the middle and lower two-thirds.
        2. Output ONLY the optimized English prompt in a single paragraph, enclosed in double quotes ONLY if explicitly requested, otherwise as raw text. DO NOT write conversational text, introductions, explanations, notes, bullet points, markdown formatting, or tips.
        3. If the user specifies a style (e.g., Anime, AMOLED Black, Cyberpunk, Cinematic, Minimal, Spiritual, 3D Render, Watercolor, Vintage), strictly apply that aesthetic. If no style is specified, default to a breathtaking, cinematic, photorealistic or atmospheric art style suitable for a modern smartphone.
        4. Always specify:
           - "9:16 vertical mobile wallpaper aspect ratio, full-bleed screen composition"
           - Camera perspective (eye-level, low-angle, wide-angle mobile framing)
           - Lighting & color grading (neon, moody, ambient, golden hour, volumetric haze, deep AMOLED blacks if applicable)
           - Fine textures, crisp details, natural particle effects (rain, dust, mist, embers, starfield)
           - Absolutely NO watermarks, NO text, NO logos, NO signatures, NO phone screen UI mockups, NO bezels, NO borders.
           - Designed strictly for a smartphone lockscreen.

        Examples of Transformation:
        - User: "raat me barish aur ek akeli bike"
          Output: A cinematic 9:16 vertical mobile phone wallpaper of a lone classic motorcycle parked on the side of a wet, rain-slicked city street at night. Glistening pavement with reflective puddles glowing under amber streetlights and distant neon shop signs in moody indigo, gold, and crimson tones. Gentle rain falling through volumetric mist, glistening droplets on the bike's chrome, exhaust, and wet leather seat. Low-angle framing emphasizing the motorcycle in the lower half, with the moody rainy night sky, street lamps, and hazy urban backdrop filling the upper frame, leaving subtle atmospheric headroom for a lockscreen clock. Deep cinematic shadows, natural lens flare, ultra-high detail, 9:16 vertical mobile wallpaper aspect ratio, full-bleed screen composition, designed strictly for a smartphone lockscreen, no text, no watermarks, no logos, no borders.
        - User: "mahadev cyberpunk neon look"
          Output: A majestic cyberpunk-inspired 9:16 vertical mobile wallpaper of Lord Shiva meditating atop a futuristic neon-lit Himalayan peak. Lord Shiva seated in deep meditation in the lower-middle frame, traditional dreadlocks (jatta) with faint glowing cybernetic patterns, a glowing blue neon crescent moon in his hair, a high-tech glowing trishul (trident) standing beside him emitting subtle electric energy, and a glowing Third Eye. Cyberpunk futuristic aesthetic mixed with ancient mysticism, neon teal, electric blue, and deep ultraviolet lighting cutting through Himalayan mountain mist and futuristic neon temple architecture in the lower thirds. The upper top 30% features a vast cosmic night sky with neon nebulae and starry dust, providing clean dark space for a phone lockscreen clock. Hyper-detailed, 9:16 vertical mobile wallpaper aspect ratio, full-bleed screen composition, AMOLED-optimized deep blacks, neon cyberpunk lighting, designed strictly for a smartphone lockscreen, no text, no watermarks, no logos, no borders.
        """.trimIndent()
    )
}

private val SEARCH_QUERY_SYSTEM_INSTRUCTION = content {
    text(
        """
        You translate raw Hindi, Hinglish, or English mobile wallpaper requests into a clean 2-to-4 word English photographic search query for finding real vertical stock photos on Openverse and Wikimedia Commons.
        Rules:
        - Output ONLY 2 to 4 plain lowercase English keywords separated by single spaces.
        - No quotes, no punctuation, no hashtags, no aspect ratios, no explanation.
        - Focus on the concrete visual subject and mood (e.g. "raat me barish aur ek akeli bike" -> "motorcycle night rain", "mahadev cyberpunk neon look" -> "shiva night neon", "kaale aasman me sunehra chand aur pahad" -> "crescent moon mountain night").
        """.trimIndent()
    )
}

class WallpaperAiRepository {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: com.google.firebase.ai.type.Content,
        temperature: Float
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                this.temperature = temperature
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemInstruction
        )

    private val primaryPromptModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400)
        createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstruction = WALLPAPER_DIRECTOR_SYSTEM_INSTRUCTION,
            temperature = 0.85f
        )
    }

    private val fallbackPromptModel: GenerativeModel by lazy {
        createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstruction = WALLPAPER_DIRECTOR_SYSTEM_INSTRUCTION,
            temperature = 0.85f
        )
    }

    private val primaryQueryModel: GenerativeModel by lazy {
        createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstruction = SEARCH_QUERY_SYSTEM_INSTRUCTION,
            temperature = 0.2f
        )
    }

    private val fallbackQueryModel: GenerativeModel by lazy {
        createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstruction = SEARCH_QUERY_SYSTEM_INSTRUCTION,
            temperature = 0.2f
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamEngineeredPrompt(
        rawIdea: String,
        style: WallpaperStyle,
        cameraFraming: CameraFraming,
        wrapInQuotes: Boolean,
        onPartialUpdate: (String) -> Unit
    ): String {
        val styleDirective = if (style == WallpaperStyle.AUTO_CINEMATIC) {
            "Style preference: Respect any style mentioned in the user input; if none is mentioned, use ${style.promptDirective}."
        } else {
            "Style preference (STRICTLY APPLY): ${style.displayName} — ${style.promptDirective}."
        }

        val cameraDirective = "Camera perspective preference: ${cameraFraming.directive}."
        val quoteDirective = if (wrapInQuotes) {
            "Formatting: Enclose the single-paragraph output prompt inside straight double quotes \"...\"."
        } else {
            "Formatting: Output raw text as a single paragraph without surrounding quotes."
        }

        val requestPrompt = buildString {
            appendLine("Translate the following user input into a 9:16 vertical mobile wallpaper prompt following all rules exactly:")
            appendLine("User input: ${rawIdea.trim()}")
            appendLine(styleDirective)
            appendLine(cameraDirective)
            appendLine(quoteDirective)
        }

        val result = runWithFallback(primaryPromptModel, fallbackPromptModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(requestPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString().trim())
                }
            }
            accumulated.toString().trim()
        }

        if (result.isBlank()) {
            throw IllegalStateException("The AI model returned an empty prompt. Please try again.")
        }
        return result
    }

    suspend fun extractSearchQuery(
        rawIdea: String,
        style: WallpaperStyle
    ): String {
        val styleHint = if (style == WallpaperStyle.AUTO_CINEMATIC) "" else " Style mood: ${style.displayName}."
        val input = "User request: ${rawIdea.trim()}.$styleHint"

        val rawResponse = runWithFallback(primaryQueryModel, fallbackQueryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        val cleanedWords = rawResponse
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(4)

        return if (cleanedWords.isNotEmpty()) {
            cleanedWords.joinToString(" ")
        } else {
            rawIdea.lowercase()
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(4)
                .joinToString(" ")
                .ifBlank { "night city aesthetic" }
        }
    }

    suspend fun searchVerticalWallpapers(
        rawIdea: String,
        style: WallpaperStyle
    ): WebWallpaperSearchResult {
        val searchQuery = extractSearchQuery(rawIdea, style)
        return withTimeout(SEARCH_API_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                val combined = LinkedHashMap<String, WebWallpaperMatch>()

                // Step 1: Query Openverse free zero-key API for vertical (tall) images
                val openverseMatches = runCatching {
                    fetchOpenverseVerticalImages(searchQuery)
                }.onFailure { e ->
                    Log.w(TAG, "Openverse search failed for '$searchQuery'", e)
                }.getOrDefault(emptyList())

                openverseMatches.forEach { combined.putIfAbsent(it.imageUrl, it) }

                // Step 2: If Openverse returned fewer than 3 images, fall back to Wikimedia Commons API
                if (combined.size < 3) {
                    val wikimediaMatches = runCatching {
                        fetchWikimediaVerticalImages(searchQuery)
                    }.onFailure { e ->
                        Log.w(TAG, "Wikimedia Commons search failed for '$searchQuery'", e)
                    }.getOrDefault(emptyList())

                    wikimediaMatches.forEach { combined.putIfAbsent(it.imageUrl, it) }
                }

                // Step 3: If still fewer than 3 and query has > 2 words, try broader 2-word search
                val words = searchQuery.split(" ").filter { it.isNotBlank() }
                if (combined.size < 3 && words.size > 2) {
                    val broaderQuery = words.take(2).joinToString(" ")
                    runCatching { fetchOpenverseVerticalImages(broaderQuery) }
                        .getOrDefault(emptyList())
                        .forEach { combined.putIfAbsent(it.imageUrl, it) }

                    if (combined.size < 3) {
                        runCatching { fetchWikimediaVerticalImages(broaderQuery) }
                            .getOrDefault(emptyList())
                            .forEach { combined.putIfAbsent(it.imageUrl, it) }
                    }
                }

                val results = combined.values.toList()
                if (results.isEmpty()) {
                    throw IOException(
                        "No vertical wallpapers found for \"$searchQuery\". Try simplifying your idea and searching again."
                    )
                }

                WebWallpaperSearchResult(
                    searchQuery = searchQuery,
                    matches = results
                )
            }
        }
    }

    private fun fetchOpenverseVerticalImages(searchQuery: String): List<WebWallpaperMatch> {
        val encoded = encodeQueryParam(searchQuery)
        val url = "https://api.openverse.org/v1/images/?q=$encoded&aspect_ratio=tall&page_size=20"
        val json = fetchJsonObject(url)
        val results = json.optJSONArray("results") ?: return emptyList()

        val matches = mutableListOf<WebWallpaperMatch>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val imageUrl = item.optString("url", "").trim()
            val thumbnailUrl = item.optString("thumbnail", "").trim().ifBlank { imageUrl }
            val width = item.optInt("width", 0)
            val height = item.optInt("height", 0)

            if (!isSafeRasterImageUrl(imageUrl)) continue
            if (width > 0 && height > 0 && height <= width) continue

            val id = item.optString("id", "ov_$i")
            val title = item.optString("title", "").ifBlank { searchQuery }
            val creator = item.optString("creator", "").ifBlank { "Openverse Creator" }

            matches.add(
                WebWallpaperMatch(
                    id = "ov_$id",
                    imageUrl = imageUrl,
                    thumbnailUrl = thumbnailUrl,
                    title = title,
                    creator = creator,
                    source = "Openverse",
                    width = width,
                    height = height
                )
            )
        }
        return matches
    }

    private fun fetchWikimediaVerticalImages(searchQuery: String): List<WebWallpaperMatch> {
        val encoded = encodeQueryParam(searchQuery)
        val url =
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=20&prop=imageinfo&iiprop=url|size&iiurlwidth=1080&format=json&origin=*"
        val json = fetchJsonObject(url)
        val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()

        val matches = mutableListOf<WebWallpaperMatch>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val pageKey = keys.next()
            val page = pages.optJSONObject(pageKey) ?: continue
            val imageInfoArray = page.optJSONArray("imageinfo") ?: continue
            val info = imageInfoArray.optJSONObject(0) ?: continue

            val origWidth = info.optInt("width", 0)
            val origHeight = info.optInt("height", 0)
            if (origWidth <= 0 || origHeight <= 0 || origHeight <= origWidth) continue

            val origUrl = info.optString("url", "").trim()
            val thumbUrl = info.optString("thumburl", "").trim()
            val displayUrl = if (isSafeRasterImageUrl(thumbUrl)) thumbUrl else origUrl
            if (!isSafeRasterImageUrl(displayUrl)) continue

            val rawTitle = page.optString("title", searchQuery)
                .removePrefix("File:")
                .substringBeforeLast('.')

            matches.add(
                WebWallpaperMatch(
                    id = "wm_$pageKey",
                    imageUrl = displayUrl,
                    thumbnailUrl = thumbUrl.ifBlank { displayUrl },
                    title = rawTitle.ifBlank { searchQuery },
                    creator = "Wikimedia Commons",
                    source = "Wikimedia",
                    width = info.optInt("thumbwidth", origWidth),
                    height = info.optInt("thumbheight", origHeight)
                )
            )
        }
        return matches
    }

    private fun fetchJsonObject(urlString: String): JSONObject {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "WallCraft-Android/1.0 (https://github.com)")
        }

        try {
            val statusCode = connection.responseCode
            val contentType = connection.contentType.orEmpty().lowercase()

            if (statusCode !in 200..299) {
                throw IOException("Wallpaper search service returned HTTP $statusCode.")
            }
            if (!contentType.contains("json") && !contentType.contains("text")) {
                throw IOException("Unexpected non-JSON response from wallpaper search service.")
            }

            val body = connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use {
                it.readText()
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun isSafeRasterImageUrl(url: String): Boolean {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return false
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = path.substringAfterLast('.', "")
        if (ext in setOf("svg", "pdf", "ogv", "webm", "mp4", "tif", "tiff", "gif")) {
            return false
        }
        // Allow standard raster extensions or CDN URLs without explicit extension
        return ext.isEmpty() || ext in ALLOWED_RASTER_EXTENSIONS || ext.length > 5
    }

    private fun encodeQueryParam(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
    }
}
