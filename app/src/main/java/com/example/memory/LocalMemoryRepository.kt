package com.example.memory

import android.content.Context
import com.example.core.ActionType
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
import com.example.core.MemoryCategory
import com.example.core.MemoryEntry
import com.example.core.SensitiveDataGuard
import com.example.core.SnippetItem
import com.example.core.TaskCategory
import com.example.core.TriggerType
import com.example.core.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LocalMemoryRepository(private val db: AnisDatabase) {
    constructor(context: Context) : this(AnisDatabase.getInstance(context))

    private val profileDao = db.profileDao()
    private val memoryDao = db.memoryDao()
    private val conversationDao = db.conversationDao()
    private val automationDao = db.automationDao()
    private val taskDao = db.taskDao()
    private val habitDao = db.habitDao()
    private val expenseDao = db.expenseDao()
    private val focusSessionDao = db.focusSessionDao()
    private val snippetDao = db.snippetDao()

    fun observeProfile(): Flow<UserProfile?> = profileDao.observeProfile().map { it?.toDomain() }

    fun observeMemories(): Flow<List<MemoryEntry>> =
        memoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeConversations(): Flow<List<ChatMessage>> =
        conversationDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeAutomations(): Flow<List<AutomationRule>> =
        automationDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeTasks(): Flow<List<AssistantTask>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeHabits(): Flow<List<HabitItem>> =
        habitDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeExpenses(): Flow<List<ExpenseEntry>> =
        expenseDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeFocusSessions(): Flow<List<FocusSessionLog>> =
        focusSessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSnippets(): Flow<List<SnippetItem>> =
        snippetDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultProfile() = withContext(Dispatchers.IO) {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsert(UserProfileEntity())
        }
    }

    suspend fun updateProfile(transform: (UserProfileEntity) -> UserProfileEntity) = withContext(Dispatchers.IO) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsert(transform(current).copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        tags: List<String> = emptyList(),
        pinned: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (SensitiveDataGuard.containsSensitiveSecret(content) ||
            SensitiveDataGuard.containsSensitiveSecret(title)
        ) {
            return@withContext Result.failure(
                SecurityException("Refused: passwords, PINs, OTPs, and private keys cannot be stored in assistant memory.")
            )
        }
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(4000)
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Title and content are required."))
        }
        val now = System.currentTimeMillis()
        memoryDao.insert(
            MemoryEntryEntity(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                content = cleanContent,
                category = category.name,
                tagsJoined = tags.map { it.trim() }.filter { it.isNotEmpty() }.take(8).joinToString(","),
                pinned = pinned,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        Result.success(Unit)
    }

    suspend fun updateMemory(
        memoryId: String,
        title: String,
        content: String,
        category: MemoryCategory,
        pinned: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (SensitiveDataGuard.containsSensitiveSecret(content) ||
            SensitiveDataGuard.containsSensitiveSecret(title)
        ) {
            return@withContext Result.failure(
                SecurityException("Refused: sensitive secrets cannot be saved in assistant memory.")
            )
        }
        memoryDao.update(
            id = memoryId,
            title = title.trim().take(120),
            content = content.trim().take(4000),
            category = category.name,
            pinned = pinned,
            updatedAt = System.currentTimeMillis()
        )
        Result.success(Unit)
    }

    suspend fun deleteMemory(memoryId: String) = withContext(Dispatchers.IO) {
        memoryDao.deleteById(memoryId)
    }

    suspend fun addChatMessage(
        role: String,
        content: String,
        languageCode: String,
        provider: String,
        toolUsed: String? = null,
        latencyMs: Long = 0L
    ) = withContext(Dispatchers.IO) {
        val safeRole = if (role in listOf("USER", "ASSISTANT", "SYSTEM")) role else "ASSISTANT"
        val safeLang = AnisLanguage.fromCode(languageCode).code
        conversationDao.insert(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                role = safeRole,
                content = content.trim().take(12000).ifEmpty { "(empty)" },
                language = safeLang,
                provider = provider.trim().take(60).ifEmpty { "ANIS Core" },
                toolUsed = toolUsed?.trim()?.take(100),
                latencyMs = latencyMs,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearConversations() = withContext(Dispatchers.IO) {
        conversationDao.clearAll()
    }

    suspend fun addAutomation(
        name: String,
        triggerType: TriggerType,
        triggerValue: String,
        actionType: ActionType,
        actionPayload: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        automationDao.insert(
            AutomationRuleEntity(
                id = UUID.randomUUID().toString(),
                name = name.trim().take(100),
                triggerType = triggerType.name,
                triggerValue = triggerValue.trim().take(120).ifEmpty { "manual" },
                actionType = actionType.name,
                actionPayload = actionPayload.trim().take(500),
                enabled = true,
                runCount = 0L,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    }

    suspend fun toggleAutomation(ruleId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        automationDao.setEnabled(ruleId, enabled)
    }

    suspend fun incrementAutomationRunCount(ruleId: String) = withContext(Dispatchers.IO) {
        automationDao.incrementRunCount(ruleId)
    }

    suspend fun deleteAutomation(ruleId: String) = withContext(Dispatchers.IO) {
        automationDao.deleteById(ruleId)
    }

    suspend fun addTask(
        title: String,
        category: TaskCategory,
        dueLabel: String = "Today",
        notes: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        taskDao.insert(
            AssistantTaskEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().take(200),
                notes = notes?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                category = category.name,
                dueLabel = dueLabel.trim().take(80),
                completed = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean) = withContext(Dispatchers.IO) {
        taskDao.setCompleted(taskId, completed)
    }

    suspend fun deleteTask(taskId: String) = withContext(Dispatchers.IO) {
        taskDao.deleteById(taskId)
    }

    suspend fun addHabit(title: String, target: String = "Daily") = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext
        habitDao.upsert(
            HabitItemEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().take(80),
                streak = 0,
                completedToday = false,
                targetPerDay = target.trim().ifEmpty { "Daily" },
                lastCheckedDay = ""
            )
        )
    }

    suspend fun toggleHabitToday(habit: HabitItem) = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val nextDone = !habit.completedToday
        val nextStreak = if (nextDone) habit.streak + 1 else (habit.streak - 1).coerceAtLeast(0)
        habitDao.upsert(
            HabitItemEntity(
                id = habit.id,
                title = habit.title,
                streak = nextStreak,
                completedToday = nextDone,
                targetPerDay = habit.targetPerDay,
                lastCheckedDay = if (nextDone) today else habit.lastCheckedDay
            )
        )
    }

    suspend fun deleteHabit(id: String) = withContext(Dispatchers.IO) {
        habitDao.deleteById(id)
    }

    suspend fun addExpense(title: String, amount: Double, category: String) = withContext(Dispatchers.IO) {
        if (title.isBlank() || amount <= 0.0) return@withContext
        expenseDao.insert(
            ExpenseEntryEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().take(80),
                amount = amount,
                category = category.trim().ifEmpty { "General" },
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExpense(id: String) = withContext(Dispatchers.IO) {
        expenseDao.deleteById(id)
    }

    suspend fun logFocusSession(label: String, minutes: Int) = withContext(Dispatchers.IO) {
        focusSessionDao.insert(
            FocusSessionEntity(
                id = UUID.randomUUID().toString(),
                label = label.trim().ifEmpty { "Deep Focus" },
                durationMinutes = minutes.coerceAtLeast(1),
                completedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveSnippet(title: String, content: String, category: String) = withContext(Dispatchers.IO) {
        if (title.isBlank() || content.isBlank()) return@withContext
        snippetDao.upsert(
            SnippetItemEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().take(80),
                content = content.trim().take(4000),
                category = category.trim().ifEmpty { "Prompt" }
            )
        )
    }

    suspend fun deleteSnippet(id: String) = withContext(Dispatchers.IO) {
        snippetDao.deleteById(id)
    }

    fun exportBackupJson(
        memories: List<MemoryEntry>,
        tasks: List<AssistantTask>,
        automations: List<AutomationRule>,
        messages: List<ChatMessage>,
        habits: List<HabitItem> = emptyList(),
        expenses: List<ExpenseEntry> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "ANIS 2.0 Local Neural Core")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val memArray = JSONArray()
        memories.forEach { m ->
            memArray.put(JSONObject().apply {
                put("title", m.title)
                put("content", m.content)
                put("category", m.category)
                put("pinned", m.pinned)
                put("tags", JSONArray(m.tags))
            })
        }
        root.put("memories", memArray)

        val taskArray = JSONArray()
        tasks.forEach { t ->
            taskArray.put(JSONObject().apply {
                put("title", t.title)
                put("category", t.category)
                put("dueLabel", t.dueLabel)
                put("notes", t.notes ?: "")
                put("completed", t.completed)
            })
        }
        root.put("tasks", taskArray)

        val autoArray = JSONArray()
        automations.forEach { a ->
            autoArray.put(JSONObject().apply {
                put("name", a.name)
                put("triggerType", a.triggerType)
                put("triggerValue", a.triggerValue)
                put("actionType", a.actionType)
                put("actionPayload", a.actionPayload)
            })
        }
        root.put("automations", autoArray)

        val habitArray = JSONArray()
        habits.forEach { h ->
            habitArray.put(JSONObject().apply {
                put("title", h.title)
                put("streak", h.streak)
                put("targetPerDay", h.targetPerDay)
            })
        }
        root.put("habits", habitArray)

        val expArray = JSONArray()
        expenses.forEach { e ->
            expArray.put(JSONObject().apply {
                put("title", e.title)
                put("amount", e.amount)
                put("category", e.category)
            })
        }
        root.put("expenses", expArray)

        val chatArray = JSONArray()
        messages.takeLast(50).forEach { c ->
            chatArray.put(JSONObject().apply {
                put("role", c.role)
                put("content", c.content)
                put("language", c.language)
                put("provider", c.provider)
            })
        }
        root.put("conversations", chatArray)
        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonText)
            var restoredCount = 0
            val memArray = root.optJSONArray("memories") ?: JSONArray()
            for (i in 0 until memArray.length()) {
                val obj = memArray.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                val content = obj.optString("content")
                if (title.isNotBlank() && content.isNotBlank()) {
                    val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
                    val tags = (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).takeIf { s -> s.isNotBlank() } }
                    addMemory(
                        title = title,
                        content = content,
                        category = MemoryCategory.fromName(obj.optString("category")),
                        tags = tags,
                        pinned = obj.optBoolean("pinned", false)
                    ).onSuccess { restoredCount++ }
                }
            }
            val taskArray = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until taskArray.length()) {
                val obj = taskArray.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isNotBlank()) {
                    addTask(
                        title = title,
                        category = TaskCategory.fromName(obj.optString("category")),
                        dueLabel = obj.optString("dueLabel", "Restored"),
                        notes = obj.optString("notes").takeIf { it.isNotBlank() }
                    ).onSuccess { restoredCount++ }
                }
            }
            val habitArray = root.optJSONArray("habits") ?: JSONArray()
            for (i in 0 until habitArray.length()) {
                val obj = habitArray.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isNotBlank()) {
                    addHabit(title, obj.optString("targetPerDay", "Daily"))
                    restoredCount++
                }
            }
            val expArray = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expArray.length()) {
                val obj = expArray.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                val amt = obj.optDouble("amount", 0.0)
                if (title.isNotBlank() && amt > 0.0) {
                    addExpense(title, amt, obj.optString("category", "General"))
                    restoredCount++
                }
            }
            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
