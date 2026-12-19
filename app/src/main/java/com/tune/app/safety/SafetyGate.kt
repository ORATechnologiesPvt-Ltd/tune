package com.tune.app.safety

import com.tune.app.data.AppSettings
import com.tune.app.data.PendingAction

object SafetyGate {
    fun needsConfirmation(actionType: String, settings: AppSettings): Boolean {
        return when (actionType) {
            "call" -> settings.confirmCalls
            "message" -> settings.confirmMessages
            "payment" -> settings.confirmPayments
            "delete", "system_setting_destructive" -> true
            else -> false
        }
    }

    fun paymentWarning(): String =
        "UPI app khulega amount pre-filled ke saath. PIN aap khud daloge. Tune PIN/OTP kabhi nahi padhega."
}
