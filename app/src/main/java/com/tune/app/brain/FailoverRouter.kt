package com.tune.app.brain

import com.tune.app.data.ProviderConfig
import com.tune.app.data.SecureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class FailoverRouter(private val store: SecureStore) : AiBrain {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    override suspend fun reply(prompt: String, system: String): BrainResult = withContext(Dispatchers.IO) {
        val providers = store.getProviders().filter { it.enabled && it.apiKey.trim().isNotBlank() }
        if (providers.isEmpty()) {
            return@withContext BrainResult(text = "", error = "No AI provider connected. Open AI Providers and add a free API key.")
        }
        var firstFail: String? = null
        for ((index, p) in providers.withIndex()) {
            val r = callProvider(p, prompt, system)
            if (r.first) {
                return@withContext BrainResult(text = r.second, providerId = p.id, failoverFrom = if (index > 0) firstFail else null)
            } else {
                if (firstFail == null) firstFail = "${p.name}: ${r.second}"
            }
        }
        BrainResult(text = "", error = "All providers failed. Last error: $firstFail")
    }

    suspend fun testProvider(p: ProviderConfig): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        // Real API call (not format check).
        val key = p.apiKey.trim()
        if (key.isBlank()) return@withContext Pair(false, "Paste an API key first.")
        callProvider(p.copy(apiKey = key), "Reply with only: OK", "You are a connection test. Reply with only OK.")
    }

    suspend fun decideAction(prompt: String, screenshotBase64: String?): BrainResult = withContext(Dispatchers.IO) {
        val providers = store.getProviders().filter { it.enabled && it.apiKey.trim().isNotBlank() }
        if (providers.isEmpty()) return@withContext BrainResult(text = "", error = "No AI provider connected. Open AI Providers and add a free API key.")
        var firstFail: String? = null
        for ((index, p) in providers.withIndex()) {
            val r = callVisionOnce(p, prompt, screenshotBase64)
            if (r.first) return@withContext BrainResult(text = r.second, providerId = p.id, failoverFrom = if (index > 0) firstFail else null)
            if (firstFail == null) firstFail = "${p.name}: ${r.second}"
            val lower = r.second.lowercase()
            val shouldTryNext = lower.contains("limit") || lower.contains("429") || lower.contains("503") || lower.contains("unreachable") || lower.contains("timeout") || lower.contains("network") || lower.contains("invalid key")
            if (!shouldTryNext) return@withContext BrainResult(text = "", error = friendly(r.second))
        }
        BrainResult(text = "", error = "All providers failed. Last error: $firstFail")
    }

    private fun callProvider(p: ProviderConfig, prompt: String, system: String): Pair<Boolean, String> {
        val models = modelCandidates(p)
        var last = "Unknown error"
        for (model in models) {
            val (ok, msg) = callOnce(p.copy(model = model), prompt, system)
            if (ok) return Pair(true, msg)
            last = msg
            // if model not found, try next fallback model; if auth/quota/network, don't spin forever
            val lower = msg.lowercase()
            val modelMissing = lower.contains("404") || lower.contains("model") && (lower.contains("not found") || lower.contains("does not exist") || lower.contains("invalid"))
            if (!modelMissing) return Pair(false, friendly(msg))
        }
        return Pair(false, friendly(last))
    }

    private fun modelCandidates(p: ProviderConfig): List<String> = when (p.id) {
        "gemini" -> listOf(p.model, "gemini-2.0-flash", "gemini-1.5-flash").distinct()
        "openrouter" -> listOf(p.model, "google/gemini-2.0-flash-exp:free", "meta-llama/llama-3.2-11b-vision-instruct:free").distinct()
        "mistral" -> listOf(p.model, "pixtral-12b-2409", "pixtral-large-latest").distinct()
        "nvidia" -> listOf(p.model, "meta/llama-3.2-11b-vision-instruct", "microsoft/phi-3.5-vision-instruct").distinct()
        "cloudflare" -> listOf(p.model, "@cf/llava-hf/llava-1.5-7b-hf").distinct()
        else -> listOf(p.model)
    }

    private fun callOnce(p: ProviderConfig, prompt: String, system: String): Pair<Boolean, String> {
        return try {
            val key = p.apiKey.trim()
            val base = p.baseUrl.trim().trimEnd('/').replace("{account_id}", p.accountId.trim().ifBlank { "{account_id}" })
            if (p.id == "cloudflare" && base.contains("{account_id}")) {
                return Pair(false, "Add your Cloudflare Account ID in the Base URL (replace {account_id}).")
            }
            val isGeminiNative = p.id == "gemini" && !base.contains("/openai")
            if (isGeminiNative) return callGeminiNative(p, prompt, system)

            val url = "$base/chat/completions"
            val body = JSONObject().apply {
                put("model", p.model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role", "system"); put("content", system) })
                    put(JSONObject().apply { put("role", "user"); put("content", prompt) })
                })
                put("temperature", 0.2)
                put("max_tokens", 60)
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .addHeader("Content-Type", "application/json")
            if (key.isNotBlank()) reqBuilder.addHeader("Authorization", "Bearer $key")
            val resp = client.newCall(reqBuilder.build()).execute()
            resp.use {
                val raw = it.body?.string().orEmpty()
                if (!it.isSuccessful) return Pair(false, "HTTP ${it.code}: ${short(raw)}")
                val json = JSONObject(raw)
                val text = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Network error")
        }
    }

    private fun callGeminiNative(p: ProviderConfig, prompt: String, system: String): Pair<Boolean, String> {
        return try {
            val key = p.apiKey.trim()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${p.model}:generateContent?key=$key"
            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().apply { put("parts", JSONArray().apply { put(JSONObject().apply { put("text", system) }) }) })
                put("contents", JSONArray().apply { put(JSONObject().apply { put("parts", JSONArray().apply { put(JSONObject().apply { put("text", prompt) }) }) }) })
                put("generationConfig", JSONObject().apply { put("temperature", 0.2); put("maxOutputTokens", 60) })
            }
            val req = Request.Builder().url(url).post(body.toString().toRequestBody("application/json".toMediaType())).addHeader("Content-Type", "application/json").build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return Pair(false, "HTTP ${resp.code}: ${short(raw)}")
                val json = JSONObject(raw)
                val text = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")?.trim().orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) { Pair(false, e.message ?: "Network error") }
    }

    private fun callVisionOnce(p: ProviderConfig, prompt: String, screenshotBase64: String?): Pair<Boolean, String> {
        val key = p.apiKey.trim()
        val base = p.baseUrl.trim().trimEnd('/').replace("{account_id}", p.accountId.trim().ifBlank { "{account_id}" })
        if (p.id == "cloudflare" && base.contains("{account_id}")) return Pair(false, "Add your Cloudflare Account ID in the Base URL (replace {account_id}).")
        return try {
            val isGeminiNative = p.id == "gemini" && !base.contains("/openai")
            if (isGeminiNative) return callGeminiVisionNative(p, prompt, screenshotBase64)
            val url = "$base/chat/completions"
            val contentArr = JSONArray()
            contentArr.put(JSONObject().apply { put("type","text"); put("text", prompt) })
            if (!screenshotBase64.isNullOrBlank()) {
                contentArr.put(JSONObject().apply {
                    put("type","image_url")
                    put("image_url", JSONObject().apply { put("url", "data:image/jpeg;base64,$screenshotBase64") })
                })
            }
            val body = JSONObject().apply {
                put("model", p.model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role","system"); put("content","You are Tune, an Android screen agent. Reply with ONLY one JSON object and no markdown.") })
                    put(JSONObject().apply { put("role","user"); put("content", contentArr) })
                })
                put("temperature", 0.1)
                put("max_tokens", 220)
            }
            val req = Request.Builder().url(url).post(body.toString().toRequestBody("application/json".toMediaType()))
                .addHeader("Content-Type","application/json").addHeader("Authorization","Bearer $key").build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return Pair(false, "HTTP ${resp.code}: ${short(raw)}")
                val text = JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) { Pair(false, e.message ?: "Network error") }
    }

    private fun callGeminiVisionNative(p: ProviderConfig, prompt: String, screenshotBase64: String?): Pair<Boolean, String> {
        return try {
            val key = p.apiKey.trim()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${p.model}:generateContent?key=$key"
            val parts = JSONArray().apply {
                put(JSONObject().apply { put("text", prompt) })
                if (!screenshotBase64.isNullOrBlank()) {
                    put(JSONObject().apply { put("inline_data", JSONObject().apply { put("mime_type","image/jpeg"); put("data", screenshotBase64) }) })
                }
            }
            val body = JSONObject().apply {
                put("contents", JSONArray().apply { put(JSONObject().apply { put("parts", parts) }) })
                put("generationConfig", JSONObject().apply { put("temperature", 0.1); put("maxOutputTokens", 220) })
            }
            val req = Request.Builder().url(url).post(body.toString().toRequestBody("application/json".toMediaType())).addHeader("Content-Type","application/json").build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return Pair(false, "HTTP ${resp.code}: ${short(raw)}")
                val text = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")?.trim().orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) { Pair(false, e.message ?: "Network error") }
    }

    private fun friendly(msg: String): String {
        val l = msg.lowercase()
        return when {
            l.contains("401") || l.contains("403") || l.contains("invalid api key") || l.contains("unauthorized") || l.contains("api key not valid") -> "Invalid key. Check that you copied the full key for the right provider."
            l.contains("429") || l.contains("quota") || l.contains("rate limit") || l.contains("resource_exhausted") -> "Limit reached on this provider. Tune will try the next connected provider automatically."
            l.contains("unable to resolve host") || l.contains("failed to connect") || l.contains("timeout") || l.contains("network") -> "No internet or provider is unreachable. Check your connection and try again."
            l.contains("404") && l.contains("model") -> "That model is not available on this provider. Tune will try a fallback model."
            else -> msg
        }
    }

    private fun short(s: String): String = s.replace('\n', ' ').take(180)
}
