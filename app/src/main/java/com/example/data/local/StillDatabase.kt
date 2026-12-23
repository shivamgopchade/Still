package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.FilterPreset
import com.example.data.model.FocusMode

@Database(
    entities = [
        AppOverrideEntity::class,
        FocusModeEntity::class,
        SuppressedNotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StillDatabase : RoomDatabase() {
    abstract fun appOverrideDao(): AppOverrideDao
    abstract fun focusModeDao(): FocusModeDao
    abstract fun suppressedNotificationDao(): SuppressedNotificationDao

    companion object {
        @Volatile
        private var instance: StillDatabase? = null

        fun getInstance(context: Context): StillDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StillDatabase::class.java,
                    "still_launcher.db",
                ).build().also { instance = it }
            }
        }

        val defaultFocusModes: List<FocusModeEntity> = listOf(
            FocusModeEntity(
                name = "Deep Work",
                description = "Hides social media and video apps, blocks addictive alerts, sharp ink monochrome.",
                durationMinutes = 45,
                scheduledEnabled = true,
                startMinutesOfDay = 9 * 60, // 09:00
                endMinutesOfDay = 12 * 60, // 12:00
                daysMask = 0b0011111, // Mon-Fri
                hideSocialApps = true,
                blockNotifications = true,
                applyFilterPresetName = FilterPreset.HIGH_CONTRAST.name,
                extraBlockedPackagesCsv = "",
            ),
            FocusModeEntity(
                name = "Social Detox",
                description = "Removes social feeds from launcher and pauses their notifications silently.",
                durationMinutes = 60,
                scheduledEnabled = false,
                startMinutesOfDay = 13 * 60, // 13:00
                endMinutesOfDay = 17 * 60, // 17:00
                daysMask = 0b1111111, // Daily
                hideSocialApps = true,
                blockNotifications = true,
                applyFilterPresetName = FilterPreset.WARM_PAPER.name,
                extraBlockedPackagesCsv = "",
            ),
            FocusModeEntity(
                name = "Wind Down",
                description = "Nighttime OLED void dimming with zero distracting apps or late notifications.",
                durationMinutes = 90,
                scheduledEnabled = true,
                startMinutesOfDay = 22 * 60, // 22:00
                endMinutesOfDay = 7 * 60, // 07:00
                daysMask = 0b1111111, // Daily
                hideSocialApps = true,
                blockNotifications = true,
                applyFilterPresetName = FilterPreset.OLED_VOID.name,
                extraBlockedPackagesCsv = "",
            ),
        )
    }
}

fun FocusModeEntity.toDomain(): FocusMode = FocusMode(
    id = id,
    name = name,
    description = description,
    durationMinutes = durationMinutes,
    scheduledEnabled = scheduledEnabled,
    startMinutesOfDay = startMinutesOfDay,
    endMinutesOfDay = endMinutesOfDay,
    daysMask = daysMask,
    hideSocialApps = hideSocialApps,
    blockNotifications = blockNotifications,
    applyFilterPreset = applyFilterPresetName?.let { raw ->
        runCatching { FilterPreset.valueOf(raw) }.getOrNull()
    },
    extraBlockedPackages = extraBlockedPackagesCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet(),
)

fun FocusMode.toEntity(): FocusModeEntity = FocusModeEntity(
    id = id,
    name = name,
    description = description,
    durationMinutes = durationMinutes,
    scheduledEnabled = scheduledEnabled,
    startMinutesOfDay = startMinutesOfDay,
    endMinutesOfDay = endMinutesOfDay,
    daysMask = daysMask,
    hideSocialApps = hideSocialApps,
    blockNotifications = blockNotifications,
    applyFilterPresetName = applyFilterPreset?.name,
    extraBlockedPackagesCsv = extraBlockedPackages.joinToString(","),
)
