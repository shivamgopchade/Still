package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FilterPreset
import com.example.data.model.FocusMode
import com.example.data.model.InstalledApp
import com.example.data.model.formatCountdown
import com.example.data.model.formatMinutes
import com.example.ui.StillUiState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InvertedMonoButton
import com.example.ui.components.MonoToggleRow
import com.example.ui.components.OutlinedMonoButton
import com.example.ui.components.SectionLabel
import com.example.ui.theme.LocalStillPalette

private val durationOptions = listOf(15, 25, 45, 60, 90)
private val dayLabels = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    uiState: StillUiState,
    onStartFocusMode: (FocusMode, Int?) -> Unit,
    onTogglePauseFocus: () -> Unit,
    onExtendFocus: (Int) -> Unit,
    onEndFocus: () -> Unit,
    onSaveFocusMode: (FocusMode) -> Unit,
    onDeleteFocusMode: (FocusMode) -> Unit,
    onToggleSchedule: (FocusMode, Boolean) -> Unit,
    onToggleAutoScheduleEnabled: () -> Unit,
    onToggleSocialApp: (InstalledApp) -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenAppNotificationSettings: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    var selectedDuration by remember { mutableIntStateOf(45) }
    var editingMode by remember { mutableStateOf<FocusMode?>(null) }
    var showModeEditor by remember { mutableStateOf(false) }
    var showSocialPicker by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "FOCUS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink,
                )
                Text(
                    text = if (uiState.isFocusBlockingActive) "SHIELD ON" else "READY",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (uiState.isFocusBlockingActive) palette.ink else palette.inkMuted,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Active Session Card
            val active = uiState.activeSession
            if (active != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(1.dp, palette.ink))
                        .background(palette.surface)
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = active.modeName.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (active.isPaused) "PAUSED" else "RUNNING",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = formatCountdown(uiState.remainingFocusMillis),
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.ink,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(palette.hairline),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(uiState.focusProgress)
                                .height(2.dp)
                                .background(palette.ink),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hidden social apps: ${uiState.hiddenByFocusApps.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedMonoButton(
                            text = "+15M",
                            onClick = { onExtendFocus(15) },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedMonoButton(
                            text = if (active.isPaused) "RESUME" else "PAUSE",
                            onClick = onTogglePauseFocus,
                            modifier = Modifier.weight(1f),
                        )
                        InvertedMonoButton(
                            text = "END",
                            onClick = onEndFocus,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            } else {
                // Quick duration picker
                SectionLabel(
                    text = "SESSION DURATION",
                    trailingText = "${selectedDuration} MIN",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    durationOptions.forEach { mins ->
                        OutlinedMonoButton(
                            text = "${mins}M",
                            selected = selectedDuration == mins,
                            onClick = { selectedDuration = mins },
                            modifier = Modifier.testTag("duration_${mins}m"),
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            // Time-Blocking Focus Modes
            SectionLabel(
                text = "TIME-BLOCKING MODES",
                trailingText = "${uiState.focusModes.size} PROFILES",
            )
            Spacer(Modifier.height(8.dp))
            HairlineDivider()

            uiState.focusModes.forEach { mode ->
                val isCurrent = active?.modeId == mode.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = mode.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.ink,
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.invertedInk,
                                        modifier = Modifier
                                            .background(palette.invertedBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (mode.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            val meta = buildList {
                                add("${mode.durationMinutes}M DEFAULT")
                                if (mode.scheduledEnabled) {
                                    add("${mode.formatWindow(uiState.preferences.clockFormat)} · ${mode.formatDaysSummary()}")
                                } else {
                                    add("MANUAL")
                                }
                                mode.applyFilterPreset?.let { add(it.displayName) }
                            }
                            Text(
                                text = meta.joinToString("  /  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSubtle,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InvertedMonoButton(
                            text = if (isCurrent) "RESTART" else "ACTIVATE",
                            onClick = { onStartFocusMode(mode, if (active == null) selectedDuration else mode.durationMinutes) },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("activate_mode_${mode.name.lowercase().replace(" ", "_")}"),
                        )
                        OutlinedMonoButton(
                            text = if (mode.scheduledEnabled) "AUTO ON" else "AUTO OFF",
                            selected = mode.scheduledEnabled,
                            onClick = { onToggleSchedule(mode, !mode.scheduledEnabled) },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedMonoButton(
                            text = "EDIT",
                            onClick = {
                                editingMode = mode
                                showModeEditor = true
                            },
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                }
                HairlineDivider()
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedMonoButton(
                    text = "+ NEW MODE",
                    onClick = {
                        editingMode = FocusMode(
                            id = 0L,
                            name = "",
                            description = "",
                            durationMinutes = 45,
                            scheduledEnabled = true,
                            startMinutesOfDay = 14 * 60,
                            endMinutesOfDay = 16 * 60,
                            daysMask = 0b0011111,
                            hideSocialApps = true,
                            blockNotifications = true,
                            applyFilterPreset = FilterPreset.PURE_INK,
                        )
                        showModeEditor = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_focus_mode_button"),
                )
                OutlinedMonoButton(
                    text = "SOCIAL APPS (${uiState.distractingAppsCount})",
                    onClick = { showSocialPicker = true },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("manage_social_apps_button"),
                )
            }

            Spacer(Modifier.height(12.dp))
            MonoToggleRow(
                title = "Auto-activate scheduled blocks",
                subtitle = "Start focus modes automatically inside their time windows",
                checked = uiState.preferences.autoScheduleEnabled,
                onToggle = onToggleAutoScheduleEnabled,
            )

            Spacer(Modifier.height(24.dp))

            // Play-Protect-safe Notification Shield using Android DND + per-app notification settings
            SectionLabel(
                text = "NOTIFICATION SHIELD",
                trailingText = "PRIVACY SAFE",
            )
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, palette.hairlineStrong))
                    .background(palette.surface)
                    .padding(16.dp),
            ) {
                Text(
                    text = "Still never reads your private notifications or messages. Use Do Not Disturb or mute distracting apps directly in Android settings below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedMonoButton(
                    text = "OPEN DO NOT DISTURB →",
                    onClick = onOpenDndSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dnd_settings_button"),
                )
            }

            Spacer(Modifier.height(20.dp))

            val socialApps = uiState.allApps.filter { it.isSocialOrDistracting && !it.isEssential }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MUTE SOCIAL APPS (${socialApps.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
            }
            Spacer(Modifier.height(6.dp))
            HairlineDivider()

            if (socialApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                ) {
                    Text(
                        text = "No distracting apps flagged yet. Tap SOCIAL APPS above to pick apps to hide and mute.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSubtle,
                    )
                }
            } else {
                socialApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onOpenAppNotificationSettings(app.packageName) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = app.formattedLabel(uiState.preferences.appTextCase),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        )
                        Text(
                            text = "ALERTS →",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                        )
                    }
                    HairlineDivider()
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // Create / Edit Focus Mode Sheet
    val modeDraft = editingMode
    if (showModeEditor && modeDraft != null) {
        FocusModeEditorSheet(
            initial = modeDraft,
            clockFormat = uiState.preferences.clockFormat,
            onDismiss = {
                showModeEditor = false
                editingMode = null
            },
            onSave = { updated ->
                onSaveFocusMode(updated)
                showModeEditor = false
                editingMode = null
            },
            onDelete = if (modeDraft.id != 0L) {
                {
                    onDeleteFocusMode(modeDraft)
                    showModeEditor = false
                    editingMode = null
                }
            } else {
                null
            },
        )
    }

    // Social / Distracting Apps Picker Sheet
    if (showSocialPicker) {
        ModalBottomSheet(
            onDismissRequest = { showSocialPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface,
            contentColor = palette.ink,
            dragHandle = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(24.dp),
            ) {
                Text(
                    text = "SOCIAL & DISTRACTING APPS",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Selected apps are removed from the launcher and silenced during Focus Modes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(uiState.allApps.filter { !it.isEssential }, key = { it.packageName }) { app ->
                        MonoToggleRow(
                            title = app.formattedLabel(uiState.preferences.appTextCase),
                            subtitle = if (app.isSocialOrDistracting) "Hidden & silenced in focus mode" else "Allowed",
                            checked = app.isSocialOrDistracting,
                            onToggle = { onToggleSocialApp(app) },
                        )
                        HairlineDivider()
                    }
                }
                Spacer(Modifier.height(14.dp))
                InvertedMonoButton(
                    text = "DONE",
                    onClick = { showSocialPicker = false },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusModeEditorSheet(
    initial: FocusMode,
    clockFormat: com.example.data.model.ClockFormat,
    onDismiss: () -> Unit,
    onSave: (FocusMode) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val palette = LocalStillPalette.current
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var duration by remember { mutableIntStateOf(initial.durationMinutes) }
    var scheduledEnabled by remember { mutableStateOf(initial.scheduledEnabled) }
    var startMinutes by remember { mutableIntStateOf(initial.startMinutesOfDay) }
    var endMinutes by remember { mutableIntStateOf(initial.endMinutesOfDay) }
    var daysMask by remember { mutableIntStateOf(initial.daysMask) }
    var hideSocial by remember { mutableStateOf(initial.hideSocialApps) }
    var blockNotifs by remember { mutableStateOf(initial.blockNotifications) }
    var filterPreset by remember { mutableStateOf(initial.applyFilterPreset) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
        contentColor = palette.ink,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(
                text = if (initial.id == 0L) "NEW FOCUS MODE" else "EDIT FOCUS MODE",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Mode name", style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("e.g. Morning Study", style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairlineStrong,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.ink,
                ),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Short note (optional)", style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairlineStrong,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.ink,
                ),
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel(text = "DEFAULT DURATION", trailingText = "$duration MIN")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedMonoButton(
                    text = "-15M",
                    onClick = { duration = (duration - 15).coerceAtLeast(15) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedMonoButton(
                    text = "+15M",
                    onClick = { duration = (duration + 15).coerceAtMost(240) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))
            HairlineDivider()
            MonoToggleRow(
                title = "Remove social apps",
                subtitle = "Hide distracting apps from launcher while active",
                checked = hideSocial,
                onToggle = { hideSocial = !hideSocial },
            )
            HairlineDivider()
            MonoToggleRow(
                title = "Block addictive notifications",
                subtitle = "Silence alerts and store them in the calm digest",
                checked = blockNotifs,
                onToggle = { blockNotifs = !blockNotifs },
            )
            HairlineDivider()
            MonoToggleRow(
                title = "Schedule time block",
                subtitle = "Activate automatically on chosen days and hours",
                checked = scheduledEnabled,
                onToggle = { scheduledEnabled = !scheduledEnabled },
            )

            if (scheduledEnabled) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("START", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(formatMinutes(startMinutes, clockFormat), style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedMonoButton(
                                text = "-",
                                onClick = { startMinutes = (startMinutes - 30 + 1440) % 1440 },
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedMonoButton(
                                text = "+",
                                onClick = { startMinutes = (startMinutes + 30) % 1440 },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("END", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(formatMinutes(endMinutes, clockFormat), style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedMonoButton(
                                text = "-",
                                onClick = { endMinutes = (endMinutes - 30 + 1440) % 1440 },
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedMonoButton(
                                text = "+",
                                onClick = { endMinutes = (endMinutes + 30) % 1440 },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    dayLabels.forEachIndexed { index, label ->
                        val bit = 1 shl index
                        val activeDay = (daysMask and bit) != 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .background(if (activeDay) palette.invertedBg else palette.background)
                                .border(1.dp, if (activeDay) palette.invertedBg else palette.hairlineStrong)
                                .clickable(role = Role.Checkbox) {
                                    daysMask = daysMask xor bit
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeDay) palette.invertedInk else palette.inkMuted,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel(text = "AUTO MONOCHROME FILTER")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedMonoButton(
                    text = "KEEP CURRENT",
                    selected = filterPreset == null,
                    onClick = { filterPreset = null },
                )
                FilterPreset.entries.forEach { preset ->
                    OutlinedMonoButton(
                        text = preset.displayName,
                        selected = filterPreset == preset,
                        onClick = { filterPreset = preset },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            InvertedMonoButton(
                text = "SAVE MODE",
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            description = description.trim(),
                            durationMinutes = duration,
                            scheduledEnabled = scheduledEnabled,
                            startMinutesOfDay = startMinutes,
                            endMinutesOfDay = endMinutes,
                            daysMask = if (daysMask == 0) 0b1111111 else daysMask,
                            hideSocialApps = hideSocial,
                            blockNotifications = blockNotifs,
                            applyFilterPreset = filterPreset,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (onDelete != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedMonoButton(
                    text = "DELETE MODE",
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedMonoButton(
                text = "CANCEL",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
