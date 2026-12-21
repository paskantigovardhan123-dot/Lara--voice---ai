package com.example.lara.data

import kotlinx.coroutines.flow.Flow

class LaraRepository(private val db: LaraDatabase) {
    val memories: Flow<List<MemoryEntity>> = db.memoryDao().observeAll()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val timers: Flow<List<TimerEntity>> = db.timerDao().observeAll()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val routines: Flow<List<RoutineEntity>> = db.routineDao().observeAll()
    val skills: Flow<List<SkillEntity>> = db.skillDao().observeAll()
    val latestSkillBackup: Flow<SkillBackupEntity?> = db.skillBackupDao().observeLatest()
    val recentLogs: Flow<List<CommandLogEntity>> = db.commandLogDao().observeRecent()

    suspend fun seedStarterRoutinesIfEmpty() {
        if (db.routineDao().count() == 0) {
            db.routineDao().insert(
                RoutineEntity(
                    triggerPhrase = "start work",
                    stepsJson = RoutineCodec.encode(
                        listOf(
                            RoutineStep(action = "open_app", target = "youtube"),
                            RoutineStep(
                                action = "set_timer",
                                target = "Focus session",
                                parametersJson = """{"seconds":1500,"label":"Focus"}""",
                            ),
                        ),
                    ),
                ),
            )
            db.routineDao().insert(
                RoutineEntity(
                    triggerPhrase = "morning check",
                    stepsJson = RoutineCodec.encode(
                        listOf(
                            RoutineStep(action = "open_app", target = "gmail"),
                            RoutineStep(action = "open_app", target = "maps"),
                        ),
                    ),
                ),
            )
        }
    }

    // Memory
    suspend fun getMemoriesOnce(): List<MemoryEntity> = db.memoryDao().getAllOnce()
    suspend fun addMemory(category: String, content: String): Long =
        db.memoryDao().insert(MemoryEntity(category = category, content = content.trim()))
    suspend fun updateMemory(item: MemoryEntity) = db.memoryDao().update(item)
    suspend fun deleteMemory(id: Long) = db.memoryDao().deleteById(id)

    // Notes
    suspend fun addNote(title: String, body: String): Long =
        db.noteDao().insert(NoteEntity(title = title.trim(), body = body.trim()))
    suspend fun deleteNote(id: Long) = db.noteDao().deleteById(id)

    // Timers
    suspend fun getRunningTimersOnce(): List<TimerEntity> = db.timerDao().getRunningOnce()
    suspend fun addTimer(label: String, durationSeconds: Int): TimerEntity {
        val safeSecs = durationSeconds.coerceIn(1, 86_400)
        val endAt = System.currentTimeMillis() + safeSecs * 1000L
        val entity = TimerEntity(
            label = label.ifBlank { "Timer" },
            durationSeconds = safeSecs,
            remainingSeconds = safeSecs,
            endAtMillis = endAt,
            isRunning = true,
            isCompleted = false,
        )
        val id = db.timerDao().insert(entity)
        return entity.copy(id = id)
    }
    suspend fun updateTimer(item: TimerEntity) = db.timerDao().update(item)
    suspend fun deleteTimer(id: Long) = db.timerDao().deleteById(id)

    // Reminders
    suspend fun addReminder(title: String, triggerAtMillis: Long): ReminderEntity {
        val entity = ReminderEntity(title = title.trim(), triggerAtMillis = triggerAtMillis)
        val id = db.reminderDao().insert(entity)
        return entity.copy(id = id)
    }
    suspend fun updateReminder(item: ReminderEntity) = db.reminderDao().update(item)
    suspend fun deleteReminder(id: Long) = db.reminderDao().deleteById(id)

    // Routines
    suspend fun getRoutinesOnce(): List<RoutineEntity> = db.routineDao().getAllOnce()
    suspend fun addRoutine(triggerPhrase: String, steps: List<RoutineStep>): Long =
        db.routineDao().insert(
            RoutineEntity(
                triggerPhrase = triggerPhrase.trim(),
                stepsJson = RoutineCodec.encode(steps),
            ),
        )
    suspend fun updateRoutine(item: RoutineEntity) = db.routineDao().update(item)
    suspend fun deleteRoutine(id: Long) = db.routineDao().deleteById(id)

    // Skills + Backups + Rollback
    suspend fun getSkillsOnce(): List<SkillEntity> = db.skillDao().getAllOnce()

    suspend fun snapshotSkills(reason: String): SkillBackupEntity {
        val current = db.skillDao().getAllOnce()
        val backup = SkillBackupEntity(
            snapshotJson = SkillSnapshotCodec.encode(current),
            reason = reason,
            skillCount = current.size,
        )
        val id = db.skillBackupDao().insert(backup)
        return backup.copy(id = id)
    }

    suspend fun saveSkill(skill: SkillEntity): Long = db.skillDao().insert(skill)
    suspend fun updateSkill(skill: SkillEntity) = db.skillDao().update(skill)
    suspend fun deleteSkill(id: Long) = db.skillDao().deleteById(id)

    suspend fun restoreLatestSkillBackup(): Int? {
        val backup = db.skillBackupDao().getLatestOnce() ?: return null
        val restored = SkillSnapshotCodec.decode(backup.snapshotJson)
        db.skillDao().clearAll()
        if (restored.isNotEmpty()) {
            db.skillDao().insertAll(restored)
        }
        return restored.size
    }

    // Logs
    suspend fun getRecentLogsOnce(): List<CommandLogEntity> = db.commandLogDao().getRecentOnce()
    suspend fun addLog(
        transcript: String,
        spokenReply: String,
        language: String,
        actionsSummary: String,
    ) {
        db.commandLogDao().insert(
            CommandLogEntity(
                transcript = transcript,
                spokenReply = spokenReply,
                language = language,
                actionsSummary = actionsSummary,
            ),
        )
    }

    suspend fun clearAllLocalData() {
        db.memoryDao().clearAll()
        db.noteDao().clearAll()
        db.timerDao().clearAll()
        db.reminderDao().clearAll()
        db.routineDao().clearAll()
        db.skillDao().clearAll()
        db.skillBackupDao().clearAll()
        db.commandLogDao().clearAll()
        seedStarterRoutinesIfEmpty()
    }
}
