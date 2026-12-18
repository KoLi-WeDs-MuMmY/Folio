package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Query("SELECT COUNT(*) FROM folders")
    suspend fun countFolders(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM folders WHERE (:parentId IS NULL AND parentId IS NULL) OR parentId = :parentId")
    suspend fun nextSortOrder(parentId: String?): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Query("UPDATE folders SET name = :newName WHERE id = :folderId")
    suspend fun updateFolderName(folderId: String, newName: String)

    @Query("UPDATE folders SET accentColorHex = :hex WHERE id = :folderId")
    suspend fun updateFolderColor(folderId: String, hex: String)

    @Query("DELETE FROM folders WHERE id IN (:folderIds)")
    suspend fun deleteFoldersByIds(folderIds: List<String>)
}
