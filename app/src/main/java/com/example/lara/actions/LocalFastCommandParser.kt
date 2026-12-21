package com.example.lara.actions

import com.example.lara.data.LaraAction
import com.example.lara.data.LaraInterpretation
import com.example.lara.data.formatDuration
import org.json.JSONObject
import java.util.Locale

/**
 * Zero-latency local parser for unambiguous, common commands.
 * Complex, conversational, multilingual, memory, or skill queries fall through to Gemini.
 */
object LocalFastCommandParser {

    private val APP_ALIASES = mapOf(
        "youtube" to "youtube",
        "yt" to "youtube",
        "whatsapp" to "whatsapp",
        "instagram" to "instagram",
        "insta" to "instagram",
        "maps" to "maps",
        "google maps" to "maps",
        "spotify" to "spotify",
        "gmail" to "gmail",
        "mail" to "gmail",
    )

    private val YT_OPEN_SEARCH_REGEX = Regex(
        """^(?:open\s+youtube\s+(?:and\s+)?search(?:\s+for)?|search\s+youtube\s+for|youtube\s+search)\s+(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val OPEN_APP_REGEX = Regex(
        """^(?:open|launch|start)\s+(youtube|yt|whatsapp|instagram|insta|google maps|maps|spotify|gmail|mail)$""",
        RegexOption.IGNORE_CASE,
    )

    private val GOOGLE_SEARCH_REGEX = Regex(
        """^(?:google|search(?:\s+google)?(?:\s+for)?)\s+(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val TIMER_REGEX = Regex(
        """^(?:set\s+(?:a\s+)?)?(?:(\d+)\s*(hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\s*timer|timer\s+(?:for\s+)?(\d+)\s*(hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s))$""",
        RegexOption.IGNORE_CASE,
    )

    private val CALL_REGEX = Regex(
        """^(?:call|dial)\s+([+\d][\d\s\-]{5,})$""",
        RegexOption.IGNORE_CASE,
    )

    private val NOTE_REGEX = Regex(
        """^(?:take\s+(?:a\s+)?note|add\s+(?:a\s+)?note|note)\s*[:\-]\s*(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    fun tryParse(rawInput: String): LaraInterpretation? {
        val text = rawInput.trim().trimEnd('.', '!')
        if (text.isEmpty()) return null

        // Multi-step YouTube search (e.g. "Open YouTube and search Telugu comedy")
        YT_OPEN_SEARCH_REGEX.matchEntire(text)?.let { match ->
            val query = match.groupValues[1].trim()
            if (query.isNotEmpty()) {
                val params = JSONObject().put("query", query).toString()
                return LaraInterpretation(
                    heardClearly = true,
                    detectedLanguage = "en",
                    spokenReply = "Searching YouTube for $query.",
                    actions = listOf(LaraAction("search_youtube", "youtube", params)),
                )
            }
        }

        // Direct app launch
        OPEN_APP_REGEX.matchEntire(text)?.let { match ->
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val appTarget = APP_ALIASES[key] ?: return@let
            val label = appTarget.replaceFirstChar { it.uppercase() }
            return LaraInterpretation(
                heardClearly = true,
                detectedLanguage = "en",
                spokenReply = "Opening $label.",
                actions = listOf(LaraAction("open_app", appTarget)),
            )
        }

        // Direct Google search
        GOOGLE_SEARCH_REGEX.matchEntire(text)?.let { match ->
            val query = match.groupValues[1].trim()
            if (query.isNotEmpty() && !query.contains("youtube", ignoreCase = true)) {
                val params = JSONObject().put("query", query).toString()
                return LaraInterpretation(
                    heardClearly = true,
                    detectedLanguage = "en",
                    spokenReply = "Searching for $query.",
                    actions = listOf(LaraAction("search_web", "google", params)),
                )
            }
        }

        // Instant timer
        TIMER_REGEX.matchEntire(text)?.let { match ->
            val amountStr = match.groupValues[1].ifBlank { match.groupValues[3] }
            val unitStr = match.groupValues[2].ifBlank { match.groupValues[4] }.lowercase(Locale.ROOT)
            val amount = amountStr.toIntOrNull() ?: return@let
            val seconds = when {
                unitStr.startsWith("h") -> amount * 3600
                unitStr.startsWith("m") -> amount * 60
                else -> amount
            }.coerceIn(1, 86_400)
            val params = JSONObject().put("seconds", seconds).put("label", "Timer").toString()
            return LaraInterpretation(
                heardClearly = true,
                detectedLanguage = "en",
                spokenReply = "Timer set for ${formatDuration(seconds)}.",
                actions = listOf(LaraAction("set_timer", "Timer", params)),
            )
        }

        // Instant phone dialer
        CALL_REGEX.matchEntire(text)?.let { match ->
            val number = match.groupValues[1].trim()
            return LaraInterpretation(
                heardClearly = true,
                detectedLanguage = "en",
                spokenReply = "Dialing $number.",
                actions = listOf(LaraAction("call", number)),
            )
        }

        // Instant quick note
        NOTE_REGEX.matchEntire(text)?.let { match ->
            val body = match.groupValues[1].trim()
            if (body.isNotEmpty()) {
                val title = body.split(" ").take(4).joinToString(" ")
                val params = JSONObject().put("title", title).put("body", body).toString()
                return LaraInterpretation(
                    heardClearly = true,
                    detectedLanguage = "en",
                    spokenReply = "Note saved.",
                    actions = listOf(LaraAction("add_note", title, params)),
                )
            }
        }

        return null
    }
}
