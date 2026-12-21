package com.example.lara.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.lara.data.AppTab
import com.example.lara.notifications.LaraNotificationHelper
import com.example.lara.ui.screens.HomeScreen
import com.example.lara.ui.screens.MemoryScreen
import com.example.lara.ui.screens.RoutinesScreen
import com.example.lara.ui.screens.SettingsScreen
import com.example.lara.ui.screens.SkillsScreen
import com.example.lara.ui.screens.TasksScreen
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AshSlate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SignalVermilion

@Composable
fun LaraApp(viewModel: LaraViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val skills by viewModel.skills.collectAsStateWithLifecycle()
    val latestBackup by viewModel.latestSkillBackup.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasNotifPermission by remember {
        mutableStateOf(LaraNotificationHelper.hasNotificationPermission(context))
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) viewModel.onOrbTapped()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
    }

    val requestNotifPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = ObsidianBase,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (!uiState.showSettings) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonSurface)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        val items = listOf(
                            Triple(AppTab.HOME, stringResource(R.string.nav_lara), Icons.Rounded.GraphicEq to Icons.Rounded.GraphicEq),
                            Triple(AppTab.TASKS, stringResource(R.string.nav_tasks), Icons.Rounded.Timer to Icons.Outlined.Timer),
                            Triple(AppTab.MEMORY, stringResource(R.string.nav_memory), Icons.Rounded.Psychology to Icons.Outlined.Psychology),
                            Triple(AppTab.SKILLS, stringResource(R.string.nav_skills), Icons.Rounded.AutoAwesome to Icons.Outlined.AutoAwesome),
                            Triple(AppTab.ROUTINES, stringResource(R.string.nav_routines), Icons.Rounded.Route to Icons.Outlined.Route),
                        )
                        items.forEach { (tab, label, iconPair) ->
                            val selected = uiState.selectedTab == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { viewModel.selectTab(tab) },
                                    )
                                    .testTag("nav_${tab.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (selected) iconPair.first else iconPair.second,
                                    contentDescription = label,
                                    tint = if (selected) Alabaster else AshSlate,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = if (selected) Alabaster else AshSlate,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            if (selected) SignalVermilion else androidx.compose.ui.graphics.Color.Transparent,
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.showSettings) {
                SettingsScreen(
                    settings = settings,
                    voices = voices,
                    hasNotificationPermission = hasNotifPermission,
                    onRequestNotificationPermission = requestNotifPermission,
                    onSelectVoice = viewModel::setPreferredVoice,
                    onSelectLanguage = viewModel::setSpeechLanguage,
                    onToggleWakeWord = { enabled ->
                        if (enabled && !hasMicPermission) {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        viewModel.setWakeWordEnabled(enabled)
                    },
                    onToggleConfirmMode = viewModel::setConfirmMode,
                    onToggleAutoSpeak = viewModel::setAutoSpeak,
                    onTestVoice = viewModel::testVoice,
                    onClearAllData = viewModel::clearAllData,
                    onBack = viewModel::closeSettings,
                )
            } else {
                when (uiState.selectedTab) {
                    AppTab.HOME -> HomeScreen(
                        uiState = uiState,
                        settings = settings,
                        rmsLevel = rmsLevel,
                        activeTimer = timers.firstOrNull { it.isRunning && !it.isCompleted },
                        hasMicPermission = hasMicPermission,
                        onRequestMicPermission = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onOrbTap = viewModel::onOrbTapped,
                        onSubmitCommand = viewModel::submitCommand,
                        onToggleWakeWord = viewModel::setWakeWordEnabled,
                        onConfirmPending = viewModel::confirmPendingActions,
                        onCancelPending = viewModel::cancelPendingActions,
                        onOpenSettings = viewModel::openSettings,
                        onDismissBanner = viewModel::clearBanner,
                    )
                    AppTab.TASKS -> TasksScreen(
                        timers = timers,
                        reminders = reminders,
                        notes = notes,
                        hasNotificationPermission = hasNotifPermission,
                        onRequestNotificationPermission = requestNotifPermission,
                        onAddTimer = viewModel::addTimer,
                        onToggleTimer = viewModel::toggleTimerRunning,
                        onResetTimer = viewModel::resetTimer,
                        onDeleteTimer = viewModel::deleteTimer,
                        onAddReminder = viewModel::addReminder,
                        onToggleReminder = viewModel::toggleReminderDone,
                        onDeleteReminder = viewModel::deleteReminder,
                        onAddNote = viewModel::addNote,
                        onDeleteNote = viewModel::deleteNote,
                        onOpenSettings = viewModel::openSettings,
                    )
                    AppTab.MEMORY -> MemoryScreen(
                        memories = memories,
                        onAddMemory = viewModel::addMemory,
                        onDeleteMemory = viewModel::deleteMemory,
                        onOpenSettings = viewModel::openSettings,
                    )
                    AppTab.SKILLS -> SkillsScreen(
                        skills = skills,
                        latestBackup = latestBackup,
                        isSkillBuilding = uiState.isSkillBuilding,
                        bannerText = uiState.lastSkillRunBanner ?: uiState.errorMessage,
                        onDevelopSkill = viewModel::developSkillFromUi,
                        onToggleSkill = viewModel::toggleSkill,
                        onTestSkill = viewModel::testSkill,
                        onDeleteSkill = viewModel::deleteSkill,
                        onRestoreBackup = viewModel::restoreLastSkillBackup,
                        onOpenSettings = viewModel::openSettings,
                    )
                    AppTab.ROUTINES -> RoutinesScreen(
                        routines = routines,
                        onAddRoutine = viewModel::addRoutine,
                        onUpdateRoutine = viewModel::updateRoutine,
                        onToggleRoutine = viewModel::toggleRoutine,
                        onRunRoutineNow = viewModel::runRoutineNow,
                        onDeleteRoutine = viewModel::deleteRoutine,
                        onOpenSettings = viewModel::openSettings,
                    )
                }
            }
        }
    }
}
