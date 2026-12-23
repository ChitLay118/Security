package com.example.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val durationMs: Long,
    val categoriesSummary: String,
    val detectedFilesCount: Int,
    val detectedBytes: Long,
    val deletedFilesCount: Int,
    val deletedBytes: Long,
    val errorsSummary: String,
    val status: String
)

@Entity(tableName = "authorized_folders")
data class AuthorizedFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAtMs: Long
)

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY timestampMs DESC")
    fun observeHistory(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ScanHistoryEntity): Long

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}

@Dao
interface AuthorizedFolderDao {
    @Query("SELECT * FROM authorized_folders ORDER BY addedAtMs DESC")
    fun observeFolders(): Flow<List<AuthorizedFolderEntity>>

    @Query("SELECT * FROM authorized_folders ORDER BY addedAtMs DESC")
    suspend fun getAllFolders(): List<AuthorizedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: AuthorizedFolderEntity)

    @Query("DELETE FROM authorized_folders WHERE treeUri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM authorized_folders")
    suspend fun clearAll()
}

@Database(
    entities = [ScanHistoryEntity::class, AuthorizedFolderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun authorizedFolderDao(): AuthorizedFolderDao
}
