package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ActiveFocusSession
import com.example.data.model.AppTextCase
import com.example.data.model.ClockFormat
import com.example.data.model.FilterPreset
import com.example.data.model.LauncherPreferences
import com.example.data.model.MonochromeFilterConfig
import com.example.data.model.ThemePolarity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(name = "still_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val POLARITY = stringPreferencesKey("polarity")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val APP_TEXT_CASE = stringPreferencesKey("app_text_case")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        val SHOW_BATTERY_LINE = booleanPreferencesKey("show_battery_line")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single")
        val DISMISS_LAUNCHER_PROMPT = booleanPreferencesKey("dismiss_launcher_prompt")
        val AUTO_SCHEDULE_ENABLED = booleanPreferencesKey("auto_schedule_enabled")
        val SHOW_SPECTRUM_PREVIEW = booleanPreferencesKey("show_spectrum_preview")
        val BREATH_REMINDER_MINUTES = intPreferencesKey("breath_reminder_minutes")
        val BREATH_DISMISS_COUNT = intPreferencesKey("breath_dismiss_count")
        val REMINDER_TARGET_PACKAGES = stringSetPreferencesKey("reminder_target_packages")

        val FILTER_ENABLED = booleanPreferencesKey("filter_enabled")
        val FILTER_PRESET = stringPreferencesKey("filter_preset")
        val FILTER_DESATURATION = floatPreferencesKey("filter_desaturation")
        val FILTER_CONTRAST = floatPreferencesKey("filter_contrast")
        val FILTER_BRIGHTNESS = floatPreferencesKey("filter_brightness")
        val FILTER_WARM_TINT = floatPreferencesKey("filter_warm_tint")
        val FILTER_COOL_TINT = floatPreferencesKey("filter_cool_tint")
        val FILTER_GRAIN = booleanPreferencesKey("filter_grain")

        // Active Focus Session persistence
        val ACTIVE_MODE_ID = longPreferencesKey("active_mode_id")
        val ACTIVE_MODE_NAME = stringPreferencesKey("active_mode_name")
        val ACTIVE_STARTED_AT = longPreferencesKey("active_started_at")
        val ACTIVE_ENDS_AT = longPreferencesKey("active_ends_at")
        val ACTIVE_IS_PAUSED = booleanPreferencesKey("active_is_paused")
        val ACTIVE_REMAINING_PAUSED = longPreferencesKey("active_remaining_paused")
        val ACTIVE_IS_AUTO = booleanPreferencesKey("active_is_auto")
        val ACTIVE_HIDE_SOCIAL = booleanPreferencesKey("active_hide_social")
        val ACTIVE_BLOCK_NOTIFS = booleanPreferencesKey("active_block_notifs")
        val ACTIVE_FILTER_PRESET = stringPreferencesKey("active_filter_preset")
        val ACTIVE_BLOCKED_PACKAGES = stringSetPreferencesKey("active_blocked_packages")
        val SUPPRESSED_AUTO_MODE_ID = longPreferencesKey("suppressed_auto_mode_id")
        val SUPPRESSED_AUTO_UNTIL = longPreferencesKey("suppressed_auto_until")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.stillDataStore.data.map { prefs ->
        val preset = prefs[Keys.FILTER_PRESET]?.let {
            runCatching { FilterPreset.valueOf(it) }.getOrNull()
        } ?: FilterPreset.PURE_INK

        LauncherPreferences(
            polarity = prefs[Keys.POLARITY]?.let {
                runCatching { ThemePolarity.valueOf(it) }.getOrNull()
            } ?: ThemePolarity.DARK,
            clockFormat = prefs[Keys.CLOCK_FORMAT]?.let {
                runCatching { ClockFormat.valueOf(it) }.getOrNull()
            } ?: ClockFormat.H24,
            appTextCase = prefs[Keys.APP_TEXT_CASE]?.let {
                runCatching { AppTextCase.valueOf(it) }.getOrNull()
            } ?: AppTextCase.LOWER,
            mindfulDelaySeconds = prefs[Keys.MINDFUL_DELAY_SECONDS] ?: 5,
            showBatteryLine = prefs[Keys.SHOW_BATTERY_LINE] ?: true,
            autoLaunchSingleMatch = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: false,
            dismissDefaultLauncherPrompt = prefs[Keys.DISMISS_LAUNCHER_PROMPT] ?: false,
            autoScheduleEnabled = prefs[Keys.AUTO_SCHEDULE_ENABLED] ?: true,
            showSpectrumPreview = prefs[Keys.SHOW_SPECTRUM_PREVIEW] ?: true,
            breathReminderMinutes = (prefs[Keys.BREATH_REMINDER_MINUTES] ?: 10).coerceIn(1, 120),
            reminderTargetPackages = prefs[Keys.REMINDER_TARGET_PACKAGES] ?: emptySet(),
            filter = MonochromeFilterConfig(
                enabled = prefs[Keys.FILTER_ENABLED] ?: true,
                preset = preset,
                desaturation = prefs[Keys.FILTER_DESATURATION] ?: preset.desaturation,
                contrast = prefs[Keys.FILTER_CONTRAST] ?: preset.contrast,
                brightness = prefs[Keys.FILTER_BRIGHTNESS] ?: preset.brightness,
                warmTint = prefs[Keys.FILTER_WARM_TINT] ?: preset.warmTint,
                coolTint = prefs[Keys.FILTER_COOL_TINT] ?: preset.coolTint,
                grainEnabled = prefs[Keys.FILTER_GRAIN] ?: preset.grain,
            ),
        )
    }

    val breathDismissCountFlow: Flow<Int> = context.stillDataStore.data.map { prefs ->
        prefs[Keys.BREATH_DISMISS_COUNT] ?: 0
    }

    val activeSessionFlow: Flow<ActiveFocusSession?> = context.stillDataStore.data.map { prefs ->
        val modeId = prefs[Keys.ACTIVE_MODE_ID] ?: return@map null
        val modeName = prefs[Keys.ACTIVE_MODE_NAME] ?: return@map null
        ActiveFocusSession(
            modeId = modeId,
            modeName = modeName,
            startedAtMillis = prefs[Keys.ACTIVE_STARTED_AT] ?: 0L,
            endsAtMillis = prefs[Keys.ACTIVE_ENDS_AT] ?: 0L,
            isPaused = prefs[Keys.ACTIVE_IS_PAUSED] ?: false,
            remainingPausedMillis = prefs[Keys.ACTIVE_REMAINING_PAUSED] ?: 0L,
            isAutoScheduled = prefs[Keys.ACTIVE_IS_AUTO] ?: false,
            hideSocialApps = prefs[Keys.ACTIVE_HIDE_SOCIAL] ?: true,
            blockNotifications = prefs[Keys.ACTIVE_BLOCK_NOTIFS] ?: true,
            applyFilterPreset = prefs[Keys.ACTIVE_FILTER_PRESET]?.let {
                runCatching { FilterPreset.valueOf(it) }.getOrNull()
            },
            blockedPackages = prefs[Keys.ACTIVE_BLOCKED_PACKAGES] ?: emptySet(),
        )
    }

    suspend fun getActiveSessionOnce(): ActiveFocusSession? = activeSessionFlow.first()

    suspend fun getSuppressedAutoOverride(): Pair<Long, Long>? {
        val prefs = context.stillDataStore.data.first()
        val id = prefs[Keys.SUPPRESSED_AUTO_MODE_ID] ?: return null
        val until = prefs[Keys.SUPPRESSED_AUTO_UNTIL] ?: return null
        return id to until
    }

    suspend fun setSuppressedAutoOverride(modeId: Long, untilMillis: Long) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.SUPPRESSED_AUTO_MODE_ID] = modeId
            prefs[Keys.SUPPRESSED_AUTO_UNTIL] = untilMillis
        }
    }

    suspend fun clearSuppressedAutoOverride() {
        context.stillDataStore.edit { prefs ->
            prefs.remove(Keys.SUPPRESSED_AUTO_MODE_ID)
            prefs.remove(Keys.SUPPRESSED_AUTO_UNTIL)
        }
    }

    suspend fun saveActiveSession(session: ActiveFocusSession?) {
        context.stillDataStore.edit { prefs ->
            if (session == null) {
                prefs.remove(Keys.ACTIVE_MODE_ID)
                prefs.remove(Keys.ACTIVE_MODE_NAME)
                prefs.remove(Keys.ACTIVE_STARTED_AT)
                prefs.remove(Keys.ACTIVE_ENDS_AT)
                prefs.remove(Keys.ACTIVE_IS_PAUSED)
                prefs.remove(Keys.ACTIVE_REMAINING_PAUSED)
                prefs.remove(Keys.ACTIVE_IS_AUTO)
                prefs.remove(Keys.ACTIVE_HIDE_SOCIAL)
                prefs.remove(Keys.ACTIVE_BLOCK_NOTIFS)
                prefs.remove(Keys.ACTIVE_FILTER_PRESET)
                prefs.remove(Keys.ACTIVE_BLOCKED_PACKAGES)
            } else {
                prefs[Keys.ACTIVE_MODE_ID] = session.modeId
                prefs[Keys.ACTIVE_MODE_NAME] = session.modeName
                prefs[Keys.ACTIVE_STARTED_AT] = session.startedAtMillis
                prefs[Keys.ACTIVE_ENDS_AT] = session.endsAtMillis
                prefs[Keys.ACTIVE_IS_PAUSED] = session.isPaused
                prefs[Keys.ACTIVE_REMAINING_PAUSED] = session.remainingPausedMillis
                prefs[Keys.ACTIVE_IS_AUTO] = session.isAutoScheduled
                prefs[Keys.ACTIVE_HIDE_SOCIAL] = session.hideSocialApps
                prefs[Keys.ACTIVE_BLOCK_NOTIFS] = session.blockNotifications
                if (session.applyFilterPreset != null) {
                    prefs[Keys.ACTIVE_FILTER_PRESET] = session.applyFilterPreset.name
                } else {
                    prefs.remove(Keys.ACTIVE_FILTER_PRESET)
                }
                prefs[Keys.ACTIVE_BLOCKED_PACKAGES] = session.blockedPackages
            }
        }
    }

    suspend fun setPolarity(polarity: ThemePolarity) {
        context.stillDataStore.edit { it[Keys.POLARITY] = polarity.name }
    }

    suspend fun setClockFormat(format: ClockFormat) {
        context.stillDataStore.edit { it[Keys.CLOCK_FORMAT] = format.name }
    }

    suspend fun setAppTextCase(textCase: AppTextCase) {
        context.stillDataStore.edit { it[Keys.APP_TEXT_CASE] = textCase.name }
    }

    suspend fun setMindfulDelaySeconds(seconds: Int) {
        context.stillDataStore.edit { it[Keys.MINDFUL_DELAY_SECONDS] = seconds }
    }

    suspend fun setShowBatteryLine(show: Boolean) {
        context.stillDataStore.edit { it[Keys.SHOW_BATTERY_LINE] = show }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        context.stillDataStore.edit { it[Keys.AUTO_LAUNCH_SINGLE] = enabled }
    }

    suspend fun setDismissDefaultLauncherPrompt(dismiss: Boolean) {
        context.stillDataStore.edit { it[Keys.DISMISS_LAUNCHER_PROMPT] = dismiss }
    }

    suspend fun setAutoScheduleEnabled(enabled: Boolean) {
        context.stillDataStore.edit { it[Keys.AUTO_SCHEDULE_ENABLED] = enabled }
    }

    suspend fun setShowSpectrumPreview(show: Boolean) {
        context.stillDataStore.edit { it[Keys.SHOW_SPECTRUM_PREVIEW] = show }
    }

    suspend fun setBreathReminderMinutes(minutes: Int) {
        context.stillDataStore.edit { it[Keys.BREATH_REMINDER_MINUTES] = minutes.coerceIn(1, 120) }
    }

    suspend fun setBreathDismissCount(count: Int) {
        context.stillDataStore.edit { it[Keys.BREATH_DISMISS_COUNT] = count.coerceAtLeast(0) }
    }

    suspend fun setReminderTargetPackages(packages: Set<String>) {
        context.stillDataStore.edit { it[Keys.REMINDER_TARGET_PACKAGES] = packages }
    }

    suspend fun toggleReminderTargetPackage(packageName: String) {
        context.stillDataStore.edit { prefs ->
            val current = prefs[Keys.REMINDER_TARGET_PACKAGES] ?: emptySet()
            prefs[Keys.REMINDER_TARGET_PACKAGES] = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
        }
    }

    suspend fun setFilterEnabled(enabled: Boolean) {
        context.stillDataStore.edit { it[Keys.FILTER_ENABLED] = enabled }
    }

    suspend fun applyFilterPreset(preset: FilterPreset) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.FILTER_ENABLED] = true
            prefs[Keys.FILTER_PRESET] = preset.name
            prefs[Keys.FILTER_DESATURATION] = preset.desaturation
            prefs[Keys.FILTER_CONTRAST] = preset.contrast
            prefs[Keys.FILTER_BRIGHTNESS] = preset.brightness
            prefs[Keys.FILTER_WARM_TINT] = preset.warmTint
            prefs[Keys.FILTER_COOL_TINT] = preset.coolTint
            prefs[Keys.FILTER_GRAIN] = preset.grain
        }
    }

    suspend fun updateFilterConfig(transform: (MonochromeFilterConfig) -> MonochromeFilterConfig) {
        context.stillDataStore.edit { prefs ->
            val currentPreset = prefs[Keys.FILTER_PRESET]?.let {
                runCatching { FilterPreset.valueOf(it) }.getOrNull()
            } ?: FilterPreset.PURE_INK
            val current = MonochromeFilterConfig(
                enabled = prefs[Keys.FILTER_ENABLED] ?: true,
                preset = currentPreset,
                desaturation = prefs[Keys.FILTER_DESATURATION] ?: currentPreset.desaturation,
                contrast = prefs[Keys.FILTER_CONTRAST] ?: currentPreset.contrast,
                brightness = prefs[Keys.FILTER_BRIGHTNESS] ?: currentPreset.brightness,
                warmTint = prefs[Keys.FILTER_WARM_TINT] ?: currentPreset.warmTint,
                coolTint = prefs[Keys.FILTER_COOL_TINT] ?: currentPreset.coolTint,
                grainEnabled = prefs[Keys.FILTER_GRAIN] ?: currentPreset.grain,
            )
            val next = transform(current)
            prefs[Keys.FILTER_ENABLED] = next.enabled
            prefs[Keys.FILTER_PRESET] = next.preset.name
            prefs[Keys.FILTER_DESATURATION] = next.desaturation
            prefs[Keys.FILTER_CONTRAST] = next.contrast
            prefs[Keys.FILTER_BRIGHTNESS] = next.brightness
            prefs[Keys.FILTER_WARM_TINT] = next.warmTint
            prefs[Keys.FILTER_COOL_TINT] = next.coolTint
            prefs[Keys.FILTER_GRAIN] = next.grainEnabled
        }
    }
}
