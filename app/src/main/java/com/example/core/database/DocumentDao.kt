package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY lastModified DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE (:folderId IS NULL AND folderId IS NULL) OR folderId = :folderId ORDER BY lastModified DESC")
    fun observeDocumentsInFolder(folderId: String?): Flow<List<DocumentEntity>>

    @Query("SELECT COUNT(*) FROM documents")
    suspend fun countDocuments(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<DocumentEntity>)

    @Query("UPDATE documents SET folderId = :targetFolderId, lastModified = :modifiedAt WHERE id = :docId")
    suspend fun moveDocumentToFolder(docId: String, targetFolderId: String?, modifiedAt: Long)

    @Query("SELECT * FROM documents ORDER BY lastModified DESC")
    suspend fun getAllDocuments(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE id = :docId LIMIT 1")
    suspend fun getDocumentById(docId: String): DocumentEntity?

    @Query(
        "UPDATE documents SET title = :title, pageCount = :pageCount, thumbnailPath = :thumbnailPath, vlmPath = :vlmPath, lastModified = :lastModified WHERE id = :docId"
    )
    suspend fun updateDocumentAfterSave(
        docId: String,
        title: String,
        pageCount: Int,
        thumbnailPath: String?,
        vlmPath: String?,
        lastModified: Long
    )

    @Query("UPDATE documents SET title = :newTitle, lastModified = :modifiedAt WHERE id = :docId")
    suspend fun updateDocumentTitle(docId: String, newTitle: String, modifiedAt: Long)

    @Query("UPDATE documents SET isTrashed = 1, trashedAt = :trashedAt WHERE id = :docId")
    suspend fun setDocumentTrashed(docId: String, trashedAt: Long)

    @Query("UPDATE documents SET isTrashed = 1, trashedAt = :trashedAt WHERE folderId IN (:folderIds)")
    suspend fun setDocumentsTrashedInFolders(folderIds: List<String>, trashedAt: Long)

    @Query("UPDATE documents SET folderId = :folderId, isTrashed = 0, trashedAt = NULL, lastModified = :modifiedAt WHERE id = :docId")
    suspend fun restoreDocumentToFolder(docId: String, folderId: String?, modifiedAt: Long)

    @Query("UPDATE documents SET isTrashed = 0, trashedAt = NULL WHERE folderId IN (:folderIds)")
    suspend fun restoreDocumentsInFolders(folderIds: List<String>)

    @Query("SELECT * FROM documents WHERE isTrashed = 1")
    suspend fun getTrashedDocuments(): List<DocumentEntity>

    @Query("DELETE FROM documents WHERE isTrashed = 1")
    suspend fun deleteAllTrashedDocuments()

    @Query("DELETE FROM documents WHERE id = :docId")
    suspend fun deleteDocumentById(docId: String)

    @Query("DELETE FROM documents WHERE folderId IN (:folderIds)")
    suspend fun deleteDocumentsInFolders(folderIds: List<String>)
}
