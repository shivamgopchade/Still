package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDailyTimerRepository
import com.example.data.BreathOverlayManager
import com.example.data.BreathReminderTracker
import com.example.data.InstalledAppsRepository
import com.example.data.RawInstalledApp
import com.example.data.SystemMonochromeController
import com.example.widget.StillSwitchWidgetProvider
import com.example.data.local.AppOverrideEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.StillDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.ActiveFocusSession
import com.example.data.model.AppCategoryHeuristic
import com.example.data.model.AppTextCase
import com.example.data.model.ClockFormat
import com.example.data.model.FilterPreset
import com.example.data.model.FocusMode
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherPreferences
import com.example.data.model.MonochromeFilterConfig
import com.example.data.model.SuppressedNotification
import com.example.data.model.ThemePolarity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

@Immutable
data class MindfulLaunchRequest(
    val app: InstalledApp,
    val totalSeconds: Int,
    val remainingSeconds: Int,
)

@Immutable
data class AppUsageStat(
    val packageName: String,
    val label: String,
    val millis: Long,
)

@Immutable
data class StillUiState(
    val preferences: LauncherPreferences = LauncherPreferences(),
    val allApps: List<InstalledApp> = emptyList(),
    val focusModes: List<FocusMode> = emptyList(),
    val activeSession: ActiveFocusSession? = null,
    val remainingFocusMillis: Long = 0L,
    val suppressedNotifications: List<SuppressedNotification> = emptyList(),
    val unreadSuppressedCount: Int = 0,
    val nowMillis: Long = System.currentTimeMillis(),
    val batteryPercent: Int = -1,
    val isDefaultLauncher: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val hasSystemGrayscalePermission: Boolean = false,
    val isSystemGrayscaleEnabled: Boolean = false,
    val adbGrantCommand: String = "",
    val emergencyBreakEndsAtMillis: Long = 0L,
    val mindfulLaunchRequest: MindfulLaunchRequest? = null,
    val isLoadingApps: Boolean = true,
    val statusMessage: String? = null,
    val showBreathIsland: Boolean = false,
    val showBreathWaveOverlay: Boolean = false,
    val breathDismissCount: Int = 0,
    val canDrawOverlays: Boolean = false,
    val showClockSeconds: Boolean = false,
    val dailyAppUsage: Map<String, Long> = emptyMap(),
) {
    val totalDailyUsageMillis: Long
        get() = dailyAppUsage.values.sum()

    val dailyUsageStats: List<AppUsageStat>
        get() {
            if (dailyAppUsage.isEmpty()) return emptyList()
            val labelsByPkg = allApps.associate { it.packageName to it.displayLabel }
            return dailyAppUsage.entries
                .filter { it.value > 0L }
                .map { (pkg, millis) ->
                    AppUsageStat(
                        packageName = pkg,
                        label = labelsByPkg[pkg] ?: pkg.substringAfterLast('.'),
                        millis = millis,
                    )
                }
                .sortedByDescending { it.millis }
        }
    val isEmergencyBreakActive: Boolean
        get() = emergencyBreakEndsAtMillis > nowMillis

    val isFocusBlockingActive: Boolean
        get() = activeSession != null && !activeSession.isPaused && !isEmergencyBreakActive

    val effectiveFilter: MonochromeFilterConfig
        get() {
            val base = preferences.filter
            val focusPreset = activeSession?.takeIf { !it.isPaused }?.applyFilterPreset
            return if (base.enabled && focusPreset != null) {
                base.copy(
                    preset = focusPreset,
                    desaturation = focusPreset.desaturation,
                    contrast = focusPreset.contrast,
                    brightness = focusPreset.brightness,
                    warmTint = focusPreset.warmTint,
                    coolTint = focusPreset.coolTint,
                    grainEnabled = focusPreset.grain,
                )
            } else {
                base
            }
        }

    fun isAppBlockedByFocus(app: InstalledApp): Boolean {
        val session = activeSession ?: return false
        if (session.isPaused || isEmergencyBreakActive) return false
        if (app.isEssential) return false
        if (app.packageName in session.blockedPackages) return true
        return session.hideSocialApps && app.isSocialOrDistracting
    }

    val visibleApps: List<InstalledApp>
        get() = allApps.filter { app -> !app.isHidden && !isAppBlockedByFocus(app) }

    val hiddenByFocusApps: List<InstalledApp>
        get() = allApps.filter { app -> !app.isHidden && isAppBlockedByFocus(app) }

    val pinnedHomeApps: List<InstalledApp>
        get() {
            val base = allApps.filter { !it.isHidden }
            val explicit = base.filter { it.isPinned }.take(4)
            if (explicit.isNotEmpty()) return explicit
            val defaults = base.filter { it.isEssential }.take(4)
            return if (defaults.isNotEmpty()) defaults else base.take(4)
        }

    val selectedHomePackages: Set<String>
        get() = allApps.filter { it.isPinned }.map { it.packageName }.toSet()

    /**
     * Exact 12-hour clockwise position (0.0 at 12:00 AM / 12:00 PM top -> 0.5 at 6:00 bottom -> 1.0).
     */
    val hourHand12Fraction: Float
        get() {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val hours12 = (cal.get(Calendar.HOUR_OF_DAY) % 12) +
                (cal.get(Calendar.MINUTE) / 60f) +
                (cal.get(Calendar.SECOND) / 3600f)
            return (hours12 / 12f).coerceIn(0f, 1f)
        }

    /** True during PM (12:00 PM – 11:59 PM): pure black; False during AM (12:00 AM – 11:59 AM): dark gray shade */
    val isNightCycle: Boolean
        get() {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            return hour >= 12
        }

    /**
     * Remaining fraction (1.0f -> 0.0f) inside the current 12-hour block:
     * - Day:   06:00 (1.0 full black circle) -> 18:00 (0.0 vanished)
     * - Night: 18:00 (1.0 full white circle) -> 06:00 (0.0 vanished)
     */
    val cycleRemainingFraction: Float
        get() {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val secondsSinceMidnight =
                cal.get(Calendar.HOUR_OF_DAY) * 3600f +
                    cal.get(Calendar.MINUTE) * 60f +
                    cal.get(Calendar.SECOND)
            val twelveHoursSeconds = 12f * 3600f
            val elapsedInCycle = when {
                secondsSinceMidnight >= 6f * 3600f && secondsSinceMidnight < 18f * 3600f ->
                    secondsSinceMidnight - 6f * 3600f
                secondsSinceMidnight >= 18f * 3600f ->
                    secondsSinceMidnight - 18f * 3600f
                else ->
                    secondsSinceMidnight + 6f * 3600f
            }
            return (1f - (elapsedInCycle / twelveHoursSeconds)).coerceIn(0f, 1f)
        }

    val distractingAppsCount: Int
        get() = allApps.count { it.isSocialOrDistracting && !it.isEssential }

    val focusProgress: Float
        get() {
            val session = activeSession ?: return 0f
            val total = (session.endsAtMillis - session.startedAtMillis).coerceAtLeast(1L)
            val elapsed = (total - remainingFocusMillis).coerceIn(0L, total)
            return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

class StillViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StillDatabase.getInstance(application)
    private val overrideDao = database.appOverrideDao()
    private val focusModeDao = database.focusModeDao()
    private val notificationDao = database.suppressedNotificationDao()
    private val prefsRepo = PreferencesRepository(application)
    private val appsRepo = InstalledAppsRepository(application)
    private val systemMono = SystemMonochromeController(application)
    private val breathOverlay = BreathOverlayManager(application)
    private val dailyTimerRepo = AppDailyTimerRepository(application)

    private val rawAppsFlow = MutableStateFlow<List<RawInstalledApp>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(true)
    private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val batteryFlow = MutableStateFlow(-1)
    private val defaultLauncherFlow = MutableStateFlow(false)
    private val notificationAccessFlow = MutableStateFlow(false)
    private val hasSysGrayPermFlow = MutableStateFlow(false)
    private val isSysGrayOnFlow = MutableStateFlow(false)
    private val canDrawOverlaysFlow = MutableStateFlow(false)
    private val emergencyBreakEndsFlow = MutableStateFlow(0L)
    private val mindfulLaunchFlow = MutableStateFlow<MindfulLaunchRequest?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val showBreathIslandFlow = MutableStateFlow(false)
    private val showBreathWaveOverlayFlow = MutableStateFlow(false)
    private val breathDismissCountFlow = MutableStateFlow(0)
    private val showClockSecondsFlow = MutableStateFlow(false)
    private val dailyUsageFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
    private var hasLaunchedTargetApp = false
    private val breathTracker: BreathReminderTracker = BreathReminderTracker(
        context = application,
        onScreenOff = {
            dailyTimerRepo.pauseSession()
            breathOverlay.setTimerIslandTemporarilyHidden(true)
        },
        onScreenOn = {
            if (dailyTimerRepo.activePackage != null) {
                dailyTimerRepo.resumeSession()
                breathOverlay.setTimerIslandTemporarilyHidden(false)
            }
        },
        onReminderTriggered = {
            if (showBreathWaveOverlayFlow.value || breathOverlay.isShowingAny) {
                true
            } else {
                val shownSystemOverlay = breathOverlay.showReminderPopup {
                    dismissBreathIsland()
                }
                if (!shownSystemOverlay) {
                    showBreathIslandFlow.value = true
                }
                shownSystemOverlay
            }
        },
    )

    private val _uiState = MutableStateFlow(StillUiState())
    val uiState: StateFlow<StillUiState> = _uiState.asStateFlow()

    init {
        breathTracker.register()
        dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
        viewModelScope.launch {
            prefsRepo.breathDismissCountFlow.collect { count ->
                breathDismissCountFlow.value = count
            }
        }
        seedDefaultsAndLoadApps()
        observeCombinedState()
        startTicker()
    }

    override fun onCleared() {
        super.onCleared()
        breathTracker.unregister()
        dailyTimerRepo.stopSession()
        breathOverlay.dismissAll()
    }

    fun openOverlayPermissionSettings() {
        breathOverlay.openOverlayPermissionSettings()
    }

    fun dismissBreathIsland() {
        showBreathIslandFlow.value = false
        breathOverlay.dismissPopup()
        val next = breathDismissCountFlow.value + 1
        if (next > 3) {
            breathDismissCountFlow.value = 0
            viewModelScope.launch { prefsRepo.setBreathDismissCount(0) }
            val shownSystemWave = breathOverlay.showWaveOverlay(durationSeconds = 12) {
                completeBreathWaveOverlay()
            }
            if (!shownSystemWave) {
                showBreathWaveOverlayFlow.value = true
            }
        } else {
            breathDismissCountFlow.value = next
            breathTracker.resetTimer()
            viewModelScope.launch { prefsRepo.setBreathDismissCount(next) }
        }
    }

    fun completeBreathWaveOverlay() {
        showBreathWaveOverlayFlow.value = false
        breathOverlay.dismissWave()
        breathDismissCountFlow.value = 0
        breathTracker.resetTimer()
        viewModelScope.launch { prefsRepo.setBreathDismissCount(0) }
    }

    fun previewBreathWaveOverlay() {
        showBreathIslandFlow.value = false
        breathOverlay.dismissPopup()
        showBreathWaveOverlayFlow.value = true
    }

    fun setBreathReminderMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        breathTracker.resetTimer()
        viewModelScope.launch {
            prefsRepo.setBreathReminderMinutes(clamped)
            postStatus("Reminder set · ${clamped}m")
        }
    }

    fun toggleReminderTargetApp(app: InstalledApp) {
        viewModelScope.launch {
            val current = _uiState.value.preferences.reminderTargetPackages
            val next = if (app.packageName in current) current - app.packageName else current + app.packageName
            prefsRepo.setReminderTargetPackages(next)
            if (next.isEmpty() || dailyTimerRepo.activePackage !in next) {
                dailyTimerRepo.stopSession()
                breathOverlay.hideTimerIsland()
                dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
            }
            // When returning to empty -> all active use; when selecting apps while on Home -> wait for launch
            breathTracker.setTargetActive(next.isEmpty())
        }
    }

    fun clearReminderTargetApps() {
        viewModelScope.launch {
            prefsRepo.setReminderTargetPackages(emptySet())
            dailyTimerRepo.stopSession()
            breathOverlay.hideTimerIsland()
            dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
            breathTracker.setTargetActive(true)
            postStatus("Reminder set for all active use")
        }
    }

    fun onReturnedToHome() {
        hasLaunchedTargetApp = false
        dailyTimerRepo.stopSession()
        breathOverlay.hideTimerIsland()
        dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
        val targets = _uiState.value.preferences.reminderTargetPackages
        if (targets.isNotEmpty()) {
            breathTracker.setTargetActive(false)
        } else {
            breathTracker.setTargetActive(true)
        }
    }

    fun toggleClockSeconds() {
        showClockSecondsFlow.update { !it }
    }

    private fun seedDefaultsAndLoadApps() {
        viewModelScope.launch {
            if (focusModeDao.count() == 0) {
                focusModeDao.insertAll(StillDatabase.defaultFocusModes)
            }
            refreshSystemState()
            refreshInstalledApps()
        }
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                if (prefs.reminderTargetPackages.isNotEmpty() && !hasLaunchedTargetApp) {
                    breathTracker.setTargetActive(false)
                }
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isLoadingAppsFlow.value = true
            rawAppsFlow.value = appsRepo.loadLaunchableApps()
            isLoadingAppsFlow.value = false
        }
    }

    fun refreshSystemState() {
        batteryFlow.value = appsRepo.readBatteryPercent()
        val isDefault = appsRepo.isDefaultLauncher()
        defaultLauncherFlow.value = isDefault
        notificationAccessFlow.value = false
        hasSysGrayPermFlow.value = systemMono.hasWriteSecureSettings()
        isSysGrayOnFlow.value = systemMono.isSystemGrayscaleEnabled()
        canDrawOverlaysFlow.value = breathOverlay.canDrawOverlays()
        dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
        StillSwitchWidgetProvider.updateAllWidgets(getApplication())
    }

    private fun observeCombinedState() {
        val coreDataFlow = combine(
            prefsRepo.preferencesFlow,
            rawAppsFlow,
            overrideDao.observeAll(),
            focusModeDao.observeAll(),
            prefsRepo.activeSessionFlow,
        ) { prefs, rawApps, overrides, modeEntities, activeSession ->
            CoreBundle(prefs, rawApps, overrides, modeEntities.map { it.toDomain() }, activeSession)
        }

        val notifDataFlow = combine(
            notificationDao.observeRecent(),
            notificationDao.observeUnreadCount(),
            nowMillisFlow,
            batteryFlow,
            defaultLauncherFlow,
        ) { notifs, unread, now, battery, isDefault ->
            val mapped = notifs.map {
                SuppressedNotification(
                    id = it.id,
                    packageName = it.packageName,
                    appLabel = it.appLabel,
                    title = it.title,
                    text = it.text,
                    timestampMillis = it.timestampMillis,
                    focusModeName = it.focusModeName,
                    isReviewed = it.isReviewed,
                )
            }
            StatusBundle(mapped, unread, now, battery, isDefault)
        }

        val auxFlow = combine(
            notificationAccessFlow,
            emergencyBreakEndsFlow,
            mindfulLaunchFlow,
            isLoadingAppsFlow,
            statusMessageFlow,
        ) { notifGranted, breakEnds, mindful, loading, statusMsg ->
            AuxBundle(notifGranted, breakEnds, mindful, loading, statusMsg)
        }

        val sysMonoFlow = combine(hasSysGrayPermFlow, isSysGrayOnFlow, dailyUsageFlow) { hasPerm, isOn, usage ->
            Triple(hasPerm, isOn, usage)
        }

        val togglesFlow = combine(
            showBreathIslandFlow,
            showBreathWaveOverlayFlow,
            breathDismissCountFlow,
            canDrawOverlaysFlow,
            showClockSecondsFlow,
        ) { showIsland, showWave, dismissCount, canOverlay, showSeconds ->
            UiTogglesBundle(showIsland, showWave, dismissCount, canOverlay, showSeconds)
        }

        viewModelScope.launch {
            combine(coreDataFlow, notifDataFlow, auxFlow, sysMonoFlow, togglesFlow) { core, status, aux, sys, toggles ->
                val overrideMap = core.overrides.associateBy { it.packageName }
                val mergedApps = core.rawApps.map { raw ->
                    val ov = overrideMap[raw.packageName]
                    val heuristicEssential = AppCategoryHeuristic.isLikelyEssential(raw.packageName, raw.label)
                    val heuristicSocial = AppCategoryHeuristic.isLikelyDistracting(raw.packageName, raw.label)
                    InstalledApp(
                        packageName = raw.packageName,
                        systemLabel = raw.label,
                        customLabel = ov?.customLabel,
                        isPinned = ov?.isPinned ?: false,
                        isHidden = ov?.isHidden ?: false,
                        isEssential = ov?.isEssential ?: heuristicEssential,
                        isSocialOrDistracting = ov?.isSocialOrDistracting ?: heuristicSocial,
                        mindfulDelayEnabled = ov?.mindfulDelayEnabled ?: false,
                    )
                }.sortedBy { it.displayLabel.lowercase() }

                val remaining = when {
                    core.activeSession == null -> 0L
                    core.activeSession.isPaused -> core.activeSession.remainingPausedMillis
                    else -> (core.activeSession.endsAtMillis - status.nowMillis).coerceAtLeast(0L)
                }

                StillUiState(
                    preferences = core.prefs,
                    allApps = mergedApps,
                    focusModes = core.modes,
                    activeSession = core.activeSession,
                    remainingFocusMillis = remaining,
                    suppressedNotifications = status.notifications,
                    unreadSuppressedCount = status.unreadCount,
                    nowMillis = status.nowMillis,
                    batteryPercent = status.battery,
                    isDefaultLauncher = status.isDefaultLauncher,
                    isNotificationAccessGranted = aux.notifGranted,
                    hasSystemGrayscalePermission = sys.first,
                    isSystemGrayscaleEnabled = sys.second,
                    adbGrantCommand = systemMono.adbGrantCommand,
                    emergencyBreakEndsAtMillis = aux.breakEndsMillis,
                    mindfulLaunchRequest = aux.mindfulRequest,
                    isLoadingApps = aux.isLoading,
                    statusMessage = aux.statusMessage,
                    showBreathIsland = toggles.showBreathIsland,
                    showBreathWaveOverlay = toggles.showBreathWaveOverlay,
                    breathDismissCount = toggles.breathDismissCount,
                    canDrawOverlays = toggles.canDrawOverlays,
                    showClockSeconds = toggles.showClockSeconds,
                    dailyAppUsage = sys.third,
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            var tickCount = 0
            while (true) {
                val now = System.currentTimeMillis()
                nowMillisFlow.value = now

                // Tick mindful launch countdown
                val pending = mindfulLaunchFlow.value
                if (pending != null) {
                    val next = pending.remainingSeconds - 1
                    if (next <= 0) {
                        mindfulLaunchFlow.value = null
                        launchPackageInternal(pending.app.packageName)
                    } else {
                        mindfulLaunchFlow.value = pending.copy(remainingSeconds = next)
                    }
                }

                // Clear expired emergency break
                if (emergencyBreakEndsFlow.value in 1L..now) {
                    emergencyBreakEndsFlow.value = 0L
                }

                // Update top floating daily timer island for selected reminder apps
                if (dailyTimerRepo.isSessionRunning) {
                    val elapsedMillis = dailyTimerRepo.getCurrentElapsedMillis(now)
                    breathOverlay.updateTimerIsland(AppDailyTimerRepository.formatDuration(elapsedMillis))
                    if (tickCount % 10 == 0) {
                        dailyTimerRepo.checkpoint(now)
                        dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap(now)
                    }
                }

                // Check configurable continuous active screen-on breath reminder
                if (!showBreathWaveOverlayFlow.value && !showBreathIslandFlow.value && !breathOverlay.isShowingAny) {
                    val minutes = _uiState.value.preferences.breathReminderMinutes
                    breathTracker.onTick(now, minutes)
                }

                // Check focus session expiry
                evaluateFocusSession(now)

                // Periodically refresh battery & system flags
                if (tickCount % 30 == 0) {
                    refreshSystemState()
                }
                tickCount++
                val elapsedMs = System.currentTimeMillis() % 1000L
                delay((1000L - elapsedMs).coerceIn(100L, 1000L))
            }
        }
    }

    private suspend fun evaluateFocusSession(nowMillis: Long) {
        val state = _uiState.value
        val active = state.activeSession
        if (active != null && !active.isPaused && active.endsAtMillis <= nowMillis) {
            prefsRepo.saveActiveSession(null)
        }
        // Do not silently auto-start hidden focus modes that could remove user-selected apps
    }

    private fun computeScheduleEndMillis(mode: FocusMode, nowMillis: Long, currentMinutes: Int): Long {
        val deltaMinutes = if (mode.endMinutesOfDay >= currentMinutes) {
            mode.endMinutesOfDay - currentMinutes
        } else {
            (1440 - currentMinutes) + mode.endMinutesOfDay
        }.coerceAtLeast(1)
        return nowMillis + deltaMinutes * 60_000L
    }

    fun startFocusMode(mode: FocusMode, durationMinutesOverride: Int? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val duration = (durationMinutesOverride ?: mode.durationMinutes).coerceIn(1, 720)
            prefsRepo.clearSuppressedAutoOverride()
            emergencyBreakEndsFlow.value = 0L
            prefsRepo.saveActiveSession(
                ActiveFocusSession(
                    modeId = mode.id,
                    modeName = mode.name,
                    startedAtMillis = now,
                    endsAtMillis = now + duration * 60_000L,
                    isPaused = false,
                    isAutoScheduled = false,
                    hideSocialApps = mode.hideSocialApps,
                    blockNotifications = mode.blockNotifications,
                    applyFilterPreset = mode.applyFilterPreset,
                    blockedPackages = mode.extraBlockedPackages,
                )
            )
            if (systemMono.hasWriteSecureSettings()) {
                val turnedOn = systemMono.setSystemGrayscaleEnabled(true)
                if (turnedOn) isSysGrayOnFlow.value = true
            }
            postStatus("${mode.name} started · ${duration}m")
        }
    }

    fun togglePauseFocusSession() {
        viewModelScope.launch {
            val active = _uiState.value.activeSession ?: return@launch
            val now = System.currentTimeMillis()
            if (active.isPaused) {
                prefsRepo.saveActiveSession(
                    active.copy(
                        isPaused = false,
                        endsAtMillis = now + active.remainingPausedMillis.coerceAtLeast(60_000L),
                        remainingPausedMillis = 0L,
                    )
                )
                if (systemMono.hasWriteSecureSettings()) {
                    systemMono.setSystemGrayscaleEnabled(true)
                    isSysGrayOnFlow.value = systemMono.isSystemGrayscaleEnabled()
                }
                postStatus("${active.modeName} resumed")
            } else {
                val remaining = (active.endsAtMillis - now).coerceAtLeast(0L)
                prefsRepo.saveActiveSession(
                    active.copy(
                        isPaused = true,
                        remainingPausedMillis = remaining,
                    )
                )
                postStatus("${active.modeName} paused")
            }
        }
    }

    fun extendFocusSession(extraMinutes: Int) {
        viewModelScope.launch {
            val active = _uiState.value.activeSession ?: return@launch
            val extraMillis = extraMinutes * 60_000L
            if (active.isPaused) {
                prefsRepo.saveActiveSession(active.copy(remainingPausedMillis = active.remainingPausedMillis + extraMillis))
            } else {
                prefsRepo.saveActiveSession(active.copy(endsAtMillis = active.endsAtMillis + extraMillis))
            }
            postStatus("+${extraMinutes}m added")
        }
    }

    fun endFocusSession() {
        viewModelScope.launch {
            val active = _uiState.value.activeSession ?: return@launch
            if (active.isAutoScheduled) {
                prefsRepo.setSuppressedAutoOverride(active.modeId, active.endsAtMillis)
            }
            prefsRepo.saveActiveSession(null)
            emergencyBreakEndsFlow.value = 0L
            postStatus("${active.modeName} ended")
        }
    }

    fun startEmergencyBreak(minutes: Int = 2) {
        emergencyBreakEndsFlow.value = System.currentTimeMillis() + minutes * 60_000L
        postStatus("${minutes}m pause active")
    }

    fun endEmergencyBreak() {
        emergencyBreakEndsFlow.value = 0L
    }

    fun saveFocusMode(mode: FocusMode) {
        viewModelScope.launch {
            if (mode.id == 0L) {
                focusModeDao.insert(mode.toEntity())
                postStatus("Focus mode created")
            } else {
                focusModeDao.update(mode.toEntity())
                postStatus("Focus mode updated")
            }
        }
    }

    fun deleteFocusMode(mode: FocusMode) {
        viewModelScope.launch {
            if (_uiState.value.activeSession?.modeId == mode.id) {
                prefsRepo.saveActiveSession(null)
            }
            focusModeDao.deleteById(mode.id)
            postStatus("${mode.name} deleted")
        }
    }

    fun toggleFocusModeSchedule(mode: FocusMode, enabled: Boolean) {
        viewModelScope.launch {
            focusModeDao.update(mode.copy(scheduledEnabled = enabled).toEntity())
        }
    }

    // App launching with optional mindful pause
    fun onAppClicked(app: InstalledApp, bypassDelay: Boolean = false) {
        val state = _uiState.value
        val delaySeconds = state.preferences.mindfulDelaySeconds
        val shouldDelay = !bypassDelay && delaySeconds > 0 && (app.isSocialOrDistracting || app.mindfulDelayEnabled) && !app.isEssential
        if (shouldDelay) {
            mindfulLaunchFlow.value = MindfulLaunchRequest(
                app = app,
                totalSeconds = delaySeconds,
                remainingSeconds = delaySeconds,
            )
        } else {
            launchPackageInternal(app.packageName)
        }
    }

    fun cancelMindfulLaunch() {
        mindfulLaunchFlow.value = null
    }

    fun proceedMindfulLaunchNow() {
        val req = mindfulLaunchFlow.value ?: return
        mindfulLaunchFlow.value = null
        launchPackageInternal(req.app.packageName)
    }

    private fun launchPackageInternal(packageName: String) {
        val launched = appsRepo.launchApp(packageName)
        if (!launched) {
            postStatus("Unable to open app")
        } else {
            val targets = _uiState.value.preferences.reminderTargetPackages
            when {
                targets.isEmpty() -> {
                    hasLaunchedTargetApp = false
                    dailyTimerRepo.stopSession()
                    breathOverlay.hideTimerIsland()
                    dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
                    breathTracker.setTargetActive(true)
                }
                packageName in targets -> {
                    hasLaunchedTargetApp = true
                    dailyTimerRepo.startSession(packageName)
                    val formatted = AppDailyTimerRepository.formatDuration(dailyTimerRepo.getCurrentElapsedMillis())
                    breathOverlay.showTimerIsland(formatted)
                    dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
                    breathTracker.setTargetActive(true, resetOnEnable = true)
                }
                else -> {
                    hasLaunchedTargetApp = false
                    dailyTimerRepo.stopSession()
                    breathOverlay.hideTimerIsland()
                    dailyUsageFlow.value = dailyTimerRepo.getTodayUsageMap()
                    breathTracker.setTargetActive(false)
                }
            }
        }
    }

    fun openDialer() {
        if (!appsRepo.openDialer()) postStatus("No dialer app available")
    }

    fun openCamera() {
        if (!appsRepo.openCamera()) postStatus("No camera app available")
    }

    fun openAppInfo(packageName: String) = appsRepo.openAppInfo(packageName)
    fun openAppNotificationSettings(packageName: String) = appsRepo.openAppNotificationSettings(packageName)
    fun openHomeSettings() = appsRepo.openHomeSettings()
    fun openOneUiHome() = appsRepo.openOneUiHome()
    fun createDefaultHomeRoleIntent() = systemMono.createDefaultHomeRoleIntent()
    fun openAccessibilitySettings() = systemMono.openSystemGrayscaleSettings()
    fun openDisplaySettings() = appsRepo.openDisplaySettings()
    fun openDndSettings() = appsRepo.openDndSettings()

    fun toggleSystemGrayscale() {
        if (systemMono.hasWriteSecureSettings()) {
            val next = !systemMono.isSystemGrayscaleEnabled()
            val ok = systemMono.setSystemGrayscaleEnabled(next)
            isSysGrayOnFlow.value = systemMono.isSystemGrayscaleEnabled()
            postStatus(
                if (!ok) "Failed to toggle grayscale"
                else if (next) "Whole-phone grayscale ON"
                else "Whole-phone grayscale OFF",
            )
        } else {
            systemMono.openSystemGrayscaleSettings()
        }
    }

    fun copyGrayscaleAdbCommand() {
        val ok = systemMono.copyAdbCommandToClipboard()
        postStatus(if (ok) "ADB command copied" else "Copy failed")
    }

    // App overrides
    fun togglePinApp(app: InstalledApp) {
        val currentPinned = _uiState.value.allApps.count { it.isPinned }
        if (!app.isPinned && currentPinned >= 4) {
            postStatus("Max 4 home apps selected")
            return
        }
        updateOverride(app) { it.copy(isPinned = !app.isPinned) }
    }
    fun toggleHideApp(app: InstalledApp) = updateOverride(app) { it.copy(isHidden = !app.isHidden) }
    fun toggleSocialApp(app: InstalledApp) = updateOverride(app) {
        val nextSocial = !app.isSocialOrDistracting
        it.copy(
            isSocialOrDistracting = nextSocial,
            isEssential = if (nextSocial) false else it.isEssential,
        )
    }
    fun toggleEssentialApp(app: InstalledApp) = updateOverride(app) {
        val nextEssential = !app.isEssential
        it.copy(
            isEssential = nextEssential,
            isSocialOrDistracting = if (nextEssential) false else it.isSocialOrDistracting,
        )
    }
    fun toggleMindfulDelayForApp(app: InstalledApp) = updateOverride(app) {
        it.copy(mindfulDelayEnabled = !app.mindfulDelayEnabled)
    }
    fun renameApp(app: InstalledApp, newLabel: String) = updateOverride(app) {
        it.copy(customLabel = newLabel.trim().takeIf { lbl -> lbl.isNotEmpty() })
    }

    private fun updateOverride(app: InstalledApp, transform: (AppOverrideEntity) -> AppOverrideEntity) {
        viewModelScope.launch {
            val existing = overrideDao.getByPackage(app.packageName) ?: AppOverrideEntity(
                packageName = app.packageName,
                customLabel = app.customLabel,
                isPinned = app.isPinned,
                isHidden = app.isHidden,
                isSocialOrDistracting = app.isSocialOrDistracting,
                isEssential = app.isEssential,
                mindfulDelayEnabled = app.mindfulDelayEnabled,
            )
            overrideDao.upsert(transform(existing).copy(updatedAtMillis = System.currentTimeMillis()))
        }
    }

    // Notifications digest
    fun markDigestReviewed() {
        viewModelScope.launch { notificationDao.markAllReviewed() }
    }

    fun clearDigest() {
        viewModelScope.launch {
            notificationDao.clearAll()
            postStatus("Digest cleared")
        }
    }

    // Preferences & custom monochrome filter
    fun setPolarity(polarity: ThemePolarity) {
        viewModelScope.launch { prefsRepo.setPolarity(polarity) }
    }

    fun setClockFormat(format: ClockFormat) {
        viewModelScope.launch { prefsRepo.setClockFormat(format) }
    }

    fun setAppTextCase(textCase: AppTextCase) {
        viewModelScope.launch { prefsRepo.setAppTextCase(textCase) }
    }

    fun setMindfulDelaySeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.setMindfulDelaySeconds(seconds) }
    }

    fun setShowBatteryLine(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowBatteryLine(show) }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoLaunchSingleMatch(enabled) }
    }

    fun dismissDefaultLauncherPrompt() {
        viewModelScope.launch { prefsRepo.setDismissDefaultLauncherPrompt(true) }
    }

    fun setAutoScheduleEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoScheduleEnabled(enabled) }
    }

    fun setShowSpectrumPreview(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowSpectrumPreview(show) }
    }

    fun setFilterEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFilterEnabled(enabled) }
    }

    fun applyFilterPreset(preset: FilterPreset) {
        viewModelScope.launch { prefsRepo.applyFilterPreset(preset) }
    }

    fun updateFilterDesaturation(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig { it.copy(desaturation = value.coerceIn(0f, 1f)) }
        }
    }

    fun updateFilterContrast(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig { it.copy(contrast = value.coerceIn(0.75f, 1.45f)) }
        }
    }

    fun updateFilterBrightness(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig { it.copy(brightness = value.coerceIn(0.55f, 1.15f)) }
        }
    }

    fun updateFilterWarmTint(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig {
                it.copy(
                    warmTint = value.coerceIn(0f, 0.25f),
                    coolTint = if (value > 0f) 0f else it.coolTint,
                )
            }
        }
    }

    fun updateFilterCoolTint(value: Float) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig {
                it.copy(
                    coolTint = value.coerceIn(0f, 0.25f),
                    warmTint = if (value > 0f) 0f else it.warmTint,
                )
            }
        }
    }

    fun setFilterGrain(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateFilterConfig { it.copy(grainEnabled = enabled) }
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun postStatus(message: String) {
        statusMessageFlow.value = message
    }

    private data class CoreBundle(
        val prefs: LauncherPreferences,
        val rawApps: List<RawInstalledApp>,
        val overrides: List<AppOverrideEntity>,
        val modes: List<FocusMode>,
        val activeSession: ActiveFocusSession?,
    )

    private data class StatusBundle(
        val notifications: List<SuppressedNotification>,
        val unreadCount: Int,
        val nowMillis: Long,
        val battery: Int,
        val isDefaultLauncher: Boolean,
    )

    private data class AuxBundle(
        val notifGranted: Boolean,
        val breakEndsMillis: Long,
        val mindfulRequest: MindfulLaunchRequest?,
        val isLoading: Boolean,
        val statusMessage: String?,
    )

    private data class UiTogglesBundle(
        val showBreathIsland: Boolean,
        val showBreathWaveOverlay: Boolean,
        val breathDismissCount: Int,
        val canDrawOverlays: Boolean,
        val showClockSeconds: Boolean,
    )
}
