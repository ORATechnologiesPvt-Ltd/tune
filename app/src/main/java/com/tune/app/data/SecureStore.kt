package com.tune.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

class SecureStore(context: Context) {
    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "tune_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Throwable) {
        // Fallback: keep app usable even if Keystore/encrypted prefs fail on device.
        context.getSharedPreferences("tune_secure_prefs_fallback", Context.MODE_PRIVATE)
    }

    fun getProviders(): List<ProviderConfig> {
        val raw = prefs.getString("providers", null) ?: return ProviderCatalog.defaults()
        return try {
            val arr = JSONArray(raw)
            val defaults = ProviderCatalog.defaults().associateBy { it.id }
            val saved = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val def = defaults[id]
                ProviderConfig(
                    id = id,
                    name = o.optString("name", def?.name ?: id),
                    baseUrl = o.optString("baseUrl", def?.baseUrl ?: ""),
                    model = o.optString("model", def?.model ?: ""),
                    enabled = o.optBoolean("enabled", false),
                    apiKey = o.optString("apiKey", ""),
                    freeLimit = o.optString("freeLimit", def?.freeLimit ?: ""),
                    keyUrl = o.optString("keyUrl", def?.keyUrl ?: ""),
                    guideSteps = def?.guideSteps ?: emptyList(),
                    note = o.optString("note", def?.note ?: ""),
                    accountId = o.optString("accountId", "")
                )
            }
            val savedIds = saved.map { it.id }.toSet()
            val missing = ProviderCatalog.defaults().filter { it.id !in savedIds }
            val filtered = saved.filter { it.id in defaults.keys }
            filtered + missing
        } catch (_: Exception) {
            ProviderCatalog.defaults()
        }
    }

    fun saveProviders(list: List<ProviderConfig>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("baseUrl", p.baseUrl)
                put("model", p.model)
                put("enabled", p.enabled)
                put("apiKey", p.apiKey)
                put("freeLimit", p.freeLimit)
                put("keyUrl", p.keyUrl)
                put("note", p.note)
                put("accountId", p.accountId)
            })
        }
        prefs.edit().putString("providers", arr.toString()).apply()
    }

    fun updateProvider(updated: ProviderConfig) {
        val list = getProviders().map { if (it.id == updated.id) updated else it }
        saveProviders(list)
    }
}
