package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnisGlassCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun PowerToolsFocusTrackersTab(
    viewModel: AnisViewModel,
    onNavigate: (String) -> Unit
) {
    val habits by viewModel.habitsState.collectAsStateWithLifecycle()
    val expenses by viewModel.expensesState.collectAsStateWithLifecycle()
    val focusLogs by viewModel.focusSessionsState.collectAsStateWithLifecycle()
    val snippets by viewModel.snippetsState.collectAsStateWithLifecycle()

    // Pomodoro state
    var pomoLabel by remember { mutableStateOf("Deep Coding Sprint") }
    var pomoTotalSec by remember { mutableIntStateOf(25 * 60) }
    var pomoRemainSec by remember { mutableIntStateOf(25 * 60) }
    var pomoRunning by remember { mutableStateOf(false) }

    LaunchedEffect(pomoRunning) {
        while (pomoRunning && pomoRemainSec > 0) {
            delay(1000L)
            pomoRemainSec--
            if (pomoRemainSec == 0) {
                pomoRunning = false
                viewModel.logFocusSession(pomoLabel, pomoTotalSec / 60)
            }
        }
    }

    // Stopwatch state
    var swRunning by remember { mutableStateOf(false) }
    var swMillis by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    LaunchedEffect(swRunning) {
        var last = System.currentTimeMillis()
        while (swRunning) {
            delay(80L)
            val now = System.currentTimeMillis()
            swMillis += (now - last)
            last = now
        }
    }

    // World clock tick
    var clockTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockTick = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Habit / Expense / Snippet inputs
    var habitTitle by remember { mutableStateOf("") }
    var expTitle by remember { mutableStateOf("") }
    var expAmount by remember { mutableStateOf("") }
    var expCat by remember { mutableStateOf("Tech") }
    var snipTitle by remember { mutableStateOf("") }
    var snipContent by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pomodoro Deep Focus Timer
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("POMODORO FOCUS TIMER (${focusLogs.size} SESSIONS)", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = pomoLabel,
                onValueChange = { pomoLabel = it },
                label = { Text("Focus Session Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "%02d:%02d".format(pomoRemainSec / 60, pomoRemainSec % 60),
                style = MaterialTheme.typography.displayMedium,
                color = EmeraldOnline
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pomoRunning = !pomoRunning }) {
                    Text(if (pomoRunning) "Pause" else "Start")
                }
                OutlinedButton(onClick = {
                    pomoRunning = false
                    pomoTotalSec = 25 * 60
                    pomoRemainSec = 25 * 60
                }) { Text("25m Reset") }
                OutlinedButton(onClick = {
                    pomoRunning = false
                    pomoTotalSec = 50 * 60
                    pomoRemainSec = 50 * 60
                }) { Text("50m") }
            }
        }

        // Precision Lap Stopwatch
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("PRECISION LAP STOPWATCH", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            val sec = swMillis / 1000
            val ms = (swMillis % 1000) / 10
            Text("%02d:%02d.%02d".format(sec / 60, sec % 60, ms), style = MaterialTheme.typography.headlineMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { swRunning = !swRunning }) { Text(if (swRunning) "Pause" else "Start") }
                OutlinedButton(onClick = {
                    laps.add(0, "Lap ${laps.size + 1}: %02d:%02d.%02d".format(sec / 60, sec % 60, ms))
                }) { Text("Lap") }
                OutlinedButton(onClick = {
                    swRunning = false
                    swMillis = 0L
                    laps.clear()
                }) { Text("Reset") }
            }
            laps.take(5).forEach { lap ->
                Text(lap, style = MaterialTheme.typography.bodyMedium)
            }
        }

        // World Clock Grid
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("LIVE WORLD CLOCK", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            val zones = listOf("IST (India)" to "Asia/Kolkata", "UTC" to "UTC", "EST (NY)" to "America/New_York", "PST (SF)" to "America/Los_Angeles", "GMT (London)" to "Europe/London", "JST (Tokyo)" to "Asia/Tokyo")
            zones.forEach { (label, tzId) ->
                val sdf = SimpleDateFormat("hh:mm:ss a • EEE dd MMM", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone(tzId)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Text(sdf.format(Date(clockTick)), style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                }
            }
        }

        // Habit Streak Tracker (Room)
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("HABIT STREAK TRACKER (ROOM DB)", style = MaterialTheme.typography.labelMedium, color = EmeraldOnline)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = habitTitle,
                    onValueChange = { habitTitle = it },
                    label = { Text("New Daily Habit") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (habitTitle.isNotBlank()) {
                        viewModel.addHabit(habitTitle)
                        habitTitle = ""
                    }
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add habit")
                }
            }
            Spacer(Modifier.height(6.dp))
            habits.forEach { habit ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(checked = habit.completedToday, onCheckedChange = { viewModel.toggleHabit(habit) })
                        Column {
                            Text(habit.title, style = MaterialTheme.typography.bodyLarge)
                            Text("Streak: ${habit.streak} days", style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteHabit(habit.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete habit", tint = CrimsonAlert)
                    }
                }
            }
        }

        // Quick Expense Ledger (Room)
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            val totalSpend = remember(expenses) { expenses.sumOf { it.amount } }
            Text("EXPENSE LEDGER • TOTAL: ₹%.2f".format(totalSpend), style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("Item") }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(
                    value = expAmount,
                    onValueChange = { expAmount = it },
                    label = { Text("Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.8f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = expCat, onValueChange = { expCat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = {
                    val amt = expAmount.toDoubleOrNull() ?: 0.0
                    if (expTitle.isNotBlank() && amt > 0.0) {
                        viewModel.addExpense(expTitle, amt, expCat)
                        expTitle = ""
                        expAmount = ""
                    }
                }) { Text("Log") }
            }
            Spacer(Modifier.height(6.dp))
            expenses.take(8).forEach { e ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${e.title} (${e.category}) — ₹%.2f".format(e.amount), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.deleteExpense(e.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = CrimsonAlert)
                    }
                }
            }
        }

        // Reusable Snippet & Prompt Vault (Room)
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SNIPPET & AI PROMPT VAULT", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = snipTitle, onValueChange = { snipTitle = it }, label = { Text("Snippet Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = snipContent, onValueChange = { snipContent = it }, label = { Text("Prompt or Code Snippet") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Button(onClick = {
                if (snipTitle.isNotBlank() && snipContent.isNotBlank()) {
                    viewModel.saveSnippet(snipTitle, snipContent)
                    snipTitle = ""
                    snipContent = ""
                }
            }) { Text("Save Snippet") }
            Spacer(Modifier.height(6.dp))
            snippets.forEach { s ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                        Text(s.content.take(90), style = MaterialTheme.typography.bodyMedium)
                    }
                    Row {
                        IconButton(onClick = { viewModel.copyText(s.title, s.content) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = CyberCyan)
                        }
                        IconButton(onClick = {
                            viewModel.submitPromptOrCommand(s.content)
                            onNavigate("chat")
                        }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run with Gemini", tint = EmeraldOnline)
                        }
                        IconButton(onClick = { viewModel.deleteSnippet(s.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}
