package com.example.lara.ai

import android.util.Log
import com.example.lara.data.CommandLogEntity
import com.example.lara.data.GeneratedSkillSpec
import com.example.lara.data.LaraAction
import com.example.lara.data.LaraInterpretation
import com.example.lara.data.MemoryEntity
import com.example.lara.data.RoutineEntity
import com.example.lara.data.SkillEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "LaraAiService"
private const val COMMAND_PRIMARY_TIMEOUT_MS = 12_000L
private const val COMMAND_FALLBACK_TIMEOUT_MS = 20_000L
private const val SKILL_PRIMARY_TIMEOUT_MS = 25_000L
private const val SKILL_FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class LaraAiService {
    private val commandSchema = Schema.obj(
        properties = mapOf(
            "heardClearly" to Schema.boolean(
                description = "False only if the transcript is garbled, cut off, or nonsensical.",
            ),
            "detectedLanguage" to Schema.enumeration(
                values = listOf("en", "te", "hi"),
                description = "Language spoken by the user: en (English), te (Telugu), hi (Hindi).",
            ),
            "spokenReply" to Schema.string(
                description = "Short, direct spoken response in the exact same language as the user.",
            ),
            "actions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "action" to Schema.enumeration(
                            values = listOf(
                                "open_app",
                                "open_url",
                                "search_web",
                                "search_youtube",
                                "call",
                                "sms",
                                "whatsapp_message",
                                "set_timer",
                                "set_reminder",
                                "add_note",
                                "save_memory",
                                "run_skill",
                                "develop_skill",
                                "run_routine",
                                "reply_only",
                            ),
                        ),
                        "target" to Schema.string(
                            description = "App name, URL, phone number, skill name, routine trigger, or search subject.",
                        ),
                        "parametersJson" to Schema.string(
                            description = "Valid compact JSON object string with parameters such as query, message, seconds, label, title, body, triggerOffsetMinutes, category, content, description, input.",
                        ),
                    ),
                ),
                description = "Ordered list of actions to run immediately. Use multiple items for multi-step commands.",
            ),
        ),
    )

    private val skillSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Short descriptive skill name, 2 to 4 words."),
            "description" to Schema.string(description = "One-sentence summary of what the skill does."),
            "jsFunctionBody" to Schema.string(
                description = "Pure JavaScript function body accepting parameter `input` (string) and returning a string result. No DOM, network, storage, eval, Function, or timers.",
            ),
            "sampleTestInput" to Schema.string(description = "Realistic sample input string to verify the skill."),
            "expectedSubstring" to Schema.string(description = "Optional substring expected in the output, or empty string."),
            "spokenSummary" to Schema.string(description = "Short natural confirmation sentence describing the new skill."),
        ),
    )

    private fun commandModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun skillModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = skillSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    // Ultra-fast model first for snappy voice command routing; stronger model as fallback.
    private val primaryCommandModel by lazy {
        commandModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val fallbackCommandModel by lazy {
        commandModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val primarySkillModel by lazy {
        skillModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSkillModel by lazy {
        skillModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
    ): String = runWithFallback(primary, fallback, primaryTimeoutMs, fallbackTimeoutMs) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        buffer.toString()
    }

    suspend fun interpretCommand(
        utterance: String,
        languageHint: String,
        memories: List<MemoryEntity>,
        routines: List<RoutineEntity>,
        skills: List<SkillEntity>,
        recentLogs: List<CommandLogEntity>,
    ): LaraInterpretation {
        val now = SimpleDateFormat("EEE, yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val memoryText = if (memories.isEmpty()) {
            "None saved yet."
        } else {
            memories.joinToString("\n") { "- [${it.category}] ${it.content}" }
        }
        val routineText = if (routines.isEmpty()) {
            "None."
        } else {
            routines.filter { it.isEnabled }.joinToString("\n") { "- \"${it.triggerPhrase}\"" }
        }
        val skillText = if (skills.isEmpty()) {
            "None."
        } else {
            skills.filter { it.isEnabled }.joinToString("\n") { "- ${it.name}: ${it.description}" }
        }
        val historyText = if (recentLogs.isEmpty()) {
            "None."
        } else {
            recentLogs.take(3).reversed().joinToString("\n") {
                "U:${it.transcript} -> L:${it.spokenReply}"
            }
        }

        val prompt = """
            You are Lara, an ultra-fast multilingual voice assistant (EN/TE/HI).
            Reply concisely in the user's exact language. Preserve exact intent. No extra questions.
            If garbled, set heardClearly=false and ask to repeat what you heard.
            Actions: open_app (youtube/whatsapp/instagram/maps/spotify/gmail), open_url, search_web ({query}), search_youtube ({query}), call (number), sms (number,{message}), whatsapp_message (digits,{message}), set_timer ({seconds,label}), set_reminder ({title,triggerOffsetMinutes}), add_note ({title,body}), save_memory ({category:NAME|HABIT|ROUTINE|PREFERENCE,content}), develop_skill ({description}), run_skill (name,{input}), run_routine (trigger), reply_only.
            parametersJson must be a compact JSON object string.

            Time: $now | Lang: $languageHint
            Memory: $memoryText
            Routines: $routineText
            Skills: $skillText
            Recent: $historyText
            Utterance: "$utterance"
        """.trimIndent()

        val rawJson = streamJson(
            primary = primaryCommandModel,
            fallback = fallbackCommandModel,
            prompt = prompt,
            primaryTimeoutMs = COMMAND_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = COMMAND_FALLBACK_TIMEOUT_MS,
        )
        if (rawJson.isBlank()) {
            throw IllegalStateException("Lara received an empty response from Gemini.")
        }

        val json = JSONObject(rawJson)
        val heardClearly = json.optBoolean("heardClearly", true)
        val lang = json.optString("detectedLanguage", "en").ifBlank { "en" }
        val spokenReply = json.optString("spokenReply", "").ifBlank { "Done." }
        val arr = json.optJSONArray("actions")
        val actions = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(
                        LaraAction(
                            action = item.optString("action", "reply_only"),
                            target = item.optString("target", ""),
                            parametersJson = item.optString("parametersJson", "{}").ifBlank { "{}" },
                        ),
                    )
                }
            }
        }
        return LaraInterpretation(
            heardClearly = heardClearly,
            detectedLanguage = lang,
            spokenReply = spokenReply,
            actions = if (actions.isEmpty()) listOf(LaraAction("reply_only")) else actions,
        )
    }

    suspend fun generateSkillCode(description: String): GeneratedSkillSpec {
        val prompt = """
            Write a safe, pure, self-contained JavaScript function body for a personal assistant skill.
            The function receives a single parameter named `input` (string) and must return a readable string result.
            Strict sandbox rules:
            - Do NOT access window, document, fetch, XMLHttpRequest, WebSocket, localStorage, sessionStorage, cookies, setTimeout, setInterval, eval, Function, or imports.
            - Use pure JavaScript logic only (math, dates, string parsing, unit conversion, formatting, JSON helpers, Telugu/Hindi/English text utilities).
            - Return the body only (NOT wrapped in `function(input) { ... }`). Always end with a `return` statement returning a string.
            - Handle invalid or empty `input` gracefully by returning a helpful message string.
            - Provide a realistic `sampleTestInput` that exercises the skill cleanly.

            Skill description: "$description"
        """.trimIndent()

        val rawJson = streamJson(
            primary = primarySkillModel,
            fallback = fallbackSkillModel,
            prompt = prompt,
            primaryTimeoutMs = SKILL_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = SKILL_FALLBACK_TIMEOUT_MS,
        )
        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty skill specification.")
        }
        val json = JSONObject(rawJson)
        return GeneratedSkillSpec(
            name = json.optString("name", "Custom Skill").ifBlank { "Custom Skill" },
            description = json.optString("description", description).ifBlank { description },
            jsFunctionBody = json.optString("jsFunctionBody", "").trim(),
            sampleTestInput = json.optString("sampleTestInput", ""),
            expectedSubstring = json.optString("expectedSubstring", ""),
            spokenSummary = json.optString("spokenSummary", "New skill is ready."),
        )
    }
}
