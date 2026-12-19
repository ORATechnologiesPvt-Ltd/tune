package com.tune.app.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus
import com.tune.app.data.PendingAction

class MessageAction(private val context: Context) {
    fun prepare(nameOrNumber: String, body: String): ActionResult {
        val input = nameOrNumber.trim()
        if (input.isBlank()) {
            return ActionResult("Who should I message?", "Tell me who to message.", ActionStatus.FAILED)
        }
        val number = if (input.any { it.isDigit() }) input.filter { it.isDigit() || it == '+' } else lookupContact(input)
        if (number.isNullOrBlank()) {
            return ActionResult("I couldn't find a number for $input.", "Contact '$input' was not found.", ActionStatus.FAILED)
        }
        val msg = body.ifBlank { "Hello" }
        val label = if (input == number) number else "$input ($number)"
        val pending = PendingAction(
            title = "Confirm message",
            summary = "Send a message to $label?",
            details = "Message: \"$msg\"\n\nTune will only open the SMS draft. You confirm before sending.",
            type = "message",
            payload = mapOf("number" to number, "label" to label, "body" to msg)
        )
        return ActionResult(
            spoken = "Send message to $label? Please confirm.",
            display = "Message draft ready. Confirm before sending.",
            status = ActionStatus.NEEDS_CONFIRM,
            pending = pending
        )
    }

    fun execute(number: String, body: String): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult("Message app opened. Please confirm send yourself.", "SMS draft opened.", ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Could not open the message app.", e.message ?: "Failed", ActionStatus.FAILED)
        }
    }

    private fun lookupContact(name: String): String? {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(name))
        context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.NUMBER), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }
}
