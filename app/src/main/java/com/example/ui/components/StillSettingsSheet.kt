package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InstalledApp
import com.example.ui.theme.LocalStillPalette
import com.example.ui.util.FuzzyMatcher

private val REMINDER_PRESETS = listOf(5, 10, 15, 20, 30)

/**
 * Minimal sectioned Settings bottom sheet:
 * - HOME     (Still / Default sliding switch)
 * - REMINDER (Interval, Overlay toggle, Reminder apps picker, Preview)
 * - DOCK     (Searchable picker for up to 4 Home screen apps)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StillSettingsSheet(
    allApps: List<InstalledApp>,
    selectedPackages: Set<String>,
    isStillDefault: Boolean,
    reminderMinutes: Int,
    reminderTargetPackages: Set<String>,
    canDrawOverlays: Boolean,
    onSelectStillDefault: () -> Unit,
    onSelectOneUiDefault: () -> Unit,
    onUpdateReminderMinutes: (Int) -> Unit,
    onToggleReminderTargetApp: (InstalledApp) -> Unit,
    onClearReminderTargetApps: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onPreviewBreathWave: () -> Unit,
    onToggleApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStillPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val pickerFocusRequester = remember { FocusRequester() }
    val reminderFocusRequester = remember { FocusRequester() }
    val sheetListState = rememberLazyListState()

    var pickerQuery by remember { mutableStateOf("") }
    var isPickerSearchActive by remember { mutableStateOf(false) }

    var showReminderAppsPicker by remember { mutableStateOf(false) }
    var reminderQuery by remember { mutableStateOf("") }
    var isReminderSearchActive by remember { mutableStateOf(false) }

    LaunchedEffect(isPickerSearchActive) {
        if (isPickerSearchActive) {
            sheetListState.animateScrollToItem(index = 2)
            pickerFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(isReminderSearchActive) {
        if (isReminderSearchActive) {
            reminderFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val matchingHomeApps by remember(allApps, pickerQuery, selectedPackages) {
        derivedStateOf {
            val trimmed = pickerQuery.trim()
            if (trimmed.isEmpty()) {
                allApps.sortedWith(
                    compareByDescending<InstalledApp> { it.packageName in selectedPackages }
                        .thenBy { it.displayLabel.lowercase() }
                )
            } else {
                FuzzyMatcher.filterAndRank(allApps, trimmed)
            }
        }
    }

    val matchingReminderApps by remember(allApps, reminderQuery, reminderTargetPackages) {
        derivedStateOf {
            val trimmed = reminderQuery.trim()
            if (trimmed.isEmpty()) {
                allApps.sortedWith(
                    compareByDescending<InstalledApp> { it.packageName in reminderTargetPackages }
                        .thenBy { it.displayLabel.lowercase() }
                )
            } else {
                FuzzyMatcher.filterAndRank(allApps, trimmed)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
        contentColor = palette.ink,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (showReminderAppsPicker) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    reminderQuery = ""
                                    isReminderSearchActive = false
                                    showReminderAppsPicker = false
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("reminder_apps_back_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("←", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        }
                        Text(
                            text = "APPS",
                            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp),
                            color = palette.ink,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (reminderTargetPackages.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) { onClearReminderTargetApps() }
                                    .padding(horizontal = 10.dp)
                                    .testTag("reminder_apps_clear_all"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "CLEAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("reminder_apps_done_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "DONE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.ink,
                            )
                        }
                    }
                }

                Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                    HairlineDivider(strong = true)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(Modifier.height(14.dp))
                    SheetSearchBar(
                        query = reminderQuery,
                        isActive = isReminderSearchActive,
                        focusRequester = reminderFocusRequester,
                        onActivate = { isReminderSearchActive = true },
                        onQueryChange = { reminderQuery = it },
                        onClear = {
                            reminderQuery = ""
                            isReminderSearchActive = false
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                        onSearchAction = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                        testTag = "reminder_apps_search_input",
                    )

                    Spacer(Modifier.height(10.dp))
                    HairlineDivider()

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(matchingReminderApps, key = { it.packageName }) { app ->
                            SelectableAppRow(
                                label = app.displayLabel,
                                isSelected = app.packageName in reminderTargetPackages,
                                onClick = { onToggleReminderTargetApp(app) },
                            )
                            HairlineDivider()
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp),
                        color = palette.ink,
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("settings_done_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "DONE",
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.ink,
                        )
                    }
                }

                Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                    HairlineDivider(strong = true)
                }

                LazyColumn(
                    state = sheetListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
                ) {
                    // Index 0: HOME
                    item(key = "section_default_home") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SettingsSectionLabel(text = "HOME")
                                SlidingDefaultHomeChip(
                                    isStillSelected = isStillDefault,
                                    onSelectStill = onSelectStillDefault,
                                    onSelectOneUi = onSelectOneUiDefault,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            HairlineDivider()
                        }
                    }

                    // Index 1: REMINDER
                    item(key = "section_reminder") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SettingsSectionLabel(text = "REMINDER")
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            onPreviewBreathWave()
                                        }
                                        .padding(horizontal = 4.dp)
                                        .testTag("preview_breath_wave_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "PREVIEW",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                        color = palette.inkMuted,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${reminderMinutes}m",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("reminder_interval_value"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .border(1.dp, palette.hairlineStrong)
                                            .background(palette.background)
                                            .clickable(role = Role.Button) {
                                                if (reminderMinutes > 1) onUpdateReminderMinutes(reminderMinutes - 1)
                                            }
                                            .testTag("reminder_decrease_button"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("−", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .border(1.dp, palette.hairlineStrong)
                                            .background(palette.background)
                                            .clickable(role = Role.Button) {
                                                if (reminderMinutes < 60) onUpdateReminderMinutes(reminderMinutes + 1)
                                            }
                                            .testTag("reminder_increase_button"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("+", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                REMINDER_PRESETS.forEach { preset ->
                                    val isSelected = preset == reminderMinutes
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .background(if (isSelected) palette.invertedBg else palette.background)
                                            .border(1.dp, if (isSelected) palette.invertedBg else palette.hairlineStrong)
                                            .clickable(role = Role.RadioButton) { onUpdateReminderMinutes(preset) }
                                            .testTag("reminder_preset_$preset"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${preset}m",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = if (isSelected) palette.invertedInk else palette.inkMuted,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            SettingsActionRow(
                                title = "Overlay",
                                badge = if (canDrawOverlays) "ON" else "OFF",
                                highlighted = canDrawOverlays,
                                onClick = onOpenOverlaySettings,
                                testTag = "reminder_overlay_permission_row",
                            )

                            SettingsActionRow(
                                title = "Apps",
                                badge = if (reminderTargetPackages.isEmpty()) "ALL" else "${reminderTargetPackages.size}",
                                highlighted = reminderTargetPackages.isNotEmpty(),
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    isPickerSearchActive = false
                                    showReminderAppsPicker = true
                                },
                                testTag = "reminder_apps_row",
                            )

                            Spacer(Modifier.height(10.dp))
                            HairlineDivider()
                        }
                    }

                    // Index 2: HOME APPS (snaps to top when tapped)
                    item(key = "section_home_apps_search") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SettingsSectionLabel(text = "HOME APPS")
                                Text(
                                    text = "${selectedPackages.size}/4",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted,
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            SheetSearchBar(
                                query = pickerQuery,
                                isActive = isPickerSearchActive,
                                focusRequester = pickerFocusRequester,
                                onActivate = { isPickerSearchActive = true },
                                onQueryChange = { pickerQuery = it },
                                onClear = {
                                    pickerQuery = ""
                                    isPickerSearchActive = false
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                },
                                onSearchAction = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                },
                                testTag = "home_apps_picker_search",
                            )

                            Spacer(Modifier.height(10.dp))
                            HairlineDivider()
                        }
                    }

                    items(matchingHomeApps, key = { it.packageName }) { app ->
                        SelectableAppRow(
                            label = app.displayLabel,
                            isSelected = app.packageName in selectedPackages,
                            onClick = { onToggleApp(app) },
                        )
                        HairlineDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    val palette = LocalStillPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = palette.inkMuted,
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    badge: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalStillPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { onClick() }
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.ink,
        )
        Box(
            modifier = Modifier
                .background(if (highlighted) palette.invertedBg else palette.background)
                .border(1.dp, if (highlighted) palette.invertedBg else palette.hairlineStrong)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) palette.invertedInk else palette.inkMuted,
            )
        }
    }
}

@Composable
private fun SheetSearchBar(
    query: String,
    isActive: Boolean,
    focusRequester: FocusRequester,
    onActivate: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSearchAction: () -> Unit,
    testTag: String,
) {
    val palette = LocalStillPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(BorderStroke(1.dp, palette.hairlineStrong))
            .background(palette.background)
            .clickable { onActivate() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (isActive) {
                if (query.isEmpty()) {
                    Text(
                        text = "search…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSubtle,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchAction() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag(testTag),
                )
            } else {
                Text(
                    text = if (query.isEmpty()) "search…" else query,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (query.isEmpty()) palette.inkSubtle else palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (query.isNotEmpty() || isActive) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onClear() }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "CLEAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun SelectableAppRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStillPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Checkbox) { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            ),
            color = if (isSelected) palette.ink else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Box(
            modifier = Modifier
                .background(if (isSelected) palette.invertedBg else palette.background)
                .border(1.dp, if (isSelected) palette.invertedBg else palette.hairlineStrong)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isSelected) "ON" else "ADD",
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) palette.invertedInk else palette.inkMuted,
            )
        }
    }
}
