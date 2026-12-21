package com.example.lara.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lara.actions.LocalFastCommandParser
import com.example.lara.actions.PhoneActionExecutor
import com.example.lara.ai.LaraAiService
import com.example.lara.data.AppTab
import com.example.lara.data.CommandLogEntity
import com.example.lara.data.LaraAction
import com.example.lara.data.LaraDatabase
import com.example.lara.data.LaraRepository
import com.example.lara.data.LaraSettings
import com.example.lara.data.LaraSettingsStore
import com.example.lara.data.MemoryEntity
import com.example.lara.data.NoteEntity
import com.example.lara.data.OrbState
import com.example.lara.data.PendingConfirmation
import com.example.lara.data.ReminderEntity
import com.example.lara.data.RoutineCodec
import com.example.lara.data.RoutineEntity
import com.example.lara.data.RoutineStep
import com.example.lara.data.SkillBackupEntity
import com.example.lara.data.SkillEntity
import com.example.lara.data.TimerEntity
import com.example.lara.notifications.LaraNotificationHelper
import com.example.lara.sandbox.SkillSandbox
import com.example.lara.voice.VoiceEngine
import com.example.lara.voice.VoiceOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "LaraViewModel"

data class LaraUiState(
    val orbState: OrbState = OrbState.IDLE,
    val selectedTab: AppTab = AppTab.HOME,
    val showSettings: Boolean = false,
    val liveTranscript: String = "",
    val lastReply: String = "Tap the orb and tell me what you need.",
    val lastLanguage: String = "en",
    val lastActionLabels: List<String> = emptyList(),
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val isSkillBuilding: Boolean = false,
    val lastSkillRunBanner: String? = null,
    val pendingConfirmation: PendingConfirmation? = null,
)

class LaraViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = LaraDatabase.getInstance(appContext)
    private val repository = LaraRepository(db)
    private val settingsStore = LaraSettingsStore(appContext)
    private val aiService = LaraAiService()
    private val actionExecutor = PhoneActionExecutor(appContext)
    private val skillSandbox = SkillSandbox(appContext)

    private val _uiState = MutableStateFlow(LaraUiState())
    val uiState: StateFlow<LaraUiState> = _uiState.asStateFlow()

    val settings: StateFlow<LaraSettings> = settingsStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LaraSettings(),
    )

    val memories: StateFlow<List<MemoryEntity>> = repository.memories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val notes: StateFlow<List<NoteEntity>> = repository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val timers: StateFlow<List<TimerEntity>> = repository.timers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val routines: StateFlow<List<RoutineEntity>> = repository.routines.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val skills: StateFlow<List<SkillEntity>> = repository.skills.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val latestSkillBackup: StateFlow<SkillBackupEntity?> = repository.latestSkillBackup.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val recentLogs: StateFlow<List<CommandLogEntity>> = repository.recentLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val voiceEngine = VoiceEngine(
        context = appContext,
        onPartialTranscript = { partial ->
            _uiState.update { it.copy(liveTranscript = partial, errorMessage = null) }
        },
        onFinalTranscript = { transcript, fromWake ->
            handleVoiceTranscript(transcript, fromWake)
        },
        onSpeechError = { message ->
            _uiState.update { state ->
                state.copy(
                    orbState = if (state.orbState == OrbState.LISTENING) OrbState.IDLE else state.orbState,
                    errorMessage = message,
                )
            }
        },
        onListeningChanged = { listening ->
            _uiState.update { state ->
                when {
                    listening -> state.copy(orbState = OrbState.LISTENING)
                    state.orbState == OrbState.LISTENING -> state.copy(orbState = OrbState.IDLE)
                    else -> state
                }
            }
        },
        onSpeakingChanged = { speaking ->
            _uiState.update { state ->
                when {
                    speaking -> state.copy(orbState = OrbState.SPEAKING)
                    state.orbState == OrbState.SPEAKING -> state.copy(orbState = OrbState.IDLE)
                    else -> state
                }
            }
        },
    )

    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val availableVoices: StateFlow<List<VoiceOption>> = voiceEngine.availableVoices

    init {
        LaraNotificationHelper.ensureChannel(appContext)
        viewModelScope.launch {
            repository.seedStarterRoutinesIfEmpty()
        }
        viewModelScope.launch {
            settings.collect { current ->
                voiceEngine.updateConfig(
                    languageSetting = current.speechLanguage,
                    voiceName = current.preferredVoiceName,
                    wakeEnabled = current.wakeWordEnabled,
                )
            }
        }
        startTimerTicker()
    }

    private fun startTimerTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                val running = runCatching { repository.getRunningTimersOnce() }.getOrDefault(emptyList())
                for (timer in running) {
                    val leftSecs = ((timer.endAtMillis - now) / 1000L).toInt().coerceAtLeast(0)
                    if (leftSecs <= 0) {
                        repository.updateTimer(
                            timer.copy(
                                remainingSeconds = 0,
                                isRunning = false,
                                isCompleted = true,
                            ),
                        )
                        LaraNotificationHelper.showNotification(
                            appContext,
                            10_000 + timer.id.toInt(),
                            "Timer done",
                            "${timer.label} has finished.",
                        )
                        speakIfEnabled("${timer.label} timer is done.", _uiState.value.lastLanguage)
                        _uiState.update { it.copy(statusBanner = "${timer.label} timer completed") }
                    } else if (leftSecs != timer.remainingSeconds) {
                        repository.updateTimer(timer.copy(remainingSeconds = leftSecs))
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab, showSettings = false) }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null, lastSkillRunBanner = null) }
    }

    fun onOrbTapped() {
        when (_uiState.value.orbState) {
            OrbState.LISTENING -> voiceEngine.stopListening()
            OrbState.SPEAKING -> voiceEngine.stopSpeaking()
            OrbState.THINKING -> Unit
            OrbState.IDLE -> {
                _uiState.update {
                    it.copy(
                        liveTranscript = "",
                        errorMessage = null,
                        statusBanner = null,
                        pendingConfirmation = null,
                    )
                }
                voiceEngine.startPushToTalk()
            }
        }
    }

    private fun handleVoiceTranscript(rawTranscript: String, fromWake: Boolean) {
        if (fromWake) {
            val command = voiceEngine.stripWakeWord(rawTranscript) ?: return
            if (command.isBlank()) {
                _uiState.update { it.copy(liveTranscript = rawTranscript, lastReply = "Yes, I'm listening.") }
                speakIfEnabled("Yes, I'm listening.", "en")
                return
            }
            submitCommand(command)
        } else {
            val stripped = voiceEngine.stripWakeWord(rawTranscript)
            val cleaned = if (!stripped.isNullOrBlank()) stripped else rawTranscript
            submitCommand(cleaned)
        }
    }

    fun submitCommand(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        _uiState.update {
            it.copy(
                liveTranscript = text,
                orbState = OrbState.THINKING,
                errorMessage = null,
                statusBanner = null,
                pendingConfirmation = null,
            )
        }

        viewModelScope.launch {
            // Fast path: direct routine phrase match
            val matchedRoutine = repository.getRoutinesOnce().firstOrNull { routine ->
                routine.isEnabled && text.equals(routine.triggerPhrase.trim(), ignoreCase = true)
            }
            if (matchedRoutine != null) {
                val steps = RoutineCodec.decode(matchedRoutine.stepsJson).map { it.toLaraAction() }
                val reply = "Running routine: ${matchedRoutine.triggerPhrase}."
                if (settings.value.confirmMode && steps.any { isExternalAction(it.action) }) {
                    _uiState.update {
                        it.copy(
                            orbState = OrbState.IDLE,
                            lastReply = reply,
                            pendingConfirmation = PendingConfirmation(text, reply, "en", steps),
                        )
                    }
                    speakIfEnabled(reply, "en")
                } else {
                    executeActionsAndFinish(text, reply, "en", steps)
                }
                return@launch
            }

            // Fast path: "develop this skill: <description>"
            val lower = text.lowercase(Locale.ROOT)
            val developPrefix = listOf("develop this skill:", "develop skill:", "create skill:").firstOrNull {
                lower.startsWith(it)
            }
            if (developPrefix != null) {
                val desc = text.substring(developPrefix.length).trim()
                if (desc.isNotBlank()) {
                    developSkillInternal(desc, sourceTranscript = text)
                    return@launch
                }
            }

            // Fast path: instant local command parser (0ms network wait)
            val localMatch = LocalFastCommandParser.tryParse(text)
            if (localMatch != null) {
                val hasExternal = localMatch.actions.any { isExternalAction(it.action) }
                if (settings.value.confirmMode && hasExternal) {
                    _uiState.update {
                        it.copy(
                            orbState = OrbState.IDLE,
                            lastReply = localMatch.spokenReply,
                            lastLanguage = localMatch.detectedLanguage,
                            pendingConfirmation = PendingConfirmation(
                                transcript = text,
                                spokenReply = localMatch.spokenReply,
                                language = localMatch.detectedLanguage,
                                actions = localMatch.actions,
                            ),
                        )
                    }
                    speakIfEnabled(localMatch.spokenReply, localMatch.detectedLanguage)
                } else {
                    executeActionsAndFinish(
                        transcript = text,
                        spokenReply = localMatch.spokenReply,
                        language = localMatch.detectedLanguage,
                        actions = localMatch.actions,
                    )
                }
                return@launch
            }

            try {
                val interpretation = aiService.interpretCommand(
                    utterance = text,
                    languageHint = settings.value.speechLanguage,
                    memories = repository.getMemoriesOnce(),
                    routines = repository.getRoutinesOnce(),
                    skills = repository.getSkillsOnce(),
                    recentLogs = repository.getRecentLogsOnce(),
                )

                if (!interpretation.heardClearly) {
                    val reply = interpretation.spokenReply.ifBlank {
                        "I heard \"$text\". Could you repeat that?"
                    }
                    _uiState.update {
                        it.copy(
                            orbState = OrbState.IDLE,
                            lastReply = reply,
                            lastLanguage = interpretation.detectedLanguage,
                            lastActionLabels = emptyList(),
                        )
                    }
                    speakIfEnabled(reply, interpretation.detectedLanguage)
                    return@launch
                }

                // If Gemini chose develop_skill, run the full sandbox + backup + rollback pipeline
                val developAction = interpretation.actions.firstOrNull { it.action == "develop_skill" }
                if (developAction != null) {
                    val desc = developAction.params().optString("description", developAction.target).ifBlank { text }
                    developSkillInternal(desc, sourceTranscript = text)
                    return@launch
                }

                val hasExternal = interpretation.actions.any { isExternalAction(it.action) }
                if (settings.value.confirmMode && hasExternal) {
                    _uiState.update {
                        it.copy(
                            orbState = OrbState.IDLE,
                            lastReply = interpretation.spokenReply,
                            lastLanguage = interpretation.detectedLanguage,
                            pendingConfirmation = PendingConfirmation(
                                transcript = text,
                                spokenReply = interpretation.spokenReply,
                                language = interpretation.detectedLanguage,
                                actions = interpretation.actions,
                            ),
                        )
                    }
                    speakIfEnabled(interpretation.spokenReply, interpretation.detectedLanguage)
                } else {
                    executeActionsAndFinish(
                        transcript = text,
                        spokenReply = interpretation.spokenReply,
                        language = interpretation.detectedLanguage,
                        actions = interpretation.actions,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command interpretation timed out", e)
                val msg = "Lara timed out reaching Gemini. Please try again."
                _uiState.update { it.copy(orbState = OrbState.IDLE, errorMessage = msg, lastReply = msg) }
                speakIfEnabled(msg, "en")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command interpretation failed", e)
                val msg = e.localizedMessage ?: "Couldn't process that command right now."
                _uiState.update { it.copy(orbState = OrbState.IDLE, errorMessage = msg, lastReply = msg) }
                speakIfEnabled("Sorry, I hit an error. Check the message on screen.", "en")
            }
        }
    }

    fun confirmPendingActions() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null, orbState = OrbState.THINKING) }
        viewModelScope.launch {
            executeActionsAndFinish(
                transcript = pending.transcript,
                spokenReply = pending.spokenReply,
                language = pending.language,
                actions = pending.actions,
            )
        }
    }

    fun cancelPendingActions() {
        _uiState.update { it.copy(pendingConfirmation = null, statusBanner = "Action cancelled") }
    }

    private fun isExternalAction(actionName: String): Boolean = actionName in setOf(
        "open_app",
        "open_url",
        "search_web",
        "search_youtube",
        "call",
        "sms",
        "whatsapp_message",
    )

    private suspend fun executeActionsAndFinish(
        transcript: String,
        spokenReply: String,
        language: String,
        actions: List<LaraAction>,
    ) {
        val executedLabels = mutableListOf<String>()
        var extraReply: String? = null
        var hadError: String? = null

        for (act in actions) {
            val params = act.params()
            when (act.action) {
                "reply_only" -> Unit
                "open_app", "open_url", "search_web", "search_youtube", "call", "sms", "whatsapp_message" -> {
                    val result = actionExecutor.executeExternal(act)
                    executedLabels += result.summary
                    if (!result.success) hadError = result.summary
                }
                "set_timer" -> {
                    val seconds = params.optInt("seconds", 60).coerceIn(1, 86_400)
                    val label = params.optString("label", act.target.ifBlank { "Timer" }).ifBlank { "Timer" }
                    val timer = repository.addTimer(label, seconds)
                    LaraNotificationHelper.scheduleAlert(
                        appContext,
                        10_000 + timer.id.toInt(),
                        timer.endAtMillis,
                        "Timer done",
                        "$label has finished.",
                    )
                    executedLabels += act.displayLabel()
                }
                "set_reminder" -> {
                    val title = params.optString("title", act.target).ifBlank { "Reminder" }
                    val offsetMinutes = params.optLong("triggerOffsetMinutes", 10L).coerceAtLeast(1L)
                    val triggerAt = System.currentTimeMillis() + offsetMinutes * 60_000L
                    val reminder = repository.addReminder(title, triggerAt)
                    LaraNotificationHelper.scheduleAlert(
                        appContext,
                        20_000 + reminder.id.toInt(),
                        triggerAt,
                        "Lara Reminder",
                        title,
                    )
                    executedLabels += "Reminder: $title (+${offsetMinutes}m)"
                }
                "add_note" -> {
                    val title = params.optString("title", act.target).ifBlank { "Note" }
                    val body = params.optString("body", transcript)
                    repository.addNote(title, body)
                    executedLabels += "Saved note: $title"
                }
                "save_memory" -> {
                    val category = params.optString("category", "PREFERENCE").uppercase(Locale.ROOT)
                    val validCat = if (category in setOf("NAME", "HABIT", "ROUTINE", "PREFERENCE")) category else "PREFERENCE"
                    val content = params.optString("content", act.target).ifBlank { transcript }
                    repository.addMemory(validCat, content)
                    executedLabels += "Remembered ($validCat): $content"
                }
                "run_routine" -> {
                    val routine = repository.getRoutinesOnce().firstOrNull {
                        it.isEnabled && it.triggerPhrase.equals(act.target.trim(), ignoreCase = true)
                    }
                    if (routine != null) {
                        val subSteps = RoutineCodec.decode(routine.stepsJson).map { it.toLaraAction() }
                        for (sub in subSteps) {
                            if (sub.action == "set_timer") {
                                val p = sub.params()
                                val timer = repository.addTimer(
                                    p.optString("label", sub.target.ifBlank { "Focus" }),
                                    p.optInt("seconds", 1500),
                                )
                                LaraNotificationHelper.scheduleAlert(
                                    appContext,
                                    10_000 + timer.id.toInt(),
                                    timer.endAtMillis,
                                    "Timer done",
                                    "${timer.label} finished.",
                                )
                                executedLabels += sub.displayLabel()
                            } else if (isExternalAction(sub.action)) {
                                val r = actionExecutor.executeExternal(sub)
                                executedLabels += r.summary
                            }
                        }
                    } else {
                        hadError = "Routine \"${act.target}\" not found."
                    }
                }
                "run_skill" -> {
                    val input = params.optString("input", transcript)
                    val skill = repository.getSkillsOnce().firstOrNull {
                        it.isEnabled && it.name.equals(act.target.trim(), ignoreCase = true)
                    } ?: repository.getSkillsOnce().firstOrNull {
                        it.isEnabled && it.name.contains(act.target.trim(), ignoreCase = true)
                    }
                    if (skill != null) {
                        val res = skillSandbox.evaluate(skill.jsCode, input)
                        if (res.success) {
                            repository.updateSkill(skill.copy(lastRunOutput = res.output))
                            executedLabels += "${skill.name}: ${res.output.take(40)}"
                            extraReply = res.output
                        } else {
                            hadError = "Skill failed: ${res.error}"
                        }
                    } else {
                        hadError = "Skill \"${act.target}\" not found or disabled."
                    }
                }
            }
        }

        val finalReply = when {
            !extraReply.isNullOrBlank() -> extraReply
            hadError != null && executedLabels.isEmpty() -> hadError
            else -> spokenReply
        }

        repository.addLog(
            transcript = transcript,
            spokenReply = finalReply,
            language = language,
            actionsSummary = executedLabels.joinToString(" · "),
        )

        _uiState.update {
            it.copy(
                orbState = OrbState.IDLE,
                lastReply = finalReply,
                lastLanguage = language,
                lastActionLabels = executedLabels,
                errorMessage = hadError,
                statusBanner = if (hadError == null && executedLabels.isNotEmpty()) {
                    "Executed ${executedLabels.size} action${if (executedLabels.size == 1) "" else "s"}"
                } else {
                    null
                },
            )
        }
        speakIfEnabled(finalReply, language)
    }

    // --- Self-Development Skill Pipeline with Automatic Backup & Rollback ---
    fun developSkillFromUi(description: String) {
        val desc = description.trim()
        if (desc.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(orbState = OrbState.THINKING, isSkillBuilding = true, errorMessage = null, lastSkillRunBanner = null) }
            developSkillInternal(desc, sourceTranscript = "Develop skill: $desc")
        }
    }

    private suspend fun developSkillInternal(description: String, sourceTranscript: String) {
        _uiState.update { it.copy(isSkillBuilding = true, statusBanner = "Backing up skills & building...") }
        val backup = repository.snapshotSkills(reason = "Before: ${description.take(36)}")
        try {
            val spec = aiService.generateSkillCode(description)
            val testResult = skillSandbox.evaluate(spec.jsFunctionBody, spec.sampleTestInput)
            val expectedMismatch = spec.expectedSubstring.isNotBlank() &&
                !testResult.output.contains(spec.expectedSubstring, ignoreCase = true)

            if (!testResult.success || testResult.output.isBlank() || expectedMismatch) {
                repository.restoreLatestSkillBackup()
                val reason = when {
                    !testResult.success -> testResult.error
                    testResult.output.isBlank() -> "Test returned an empty output."
                    else -> "Test output \"${testResult.output.take(40)}\" did not match \"${spec.expectedSubstring}\"."
                }
                val rollbackMsg = "New skill failed testing ($reason). Rolled back to backup (${backup.skillCount} skills)."
                _uiState.update {
                    it.copy(
                        orbState = OrbState.IDLE,
                        isSkillBuilding = false,
                        errorMessage = rollbackMsg,
                        lastReply = rollbackMsg,
                        lastSkillRunBanner = rollbackMsg,
                    )
                }
                speakIfEnabled("The new skill failed testing, so I rolled back to your previous skills.", "en")
                return
            }

            val saved = SkillEntity(
                name = spec.name,
                description = spec.description,
                jsCode = spec.jsFunctionBody,
                testInput = spec.sampleTestInput,
                lastRunOutput = testResult.output,
                isEnabled = true,
            )
            repository.saveSkill(saved)
            val msg = "Skill \"${saved.name}\" tested and activated. Sample output: ${testResult.output.take(60)}"
            repository.addLog(sourceTranscript, spec.spokenSummary, "en", "Built skill: ${saved.name}")
            _uiState.update {
                it.copy(
                    orbState = OrbState.IDLE,
                    isSkillBuilding = false,
                    statusBanner = msg,
                    lastReply = spec.spokenSummary,
                    lastSkillRunBanner = msg,
                    lastActionLabels = listOf("Built & tested: ${saved.name}"),
                )
            }
            speakIfEnabled(spec.spokenSummary, "en")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Skill development failed; rolling back", e)
            repository.restoreLatestSkillBackup()
            val msg = "Skill creation failed (${e.localizedMessage ?: "error"}). Rolled back safely."
            _uiState.update {
                it.copy(
                    orbState = OrbState.IDLE,
                    isSkillBuilding = false,
                    errorMessage = msg,
                    lastReply = msg,
                    lastSkillRunBanner = msg,
                )
            }
            speakIfEnabled("Skill creation failed, so I kept your backup.", "en")
        }
    }

    fun testSkill(skill: SkillEntity, input: String) {
        viewModelScope.launch {
            val result = skillSandbox.evaluate(skill.jsCode, input)
            if (result.success) {
                repository.updateSkill(skill.copy(lastRunOutput = result.output))
                _uiState.update { it.copy(lastSkillRunBanner = "${skill.name} -> ${result.output}") }
            } else {
                _uiState.update { it.copy(errorMessage = "Skill test failed: ${result.error}") }
            }
        }
    }

    fun toggleSkill(skill: SkillEntity, enabled: Boolean) {
        viewModelScope.launch { repository.updateSkill(skill.copy(isEnabled = enabled)) }
    }

    fun deleteSkill(skill: SkillEntity) {
        viewModelScope.launch {
            repository.snapshotSkills(reason = "Before deleting ${skill.name}")
            repository.deleteSkill(skill.id)
        }
    }

    fun restoreLastSkillBackup() {
        viewModelScope.launch {
            val count = repository.restoreLatestSkillBackup()
            if (count != null) {
                _uiState.update { it.copy(lastSkillRunBanner = "Restored backup ($count skills).") }
            } else {
                _uiState.update { it.copy(errorMessage = "No skill backup available yet.") }
            }
        }
    }

    // --- Memory CRUD ---
    fun addMemory(category: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch { repository.addMemory(category, content) }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    // --- Notes CRUD ---
    fun addNote(title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch { repository.addNote(title.ifBlank { "Note" }, body) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    // --- Timers CRUD ---
    fun addTimer(label: String, durationSeconds: Int) {
        viewModelScope.launch {
            val timer = repository.addTimer(label, durationSeconds)
            LaraNotificationHelper.scheduleAlert(
                appContext,
                10_000 + timer.id.toInt(),
                timer.endAtMillis,
                "Timer done",
                "${timer.label} has finished.",
            )
        }
    }

    fun toggleTimerRunning(timer: TimerEntity) {
        viewModelScope.launch {
            if (timer.isCompleted) {
                val endAt = System.currentTimeMillis() + timer.durationSeconds * 1000L
                repository.updateTimer(
                    timer.copy(remainingSeconds = timer.durationSeconds, endAtMillis = endAt, isRunning = true, isCompleted = false),
                )
            } else if (timer.isRunning) {
                LaraNotificationHelper.cancelAlert(appContext, 10_000 + timer.id.toInt())
                repository.updateTimer(timer.copy(isRunning = false))
            } else {
                val endAt = System.currentTimeMillis() + timer.remainingSeconds * 1000L
                repository.updateTimer(timer.copy(endAtMillis = endAt, isRunning = true))
                LaraNotificationHelper.scheduleAlert(
                    appContext,
                    10_000 + timer.id.toInt(),
                    endAt,
                    "Timer done",
                    "${timer.label} has finished.",
                )
            }
        }
    }

    fun resetTimer(timer: TimerEntity) {
        viewModelScope.launch {
            LaraNotificationHelper.cancelAlert(appContext, 10_000 + timer.id.toInt())
            repository.updateTimer(
                timer.copy(remainingSeconds = timer.durationSeconds, isRunning = false, isCompleted = false),
            )
        }
    }

    fun deleteTimer(timer: TimerEntity) {
        viewModelScope.launch {
            LaraNotificationHelper.cancelAlert(appContext, 10_000 + timer.id.toInt())
            repository.deleteTimer(timer.id)
        }
    }

    // --- Reminders CRUD ---
    fun addReminder(title: String, offsetMinutes: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + offsetMinutes.coerceAtLeast(1L) * 60_000L
            val r = repository.addReminder(title, triggerAt)
            LaraNotificationHelper.scheduleAlert(
                appContext,
                20_000 + r.id.toInt(),
                triggerAt,
                "Lara Reminder",
                title,
            )
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        viewModelScope.launch {
            if (!reminder.isCompleted) {
                LaraNotificationHelper.cancelAlert(appContext, 20_000 + reminder.id.toInt())
            }
            repository.updateReminder(reminder.copy(isCompleted = !reminder.isCompleted))
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            LaraNotificationHelper.cancelAlert(appContext, 20_000 + reminder.id.toInt())
            repository.deleteReminder(reminder.id)
        }
    }

    // --- Routines CRUD ---
    fun addRoutine(triggerPhrase: String, steps: List<RoutineStep>) {
        if (triggerPhrase.isBlank() || steps.isEmpty()) return
        viewModelScope.launch { repository.addRoutine(triggerPhrase, steps) }
    }

    fun updateRoutine(routine: RoutineEntity, triggerPhrase: String, steps: List<RoutineStep>) {
        viewModelScope.launch {
            repository.updateRoutine(
                routine.copy(
                    triggerPhrase = triggerPhrase.trim(),
                    stepsJson = RoutineCodec.encode(steps),
                ),
            )
        }
    }

    fun toggleRoutine(routine: RoutineEntity, enabled: Boolean) {
        viewModelScope.launch { repository.updateRoutine(routine.copy(isEnabled = enabled)) }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    fun runRoutineNow(routine: RoutineEntity) {
        val steps = RoutineCodec.decode(routine.stepsJson).map { it.toLaraAction() }
        _uiState.update { it.copy(selectedTab = AppTab.HOME, showSettings = false, liveTranscript = routine.triggerPhrase) }
        viewModelScope.launch {
            executeActionsAndFinish(routine.triggerPhrase, "Running ${routine.triggerPhrase}.", "en", steps)
        }
    }

    // --- Settings ---
    fun setPreferredVoice(name: String) {
        viewModelScope.launch { settingsStore.setPreferredVoice(name) }
    }

    fun setSpeechLanguage(langTag: String) {
        viewModelScope.launch { settingsStore.setSpeechLanguage(langTag) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setWakeWordEnabled(enabled) }
    }

    fun setConfirmMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setConfirmMode(enabled) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoSpeak(enabled) }
    }

    fun testVoice() {
        val lang = when (settings.value.speechLanguage) {
            "te-IN" -> "te"
            "hi-IN" -> "hi"
            else -> "en"
        }
        val sample = when (lang) {
            "te" -> "హాయ్, నేను లారా. మీకు ఎలా సహాయం చేయగలను?"
            "hi" -> "नमस्ते, मैं लारा हूँ। मैं आपकी क्या मदद कर सकती हूँ?"
            else -> "Hi, I'm Lara. Ready when you are."
        }
        voiceEngine.speak(sample, lang)
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _uiState.update {
                it.copy(
                    statusBanner = "Local memory, notes, timers, and skills cleared.",
                    lastActionLabels = emptyList(),
                    lastReply = "Fresh start. Tap the orb to talk.",
                )
            }
        }
    }

    private fun speakIfEnabled(text: String, language: String) {
        if (settings.value.autoSpeak) {
            voiceEngine.speak(text, language)
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
