package com.tune.app.agent

import org.json.JSONObject

data class AgentAction(
    val action: String, // tap,long_press,swipe,type_text,press_back,press_home,open_app,scroll,wait,ask_user,done,fail
    val x: Int? = null,
    val y: Int? = null,
    val x2: Int? = null,
    val y2: Int? = null,
    val text: String? = null,
    val packageName: String? = null,
    val reason: String? = null
) {
    companion object {
        fun fromJson(raw: String): AgentAction {
            val s = extractJson(raw)
            val o = JSONObject(s)
            fun i(k: String): Int? = if (o.has(k) && !o.isNull(k)) o.optInt(k) else null
            return AgentAction(
                action = o.optString("action", "fail").lowercase(),
                x = i("x"), y = i("y"), x2 = i("x2"), y2 = i("y2"),
                text = o.optString("text", null),
                packageName = o.optString("package", o.optString("packageName", null)),
                reason = o.optString("reason", o.optString("message", null))
            )
        }

        private fun extractJson(raw: String): String {
            val t = raw.trim()
            val start = t.indexOf('{')
            val end = t.lastIndexOf('}')
            if (start >= 0 && end > start) return t.substring(start, end + 1)
            return "{\"action\":\"fail\",\"reason\":\"Model did not return JSON.\"}"
        }
    }
}

data class AgentStepLog(
    val step: Int,
    val action: String,
    val detail: String,
    val ok: Boolean
)
