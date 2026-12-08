package com.example.brain

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import android.util.LruCache
import com.example.core.AiPersonality
import com.example.core.AnisLanguage
import com.example.core.GeminiSpeedTier
import com.example.core.MemoryEntry
import com.example.core.SecureVault
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

enum class BrainTaskMode(val label: String, val instructionHint: String) {
    GENERAL("Assistant", "Respond helpfully as ANIS 2.0 personal AI assistant."),
    TURBO("Instant Turbo", "Give the fastest, ultra-crisp direct answer in 1-4 lines max."),
    RESEARCH("Research", "Provide well-structured factual analysis with clear key points and caveats."),
    LEARNING("Tutor", "Teach clearly with intuition, examples, and a quick check question."),
    CODING("Code & Debug", "Act as a senior Kotlin/Android & systems architect. Provide clean, working code."),
    TRANSLATE("Translator", "Translate naturally across English, Hindi, and Assamese preserving tone."),
    SUMMARIZE("Summarizer", "Produce crisp executive bullet points and immediate takeaways."),
    NEWS("Briefing", "Organize themes clearly; note when live web access is unavailable."),
    WRITER("Email & Copy", "Draft crisp, high-impact emails, messages, or documents ready to send."),
    BRAINSTORM("Ideation", "Generate 8-10 creative, practical, non-obvious ideas grouped by theme."),
    SQL_REGEX("SQL & Regex", "Write exact, tested SQL queries or Regex patterns with brief explanation."),
    INTERVIEW("Interview Coach", "Run focused technical or behavioral interview prep with actionable feedback.")
}

data class BrainResult(
    val text: String,
    val providerUsed: String,
    val latencyMs: Long = 0L
)

data class StreamChunk(
    val text: String,
    val providerUsed: String,
    val isFinal: Boolean,
    val firstTokenMs: Long = 0L,
    val totalMs: Long = 0L
)

