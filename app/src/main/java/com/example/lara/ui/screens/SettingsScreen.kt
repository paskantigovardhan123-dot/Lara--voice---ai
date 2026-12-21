package com.example.lara.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import com.example.lara.data.LaraSettings
import com.example.lara.voice.VoiceOption
import com.example.ui.theme.Alabaster
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.InstrumentRed
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.Pewter
import com.example.ui.theme.PhosphorMint
import com.example.ui.theme.SignalVermilion
import com.example.ui.theme.TungstenAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: LaraSettings,
    voices: List<VoiceOption>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectVoice: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleConfirmMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onClearAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Alabaster)
                }
                Column {
                    Text(
                        "SYSTEM",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = SignalVermilion,
                    )
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = Alabaster)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = HairlineSubtle)
            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PhosphorMint.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PhosphorMint)
                    Column {
                        Text("Gemini AI Connected", style = MaterialTheme.typography.titleMedium, color = Alabaster)
                        Text(
                            "Firebase AI Logic + App Check active — no API key needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Pewter,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("BEHAVIOR", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = SignalVermilion)

                    ToggleRow(
                        title = "Always listening (\"Lara\")",
                        subtitle = "Continuously listens while app is open.",
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = onToggleWakeWord,
                        testTag = "settings_wake_switch",
                    )
                    HorizontalDivider(color = HairlineSubtle)
                    ToggleRow(
                        title = "Confirm mode",
                        subtitle = "OFF by default. Ask before launching external apps.",
                        checked = settings.confirmMode,
                        onCheckedChange = onToggleConfirmMode,
                        testTag = "settings_confirm_switch",
                    )
                    HorizontalDivider(color = HairlineSubtle)
                    ToggleRow(
                        title = "Speak every reply",
                        subtitle = "Read replies aloud automatically.",
                        checked = settings.autoSpeak,
                        onCheckedChange = onToggleAutoSpeak,
                        testTag = "settings_autospeak_switch",
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("LANGUAGE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = SignalVermilion)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "auto" to "Auto",
                            "en-IN" to "English",
                            "te-IN" to "తెలుగు",
                            "hi-IN" to "हिन्दी",
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = settings.speechLanguage == code,
                                onClick = { onSelectLanguage(code) },
                                label = { Text(label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Alabaster,
                                    selectedLabelColor = ObsidianBase,
                                    containerColor = ObsidianBase,
                                    labelColor = Pewter,
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("VOICE PICKER", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = SignalVermilion)
                        OutlinedButton(
                            onClick = onTestVoice,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("test_voice_button"),
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Alabaster)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Test", color = Alabaster)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (voices.isEmpty()) {
                        Text(
                            "Device voices load automatically once Text-to-Speech initializes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Pewter,
                        )
                    } else {
                        voices.take(10).forEach { voice ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVoice(voice.name) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = settings.preferredVoiceName == voice.name,
                                    onClick = { onSelectVoice(voice.name) },
                                    colors = RadioButtonDefaults.colors(selectedColor = SignalVermilion),
                                )
                                Text(
                                    text = voice.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Alabaster,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = TungstenAmber)
                            Text(
                                text = if (hasNotificationPermission) "Notifications Enabled" else "Notifications Off",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Alabaster,
                            )
                        }
                        if (!hasNotificationPermission) {
                            TextButton(onClick = onRequestNotificationPermission) { Text("ALLOW", color = TungstenAmber) }
                        }
                    }

                    Button(
                        onClick = { showClearDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InstrumentRed.copy(alpha = 0.16f), contentColor = InstrumentRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Clear All Local Data")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = GraphiteCard,
            title = { Text("Clear all local data?", color = Alabaster) },
            text = { Text("Removes saved memories, notes, timers, reminders, and skills on this device.", color = Pewter) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = InstrumentRed, contentColor = Alabaster),
                    onClick = {
                        onClearAllData()
                        showClearDialog = false
                    },
                ) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = Pewter) } },
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Alabaster)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Pewter)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = SignalVermilion,
                checkedThumbColor = Alabaster,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
