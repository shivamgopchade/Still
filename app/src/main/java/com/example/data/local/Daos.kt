package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppOverrideDao {
    @Query("SELECT * FROM app_overrides")
    fun observeAll(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppOverrideEntity?

    @Query("SELECT * FROM app_overrides")
    suspend fun getAllOnce(): List<AppOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppOverrideEntity)

    @Query("DELETE FROM app_overrides WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface FocusModeDao {
    @Query("SELECT * FROM focus_modes ORDER BY id ASC")
    fun observeAll(): Flow<List<FocusModeEntity>>

    @Query("SELECT COUNT(*) FROM focus_modes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FocusModeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FocusModeEntity>)

    @Update
    suspend fun update(entity: FocusModeEntity)

    @Query("DELETE FROM focus_modes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SuppressedNotificationDao {
    @Query("SELECT * FROM suppressed_notifications ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<SuppressedNotificationEntity>>

    @Query("SELECT COUNT(*) FROM suppressed_notifications WHERE isReviewed = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SuppressedNotificationEntity)

    @Query("UPDATE suppressed_notifications SET isReviewed = 1 WHERE isReviewed = 0")
    suspend fun markAllReviewed()

    @Query("DELETE FROM suppressed_notifications")
    suspend fun clearAll()
}