class AiBrainRepository(
    private val secureVault: SecureVault
) {
    // Shared HTTP/2 connection pool for sub-second TLS-warmed Gemini API streaming
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val responseCache = LruCache<String, BrainResult>(64)

    fun clearResponseCache() {
        responseCache.evictAll()
    }

    /**
     * Pre-warms DNS/TLS connection to generativelanguage.googleapis.com in background on app start.
     */
    suspend fun prewarmConnection() = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$GEMINI_BASE_URL/models")
                .head()
                .build()
            httpClient.newCall(req).execute().close()
        } catch (_: Exception) {
            // Silent pre-warm best effort
        }
    }

    private fun buildSystemPrompt(
        language: AnisLanguage,
        personality: AiPersonality,
        memories: List<MemoryEntry>,
        mode: BrainTaskMode
    ): String {
        val memorySnippet = if (memories.isEmpty()) {
            ""
        } else {
            memories.take(8).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        }
        val customUserPrompt = secureVault.getCustomSystemInstruction()
        return buildString {
            appendLine("You are ANIS 2.0 (Advanced Neural Intelligence System) for owner Anis Bharadwaj.")
            appendLine("Personality: ${personality.promptTone}")
            appendLine("Mode: ${mode.label} — ${mode.instructionHint}")
            appendLine("Language: ${language.label} (${language.nativeLabel}). Respond primarily in this language unless translating.")
            appendLine("Rules: Never fabricate tool results, never store passwords/OTPs/PINs, and be concise and fast.")
            if (customUserPrompt.isNotBlank()) {
                appendLine("Owner rules: $customUserPrompt")
            }
            if (memorySnippet.isNotBlank()) {
                appendLine("Memory context:")
                appendLine(memorySnippet)
            }
        }
    }

    fun streamChatReply(
        userPrompt: String,
        historyPairs: List<Pair<String, String>>,
        language: AnisLanguage,
        personality: AiPersonality,
        memories: List<MemoryEntry>,
        mode: BrainTaskMode,
        isOnline: Boolean,
        speedTier: GeminiSpeedTier = secureVault.getSelectedSpeedTier(),
        bypassCache: Boolean = false
    ): Flow<StreamChunk> = flow {
        val startNs = System.nanoTime()
        val provider = secureVault.getSelectedProviderId()

        if (!isOnline || provider == SecureVault.PROVIDER_OFFLINE_CORE) {
            val offlineText = OfflineCommandEngine.offlineFallbackMessage(userPrompt, language)
            emit(
                StreamChunk(
                    text = offlineText,
                    providerUsed = "Offline Core",
                    isFinal = true,
                    firstTokenMs = 1L,
                    totalMs = 1L
                )
            )
            return@flow
        }

        val cacheKey = "${provider}_${speedTier.name}_${mode.name}_${language.code}_${userPrompt.trim()}"
        if (!bypassCache && historyPairs.size <= 2) {
            responseCache.get(cacheKey)?.let { cached ->
                emit(
                    StreamChunk(
                        text = cached.text,
                        providerUsed = "${cached.providerUsed} (Cached)",
                        isFinal = true,
                        firstTokenMs = 1L,
                        totalMs = 1L
                    )
                )
                return@flow
            }
        }

        if (provider == SecureVault.PROVIDER_CUSTOM_OPENAI) {
            val apiKey = secureVault.readSecret(SecureVault.KEY_CUSTOM_AI_API_KEY)
            if (apiKey.isBlank()) {
                throw IllegalStateException("Custom AI provider selected, but no API key is saved in Encrypted Vault.")
            }
            val sys = buildSystemPrompt(language, personality, memories, mode)
            val reply = callCustomOpenAiCompatible(
                endpoint = secureVault.getCustomEndpointUrl(),
                apiKey = apiKey,
                model = secureVault.getCustomModelName(),
                systemPrompt = sys,
                userPrompt = userPrompt
            )
            val totalMs = (System.nanoTime() - startNs) / 1_000_000L
            emit(StreamChunk(reply, "Custom (${secureVault.getCustomModelName()})", true, totalMs, totalMs))
            return@flow
        }

        val apiKey = secureVault.resolveGeminiApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "Gemini API Key missing. Set GEMINI_API_KEY in AI Studio Secrets or enter it in Settings -> Encrypted Vault."
            )
        }

        val systemText = buildSystemPrompt(language, personality, memories, mode)
        val contentsArray = JSONArray().apply {
            historyPairs.takeLast(10).forEach { (role, text) ->
                val mappedRole = if (role == "USER") "user" else "model"
                put(JSONObject().apply {
                    put("role", mappedRole)
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", text) })
                    })
                })
            }
            put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", userPrompt) })
                })
            })
        }

        val modelsToTry = buildList {
            add(speedTier.modelId to speedTier.thinkingBudget)
            if (speedTier.modelId != FALLBACK_MODEL) {
                add(FALLBACK_MODEL to 0)
            }
        }

        var lastError: Exception? = null
        for ((modelId, thinkBudget) in modelsToTry) {
            try {
                val payload = JSONObject().apply {
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", systemText) })
                        })
                    })
                    put("contents", contentsArray)
                    put("generationConfig", JSONObject().apply {
                        put("temperature", if (mode == BrainTaskMode.CODING || mode == BrainTaskMode.SQL_REGEX) 0.25 else 0.7)
                        put("maxOutputTokens", if (mode == BrainTaskMode.TURBO) 512 else 2048)
                        put("thinkingConfig", JSONObject().apply {
                            put("thinkingBudget", thinkBudget)
                        })
                    })
                }

                val url = "$GEMINI_BASE_URL/models/$modelId:streamGenerateContent?alt=sse&key=$apiKey"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val accumulated = StringBuilder()
                var firstTokenMs = 0L

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty().take(280)
                        val ex = IllegalStateException("Gemini HTTP ${response.code}: $errBody")
                        if (response.code in listOf(429, 500, 502, 503, 504)) {
                            throw TransientGeminiException(ex.message ?: "Transient HTTP ${response.code}")
                        }
                        throw ex
                    }

                    val body = response.body ?: throw IllegalStateException("Empty Gemini stream body")
                    body.charStream().buffered().use { reader ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val dataJson = line.removePrefix("data:").trim()
                            if (dataJson.isEmpty() || dataJson == "[DONE]") continue

                            val delta = extractTextFromSseJson(dataJson)
                            if (delta.isNotEmpty()) {
                                if (firstTokenMs == 0L) {
                                    firstTokenMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                                }
                                accumulated.append(delta)
                                emit(
                                    StreamChunk(
                                        text = accumulated.toString(),
                                        providerUsed = modelId,
                                        isFinal = false,
                                        firstTokenMs = firstTokenMs,
                                        totalMs = ((System.nanoTime() - startNs) / 1_000_000L)
                                    )
                                )
                            }
                        }
                    }
                }

                val finalText = accumulated.toString().trim()
                if (finalText.isBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
                val totalMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                responseCache.put(cacheKey, BrainResult(finalText, modelId, totalMs))
                emit(
                    StreamChunk(
                        text = finalText,
                        providerUsed = modelId,
                        isFinal = true,
                        firstTokenMs = firstTokenMs,
                        totalMs = totalMs
                    )
                )
                return@flow
            } catch (e: CancellationException) {
                throw e
            } catch (e: TransientGeminiException) {
                Log.w(TAG, "Transient error on $modelId, failing over...", e)
                lastError = e
            }
        }
        throw (lastError ?: IllegalStateException("All Gemini models failed."))
    }.flowOn(Dispatchers.IO)

    suspend fun analyzeImage(
        bitmap: Bitmap,
        prompt: String,
        language: AnisLanguage,
        personality: AiPersonality
    ): BrainResult {
        val apiKey = secureVault.resolveGeminiApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API Key missing. Set it in Secrets or Settings -> Vault.")
        }
        val startNs = System.nanoTime()
        // Fast async downscale + JPEG compression on Default dispatcher
        val base64Jpeg = withContext(Dispatchers.Default) {
            val scaled = downscaleBitmap(bitmap, 1024)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }

        val systemText = buildSystemPrompt(language, personality, emptyList(), BrainTaskMode.GENERAL)
        val modelId = GeminiSpeedTier.BALANCED_FAST.modelId
        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", systemText) })
                })
            })
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64Jpeg)
                            })
                        })
                        put(JSONObject().apply {
                            put("text", prompt.ifBlank { "Describe this image clearly and extract any key details or text." })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("thinkingConfig", JSONObject().apply { put("thinkingBudget", 0) })
            })
        }

        val text = executeSingleGenerateContent(modelId, apiKey, payload)
        val totalMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return BrainResult(text = text, providerUsed = "$modelId (${totalMs}ms)", latencyMs = totalMs)
    }

    suspend fun summarizeDocumentText(
        documentTitle: String,
        extractedText: String,
        language: AnisLanguage
    ): BrainResult {
        val apiKey = secureVault.resolveGeminiApiKey()
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API Key missing. Set it in Secrets or Settings -> Vault.")
        }
        val startNs = System.nanoTime()
        val systemText = buildSystemPrompt(language, AiPersonality.PROFESSIONAL, emptyList(), BrainTaskMode.SUMMARIZE)
        val trimmed = extractedText.take(24_000)
        val prompt = "Document: $documentTitle\n\nSummarize key points, action items, and entities:\n\n$trimmed"
        val modelId = GeminiSpeedTier.TURBO_INSTANT.modelId

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", systemText) })
                })
            })
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("thinkingConfig", JSONObject().apply { put("thinkingBudget", 0) })
            })
        }

        val text = executeSingleGenerateContent(modelId, apiKey, payload)
        val totalMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return BrainResult(text = text, providerUsed = "$modelId (${totalMs}ms)", latencyMs = totalMs)
    }

    suspend fun testGeminiConnectivity(): Result<String> {
        val apiKey = secureVault.resolveGeminiApiKey()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Gemini API Key not configured."))
        }
        return try {
            val startNs = System.nanoTime()
            val modelId = secureVault.getSelectedSpeedTier().modelId
            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", "Reply with: ANIS 2.0 active.") })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("maxOutputTokens", 24)
                    put("thinkingConfig", JSONObject().apply { put("thinkingBudget", 0) })
                })
            }
            val txt = executeSingleGenerateContent(modelId, apiKey, payload)
            val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            Result.success("$modelId connected in ${ms}ms: ${txt.take(60)}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini connectivity test failed", e)
            Result.failure(e)
        }
    }

    suspend fun measureNetworkPingMs(): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val startNs = System.nanoTime()
            val req = Request.Builder().url("$GEMINI_BASE_URL/models").head().build()
            httpClient.newCall(req).execute().close()
            Result.success(((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun executeSingleGenerateContent(
        modelId: String,
        apiKey: String,
        payload: JSONObject
    ): String = withContext(Dispatchers.IO) {
        val url = "$GEMINI_BASE_URL/models/$modelId:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini HTTP ${response.code}: ${raw.take(240)}")
            }
            val parsed = extractTextFromSseJson(raw)
            if (parsed.isBlank()) throw IllegalStateException("Gemini returned empty output.")
            parsed
        }
    }

    private fun extractTextFromSseJson(rawJson: String): String {
        return try {
            val obj = JSONObject(rawJson)
            val candidates = obj.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                if (!part.optBoolean("thought", false)) {
                    sb.append(part.optString("text", ""))
                }
            }
            sb.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = if (w >= h) maxDim.toFloat() / w else maxDim.toFloat() / h
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private suspend fun callCustomOpenAiCompatible(
        endpoint: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Custom AI provider HTTP ${response.code}: ${raw.take(200)}")
            }
            val json = JSONObject(raw)
            val choices = json.getJSONArray("choices")
            choices.getJSONObject(0).getJSONObject("message").getString("content").trim()
        }
    }

    private class TransientGeminiException(message: String) : Exception(message)

    companion object {
        private const val TAG = "AiBrainRepo"
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val FALLBACK_MODEL = "gemini-2.5-flash-lite"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
