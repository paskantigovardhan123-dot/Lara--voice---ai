package com.example.lara.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lara.data.RoutineCodec
import com.example.lara.data.RoutineEntity
import com.example.lara.data.RoutineStep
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

@Composable
fun RoutinesScreen(
    routines: List<RoutineEntity>,
    onAddRoutine: (String, List<RoutineStep>) -> Unit,
    onUpdateRoutine: (RoutineEntity, String, List<RoutineStep>) -> Unit,
    onToggleRoutine: (RoutineEntity, Boolean) -> Unit,
    onRunRoutineNow: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRoutine = null
                    showDialog = true
                },
                containerColor = SignalVermilion,
                contentColor = Alabaster,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("routines_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add routine")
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
                        "04 · ROUTINES",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = SignalVermilion,
                    )
                    Text("Command Macros", style = MaterialTheme.typography.headlineMedium, color = Alabaster)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Open Settings", tint = Pewter)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = HairlineSubtle)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (routines.isEmpty()) {
                    item {
                        EmptyCard(
                            Icons.Rounded.Route,
                            "No command macros",
                            "Map a phrase like \"start work\" to open YouTube and set a 25 minute timer.",
                        )
                    }
                } else {
                    items(routines, key = { it.id }) { routine ->
                        val steps = remember(routine.stepsJson) { RoutineCodec.decode(routine.stepsJson) }
                        Surface(
                            color = GraphiteCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("“${routine.triggerPhrase}”", style = MaterialTheme.typography.titleMedium, color = Alabaster)
                                        Text("${steps.size} STEP${if (steps.size == 1) "" else "S"}", style = MaterialTheme.typography.labelSmall, color = AshSlate)
                                    }
                                    Switch(
                                        checked = routine.isEnabled,
                                        onCheckedChange = { onToggleRoutine(routine, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = SignalVermilion,
                                            checkedThumbColor = Alabaster,
                                        ),
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                steps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "0${idx + 1}  ${step.toLaraAction().displayLabel()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Pewter,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = HairlineSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    IconButton(onClick = { onRunRoutineNow(routine) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run routine", tint = PhosphorMint)
                                    }
                                    IconButton(
                                        onClick = {
                                            editingRoutine = routine
                                            showDialog = true
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit routine", tint = Pewter)
                                    }
                                    IconButton(onClick = { onDeleteRoutine(routine.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete routine", tint = InstrumentRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        RoutineEditorDialog(
            existing = editingRoutine,
            onDismiss = { showDialog = false },
            onSave = { trigger, steps ->
                val target = editingRoutine
                if (target == null) {
                    onAddRoutine(trigger, steps)
                } else {
                    onUpdateRoutine(target, trigger, steps)
                }
                showDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineEditorDialog(
    existing: RoutineEntity?,
    onDismiss: () -> Unit,
    onSave: (String, List<RoutineStep>) -> Unit,
) {
    var trigger by remember { mutableStateOf(existing?.triggerPhrase.orEmpty()) }
    val steps = remember {
        mutableStateListOf<RoutineStep>().apply {
            if (existing != null) addAll(RoutineCodec.decode(existing.stepsJson))
            if (isEmpty()) add(RoutineStep("open_app", "youtube"))
        }
    }
    var newAction by remember { mutableStateOf("open_app") }
    var newTarget by remember { mutableStateOf("youtube") }
    var newMinutes by remember { mutableStateOf("25") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text(if (existing == null) "New Routine" else "Edit Routine", color = Alabaster) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("When I say...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("STEPS", style = MaterialTheme.typography.labelSmall, color = SignalVermilion)
                steps.forEachIndexed { idx, s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${idx + 1}. ${s.toLaraAction().displayLabel()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Alabaster,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { steps.removeAt(idx) }) {
                            Text("Remove", color = InstrumentRed)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("open_app" to "Open App", "set_timer" to "Timer", "search_youtube" to "YT Search", "add_note" to "Note").forEach { (id, lbl) ->
                        FilterChip(
                            selected = newAction == id,
                            onClick = { newAction = id },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                if (newAction == "set_timer") {
                    OutlinedTextField(
                        value = newMinutes,
                        onValueChange = { newMinutes = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                    )
                } else {
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { newTarget = it },
                        label = { Text(if (newAction == "open_app") "App (youtube, spotify, maps...)" else "Query or text") },
                        singleLine = true,
                    )
                }
                OutlinedButton(
                    onClick = {
                        val added = when (newAction) {
                            "set_timer" -> {
                                val mins = (newMinutes.toIntOrNull() ?: 25).coerceIn(1, 720)
                                RoutineStep("set_timer", "Focus", """{"seconds":${mins * 60},"label":"Focus"}""")
                            }
                            "search_youtube" -> RoutineStep("search_youtube", newTarget, """{"query":"${newTarget.replace("\"", "")}"}""")
                            "add_note" -> RoutineStep("add_note", newTarget, """{"title":"$newTarget","body":"Routine note"}""")
                            else -> RoutineStep("open_app", newTarget.ifBlank { "youtube" })
                        }
                        steps.add(added)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add Step", color = Alabaster)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                enabled = trigger.isNotBlank() && steps.isNotEmpty(),
                onClick = { onSave(trigger, steps.toList()) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Pewter) } },
    )
}
