package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Tracks continuous screen-on duration using zero risky permissions (no PACKAGE_USAGE_STATS,
 * no SYSTEM_ALERT_WINDOW, no AccessibilityService) and triggers a calm breath reminder every
 * 10 minutes of active mobile use.
 */
class BreathReminderTracker(
    private val context: Context,
    private val onScreenOff: (() -> Unit)? = null,
    private val onScreenOn: (() -> Unit)? = null,
    private val onReminderTriggered: () -> Boolean,
) {
    companion object {
        const val CHANNEL_ID = "still_breath_reminder"
        const val NOTIFICATION_ID = 1001
        const val DEFAULT_INTERVAL_MINUTES = 10
        private const val SCREEN_OFF_RESET_MILLIS = 30_000L
    }

    private var activeStartMillis: Long = System.currentTimeMillis()
    private var lastScreenOffMillis: Long = 0L
    private var lastReminderAtMillis: Long = 0L
    private var isScreenInteractive: Boolean = true
    private var isTargetActive: Boolean = true
    private var registered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    lastScreenOffMillis = now
                    onScreenOff?.invoke()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    if (!isScreenInteractive) {
                        val offDuration = now - lastScreenOffMillis
                        if (lastScreenOffMillis > 0L && offDuration >= SCREEN_OFF_RESET_MILLIS) {
                            // User stepped away — reset the active streak
                            activeStartMillis = now
                            lastReminderAtMillis = 0L
                        }
                        isScreenInteractive = true
                        onScreenOn?.invoke()
                    }
                }
            }
        }
    }

    init {
        ensureNotificationChannel()
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = pm?.isInteractive ?: true
        activeStartMillis = System.currentTimeMillis()
    }

    fun register() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(screenReceiver, filter)
        }
        registered = true
    }

    fun unregister() {
        if (!registered) return
        runCatching { context.unregisterReceiver(screenReceiver) }
        registered = false
    }

    fun onTick(nowMillis: Long, intervalMinutes: Int = DEFAULT_INTERVAL_MINUTES) {
        if (!isScreenInteractive || !isTargetActive) return
        val clampedMinutes = intervalMinutes.coerceIn(1, 120)
        val intervalMillis = clampedMinutes * 60_000L
        val reference = maxOf(activeStartMillis, lastReminderAtMillis)
        if (nowMillis - reference >= intervalMillis) {
            lastReminderAtMillis = nowMillis
            val shownAsOverlay = onReminderTriggered()
            if (!shownAsOverlay) {
                postBreathNotification(clampedMinutes)
            }
        }
    }

    fun setTargetActive(active: Boolean, resetOnEnable: Boolean = false, nowMillis: Long = System.currentTimeMillis()) {
        val wasActive = isTargetActive
        isTargetActive = active
        if (active && (!wasActive || resetOnEnable)) {
            resetTimer(nowMillis)
        }
    }

    fun resetTimer(nowMillis: Long = System.currentTimeMillis()) {
        activeStartMillis = nowMillis
        lastReminderAtMillis = 0L
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Breath Reminders",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Calm 10-minute reminder to breathe and step outside"
                    enableVibration(true)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun postBreathNotification(intervalMinutes: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_breath_notification)
            .setContentTitle("Take a deep breath")
            .setContentText("$intervalMinutes min active use — step outside for a moment.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setTimeoutAfter(9000L)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
