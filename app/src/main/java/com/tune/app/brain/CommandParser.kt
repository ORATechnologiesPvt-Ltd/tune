package com.tune.app.brain

import java.util.Locale

data class ParsedCommand(
    val intent: String,
    val slots: Map<String, String> = emptyMap(),
    val confidence: Float = 0.8f,
    val raw: String = ""
)

class CommandParser {
    fun parse(input: String): ParsedCommand {
        val raw = input.trim()
        val t = raw.lowercase(Locale.getDefault())
            .replace("please ", "")
            .replace("karo ", "karo")
            .replace("kar do", "kardo")
            .trim()

        // payment / send money
        if ((t.contains("bhej") || t.contains("send") || t.contains("transfer")) && (t.contains("rupee") || t.contains("rs") || t.contains("₹") || t.contains("paise") || t.contains("upi"))) {
            val amount = Regex("""(\d{1,7})""").find(t)?.groupValues?.get(1) ?: ""
            val name = extractName(t, listOf("ko", "to"))
            return ParsedCommand("payment", mapOf("amount" to amount, "name" to name), 0.9f, raw)
        }

        // call
        if (t.startsWith("call ") || t.contains(" ko call") || t.contains("call karo") || t.contains("phone karo") || t.contains("dial ")) {
            val name = extractName(t, listOf("call", "ko call", "ko phone"))
            return ParsedCommand("call", mapOf("name" to name), 0.92f, raw)
        }

        // message
        if (t.contains("message") || t.contains("sms") || t.contains("msg bhej") || t.contains("ko likho")) {
            val name = extractName(t, listOf("ko message", "ko sms", "ko msg", "ko likho", "message"))
            return ParsedCommand("message", mapOf("name" to name, "body" to ""), 0.85f, raw)
        }

        // whatsapp
        if (t.contains("whatsapp")) {
            val name = extractName(t, listOf("whatsapp par", "whatsapp pe", "ko whatsapp"))
            return ParsedCommand("open_whatsapp", mapOf("name" to name), 0.95f, raw)
        }

        // youtube / play song
        if (t.contains("youtube") || t.startsWith("play ") || t.contains("song") || t.contains("gaana") || t.contains("gana")) {
            val q = t.replace("youtube par", "").replace("youtube pe", "")
                .replace("youtube", "").replace("play", "")
                .replace("chalao", "").replace("lagao", "")
                .replace("song", "").replace("gaana", "").replace("gana", "").trim()
            return ParsedCommand("youtube", mapOf("query" to q.ifBlank { raw }), 0.9f, raw)
        }

        // alarm
        if (t.contains("alarm")) {
            val time = extractTime(t)
            return ParsedCommand("alarm", mapOf("time_text" to t, "hour" to (time?.first?.toString() ?: ""), "minute" to (time?.second?.toString() ?: "")), 0.9f, raw)
        }

        // wifi
        if (t.contains("wifi") || t.contains("wi-fi")) {
            val on = t.contains("on") || t.contains("chalu") || t.contains("start") || t.contains("enable")
            val off = t.contains("off") || t.contains("band") || t.contains("stop") || t.contains("disable")
            return ParsedCommand("wifi", mapOf("state" to when { on -> "on"; off -> "off"; else -> "toggle" }), 0.95f, raw)
        }

        // bluetooth
        if (t.contains("bluetooth")) {
            val on = t.contains("on") || t.contains("chalu") || t.contains("enable")
            val off = t.contains("off") || t.contains("band") || t.contains("disable")
            return ParsedCommand("bluetooth", mapOf("state" to when { on -> "on"; off -> "off"; else -> "toggle" }), 0.95f, raw)
        }

        // flashlight
        if (t.contains("flash") || t.contains("torch") || t.contains("light on") || t.contains("batti")) {
            val on = t.contains("on") || t.contains("chalu") || t.contains("jalao")
            val off = t.contains("off") || t.contains("band") || t.contains("bujao") || t.contains("bujhao")
            return ParsedCommand("flashlight", mapOf("state" to when { on -> "on"; off -> "off"; else -> "toggle" }), 0.9f, raw)
        }

        // screenshot
        if (t.contains("screenshot") || t.contains("screen shot")) {
            return ParsedCommand("screenshot", emptyMap(), 0.9f, raw)
        }

        // battery
        if (t.contains("battery") || t.contains("charge kitna") || t.contains("kitni hai battery")) {
            return ParsedCommand("battery", emptyMap(), 0.95f, raw)
        }

        // time
        if (t.contains("time kya") || t.contains("samay") || t.contains("kya time") || t == "time") {
            return ParsedCommand("time", emptyMap(), 0.95f, raw)
        }

        // search
        if (t.contains("search") || t.contains("google par") || t.contains("google pe") || t.contains("dhoondo")) {
            val q = t.replace("google par", "").replace("google pe", "").replace("search", "").replace("dhoondo", "").replace("karo", "").trim()
            return ParsedCommand("search", mapOf("query" to q.ifBlank { raw }), 0.9f, raw)
        }

        // open app
        if (t.startsWith("open ") || t.contains("kholo") || t.contains("khol do")) {
            val app = t.replace("open", "").replace("kholo", "").replace("khol do", "").replace("app", "").trim()
            return ParsedCommand("open_app", mapOf("app" to app), 0.8f, raw)
        }

        return ParsedCommand("unknown", mapOf("text" to raw), 0.2f, raw)
    }

    private fun extractName(t: String, markers: List<String>): String {
        var s = t
        for (m in markers) {
            val idx = s.indexOf(m)
            if (idx > 0) { s = s.substring(0, idx); break }
            if (idx == 0) { s = s.substring(m.length); }
        }
        return s.replace("ko", " ").replace("please", " ")
            .replace("call", " ").replace("message", " ").replace("bhejo", " ")
            .replace("kardo", " ").replace("karo", " ")
            .trim().split(" ").filter { it.length > 1 && it !in listOf("ek","do","se","ka","ki","ke","hai") }.take(3).joinToString(" ").trim()
    }

    private fun extractTime(t: String): Pair<Int, Int>? {
        val m = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm|baje|subah|shaam|sham|raat)?""").find(t) ?: return null
        var hour = m.groupValues[1].toIntOrNull() ?: return null
        val minute = m.groupValues[2].toIntOrNull() ?: 0
        val ampm = m.groupValues.getOrNull(3)?.lowercase() ?: ""
        val hasPm = ampm.contains("pm") || ampm.contains("shaam") || ampm.contains("sham") || ampm.contains("raat")
        val hasAm = ampm.contains("am") || ampm.contains("subah")
        if (hasPm && hour < 12) hour += 12
        if (hasAm && hour == 12) hour = 0
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }
}
