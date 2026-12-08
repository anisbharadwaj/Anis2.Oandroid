package com.example.memory

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.AiPersonality
import com.example.core.AnisLanguage
import com.example.core.AnisThemeMode
import com.example.core.AssistantTask
import com.example.core.AutomationRule
import com.example.core.ChatMessage
import com.example.core.ExpenseEntry
import com.example.core.FocusSessionLog
import com.example.core.GeminiSpeedTier
import com.example.core.HabitItem
import com.example.core.MemoryEntry
import com.example.core.SnippetItem
import com.example.core.UserProfile

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "owner",
    val displayName: String = "Anis Bharadwaj",
    val ownerTitle: String = "Anis Bharadwaj",
    val preferredLanguage: String = AnisLanguage.ENGLISH.code,
    val aiPersonality: String = AiPersonality.PROFESSIONAL.name,
    val voiceSpeed: Double = 1.0,
    val wakeWordEnabled: Boolean = false,
    val continuousListening: Boolean = false,
    val memoryEnabled: Boolean = true,
    val themeMode: String = AnisThemeMode.CYBER_CYAN.name,
    val speedTier: String = GeminiSpeedTier.TURBO_INSTANT.name,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String,
    val tagsJoined: String,
    val pinned: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "conversations")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val language: String,
    val provider: String,
    val toolUsed: String?,
    val latencyMs: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "automations")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerType: String,
    val triggerValue: String,
    val actionType: String,
    val actionPayload: String,
    val enabled: Boolean,
    val runCount: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "tasks")
data class AssistantTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String?,
    val category: String,
    val dueLabel: String,
    val completed: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "habits")
data class HabitItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val streak: Int,
    val completedToday: Boolean,
    val targetPerDay: String,
    val lastCheckedDay: String
)

@Entity(tableName = "expenses")
data class ExpenseEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Double,
    val category: String,
    val createdAtMillis: Long
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val label: String,
    val durationMinutes: Int,
    val completedAtMillis: Long
)

@Entity(tableName = "snippets")
data class SnippetItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String
)

fun UserProfileEntity.toDomain() = UserProfile(
    id = id,
    displayName = displayName,
    ownerTitle = ownerTitle,
    preferredLanguage = preferredLanguage,
    aiPersonality = aiPersonality,
    voiceSpeed = voiceSpeed,
    wakeWordEnabled = wakeWordEnabled,
    continuousListening = continuousListening,
    memoryEnabled = memoryEnabled,
    themeMode = themeMode,
    speedTier = speedTier,
    updatedAtMillis = updatedAtMillis
)

fun MemoryEntryEntity.toDomain() = MemoryEntry(
    id = id,
    title = title,
    content = content,
    category = category,
    tags = tagsJoined.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    pinned = pinned,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    role = role,
    content = content,
    language = language,
    provider = provider,
    toolUsed = toolUsed,
    latencyMs = latencyMs,
    createdAtMillis = createdAtMillis
)

fun AutomationRuleEntity.toDomain() = AutomationRule(
    id = id,
    name = name,
    triggerType = triggerType,
    triggerValue = triggerValue,
    actionType = actionType,
    actionPayload = actionPayload,
    enabled = enabled,
    runCount = runCount,
    createdAtMillis = createdAtMillis
)

fun AssistantTaskEntity.toDomain() = AssistantTask(
    id = id,
    title = title,
    notes = notes,
    category = category,
    dueLabel = dueLabel,
    completed = completed,
    createdAtMillis = createdAtMillis
)

fun HabitItemEntity.toDomain() = HabitItem(
    id = id,
    title = title,
    streak = streak,
    completedToday = completedToday,
    targetPerDay = targetPerDay,
    lastCheckedDay = lastCheckedDay
)

fun ExpenseEntryEntity.toDomain() = ExpenseEntry(
    id = id,
    title = title,
    amount = amount,
    category = category,
    createdAtMillis = createdAtMillis
)

fun FocusSessionEntity.toDomain() = FocusSessionLog(
    id = id,
    label = label,
    durationMinutes = durationMinutes,
    completedAtMillis = completedAtMillis
)

fun SnippetItemEntity.toDomain() = SnippetItem(
    id = id,
    title = title,
    content = content,
    category = category
)
