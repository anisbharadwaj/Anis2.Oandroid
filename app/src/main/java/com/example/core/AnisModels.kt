package com.example.core

enum class AnisLanguage(val code: String, val label: String, val nativeLabel: String) {
    ENGLISH("en-IN", "English", "English (India)"),
    HINDI("hi-IN", "Hindi", "हिन्दी"),
    ASSAMESE("as-IN", "Assamese", "অসমীয়া");

    companion object {
        fun fromCode(code: String): AnisLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AiPersonality(val label: String, val promptTone: String) {
    PROFESSIONAL("Executive", "Precise, calm, intelligent, executive personal assistant."),
    FRIENDLY("Conversational", "Warm, friendly, engaging, and naturally supportive."),
    CONCISE("Tactical", "Ultra-concise, direct, and high-signal responses."),
    DEVELOPER("Code Architect", "Senior Android & software engineering mentor with clean code focus."),
    TUTOR("Personal Tutor", "Patient step-by-step personalized learning coach.");

    companion object {
        fun fromName(raw: String): AiPersonality =
            entries.firstOrNull { it.name == raw } ?: PROFESSIONAL
    }
}

enum class AnisThemeMode(val label: String) {
    CYBER_CYAN("Cyber Cyan"),
    ELECTRIC_BLUE("Electric Blue"),
    NEURAL_VIOLET("Neural Violet");

    companion object {
        fun fromName(raw: String): AnisThemeMode =
            entries.firstOrNull { it.name == raw } ?: CYBER_CYAN
    }
}

enum class GeminiSpeedTier(
    val label: String,
    val modelId: String,
    val thinkingBudget: Int,
    val description: String
) {
    TURBO_INSTANT(
        label = "Hyper-Turbo",
        modelId = "gemini-2.5-flash-lite",
        thinkingBudget = 0,
        description = "0ms thinking overhead, lowest latency streaming"
    ),
    BALANCED_FAST(
        label = "Fast Flash",
        modelId = "gemini-2.5-flash",
        thinkingBudget = 0,
        description = "High accuracy with instant first-token streaming"
    ),
    DEEP_NEURAL(
        label = "Deep Neural",
        modelId = "gemini-2.5-flash",
        thinkingBudget = 1024,
        description = "Multi-step reasoning for complex math & architecture"
    );

    companion object {
        fun fromName(raw: String): GeminiSpeedTier =
            entries.firstOrNull { it.name == raw } ?: TURBO_INSTANT
    }
}

enum class MemoryCategory(val label: String) {
    FACT("Fact"),
    NOTE("Note"),
    PREFERENCE("Preference"),
    KNOWLEDGE("Knowledge"),
    LEARNING("Learning");

    companion object {
        fun fromName(raw: String): MemoryCategory =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class TriggerType(val label: String) {
    VOICE("Voice"),
    GESTURE("Gesture"),
    SCHEDULE("Schedule"),
    BATTERY("Battery"),
    MANUAL("Manual");

    companion object {
        fun fromName(raw: String): TriggerType =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class ActionType(val label: String) {
    OPEN_APP("Open App"),
    FLASHLIGHT("Flashlight"),
    VOLUME("Volume"),
    REMINDER("Reminder"),
    AI_PROMPT("AI Prompt"),
    NAVIGATE("Navigate"),
    SETTINGS("Settings");

    companion object {
        fun fromName(raw: String): ActionType =
            entries.firstOrNull { it.name == raw } ?: AI_PROMPT
    }
}

enum class TaskCategory(val label: String) {
    REMINDER("Reminder"),
    TASK("Task"),
    ALARM("Alarm"),
    VOICE_NOTE("Voice Note");

    companion object {
        fun fromName(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: TASK
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class UserProfile(
    val id: String = "owner",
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

data class MemoryEntry(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = MemoryCategory.NOTE.name,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = "",
    val role: String = "USER",
    val content: String = "",
    val language: String = AnisLanguage.ENGLISH.code,
    val provider: String = "Gemini 2.5 Flash-Lite",
    val toolUsed: String? = null,
    val latencyMs: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AutomationRule(
    val id: String = "",
    val name: String = "",
    val triggerType: String = TriggerType.MANUAL.name,
    val triggerValue: String = "",
    val actionType: String = ActionType.AI_PROMPT.name,
    val actionPayload: String = "",
    val enabled: Boolean = true,
    val runCount: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AssistantTask(
    val id: String = "",
    val title: String = "",
    val notes: String? = null,
    val category: String = TaskCategory.TASK.name,
    val dueLabel: String = "",
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class HabitItem(
    val id: String = "",
    val title: String = "",
    val streak: Int = 0,
    val completedToday: Boolean = false,
    val targetPerDay: String = "Daily",
    val lastCheckedDay: String = ""
)

data class ExpenseEntry(
    val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "General",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class FocusSessionLog(
    val id: String = "",
    val label: String = "Deep Focus",
    val durationMinutes: Int = 25,
    val completedAtMillis: Long = System.currentTimeMillis()
)

data class SnippetItem(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Prompt"
)
