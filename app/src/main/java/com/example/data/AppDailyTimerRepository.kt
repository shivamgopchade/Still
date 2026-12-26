package com.example.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persists whole-day foreground duration per selected reminder app using
 * SharedPreferences keyed by yyyy-MM-dd. Automatically resets at midnight.
 */
class AppDailyTimerRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    var activePackage: String? = null
        private set

    private var trackedDayKey: String = currentDayKey()
    private var baseMillisToday: Long = 0L
    private var sessionStartedAtMillis: Long = 0L
    private var isPaused: Boolean = false

    val isSessionRunning: Boolean
        get() = activePackage != null && !isPaused

    fun startSession(packageName: String, nowMillis: Long = System.currentTimeMillis()) {
        stopSession(nowMillis)
        val today = dayKeyFor(nowMillis)
        ensureDayFresh(today)
        trackedDayKey = today
        activePackage = packageName
        baseMillisToday = prefs.getLong(prefKey(today, packageName), 0L)
        sessionStartedAtMillis = nowMillis
        isPaused = false
    }

    fun pauseSession(nowMillis: Long = System.currentTimeMillis()) {
        val pkg = activePackage ?: return
        if (isPaused) return
        commitElapsed(pkg, nowMillis)
        isPaused = true
    }

    fun resumeSession(nowMillis: Long = System.currentTimeMillis()) {
        val pkg = activePackage ?: return
        if (!isPaused) return
        val today = dayKeyFor(nowMillis)
        ensureDayFresh(today)
        trackedDayKey = today
        baseMillisToday = prefs.getLong(prefKey(today, pkg), 0L)
        sessionStartedAtMillis = nowMillis
        isPaused = false
    }

    fun checkpoint(nowMillis: Long = System.currentTimeMillis()) {
        val pkg = activePackage ?: return
        if (isPaused) return
        commitElapsed(pkg, nowMillis)
    }

    fun stopSession(nowMillis: Long = System.currentTimeMillis()) {
        val pkg = activePackage ?: return
        if (!isPaused) {
            commitElapsed(pkg, nowMillis)
        }
        activePackage = null
        baseMillisToday = 0L
        sessionStartedAtMillis = 0L
        isPaused = false
    }

    fun getCurrentElapsedMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val pkg = activePackage ?: return 0L
        val today = dayKeyFor(nowMillis)
        if (today != trackedDayKey) {
            ensureDayFresh(today)
            trackedDayKey = today
            baseMillisToday = 0L
            sessionStartedAtMillis = nowMillis
            prefs.edit().putLong(prefKey(today, pkg), 0L).apply()
            return 0L
        }
        return if (isPaused) {
            baseMillisToday
        } else {
            baseMillisToday + (nowMillis - sessionStartedAtMillis).coerceAtLeast(0L)
        }
    }

    fun getTodayUsageMap(nowMillis: Long = System.currentTimeMillis()): Map<String, Long> {
        val today = dayKeyFor(nowMillis)
        ensureDayFresh(today)
        val prefix = "t_${today}_"
        val result = linkedMapOf<String, Long>()
        for ((key, value) in prefs.all) {
            if (key.startsWith(prefix) && value is Long && value > 0L) {
                val pkg = key.removePrefix(prefix)
                if (pkg.isNotEmpty()) {
                    result[pkg] = value
                }
            }
        }
        val activePkg = activePackage
        if (activePkg != null) {
            val live = getCurrentElapsedMillis(nowMillis)
            if (live > 0L) {
                result[activePkg] = live
            }
        }
        return result
    }

    private fun commitElapsed(packageName: String, nowMillis: Long) {
        val today = dayKeyFor(nowMillis)
        if (today != trackedDayKey) {
            ensureDayFresh(today)
            trackedDayKey = today
            baseMillisToday = 0L
            sessionStartedAtMillis = nowMillis
            return
        }
        val delta = (nowMillis - sessionStartedAtMillis).coerceAtLeast(0L)
        val total = baseMillisToday + delta
        baseMillisToday = total
        sessionStartedAtMillis = nowMillis
        prefs.edit().putLong(prefKey(today, packageName), total).apply()
    }

    private fun ensureDayFresh(today: String) {
        val savedDay = prefs.getString(KEY_SAVED_DAY, null)
        if (savedDay != today) {
            prefs.edit().clear().putString(KEY_SAVED_DAY, today).apply()
        }
    }

    private fun currentDayKey(): String = dayKeyFor(System.currentTimeMillis())

    private fun dayKeyFor(millis: Long): String = synchronized(dayFormatter) {
        dayFormatter.format(Date(millis))
    }

    private fun prefKey(dayKey: String, packageName: String): String = "t_${dayKey}_$packageName"

    companion object {
        private const val PREFS_NAME = "still_daily_app_timers"
        private const val KEY_SAVED_DAY = "saved_day"

        fun formatDuration(millis: Long): String {
            val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                "${hours}h %02dm".format(minutes)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }

        fun formatCompactDuration(millis: Long): String {
            val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            return when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
                hours > 0L -> "${hours}h"
                minutes > 0L -> "${minutes}m"
                totalSeconds > 0L -> "${totalSeconds}s"
                else -> "0m"
            }
        }
    }
}
