package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.AuthorizedFolderDao
import com.example.core.database.AuthorizedFolderEntity
import com.example.core.permissions.PermissionManager
import com.example.core.storage.StorageScannerDataSource
import com.example.domain.models.FileCategory
import com.example.domain.models.ScannedFileItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StorageAndDuplicateTest {

    private val fakeFolderDao = object : AuthorizedFolderDao {
        override fun observeFolders(): Flow<List<AuthorizedFolderEntity>> = flowOf(emptyList())
        override suspend fun getAllFolders(): List<AuthorizedFolderEntity> = emptyList()
        override suspend fun upsert(folder: AuthorizedFolderEntity) {}
        override suspend fun deleteByUri(uri: String) {}
        override suspend fun clearAll() {}
    }

    @Test
    fun `findDuplicates detects exact SHA-256 matches regardless of filename`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scanner = StorageScannerDataSource(context, PermissionManager(context, fakeFolderDao))

        val tempDir = File(context.cacheDir, "dup_test").apply { mkdirs() }
        val fileA = File(tempDir, "photo_original.jpg").apply { writeBytes("hello-novanex-duplicate-bytes".toByteArray()) }
        val fileB = File(tempDir, "renamed_copy.jpg").apply { writeBytes("hello-novanex-duplicate-bytes".toByteArray()) }
        val fileC = File(tempDir, "different_same_len.jpg").apply { writeBytes("hello-novanex-distinct!-bytes".toByteArray()) }

        val items = listOf(fileA, fileB, fileC).map { f ->
            ScannedFileItem(
                id = f.absolutePath,
                name = f.name,
                uri = null,
                filePath = f.absolutePath,
                sizeBytes = f.length(),
                lastModifiedMs = f.lastModified(),
                mimeType = "image/jpeg",
                category = FileCategory.IMAGE,
                displayLocation = "Test"
            )
        }

        val groups = scanner.findDuplicates(items)
        assertEquals(1, groups.size)
        assertEquals(2, groups.first().files.size)
        assertNotEquals(fileC.name, groups.first().files[0].name)
        assertNotEquals(fileC.name, groups.first().files[1].name)

        val expectedDeletedBytes = fileB.length()
        // Delete one duplicate safely and verify real CleanupResult accounting
        val result = scanner.deleteItems(listOf(items[1]))
        assertEquals(1, result.deletedCount)
        assertEquals(expectedDeletedBytes, result.deletedBytes)
        assertEquals(0, result.failedCount)
        assertTrue(fileA.exists())
        assertTrue(!fileB.exists())

        tempDir.deleteRecursively()
    }
}
