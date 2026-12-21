package com.example.lara.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
}

enum class AppTab(val route: String) {
    HOME("home"),
    TASKS("tasks"),
    MEMORY("memory"),
    SKILLS("skills"),
    ROUTINES("routines"),
}

enum class MemoryCategory(val label: String) {
    NAME("Name"),
    HABIT("Habit"),
    ROUTINE("Routine"),
    PREFERENCE("Preference"),
}

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val durationSeconds: Int,
    val remainingSeconds: Int,
    val endAtMillis: Long,
    val isRunning: Boolean,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerAtMillis: Long,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val stepsJson: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val jsCode: String,
    val testInput: String,
    val lastRunOutput: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "skill_backups")
data class SkillBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val snapshotJson: String,
    val reason: String,
    val skillCount: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transcript: String,
    val spokenReply: String,
    val language: String,
    val actionsSummary: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class LaraAction(
    val action: String,
    val target: String = "",
    val parametersJson: String = "{}",
) {
    fun params(): JSONObject = runCatching {
        if (parametersJson.isBlank()) JSONObject() else JSONObject(parametersJson)
    }.getOrElse { JSONObject() }

    fun displayLabel(): String {
        val p = params()
        return when (action) {
            "open_app" -> "Open ${target.replaceFirstChar { it.uppercase() }}"
            "open_url" -> "Open link: $target"
            "search_web" -> "Search: ${p.optString("query", target)}"
            "search_youtube" -> "YouTube: ${p.optString("query", target)}"
            "call" -> "Dial: $target"
            "sms" -> "SMS: $target"
            "whatsapp_message" -> "WhatsApp: $target"
            "set_timer" -> {
                val secs = p.optInt("seconds", 60)
                val label = p.optString("label", "Timer").ifBlank { "Timer" }
                "$label · ${formatDuration(secs)}"
            }
            "set_reminder" -> "Remind: ${p.optString("title", target)}"
            "add_note" -> "Note: ${p.optString("title", target).ifBlank { p.optString("body").take(24) }}"
            "save_memory" -> "Remember: ${p.optString("content", target)}"
            "run_skill" -> "Skill: $target"
            "develop_skill" -> "Build skill: ${p.optString("description", target).take(28)}"
            "run_routine" -> "Routine: $target"
            else -> "Reply"
        }
    }
}

data class LaraInterpretation(
    val heardClearly: Boolean,
    val detectedLanguage: String,
    val spokenReply: String,
    val actions: List<LaraAction>,
)

data class GeneratedSkillSpec(
    val name: String,
    val description: String,
    val jsFunctionBody: String,
    val sampleTestInput: String,
    val expectedSubstring: String,
    val spokenSummary: String,
)

data class RoutineStep(
    val action: String,
    val target: String,
    val parametersJson: String = "{}",
) {
    fun toLaraAction(): LaraAction = LaraAction(action, target, parametersJson)
}

object RoutineCodec {
    fun encode(steps: List<RoutineStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            arr.put(
                JSONObject().apply {
                    put("action", step.action)
                    put("target", step.target)
                    put("parametersJson", step.parametersJson)
                },
            )
        }
        return arr.toString()
    }

    fun decode(json: String): List<RoutineStep> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    RoutineStep(
                        action = obj.optString("action", "open_app"),
                        target = obj.optString("target", ""),
                        parametersJson = obj.optString("parametersJson", "{}"),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

object SkillSnapshotCodec {
    fun encode(skills: List<SkillEntity>): String {
        val arr = JSONArray()
        skills.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("name", s.name)
                    put("description", s.description)
                    put("jsCode", s.jsCode)
                    put("testInput", s.testInput)
                    put("lastRunOutput", s.lastRunOutput)
                    put("isEnabled", s.isEnabled)
                    put("createdAt", s.createdAt)
                },
            )
        }
        return arr.toString()
    }

    fun decode(json: String): List<SkillEntity> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    SkillEntity(
                        name = obj.optString("name", "Skill"),
                        description = obj.optString("description", ""),
                        jsCode = obj.optString("jsCode", "return String(input);"),
                        testInput = obj.optString("testInput", ""),
                        lastRunOutput = obj.optString("lastRunOutput", ""),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

data class LaraSettings(
    val preferredVoiceName: String = "",
    val speechLanguage: String = "auto",
    val wakeWordEnabled: Boolean = false,
    val confirmMode: Boolean = false,
    val autoSpeak: Boolean = true,
)

data class PendingConfirmation(
    val transcript: String,
    val spokenReply: String,
    val language: String,
    val actions: List<LaraAction>,
)

fun formatDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
