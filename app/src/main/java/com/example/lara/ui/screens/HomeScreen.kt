package com.example.lara.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.lara.data.LaraSettings
import com.example.lara.data.OrbState
import com.example.lara.data.TimerEntity
import com.example.lara.data.formatDuration
import com.example.lara.ui.LaraUiState
import com.example.lara.ui.components.LaraOrb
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
import com.example.ui.theme.VoidBlack

@Composable
fun HomeScreen(
    uiState: LaraUiState,
    settings: LaraSettings,
    rmsLevel: Float,
    activeTimer: TimerEntity?,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onOrbTap: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onConfirmPending: () -> Unit,
    onCancelPending: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var commandText by remember { mutableStateOf("") }

    val stateLabel = when (uiState.orbState) {
        OrbState.IDLE -> "STANDBY"
        OrbState.LISTENING -> "REC · LISTENING"
        OrbState.THINKING -> "PROCESSING"
        OrbState.SPEAKING -> "OUTPUT · SPEAKING"
    }

    val stateColor = when (uiState.orbState) {
        OrbState.IDLE -> Pewter
        OrbState.LISTENING -> SignalVermilion
        OrbState.THINKING -> TungstenAmber
        OrbState.SPEAKING -> PhosphorMint
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase),
    ) {
        // Subtle architectural dot-matrix grid (studio acoustic panel look)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 28.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(
                        color = Color(0xFF1F1F24),
                        radius = 1.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal hardware top header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                if (uiState.orbState == OrbState.IDLE) SignalVermilion else stateColor,
                                CircleShape,
                            ),
                    )
                    Column {
                        Text(
                            text = "LARA",
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 3.2.sp),
                            color = Alabaster,
                        )
                        Text(
                            text = "VOICE CONSOLE · EN / TE / HI",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = AshSlate,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (settings.wakeWordEnabled) SignalVermilion.copy(alpha = 0.16f) else GraphiteCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (settings.wakeWordEnabled) SignalVermilion else HairlineBorder,
                        ),
                        modifier = Modifier
                            .clickable {
                                if (!hasMicPermission && !settings.wakeWordEnabled) {
                                    onRequestMicPermission()
                                } else {
                                    onToggleWakeWord(!settings.wakeWordEnabled)
                                }
                            }
                            .testTag("wake_word_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hearing,
                                contentDescription = "Toggle wake word",
                                tint = if (settings.wakeWordEnabled) SignalVermilion else Pewter,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (settings.wakeWordEnabled) "WAKE" else "TAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.wakeWordEnabled) Alabaster else Pewter,
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open Settings",
                            tint = Pewter,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = HairlineSubtle, thickness = 1.dp)

            // Active timer readout strip
            AnimatedVisibility(visible = activeTimer != null) {
                activeTimer?.let { timer ->
                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = TungstenAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = timer.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Alabaster,
                                )
                            }
                            Text(
                                text = formatDuration(timer.remainingSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = TungstenAmber,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Instrument status line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(stateColor, CircleShape),
                )
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                    color = stateColor,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Centerpiece Machined Acoustic Dial
            LaraOrb(
                orbState = uiState.orbState,
                rmsLevel = rmsLevel,
                onClick = {
                    if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else {
                        onOrbTap()
                    }
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mic permission card if needed
            if (!hasMicPermission) {
                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SignalVermilion.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.mic_permission_needed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Alabaster,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onRequestMicPermission,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                            modifier = Modifier.testTag("grant_mic_button"),
                        ) {
                            Text(stringResource(R.string.grant_permission))
                        }
                    }
                }
            }

            // Editorial Tape-Deck Transcript & Reply Console
            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SESSION LOG",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = AshSlate,
                        )
                        Text(
                            text = uiState.lastLanguage.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Pewter,
                        )
                    }
                    HorizontalDivider(color = HairlineSubtle, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(stateColor),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (uiState.liveTranscript.isNotBlank()) {
                                Text(
                                    text = "› ${uiState.liveTranscript}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Pewter,
                                )
                            }
                            Text(
                                text = uiState.lastReply,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Alabaster,
                            )

                            if (uiState.lastActionLabels.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    uiState.lastActionLabels.forEach { label ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = PhosphorMint,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PhosphorMint,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Confirm Mode gate (only shown when toggled ON in Settings)
            AnimatedVisibility(visible = uiState.pendingConfirmation != null) {
                uiState.pendingConfirmation?.let { pending ->
                    Surface(
                        color = GraphiteElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TungstenAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "CONFIRM ACTION",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = TungstenAmber,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            pending.actions.forEach { act ->
                                Text(
                                    text = "— ${act.displayLabel()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Alabaster,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onCancelPending,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("confirm_cancel_button"),
                                ) {
                                    Text("Cancel", color = Pewter)
                                }
                                Button(
                                    onClick = onConfirmPending,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SignalVermilion, contentColor = Alabaster),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("confirm_run_button"),
                                ) {
                                    Text("Execute")
                                }
                            }
                        }
                    }
                }
            }

            // Status / Error toast bar
            AnimatedVisibility(
                visible = uiState.errorMessage != null || uiState.statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val isErr = uiState.errorMessage != null
                val text = uiState.errorMessage ?: uiState.statusBanner.orEmpty()
                val tint = if (isErr) InstrumentRed else PhosphorMint
                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tint,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismissBanner) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss message",
                                tint = tint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal studio macro strip (no wrapping clutter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("YT Comedy", "Open YouTube and search Telugu comedy", Icons.Rounded.PlayArrow),
                    Triple("Start Work", "start work", Icons.Rounded.Timer),
                    Triple("New Skill", "Develop this skill: Convert Celsius to Fahrenheit", Icons.Rounded.AutoAwesome),
                ).forEach { (shortLabel, command, icon) ->
                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.clickable { onSubmitCommand(command) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = SignalVermilion,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Alabaster,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Docked command entry bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = {
                        Text(
                            text = "Type command (EN / తెలుగు / हिन्दी)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshSlate,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commandText.isNotBlank()) {
                                onSubmitCommand(commandText)
                                commandText = ""
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Alabaster,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = GraphiteCard,
                        unfocusedContainerColor = GraphiteCard,
                        focusedTextColor = Alabaster,
                        unfocusedTextColor = Alabaster,
                        cursorColor = SignalVermilion,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_text_input"),
                )
                Surface(
                    color = if (commandText.isNotBlank()) SignalVermilion else GraphiteElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (commandText.isNotBlank()) SignalVermilion else HairlineBorder,
                    ),
                    modifier = Modifier.size(52.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                onSubmitCommand(commandText)
                                commandText = ""
                            }
                        },
                        modifier = Modifier.testTag("send_command_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Send command",
                            tint = if (commandText.isNotBlank()) Alabaster else VoidBlack.copy(alpha = 0f).let { Pewter },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
