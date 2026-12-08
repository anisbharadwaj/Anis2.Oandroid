package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ActionType
import com.example.core.MemoryCategory
import com.example.core.TaskCategory
import com.example.core.TriggerType
import com.example.core.UiState
import com.example.core.UserProfile
import com.example.ui.components.AnisGlassCard
import com.example.ui.components.StatusHudChip
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@Composable
fun AutomationCentreScreen(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val automationsState by viewModel.automationsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()

    var ruleName by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf(TriggerType.VOICE) }
    var triggerValue by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf(ActionType.AI_PROMPT) }
    var actionPayload by remember { mutableStateOf("") }

    var taskTitle by remember { mutableStateOf("") }
    var taskCategory by remember { mutableStateOf(TaskCategory.REMINDER) }
    var taskDue by remember { mutableStateOf("Today") }

    var emergencyNumber by remember { mutableStateOf(viewModel.secureVault.getEmergencyContact()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AUTOMATION & TASKS CENTRE", style = MaterialTheme.typography.titleLarge, color = CyberCyan)

        // Emergency Contact Shortcut
        AnisGlassCard(modifier = Modifier.fillMaxWidth(), glowColor = CrimsonAlert) {
            Text("EMERGENCY CONTACT SHORTCUT", style = MaterialTheme.typography.labelMedium, color = CrimsonAlert)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = emergencyNumber,
                    onValueChange = {
                        emergencyNumber = it
                        viewModel.secureVault.setEmergencyContact(it)
                    },
                    label = { Text("Emergency Phone") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (emergencyNumber.isNotBlank()) {
                            viewModel.submitPromptOrCommand("call $emergencyNumber")
                        } else {
                            viewModel.postBanner("Enter an emergency phone number first.")
                        }
                    },
                    modifier = Modifier.testTag("emergency_call_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null)
                    Text(" Call")
                }
            }
        }

        // Smart Automation Builder
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SMART AUTOMATION BUILDER", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = ruleName,
                onValueChange = { ruleName = it },
                label = { Text("Rule Name (e.g., Morning Briefing)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("automation_name_input")
            )
            Spacer(Modifier.height(6.dp))
            Text("Trigger Type", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TriggerType.entries.forEach { t ->
                    FilterChip(selected = triggerType == t, onClick = { triggerType = t }, label = { Text(t.label) })
                }
            }
            OutlinedTextField(
                value = triggerValue,
                onValueChange = { triggerValue = it },
                label = { Text("Trigger Phrase / Gesture (e.g., OPEN_PALM)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text("Action Type", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionType.entries.forEach { a ->
                    FilterChip(selected = actionType == a, onClick = { actionType = a }, label = { Text(a.label) })
                }
            }
            OutlinedTextField(
                value = actionPayload,
                onValueChange = { actionPayload = it },
                label = { Text("Action Payload (app name, prompt, volume %, destination)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (ruleName.isNotBlank()) {
                        viewModel.addAutomationRule(ruleName, triggerType, triggerValue, actionType, actionPayload)
                        ruleName = ""
                        triggerValue = ""
                        actionPayload = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("add_automation_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" Save Automation Rule")
            }

            Spacer(Modifier.height(10.dp))
            val rules = (automationsState as? UiState.Success)?.data.orEmpty()
            rules.forEach { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${rule.triggerType}: ${rule.triggerValue} -> ${rule.actionType} (${rule.runCount} runs)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.executeAutomationRule(rule, onNavigate) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run rule", tint = EmeraldOnline)
                        }
                        Switch(checked = rule.enabled, onCheckedChange = { viewModel.toggleAutomation(rule) })
                        IconButton(onClick = { viewModel.deleteAutomation(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }

        // Tasks & Reminders
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("TASKS & REMINDERS", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskCategory.entries.forEach { c ->
                    FilterChip(selected = taskCategory == c, onClick = { taskCategory = c }, label = { Text(c.label) })
                }
            }
            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                label = { Text("Task / Reminder Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("task_title_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = taskDue,
                    onValueChange = { taskDue = it },
                    label = { Text("Schedule") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (taskTitle.isNotBlank()) {
                            viewModel.addTask(taskTitle, taskCategory, taskDue)
                            taskTitle = ""
                        }
                    },
                    modifier = Modifier.height(54.dp).testTag("add_task_button")
                ) {
                    Text("Add")
                }
            }

            Spacer(Modifier.height(8.dp))
            val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
            tasks.forEach { task ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(checked = task.completed, onCheckedChange = { viewModel.toggleTask(task) })
                        Column {
                            Text(task.title, style = MaterialTheme.typography.bodyLarge)
                            Text("${task.category} • ${task.dueLabel}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = CrimsonAlert)
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryCentreScreen(
    viewModel: AnisViewModel
) {
    val context = LocalContext.current
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val voiceNotes by viewModel.voiceNotes.collectAsStateWithLifecycle()
    val isRecordingNote by viewModel.voiceEngine.isRecordingNote.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    var search by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MemoryCategory.NOTE) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = viewModel.buildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                viewModel.postBanner("Encrypted/cloud data exported to JSON backup.")
            } catch (e: Exception) {
                viewModel.postBanner("Export failed: ${e.localizedMessage}")
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreBackup(context, uri)
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startOrStopVoiceNoteRecording()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("MEMORY & KNOWLEDGE BASE", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                Text("Long-term context • Encrypted Secret Guard active", style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = profile.memoryEnabled,
                onCheckedChange = { viewModel.updateTogglePreferences(memoryEnabled = it) }
            )
        }

        // Backup & Restore Bar
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("LOCAL ROOM VAULT + JSON BACKUP & RESTORE", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { exportLauncher.launch("anis_2_0_backup.json") },
                    modifier = Modifier.weight(1f).testTag("export_backup_button")
                ) {
                    Text("Export Backup")
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.weight(1f).testTag("restore_backup_button")
                ) {
                    Text("Restore JSON")
                }
            }
        }

        // Add Memory / Note
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SAVE TO ANIS MEMORY", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Content (Passwords/PINs/OTPs are automatically blocked)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("memory_content_input")
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        viewModel.addMemory(title, content, category, emptyList(), pinned = false)
                        title = ""
                        content = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_memory_button")
            ) {
                Text("Save Memory Entry")
            }
        }

        // Voice Notes Manager
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("VOICE NOTES (${voiceNotes.size})", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
                Button(onClick = {
                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (hasMic) viewModel.startOrStopVoiceNoteRecording()
                    else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Icon(if (isRecordingNote) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                    Text(if (isRecordingNote) " Stop" else " Record")
                }
            }
            Spacer(Modifier.height(6.dp))
            if (voiceNotes.isEmpty()) {
                Text("No local voice notes recorded yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                voiceNotes.forEach { note ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.name, style = MaterialTheme.typography.bodyMedium)
                            Text("${note.createdLabel} • ${note.sizeKb} KB", style = MaterialTheme.typography.labelSmall)
                        }
                        Row {
                            IconButton(onClick = { viewModel.playVoiceNote(note.path) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play note", tint = EmeraldOnline)
                            }
                            IconButton(onClick = { viewModel.deleteVoiceNote(note.path) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }

        // Saved Memories Search & List
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search saved memories & knowledge...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("memory_search_input")
        )

        val entries = (memoriesState as? UiState.Success)?.data.orEmpty().filter {
            search.isBlank() || it.title.contains(search, true) || it.content.contains(search, true)
        }
        entries.forEach { item ->
            AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusHudChip(item.category, if (item.pinned) CyberCyan else NeuralViolet)
                    Row {
                        IconButton(onClick = { viewModel.toggleMemoryPin(item) }) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pin memory",
                                tint = if (item.pinned) CyberCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteMemory(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = CrimsonAlert)
                        }
                    }
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(item.content, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
