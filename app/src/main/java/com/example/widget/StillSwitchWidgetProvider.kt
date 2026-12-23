package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.InstalledAppsRepository

/**
 * Monochrome pill widget allowing quick switching between Samsung One UI Home
 * and Still launcher from either home screen.
 */
class StillSwitchWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_SWITCH_TO_ONE_UI = "com.example.widget.ACTION_SWITCH_TO_ONE_UI"
        const val EXTRA_REQUEST_STILL_DEFAULT = "extra_request_still_default"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, StillSwitchWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val isStillDefault = InstalledAppsRepository(context).isDefaultLauncher()
                ids.forEach { id ->
                    manager.updateAppWidget(id, buildRemoteViews(context, isStillDefault))
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, StillSwitchWidgetProvider::class.java)
            return runCatching {
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun buildRemoteViews(context: Context, isStillDefault: Boolean): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_still_switch)

            // Active pill styling reflecting current default launcher
            if (isStillDefault) {
                views.setInt(R.id.widget_btn_still, "setBackgroundResource", R.drawable.widget_switch_thumb)
                views.setTextColor(R.id.widget_btn_still, Color.parseColor("#181818"))
                views.setInt(R.id.widget_btn_oneui, "setBackgroundColor", Color.TRANSPARENT)
                views.setTextColor(R.id.widget_btn_oneui, Color.parseColor("#B3B3B3"))
            } else {
                views.setInt(R.id.widget_btn_still, "setBackgroundColor", Color.TRANSPARENT)
                views.setTextColor(R.id.widget_btn_still, Color.parseColor("#B3B3B3"))
                views.setInt(R.id.widget_btn_oneui, "setBackgroundResource", R.drawable.widget_switch_thumb)
                views.setTextColor(R.id.widget_btn_oneui, Color.parseColor("#181818"))
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // STILL: open Still Home and prompt RoleManager default switch if not already default
            val stillIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_REQUEST_STILL_DEFAULT, true)
            }
            val stillPendingIntent = PendingIntent.getActivity(context, 201, stillIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_still, stillPendingIntent)

            // ONE UI: launch Samsung One UI Home directly with zero dialogs
            val oneUiIntent = Intent(context, StillSwitchWidgetProvider::class.java).apply {
                action = ACTION_SWITCH_TO_ONE_UI
            }
            val oneUiPendingIntent = PendingIntent.getBroadcast(context, 202, oneUiIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_oneui, oneUiPendingIntent)

            return views
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val isStillDefault = InstalledAppsRepository(context).isDefaultLauncher()
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, isStillDefault))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SWITCH_TO_ONE_UI) {
            InstalledAppsRepository(context).openOneUiHome()
            updateAllWidgets(context)
        }
    }
}
