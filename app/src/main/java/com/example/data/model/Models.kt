package com.example.data.model

import androidx.compose.runtime.Immutable

enum class ThemePolarity(val label: String) {
    DARK("OLED BLACK"),
    LIGHT("E-INK PAPER"),
}

enum class ClockFormat(val label: String) {
    H24("24-HOUR"),
    H12("12-HOUR"),
}

enum class AppTextCase(val label: String) {
    LOWER("lowercase"),
    TITLE("Title Case"),
    UPPER("UPPERCASE"),
}

enum class FilterPreset(
    val displayName: String,
    val subtitle: String,
    val desaturation: Float,
    val contrast: Float,
    val brightness: Float,
    val warmTint: Float,
    val coolTint: Float,
    val grain: Boolean,
) {
    PURE_INK(
        displayName = "PURE INK",
        subtitle = "Zero color, balanced neutral gray",
        desaturation = 1f,
        contrast = 1.05f,
        brightness = 1.0f,
        warmTint = 0f,
        coolTint = 0f,
        grain = false,
    ),
    WARM_PAPER(
        displayName = "WARM PAPER",
        subtitle = "Muted e-ink warmth with gentle grain",
        desaturation = 1f,
        contrast = 0.96f,
        brightness = 0.94f,
        warmTint = 0.14f,
        coolTint = 0f,
        grain = true,
    ),
    COOL_SLATE(
        displayName = "COOL SLATE",
        subtitle = "Matte stone desaturation, low glare",
        desaturation = 1f,
        contrast = 0.94f,
        brightness = 0.92f,
        warmTint = 0f,
        coolTint = 0.12f,
        grain = false,
    ),
    OLED_VOID(
        displayName = "OLED VOID",
        subtitle = "Deep dimmed monochrome for night",
        desaturation = 1f,
        contrast = 1.12f,
        brightness = 0.72f,
        warmTint = 0f,
        coolTint = 0f,
        grain = false,
    ),
    HIGH_CONTRAST(
        displayName = "HIGH CONTRAST",
        subtitle = "Stark ink-on-paper readability",
        desaturation = 1f,
        contrast = 1.32f,
        brightness = 1.02f,
        warmTint = 0f,
        coolTint = 0f,
        grain = false,
    ),
}

@Immutable
data class MonochromeFilterConfig(
    val enabled: Boolean = true,
    val preset: FilterPreset = FilterPreset.PURE_INK,
    val desaturation: Float = 1.0f,
    val contrast: Float = 1.05f,
    val brightness: Float = 1.0f,
    val warmTint: Float = 0f,
    val coolTint: Float = 0f,
    val grainEnabled: Boolean = false,
)

@Immutable
data class LauncherPreferences(
    val polarity: ThemePolarity = ThemePolarity.DARK,
    val clockFormat: ClockFormat = ClockFormat.H24,
    val appTextCase: AppTextCase = AppTextCase.LOWER,
    val mindfulDelaySeconds: Int = 5,
    val showBatteryLine: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val dismissDefaultLauncherPrompt: Boolean = false,
    val autoScheduleEnabled: Boolean = true,
    val showSpectrumPreview: Boolean = true,
    val breathReminderMinutes: Int = 10,
    val reminderTargetPackages: Set<String> = emptySet(),
    val filter: MonochromeFilterConfig = MonochromeFilterConfig(),
)

@Immutable
data class InstalledApp(
    val packageName: String,
    val systemLabel: String,
    val customLabel: String? = null,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val isSocialOrDistracting: Boolean = false,
    val isEssential: Boolean = false,
    val mindfulDelayEnabled: Boolean = false,
) {
    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: systemLabel

    fun formattedLabel(textCase: AppTextCase): String = when (textCase) {
        AppTextCase.LOWER -> displayLabel.lowercase()
        AppTextCase.TITLE -> displayLabel
        AppTextCase.UPPER -> displayLabel.uppercase()
    }
}

