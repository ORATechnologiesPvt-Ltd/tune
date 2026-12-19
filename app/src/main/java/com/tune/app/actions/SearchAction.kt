package com.tune.app.actions

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus

class SearchAction(private val context: Context) {
    fun youtube(query: String): ActionResult {
        val q = query.ifBlank { "trending" }
        return try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra(SearchManager.QUERY, q)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            ActionResult("Playing $q on YouTube", "YouTube par \"$q\" chala raha hoon.", ActionStatus.SUCCESS)
        } catch (_: Exception) {
            try {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(web)
                ActionResult("Opening YouTube search", "YouTube browser me khol raha hoon: $q", ActionStatus.SUCCESS)
            } catch (e: Exception) {
                ActionResult("YouTube nahi khul paya.", e.message ?: "Failed", ActionStatus.FAILED)
            }
        }
    }

    fun google(query: String): ActionResult {
        val q = query.ifBlank { return ActionResult("Kya search karoon?", "Search query missing.", ActionStatus.FAILED) }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult("Searching for $q", "Google par \"$q\" search kar raha hoon.", ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Search nahi khul paya.", e.message ?: "Failed", ActionStatus.FAILED)
        }
    }
}
