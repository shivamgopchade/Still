package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val isSocialOrDistracting: Boolean? = null,
    val isEssential: Boolean? = null,
    val mindfulDelayEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_modes")
data class FocusModeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val durationMinutes: Int,
    val scheduledEnabled: Boolean,
    val startMinutesOfDay: Int,
    val endMinutesOfDay: Int,
    val daysMask: Int,
    val hideSocialApps: Boolean,
    val blockNotifications: Boolean,
    val applyFilterPresetName: String?,
    val extraBlockedPackagesCsv: String,
)

@Entity(tableName = "suppressed_notifications")
data class SuppressedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
    val focusModeName: String,
    val isReviewed: Boolean = false,
)
