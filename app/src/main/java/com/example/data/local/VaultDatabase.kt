package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.NotificationType
import com.example.data.model.SystemNotificationEvent
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileName: String,
    val folderName: String,
    val format: String,
    val uriString: String,
    val thumbnailPath: String?,
    val mockDrawableRes: Int?,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val lastPositionMs: Long,
    val isFavorite: Boolean,
    val isMock: Boolean,
)

@Entity(tableName = "system_logs")
data class SystemLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val headline: String,
    val message: String,
    val rankCode: String?,
    val timestampMs: Long,
)

fun VideoEntity.toDomain(): VideoItem = VideoItem(
    id = id,
    title = title,
    fileName = fileName,
    folderName = folderName,
    format = VideoFormat.entries.firstOrNull { it.name == format } ?: VideoFormat.MP4,
    uriString = uriString,
    thumbnailPath = thumbnailPath,
    mockDrawableRes = mockDrawableRes,
    width = width,
    height = height,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    dateAddedMs = dateAddedMs,
    lastPositionMs = lastPositionMs,
    isFavorite = isFavorite,
    isMock = isMock,
)

fun VideoItem.toEntity(): VideoEntity = VideoEntity(
    id = id,
    title = title,
    fileName = fileName,
    folderName = folderName,
    format = format.name,
    uriString = uriString,
    thumbnailPath = thumbnailPath,
    mockDrawableRes = mockDrawableRes,
    width = width,
    height = height,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    dateAddedMs = dateAddedMs,
    lastPositionMs = lastPositionMs,
    isFavorite = isFavorite,
    isMock = isMock,
)

fun SystemLogEntity.toDomain(): SystemNotificationEvent = SystemNotificationEvent(
    id = id,
    type = NotificationType.entries.firstOrNull { it.name == type } ?: NotificationType.SYSTEM,
    headline = headline,
    message = message,
    rank = rankCode?.let { VideoRank.fromCode(it) },
    timestampMs = timestampMs,
)

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos ORDER BY dateAddedMs DESC")
    fun observeAll(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos")
    suspend fun getAll(): List<VideoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<VideoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VideoEntity)

    @Query("UPDATE videos SET title = :newTitle, fileName = :newFileName WHERE id = :id")
    suspend fun rename(id: String, newTitle: String, newFileName: String)

    @Query("UPDATE videos SET folderName = :folderName WHERE id = :id")
    suspend fun moveToFolder(id: String, folderName: String)

    @Query("UPDATE videos SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE videos SET lastPositionMs = :positionMs WHERE id = :id")
    suspend fun updateProgress(id: String, positionMs: Long)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM videos WHERE isMock = 1")
    suspend fun clearMockVideos()
}

@Dao
interface SystemLogDao {
    @Query("SELECT * FROM system_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeLogs(): Flow<List<SystemLogEntity>>

    @Insert
    suspend fun insert(log: SystemLogEntity)

    @Query("DELETE FROM system_logs")
    suspend fun clearAll()
}

@Database(
    entities = [VideoEntity::class, SystemLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun systemLogDao(): SystemLogDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        fun getInstance(context: Context): VaultDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "shadow_vault.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
