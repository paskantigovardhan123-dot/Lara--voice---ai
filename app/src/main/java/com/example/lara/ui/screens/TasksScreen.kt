package com.example.lara.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lara.data.NoteEntity
import com.example.lara.data.ReminderEntity
import com.example.lara.data.TimerEntity
import com.example.lara.data.formatDuration
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AshSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.InstrumentRed
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.Pewter
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.TungstenAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    timers: List<TimerEntity>,
    reminders: List<ReminderEntity>,
    notes: List<NoteEntity>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onAddTimer: (String, Int) -> Unit,
    onToggleTimer: (TimerEntity) -> Unit,
    onResetTimer: (TimerEntity) -> Unit,
    onDeleteTimer: (TimerEntity) -> Unit,
    onAddReminder: (String, Long) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var section by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = SignalVermilion,
                contentColor = Alabaster,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("tasks_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add item")
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "01 · TASKS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = SignalVermilion,
                    )
                    Text("Timers & Notes", style = MaterialTheme.typography.headlineMedium, color = Alabaster)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Open Settings", tint = Pewter)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = HairlineSubtle)

            if (!hasNotificationPermission && (section == 0 || section == 1)) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TungstenAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TungstenAmber, modifier = Modifier.size(16.dp))
                            Text("Enable alerts for timers.", style = MaterialTheme.typography.bodyMedium, color = Alabaster)
                        }
                        TextButton(onClick = onRequestNotificationPermission) {
                            Text("ALLOW", color = TungstenAmber, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("TIMERS (${timers.size})", "REMIND (${reminders.size})", "NOTES (${notes.size})").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = section == idx,
                        onClick = { section = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Alabaster,
                            selectedLabelColor = ObsidianBase,
                            containerColor = GraphiteCard,
                            labelColor = Pewter,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = section == idx,
                            borderColor = HairlineBorder,
                            selectedBorderColor = Alabaster,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                when (section) {
                    0 -> {
                        if (timers.isEmpty()) {
                            item {
                                EmptyCard(Icons.Rounded.Timer, "No active timers", "Tap + or say \"Set a 25 minute timer\".")
                            }
                        } else {
                            items(timers, key = { "t-${it.id}" }) { timer ->
                                val progress = if (timer.durationSeconds > 0) {
                                    1f - (timer.remainingSeconds.toFloat() / timer.durationSeconds.toFloat())
                                } else 1f
                                Surface(
                                    color = GraphiteCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (timer.isCompleted) PhosphorMint else HairlineBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text(timer.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pewter)
                                                Text(
                                                    text = if (timer.isCompleted) "DONE" else formatDuration(timer.remainingSeconds),
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = if (timer.isCompleted) PhosphorMint else Alabaster,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = { onToggleTimer(timer) }) {
                                                    Icon(
                                                        imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (timer.isRunning) "Pause timer" else "Start timer",
                                                        tint = SignalVermilion,
                                                    )
                                                }
                                                IconButton(onClick = { onResetTimer(timer) }) {
                                                    Icon(Icons.Rounded.Replay, contentDescription = "Reset timer", tint = Pewter)
                                                }
                                                IconButton(onClick = { onDeleteTimer(timer) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete timer", tint = AshSlate)
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { progress.coerceIn(0f, 1f) },
                                            color = if (timer.isCompleted) PhosphorMint else SignalVermilion,
                                            trackColor = HairlineBorder,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .background(HairlineBorder),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (reminders.isEmpty()) {
                            item {
                                EmptyCard(Icons.Rounded.Alarm, "No reminders scheduled", "Tap + or say \"Remind me in 30 minutes\".")
                            }
                        } else {
                            val fmt = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
                            items(reminders, key = { "r-${it.id}" }) { r ->
                                Surface(
                                    color = GraphiteCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(onClick = { onToggleReminder(r) }) {
                                            Icon(
                                                imageVector = if (r.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle reminder complete",
                                                tint = if (r.isCompleted) PhosphorMint else TungstenAmber,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = r.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (r.isCompleted) AshSlate else Alabaster,
                                                textDecoration = if (r.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            )
                                            Text(
                                                text = fmt.format(Date(r.triggerAtMillis)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Pewter,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteReminder(r) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = InstrumentRed)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (notes.isEmpty()) {
                            item {
                                EmptyCard(Icons.Rounded.StickyNote2, "No notes recorded", "Tap + or say \"Note: buy groceries\".")
                            }
                        } else {
                            val fmt = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
                            items(notes, key = { "n-${it.id}" }) { note ->
                                Surface(
                                    color = GraphiteCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(note.title, style = MaterialTheme.typography.titleMedium, color = Alabaster)
                                            if (note.body.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(note.body, style = MaterialTheme.typography.bodyMedium, color = Pewter)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(fmt.format(Date(note.createdAt)), style = MaterialTheme.typography.labelSmall, color = AshSlate)
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = InstrumentRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        when (section) {
            0 -> AddTimerDialog(
                onDismiss = { showAddDialog = false },
                onSave = { label, mins ->
                    onAddTimer(label, mins * 60)
                    showAddDialog = false
                },
            )
            1 -> AddReminderDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, mins ->
                    onAddReminder(title, mins)
                    showAddDialog = false
                },
            )
            else -> AddNoteDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, body ->
                    onAddNote(title, body)
                    showAddDialog = false
                },
            )
        }
    }
}

@Composable
fun EmptyCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Surface(
        color = GraphiteCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = AshSlate, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Alabaster)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Pewter)
        }
    }
}

@Composable
private fun AddTimerDialog(onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var label by remember { mutableStateOf("Focus") }
    var minutes by remember { mutableStateOf("25") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text("New Timer", color = Alabaster) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true)
                OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter { c -> c.isDigit() } }, label = { Text("Minutes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                onClick = { onSave(label, (minutes.toIntOrNull() ?: 5).coerceIn(1, 720)) },
            ) { Text("Start") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Pewter) } },
    )
}

@Composable
private fun AddReminderDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("15") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text("New Reminder", color = Alabaster) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What to remind") }, singleLine = true)
                OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter { c -> c.isDigit() } }, label = { Text("In how many minutes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                onClick = { onSave(title.ifBlank { "Reminder" }, (minutes.toLongOrNull() ?: 15L).coerceAtLeast(1L)) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Pewter) } },
    )
}

@Composable
private fun AddNoteDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text("New Note", color = Alabaster) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Note details") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                onClick = { onSave(title.ifBlank { "Note" }, body) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Pewter) } },
    )
}
