package com.tune.app.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus
import com.tune.app.data.PendingAction

class PaymentAction(private val context: Context) {
    fun prepare(name: String, amount: String, upiId: String = ""): ActionResult {
        val amt = amount.filter { it.isDigit() }
        if (amt.isBlank()) {
            return ActionResult("Kitne rupees bhejne hain?", "Amount clear bolo, jaise 500 rupees.", ActionStatus.FAILED)
        }
        val payee = name.ifBlank { "recipient" }
        val pending = PendingAction(
            title = "Payment confirm karo",
            summary = "$payee ko ₹$amt bhejne ke liye UPI app kholun?",
            details = "Payee: $payee\nAmount: ₹$amt\n\nTune sirf UPI app kholega amount pre-filled ke saath. PIN aap khud daloge. Tune PIN/OTP kabhi nahi padhega.",
            type = "payment",
            payload = mapOf("name" to payee, "amount" to amt, "upiId" to upiId)
        )
        return ActionResult(
            spoken = "$payee ko $amt rupees bhejne ke liye UPI app kholun? Confirm karo.",
            display = "Payment confirmation chahiye. PIN aap khud daloge.",
            status = ActionStatus.NEEDS_CONFIRM,
            pending = pending
        )
    }

    fun execute(name: String, amount: String, upiId: String): ActionResult {
        // Safe UPI intent: if no UPI ID, open UPI chooser without payee. Never auto-send.
        val amt = amount.filter { it.isDigit() }
        return try {
            val uri = if (upiId.isNotBlank()) {
                Uri.parse("upi://pay?pa=${Uri.encode(upiId)}&pn=${Uri.encode(name)}&am=${Uri.encode(amt)}&cu=INR&tn=${Uri.encode("Tune payment")}")
            } else {
                Uri.parse("upi://pay?am=${Uri.encode(amt)}&cu=INR&tn=${Uri.encode("Tune payment")}")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val chooser = Intent.createChooser(intent, "UPI app choose karo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            ActionResult(
                "UPI app khol diya. Amount pre-filled hai, PIN aap khud daalo.",
                "UPI app khul gaya. PIN aap khud daloge — Tune payment complete nahi karega.",
                ActionStatus.SUCCESS
            )
        } catch (e: Exception) {
            // Fallback: open generic UPI apps list by market search? no, just explain.
            ActionResult("UPI app nahi khul paya. GPay/PhonePe/Paytm install hai?", e.message ?: "No UPI app", ActionStatus.FAILED)
        }
    }
}
