package com.example.lara.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lara.data.SkillBackupEntity
import com.example.lara.data.SkillEntity
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AshSlate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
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
fun SkillsScreen(
    skills: List<SkillEntity>,
    latestBackup: SkillBackupEntity?,
    isSkillBuilding: Boolean,
    bannerText: String?,
    onDevelopSkill: (String) -> Unit,
    onToggleSkill: (SkillEntity, Boolean) -> Unit,
    onTestSkill: (SkillEntity, String) -> Unit,
    onDeleteSkill: (SkillEntity) -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var prompt by remember { mutableStateOf("") }
    var inspectSkill by remember { mutableStateOf<SkillEntity?>(null) }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "03 · SKILLS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = SignalVermilion,
                )
                Text("Sandboxed Modules", style = MaterialTheme.typography.headlineMedium, color = Alabaster)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Open Settings", tint = Pewter)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = HairlineSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = GraphiteCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "DEVELOP NEW SKILL",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = Pewter,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("e.g., Split a restaurant bill with tip") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_description_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = !isSkillBuilding && prompt.isNotBlank(),
                        onClick = {
                            onDevelopSkill(prompt)
                            prompt = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("develop_skill_button"),
                    ) {
                        if (isSkillBuilding) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Alabaster)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Building...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Build & Test")
                        }
                    }
                    if (latestBackup != null) {
                        OutlinedButton(
                            onClick = onRestoreBackup,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("restore_backup_button"),
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = TungstenAmber)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rollback", color = TungstenAmber)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !bannerText.isNullOrBlank()) {
            bannerText?.let { msg ->
                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PhosphorMint,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (skills.isEmpty()) {
                item {
                    EmptyCard(
                        Icons.Rounded.AutoAwesome,
                        "No modules installed",
                        "Say \"Lara, develop this skill: ...\" or describe one above.",
                    )
                }
            } else {
                items(skills, key = { it.id }) { skill ->
                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (skill.isEnabled) HairlineBorder else HairlineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skill.name, style = MaterialTheme.typography.titleMedium, color = Alabaster)
                                    Text(
                                        text = dateFmt.format(Date(skill.createdAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AshSlate,
                                    )
                                }
                                Switch(
                                    checked = skill.isEnabled,
                                    onCheckedChange = { onToggleSkill(skill, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = SignalVermilion,
                                        checkedThumbColor = Alabaster,
                                    ),
                                    modifier = Modifier.testTag("skill_switch_${skill.id}"),
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(skill.description, style = MaterialTheme.typography.bodyMedium, color = Pewter)
                            if (skill.lastRunOutput.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "OUT › ${skill.lastRunOutput}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhosphorMint,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = HairlineSubtle)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(onClick = { onTestSkill(skill, skill.testInput) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Test skill", tint = PhosphorMint)
                                }
                                IconButton(onClick = { inspectSkill = skill }) {
                                    Icon(Icons.Rounded.Code, contentDescription = "View skill code", tint = Pewter)
                                }
                                IconButton(onClick = { onDeleteSkill(skill) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete skill", tint = InstrumentRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectSkill?.let { skill ->
        AlertDialog(
            onDismissRequest = { inspectSkill = null },
            containerColor = GraphiteElevated,
            title = { Text(skill.name, color = Alabaster) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SANDBOXED JS FUNCTION(INPUT)", style = MaterialTheme.typography.labelSmall, color = SignalVermilion)
                    Surface(
                        color = ObsidianBase,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = skill.jsCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = Alabaster,
                            modifier = Modifier
                                .padding(12.dp)
                                .horizontalScroll(rememberScrollState()),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectSkill = null }) { Text("Close", color = Alabaster) } },
        )
    }
}
