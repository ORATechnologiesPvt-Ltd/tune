package com.tune.app.brain

interface AiBrain {
    suspend fun reply(prompt: String, system: String): BrainResult
}

data class BrainResult(
    val text: String,
    val providerId: String? = null,
    val error: String? = null,
    val failoverFrom: String? = null
)