@Immutable
data class FocusMode(
    val id: Long = 0,
    val name: String,
    val description: String,
    val durationMinutes: Int,
    val scheduledEnabled: Boolean,
    val startMinutesOfDay: Int,
    val endMinutesOfDay: Int,
    val daysMask: Int, // Bit 0 = Mon .. Bit 6 = Sun
    val hideSocialApps: Boolean,
    val blockNotifications: Boolean,
    val applyFilterPreset: FilterPreset?,
    val extraBlockedPackages: Set<String> = emptySet(),
) {
    fun isDayActive(dayOfWeekZeroMon: Int): Boolean =
        (daysMask and (1 shl dayOfWeekZeroMon)) != 0

    fun isCurrentlyInSchedule(dayOfWeekZeroMon: Int, currentMinutesOfDay: Int): Boolean {
        if (!scheduledEnabled || !isDayActive(dayOfWeekZeroMon)) return false
        return if (startMinutesOfDay <= endMinutesOfDay) {
            currentMinutesOfDay in startMinutesOfDay until endMinutesOfDay
        } else {
            // Overnight window, e.g. 22:00 -> 07:00
            currentMinutesOfDay >= startMinutesOfDay || currentMinutesOfDay < endMinutesOfDay
        }
    }

    fun formatWindow(clockFormat: ClockFormat): String {
        val start = formatMinutes(startMinutesOfDay, clockFormat)
        val end = formatMinutes(endMinutesOfDay, clockFormat)
        return "$start – $end"
    }

    fun formatDaysSummary(): String {
        if (daysMask == 0b1111111) return "DAILY"
        if (daysMask == 0b0011111) return "MON–FRI"
        if (daysMask == 0b1100000) return "SAT–SUN"
        val names = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
        val selected = names.indices.filter { isDayActive(it) }.map { names[it] }
        return if (selected.isEmpty()) "NONE" else selected.joinToString(" ")
    }
}

@Immutable
data class ActiveFocusSession(
    val modeId: Long,
    val modeName: String,
    val startedAtMillis: Long,
    val endsAtMillis: Long,
    val isPaused: Boolean = false,
    val remainingPausedMillis: Long = 0L,
    val isAutoScheduled: Boolean = false,
    val hideSocialApps: Boolean = true,
    val blockNotifications: Boolean = true,
    val applyFilterPreset: FilterPreset? = null,
    val blockedPackages: Set<String> = emptySet(),
)

@Immutable
data class SuppressedNotification(
    val id: Long,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
    val focusModeName: String,
    val isReviewed: Boolean,
)

fun formatMinutes(minutesOfDay: Int, clockFormat: ClockFormat): String {
    val safe = ((minutesOfDay % 1440) + 1440) % 1440
    val hour24 = safe / 60
    val min = safe % 60
    return if (clockFormat == ClockFormat.H24) {
        "%02d:%02d".format(hour24, min)
    } else {
        val amPm = if (hour24 < 12) "AM" else "PM"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        "%d:%02d %s".format(h12, min, amPm)
    }
}

fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

object AppCategoryHeuristic {
    private val socialAndAddictivePackages = setOf(
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.facebook.orca",
        "com.reddit.frontpage",
        "com.snapchat.android",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.pinterest",
        "tv.twitch.android.app",
        "com.discord",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "com.tumblr",
        "com.linkedin.android",
        "com.bereal.ft",
        "com.lemon.lvoverseas",
        "com.hulu.plus",
        "com.disney.disneyplus",
        "com.ss.android.article.news",
        "com.google.android.apps.magazines",
        "flipboard.app",
    )

    private val socialKeywords = listOf(
        "instagram",
        "tiktok",
        "facebook",
        "reddit",
        "snapchat",
        "twitter",
        "youtube",
        "twitch",
        "netflix",
        "pinterest",
        "discord",
        "threads",
        "bereal",
        "social",
        "shorts",
        "reels",
        "gaming",
        "game",
        "buzzfeed",
        "flipboard",
        "chrome",
    )

    private val essentialKeywords = listOf(
        "dialer",
        "phone",
        "telecom",
        "messaging",
        "mms",
        "sms",
        "contacts",
        "camera",
        "settings",
        "clock",
        "deskclock",
        "alarm",
        "calculator",
        "calendar",
        "maps",
        "emergency",
    )

    fun isLikelyDistracting(packageName: String, label: String): Boolean {
        val pkgLower = packageName.lowercase()
        val labelLower = label.lowercase()
        if (isLikelyEssential(pkgLower, labelLower)) return false
        if (pkgLower in socialAndAddictivePackages) return true
        return socialKeywords.any { kw -> pkgLower.contains(kw) || labelLower.contains(kw) }
    }

    fun isLikelyEssential(packageName: String, label: String): Boolean {
        val pkgLower = packageName.lowercase()
        val labelLower = label.lowercase()
        return essentialKeywords.any { kw -> pkgLower.contains(kw) || labelLower.contains(kw) }
    }
}
