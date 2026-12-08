package com.example.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        MemoryEntryEntity::class,
        ChatMessageEntity::class,
        AutomationRuleEntity::class,
        AssistantTaskEntity::class,
        HabitItemEntity::class,
        ExpenseEntryEntity::class,
        FocusSessionEntity::class,
        SnippetItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AnisDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun memoryDao(): MemoryDao
    abstract fun conversationDao(): ConversationDao
    abstract fun automationDao(): AutomationDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun snippetDao(): SnippetDao

    companion object {
        @Volatile
        private var INSTANCE: AnisDatabase? = null

        fun getInstance(context: Context): AnisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnisDatabase::class.java,
                    "anis_local_neural.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
