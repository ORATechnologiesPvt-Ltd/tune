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
            return ActionResult("Kisko message bhejna hai?", "Kisko message bhejna hai batao.", ActionStatus.FAILED)
        }
        val number = if (input.any { it.isDigit() }) input.filter { it.isDigit() || it == '+' } else lookupContact(input)
        if (number.isNullOrBlank()) {
            return ActionResult("Mujhe $input ka number nahi mila.", "Contact '$input' nahi mila.", ActionStatus.FAILED)
        }
        val msg = body.ifBlank { "Namaste" }
        val label = if (input == number) number else "$input ($number)"
        val pending = PendingAction(
            title = "Message confirm karo",
            summary = "$label ko message bhejun?",
            details = "Message: \"$msg\"\n\nTune sirf SMS app draft kholega. Bhejna aap confirm karoge.",
            type = "message",
            payload = mapOf("number" to number, "label" to label, "body" to msg)
        )
        return ActionResult(
            spoken = "$label ko message bhejun? Confirm karo.",
            display = "Message draft ready. Confirm before send.",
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
            ActionResult("Message app khol diya. Send aap khud confirm karo.", "SMS draft khol diya.", ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Message app nahi khul paya.", e.message ?: "Failed", ActionStatus.FAILED)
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
