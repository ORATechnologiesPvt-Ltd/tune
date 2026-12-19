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
        val providers = store.getProviders().filter { it.enabled && (it.apiKey.isNotBlank() || it.id == "ollama_local") }
        if (providers.isEmpty()) {
            return@withContext BrainResult(
                text = "",
                error = "Koi AI provider enabled nahi hai. Settings → AI Providers me key add karo."
            )
        }
        var firstFail: String? = null
        for ((index, p) in providers.withIndex()) {
            val r = callProvider(p, prompt, system)
            if (r.first) {
                return@withContext BrainResult(
                    text = r.second,
                    providerId = p.id,
                    failoverFrom = if (index > 0) firstFail else null
                )
            } else {
                if (firstFail == null) firstFail = "${p.name}: ${r.second}"
                // continue to next
            }
        }
        BrainResult(text = "", error = "Sab providers fail ho gaye. Last: $firstFail")
    }

    suspend fun testProvider(p: ProviderConfig): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        callProvider(p, "Reply with only: OK", "You are a test assistant.")
    }

    private fun callProvider(p: ProviderConfig, prompt: String, system: String): Pair<Boolean, String> {
        return try {
            val base = p.baseUrl.trimEnd('/')
            val isGeminiNative = p.id == "gemini" && !base.contains("/openai")
            if (isGeminiNative) return callGeminiNative(p, prompt, system)
            val url = "$base/chat/completions"
            val body = JSONObject().apply {
                put("model", p.model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role", "system"); put("content", system) })
                    put(JSONObject().apply { put("role", "user"); put("content", prompt) })
                })
                put("temperature", 0.3)
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .addHeader("Content-Type", "application/json")
            if (p.apiKey.isNotBlank()) reqBuilder.addHeader("Authorization", "Bearer ${p.apiKey}")
            val resp = client.newCall(reqBuilder.build()).execute()
            resp.use {
                val raw = it.body?.string().orEmpty()
                if (!it.isSuccessful) {
                    return Pair(false, "HTTP ${it.code}: ${short(raw)}")
                }
                val json = JSONObject(raw)
                val text = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Network error")
        }
    }

    private fun callGeminiNative(p: ProviderConfig, prompt: String, system: String): Pair<Boolean, String> {
        return try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${p.model}:generateContent?key=${p.apiKey}"
            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply { put(JSONObject().apply { put("text", system) }) })
                })
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply { put(JSONObject().apply { put("text", prompt) }) })
                    })
                })
            }
            val req = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .addHeader("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return Pair(false, "HTTP ${resp.code}: ${short(raw)}")
                val json = JSONObject(raw)
                val text = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    .orEmpty()
                if (text.isBlank()) Pair(false, "Empty response") else Pair(true, text)
            }
        } catch (e: Exception) {
            Pair(false, e.message ?: "Network error")
        }
    }

    private fun short(s: String): String = s.replace('\n', ' ').take(160)
}
