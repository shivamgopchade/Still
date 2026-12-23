package com.example.data

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Controls genuine whole-phone monochrome mode via Android's Color Correction daltonizer
 * setting (accessibility_display_daltonizer = 0 for monochromacy) and creates the
 * system RoleManager.ROLE_HOME intent so Still truly replaces the default launcher.
 */
class SystemMonochromeController(private val context: Context) {

    companion object {
        private const val SETTING_DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
        private const val SETTING_DALTONIZER_MODE = "accessibility_display_daltonizer"
        private const val MODE_MONOCHROMACY = 0
    }

    val adbGrantCommand: String
        get() = "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    fun hasWriteSecureSettings(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSystemGrayscaleEnabled(): Boolean {
        return runCatching {
            val enabled = Settings.Secure.getInt(
                context.contentResolver,
                SETTING_DALTONIZER_ENABLED,
                0,
            ) == 1
            val mode = Settings.Secure.getInt(
                context.contentResolver,
                SETTING_DALTONIZER_MODE,
                -1,
            )
            enabled && mode == MODE_MONOCHROMACY
        }.getOrDefault(false)
    }

    fun setSystemGrayscaleEnabled(enabled: Boolean): Boolean {
        if (!hasWriteSecureSettings()) return false
        return runCatching {
            if (enabled) {
                Settings.Secure.putInt(context.contentResolver, SETTING_DALTONIZER_MODE, MODE_MONOCHROMACY)
                Settings.Secure.putInt(context.contentResolver, SETTING_DALTONIZER_ENABLED, 1)
            } else {
                Settings.Secure.putInt(context.contentResolver, SETTING_DALTONIZER_ENABLED, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun copyAdbCommandToClipboard(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            cm.setPrimaryClip(ClipData.newPlainText("Still Grayscale ADB Command", adbGrantCommand))
            true
        }.getOrDefault(false)
    }

    fun createDefaultHomeRoleIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return null
    }

    /**
     * Best-effort deep link straight to Color Correction / Grayscale settings on Samsung One UI
     * and stock Android, falling back gracefully to Accessibility settings.
     */
    fun openSystemGrayscaleSettings(): Boolean {
        val candidates = listOf(
            Intent("com.android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS"),
            Intent("android.settings.COLOR_CORRECTION_SETTINGS"),
            Intent().apply {
                component = ComponentName(
                    "com.android.settings",
                    "com.android.settings.Settings\$DaltonizerSettingsActivity",
                )
            },
            Intent().apply {
                component = ComponentName(
                    "com.android.settings",
                    "com.android.settings.accessibility.ToggleDaltonizerPreferenceFragment",
                )
            },
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )

        for (intent in candidates) {
            val opened = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return false
    }
}
