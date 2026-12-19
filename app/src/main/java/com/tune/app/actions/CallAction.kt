package com.tune.app.actions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus
import com.tune.app.data.PendingAction

class CallAction(private val context: Context) {
    fun prepare(nameOrNumber: String): ActionResult {
        val input = nameOrNumber.trim()
        if (input.isBlank()) {
            return ActionResult("Who should I call?", "Tell me the name or number to call.", ActionStatus.FAILED)
        }
        val number = if (input.any { it.isDigit() }) input.filter { it.isDigit() || it == '+' } else lookupContact(input)
        if (number.isNullOrBlank()) {
            return ActionResult("I couldn't find a number for $input.", "Contact '$input' was not found. Say the name clearly or give the number.", ActionStatus.FAILED)
        }
        val label = if (input == number) number else "$input ($number)"
        val pending = PendingAction(
            title = "Confirm call",
            summary = "Call $label?",
            details = "Tune will open the dialer/call screen. The call happens only after you confirm.",
            type = "call",
            payload = mapOf("number" to number, "label" to label)
        )
        return ActionResult(
            spoken = "Call $label? Please confirm.",
            display = "Call confirmation needed.",
            status = ActionStatus.NEEDS_CONFIRM,
            pending = pending
        )
    }

    fun execute(number: String): ActionResult {
        return try {
            val uri = Uri.parse("tel:$number")
            val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val intent = if (hasPermission) Intent(Intent.ACTION_CALL, uri) else Intent(Intent.ACTION_DIAL, uri)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            val msg = if (hasPermission) "Placing the call." else "Dialer opened. Tap call to place it."
            ActionResult(msg, msg, ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Could not place the call.", e.message ?: "Failed", ActionStatus.FAILED)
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
