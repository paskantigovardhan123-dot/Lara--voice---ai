package com.example.lara.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        NoteEntity::class,
        TimerEntity::class,
        ReminderEntity::class,
        RoutineEntity::class,
        SkillEntity::class,
        SkillBackupEntity::class,
        CommandLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LaraDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun noteDao(): NoteDao
    abstract fun timerDao(): TimerDao
    abstract fun reminderDao(): ReminderDao
    abstract fun routineDao(): RoutineDao
    abstract fun skillDao(): SkillDao
    abstract fun skillBackupDao(): SkillBackupDao
    abstract fun commandLogDao(): CommandLogDao

    companion object {
        @Volatile
        private var instance: LaraDatabase? = null

        fun getInstance(context: Context): LaraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LaraDatabase::class.java,
                    "lara_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
