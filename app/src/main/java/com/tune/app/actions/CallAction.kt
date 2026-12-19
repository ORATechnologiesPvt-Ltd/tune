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
            return ActionResult("Kisko call karoon?", "Kisko call karna hai naam ya number batao.", ActionStatus.FAILED)
        }
        val number = if (input.any { it.isDigit() }) input.filter { it.isDigit() || it == '+' } else lookupContact(input)
        if (number.isNullOrBlank()) {
            return ActionResult("Mujhe $input ka number nahi mila.", "Contact '$input' nahi mila. Naam clear bolo ya number bolo.", ActionStatus.FAILED)
        }
        val label = if (input == number) number else "$input ($number)"
        val pending = PendingAction(
            title = "Call confirm karo",
            summary = "$label ko call karun?",
            details = "Tune dialer kholega. Call tabhi lagegi jab aap confirm karoge.",
            type = "call",
            payload = mapOf("number" to number, "label" to label)
        )
        return ActionResult(
            spoken = "$label ko call karun? Confirm karo.",
            display = "Call confirmation chahiye.",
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
            val msg = if (hasPermission) "Call laga raha hoon." else "Dialer khol diya. Call button aap dabao."
            ActionResult(msg, msg, ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Call nahi ho paya.", e.message ?: "Failed", ActionStatus.FAILED)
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
