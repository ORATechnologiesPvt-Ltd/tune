package com.tune.app.data

import java.util.UUID

enum class OrbState { IDLE, LISTENING, THINKING, WORKING, DONE, ERROR }

enum class ActionStatus { SUCCESS, FAILED, NEEDS_CONFIRM, CANCELLED, INFO }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // user | assistant | system
    val text: String,
    val timeMs: Long = System.currentTimeMillis(),
    val status: ActionStatus = ActionStatus.INFO,
    val canUndo: Boolean = false
)

data class PendingAction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val details: String,
    val confirmLabel: String = "Confirm",
    val cancelLabel: String = "Cancel",
    val type: String,
    val payload: Map<String, String> = emptyMap()
)

data class ActionResult(
    val spoken: String,
    val display: String,
    val status: ActionStatus = ActionStatus.SUCCESS,
    val pending: PendingAction? = null,
    val openedApp: String? = null
)

data class ProviderConfig(
    val id: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val enabled: Boolean = false,
    val apiKey: String = "",
    val freeLimit: String = "",
    val keyUrl: String = "",
    val guideSteps: List<String> = emptyList(),
    val note: String = "",
    val accountId: String = "" // Cloudflare
)

data class AppSettings(
    val language: String = "en", // UI is English only; voice understands hi/hinglish/en
    val ttsSpeed: Float = 1.0f,
    val floatingPadEnabled: Boolean = true,
    val autoListenAfterWake: Boolean = true,
    val confirmCalls: Boolean = true,
    val confirmMessages: Boolean = true,
    val confirmPayments: Boolean = true,
    val avatarId: String = "cat"
)

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long = System.currentTimeMillis(),
    val command: String,
    val action: String,
    val result: String,
    val status: ActionStatus
)

enum class AvatarId(val id: String, val label: String, val emoji: String) {
    CAT("cat", "Cat", "😺"),
    ROBOT("robot", "Robot", "🤖"),
    DOG("dog", "Dog", "🐶"),
    PANDA("panda", "Panda", "🐼"),
    OWL("owl", "Owl", "🦉"),
    FOX("fox", "Fox", "🦊"),
    ASTRONAUT("astronaut", "Astronaut", "🧑‍🚀"),
    ORB("orb", "Orb", "🔮");

    companion object {
        fun fromId(id: String): AvatarId = entries.firstOrNull { it.id == id } ?: CAT
    }
}
