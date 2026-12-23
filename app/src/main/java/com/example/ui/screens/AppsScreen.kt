package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ui.StillUiState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InvertedMonoButton
import com.example.ui.components.OutlinedMonoButton
import com.example.ui.components.StillSettingsSheet
import com.example.ui.theme.LocalStillPalette
import com.example.ui.util.FuzzyMatcher
import kotlinx.coroutines.launch

/**
 * Screen 2 of 2: Clear monochrome all-apps launcher with fuzzy search,
 * click-to-activate search bar (no auto-focus/blinking cursor), automatic reset
 * after launching an app, and sectioned Settings sheet via the gear icon.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    uiState: StillUiState,
    resetSearchSignal: Int,
    onSelectStillDefault: () -> Unit,
    onSelectOneUiDefault: () -> Unit,
    onUpdateReminderMinutes: (Int) -> Unit,
    onToggleReminderTargetApp: (InstalledApp) -> Unit,
    onClearReminderTargetApps: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onPreviewBreathWave: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePinApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenAppAlerts: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var selectedAppForSheet by remember { mutableStateOf<InstalledApp?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val resetSearch: () -> Unit = {
        query = ""
        isSearchActive = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    // Reset search & dismiss keyboard whenever parent signals page leave / app switch / resume
    LaunchedEffect(resetSearchSignal) {
        if (resetSearchSignal > 0) {
            resetSearch()
        }
    }

    // Only mount and focus the BasicTextField after user explicitly taps the search bar
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val filteredApps by remember(uiState.allApps, query) {
        derivedStateOf {
            val base = uiState.allApps.filter { !it.isHidden }
            FuzzyMatcher.filterAndRank(base, query)
        }
    }

    val indexLetters by remember(filteredApps, query) {
        derivedStateOf {
            if (query.isNotBlank()) emptyList()
            else filteredApps
                .mapNotNull { it.displayLabel.firstOrNull()?.uppercaseChar() }
                .distinct()
                .sorted()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(14.dp))

            // Header with Settings gear icon opening sectioned settings overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "APPS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${filteredApps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkSubtle,
                    )
                    IconButton(
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            isSearchActive = false
                            showSettingsSheet = true
                        },
                        modifier = Modifier.testTag("configure_home_apps_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = palette.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Monochrome search bar (never auto-focused; click to enter text)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .border(BorderStroke(1.dp, palette.hairlineStrong))
                    .background(palette.surface)
                    .clickable(role = Role.Button) { isSearchActive = true }
                    .padding(horizontal = 16.dp)
                    .testTag("apps_search_container"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (isSearchActive) {
                        if (query.isEmpty()) {
                            Text(
                                text = "search apps…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.inkSubtle,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                            cursorBrush = SolidColor(palette.ink),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("apps_search_input"),
                        )
                    } else {
                        Text(
                            text = if (query.isEmpty()) "search apps…" else query,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (query.isEmpty()) palette.inkSubtle else palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("apps_search_placeholder"),
                        )
                    }
                }
                if (query.isNotEmpty() || isSearchActive) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { resetSearch() }
                            .padding(horizontal = 8.dp),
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

            Spacer(Modifier.height(14.dp))
            HairlineDivider(strong = true)

            // All apps list + A–Z quick jump rail (zero bottom page bars)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        Text(
                            text = if (uiState.isLoadingApps) "loading apps…" else "no matching apps",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (indexLetters.size > 4) 30.dp else 0.dp)
                            .testTag("apps_list"),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .combinedClickable(
                                        onClick = {
                                            resetSearch()
                                            onLaunchApp(app)
                                        },
                                        onLongClick = {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            selectedAppForSheet = app
                                        },
                                    )
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            HairlineDivider()
                        }
                    }

                    if (indexLetters.size > 4) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(26.dp)
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            indexLetters.take(20).forEach { letter ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clickable {
                                            val targetIdx = filteredApps.indexOfFirst {
                                                it.displayLabel.firstOrNull()?.uppercaseChar() == letter
                                            }
                                            if (targetIdx >= 0) {
                                                scope.launch { listState.animateScrollToItem(targetIdx) }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = letter.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkSubtle,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sectioned Settings sheet: Default Home, Reminder interval, and 4 Home Apps picker
    if (showSettingsSheet) {
        StillSettingsSheet(
            allApps = uiState.allApps.filter { !it.isHidden },
            selectedPackages = uiState.selectedHomePackages,
            isStillDefault = uiState.isDefaultLauncher,
            reminderMinutes = uiState.preferences.breathReminderMinutes,
            reminderTargetPackages = uiState.preferences.reminderTargetPackages,
            canDrawOverlays = uiState.canDrawOverlays,
            onSelectStillDefault = onSelectStillDefault,
            onSelectOneUiDefault = onSelectOneUiDefault,
            onUpdateReminderMinutes = onUpdateReminderMinutes,
            onToggleReminderTargetApp = onToggleReminderTargetApp,
            onClearReminderTargetApps = onClearReminderTargetApps,
            onOpenOverlaySettings = onOpenOverlaySettings,
            onPreviewBreathWave = {
                showSettingsSheet = false
                onPreviewBreathWave()
            },
            onToggleApp = onTogglePinApp,
            onDismiss = { showSettingsSheet = false },
        )
    }

    // Quiet long-press app actions sheet
    val sheetApp = selectedAppForSheet?.let { curr ->
        uiState.allApps.find { it.packageName == curr.packageName } ?: curr
    }
    if (sheetApp != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedAppForSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface,
            contentColor = palette.ink,
            dragHandle = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = sheetApp.displayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sheetApp.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(18.dp))
                InvertedMonoButton(
                    text = "OPEN",
                    onClick = {
                        selectedAppForSheet = null
                        resetSearch()
                        onLaunchApp(sheetApp)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedMonoButton(
                    text = if (sheetApp.isPinned) "REMOVE FROM HOME" else "ADD TO HOME (${uiState.selectedHomePackages.size}/4)",
                    selected = sheetApp.isPinned,
                    onClick = { onTogglePinApp(sheetApp) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedMonoButton(
                        text = "APP INFO",
                        onClick = {
                            onOpenAppInfo(sheetApp.packageName)
                            selectedAppForSheet = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedMonoButton(
                        text = "ALERTS",
                        onClick = {
                            onOpenAppAlerts(sheetApp.packageName)
                            selectedAppForSheet = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
