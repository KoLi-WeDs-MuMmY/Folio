package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.DocumentEntity
import com.example.core.database.DocumentType
import com.example.core.database.FolderEntity
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryUiState
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryWebCacheManagerTest {

    @Test
    fun `folder and file caches reuse untouched entries and invalidate only on folder or front-page changes`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheManager = LibraryWebCacheManager(context)
        cacheManager.clearCoverCache()

        val thumb1 = File(context.cacheDir, "test_doc_1.png").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        }
        val thumb2 = File(context.cacheDir, "test_doc_2.png").apply {
            writeBytes(byteArrayOf(9, 8, 7, 6, 5))
        }

        val folderA = FolderEntity("folder_a", "Onboarding", null, "#5B7E6C", 0, 100L)
        val folderB = FolderEntity("folder_b", "Documents", null, "#8C6B43", 1, 200L)
        val doc1 = DocumentEntity("doc_1", "folder_a", "Sketch notes", DocumentType.NOTE, 3, thumb1.absolutePath, null, "note", 1000L, 500L)
        val doc2 = DocumentEntity("doc_2", "folder_b", "Q3 Brief", DocumentType.DOCX, 11, thumb2.absolutePath, null, "docx", 2000L, 600L)

        val uiState1 = LibraryUiState(
            allFoldersFlat = listOf(
                FolderUiModel("folder_a", "Onboarding", null, "#5B7E6C", 1, listOf(thumb1.absolutePath), false, emptyList()),
                FolderUiModel("folder_b", "Documents", null, "#8C6B43", 1, listOf(thumb2.absolutePath), false, emptyList())
            ),
            childFolders = listOf(
                FolderUiModel("folder_a", "Onboarding", null, "#5B7E6C", 1, listOf(thumb1.absolutePath), false, emptyList()),
                FolderUiModel("folder_b", "Documents", null, "#8C6B43", 1, listOf(thumb2.absolutePath), false, emptyList())
            ),
            documents = listOf(
                DocumentUiModel("doc_1", "folder_a", "Sketch notes", DocumentType.NOTE, 3, thumb1.absolutePath, null, listOf("note"), "5m ago"),
                DocumentUiModel("doc_2", "folder_b", "Q3 Brief", DocumentType.DOCX, 11, thumb2.absolutePath, null, listOf("docx"), "2m ago")
            )
        )

        val firstBuild = cacheManager.buildAndPersistSnapshot(
            uiState = uiState1,
            settings = VellumSettingsState(isAmoledDark = true),
            isUnfiledSelected = false,
            isTrashSelected = false,
            allFoldersRaw = listOf(folderA, folderB),
            allDocsRaw = listOf(doc1, doc2)
        )

        val firstJson = JSONObject(firstBuild.jsonString)
        assertEquals("amoled", firstJson.getString("themeMode"))
        val folderAFirstFp = firstJson.getJSONArray("folders").getJSONObject(0).getString("fingerprint")
        val folderBFirstFp = firstJson.getJSONArray("folders").getJSONObject(1).getString("fingerprint")
        val doc1FirstCover = firstJson.getJSONArray("files").getJSONObject(0).getString("coverUrl")
        val doc2FirstCover = firstJson.getJSONArray("files").getJSONObject(1).getString("coverUrl")

        // Switch theme to Light without modifying folders/files:
        // themeMode must flip to "light", while folder & document fingerprints/covers remain untouched
        val themeSwitchBuild = cacheManager.buildAndPersistSnapshot(
            uiState = uiState1,
            settings = VellumSettingsState(isAmoledDark = false),
            isUnfiledSelected = false,
            isTrashSelected = false,
            allFoldersRaw = listOf(folderA, folderB),
            allDocsRaw = listOf(doc1, doc2)
        )
        val lightJson = JSONObject(themeSwitchBuild.jsonString)
        assertEquals("light", lightJson.getString("themeMode"))
        assertEquals(folderAFirstFp, lightJson.getJSONArray("folders").getJSONObject(0).getString("fingerprint"))
        assertEquals(folderBFirstFp, lightJson.getJSONArray("folders").getJSONObject(1).getString("fingerprint"))

        // Update front page thumbnail ONLY for doc_1 (inside folder_a)
        thumb1.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9))
        val afterCoverUpdateBuild = cacheManager.buildAndPersistSnapshot(
            uiState = uiState1,
            settings = VellumSettingsState(isAmoledDark = false),
            isUnfiledSelected = false,
            isTrashSelected = false,
            allFoldersRaw = listOf(folderA, folderB),
            allDocsRaw = listOf(doc1, doc2)
        )
        val updatedJson = JSONObject(afterCoverUpdateBuild.jsonString)
        val folderANewFp = updatedJson.getJSONArray("folders").getJSONObject(0).getString("fingerprint")
        val folderBNewFp = updatedJson.getJSONArray("folders").getJSONObject(1).getString("fingerprint")
        val doc1NewCover = updatedJson.getJSONArray("files").getJSONObject(0).getString("coverUrl")
        val doc2NewCover = updatedJson.getJSONArray("files").getJSONObject(1).getString("coverUrl")

        assertNotEquals("folder_a fingerprint should invalidate when contained cover changes", folderAFirstFp, folderANewFp)
        assertEquals("folder_b fingerprint must stay cached when untouched", folderBFirstFp, folderBNewFp)
        assertNotEquals("doc_1 coverUrl should change when new front page PNG is saved", doc1FirstCover, doc1NewCover)
        assertEquals("doc_2 coverUrl must remain cached when untouched", doc2FirstCover, doc2NewCover)

        // Verify cached files are directly readable and traversal is blocked
        assertNotNull(cacheManager.resolveCacheFile("snapshot.json"))
        val relativeCover = doc1NewCover.removePrefix("https://vellum.local/cache/")
        val resolvedCover = cacheManager.resolveCacheFile(relativeCover)
        assertNotNull(resolvedCover)
        assertTrue(resolvedCover!!.exists())
        assertNull(cacheManager.resolveCacheFile("../secret.txt"))
    }

    @Test
    fun `moving last file out of folder resets fileCount to zero and empties peekingSheets`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheManager = LibraryWebCacheManager(context)
        cacheManager.clearCoverCache()

        val folderA = FolderEntity("folder_only", "Solo Folder", null, "#4A6B8A", 0, 100L)
        val folderB = FolderEntity("folder_dest", "Archive", null, "#5B7E6C", 1, 200L)
        val soleDoc = DocumentEntity("doc_solo", "folder_only", "Last Note", DocumentType.NOTE, 2, null, null, "note", 500L, 500L)

        val beforeState = LibraryUiState(
            allFoldersFlat = listOf(
                FolderUiModel("folder_only", "Solo Folder", null, "#4A6B8A", 1, emptyList(), false, emptyList()),
                FolderUiModel("folder_dest", "Archive", null, "#5B7E6C", 0, emptyList(), false, emptyList())
            ),
            childFolders = listOf(
                FolderUiModel("folder_only", "Solo Folder", null, "#4A6B8A", 1, emptyList(), false, emptyList()),
                FolderUiModel("folder_dest", "Archive", null, "#5B7E6C", 0, emptyList(), false, emptyList())
            ),
            documents = listOf(
                DocumentUiModel("doc_solo", "folder_only", "Last Note", DocumentType.NOTE, 2, null, null, listOf("note"), "1m ago")
            )
        )

        val beforeJson = JSONObject(
            cacheManager.buildAndPersistSnapshot(
                uiState = beforeState,
                settings = VellumSettingsState(isAmoledDark = true),
                isUnfiledSelected = false,
                isTrashSelected = false,
                allFoldersRaw = listOf(folderA, folderB),
                allDocsRaw = listOf(soleDoc)
            ).jsonString
        )
        assertEquals(1, beforeJson.getJSONArray("folders").getJSONObject(0).getInt("fileCount"))
        assertEquals(1, beforeJson.getJSONArray("folders").getJSONObject(0).getJSONArray("peekingSheets").length())

        val movedDoc = soleDoc.copy(folderId = "folder_dest")
        val afterState = LibraryUiState(
            allFoldersFlat = listOf(
                FolderUiModel("folder_only", "Solo Folder", null, "#4A6B8A", 0, emptyList(), false, emptyList()),
                FolderUiModel("folder_dest", "Archive", null, "#5B7E6C", 1, emptyList(), false, emptyList())
            ),
            childFolders = listOf(
                FolderUiModel("folder_only", "Solo Folder", null, "#4A6B8A", 0, emptyList(), false, emptyList()),
                FolderUiModel("folder_dest", "Archive", null, "#5B7E6C", 1, emptyList(), false, emptyList())
            ),
            documents = listOf(
                DocumentUiModel("doc_solo", "folder_dest", "Last Note", DocumentType.NOTE, 2, null, null, listOf("note"), "just now")
            )
        )

        val afterJson = JSONObject(
            cacheManager.buildAndPersistSnapshot(
                uiState = afterState,
                settings = VellumSettingsState(isAmoledDark = true),
                isUnfiledSelected = false,
                isTrashSelected = false,
                allFoldersRaw = listOf(folderA, folderB),
                allDocsRaw = listOf(movedDoc)
            ).jsonString
        )
        val sourceFolderJson = afterJson.getJSONArray("folders").getJSONObject(0)
        val destFolderJson = afterJson.getJSONArray("folders").getJSONObject(1)
        assertEquals(0, sourceFolderJson.getInt("fileCount"))
        assertEquals(0, sourceFolderJson.getJSONArray("peekingSheets").length())
        assertEquals(1, destFolderJson.getInt("fileCount"))
        assertEquals(1, destFolderJson.getJSONArray("peekingSheets").length())
    }
}
