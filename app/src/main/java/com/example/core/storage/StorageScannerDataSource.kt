package com.example.core.storage

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.example.core.database.AuthorizedFolderEntity
import com.example.core.permissions.PermissionManager
import com.example.domain.models.CleanupResult
import com.example.domain.models.DuplicateGroup
import com.example.domain.models.FileCategory
import com.example.domain.models.JunkCategoryGroup
import com.example.domain.models.JunkCategoryType
import com.example.domain.models.ScannedFileItem
import com.example.domain.models.StorageOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

class StorageScannerDataSource(
    private val context: Context,
    private val permissionManager: PermissionManager
) {
    private val tempExtensions = setOf("tmp", "temp", "log", "bak", "old", "chk", "part", "crdownload")
    private val docExtensions = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "json", "xml", "zip", "rar", "7z")

    suspend fun scanMediaImages(): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        if (!permissionManager.hasMediaPermissions()) return@withContext emptyList()
        queryMediaStore(
            contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            category = FileCategory.IMAGE,
            includeDuration = false,
            includeDimensions = true
        )
    }

    suspend fun scanMediaVideos(): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        if (!permissionManager.hasMediaPermissions()) return@withContext emptyList()
        queryMediaStore(
            contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            category = FileCategory.VIDEO,
            includeDuration = true,
            includeDimensions = true
        )
    }

    suspend fun scanMediaAudio(): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        if (!permissionManager.hasMediaPermissions()) return@withContext emptyList()
        queryMediaStore(
            contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            category = FileCategory.AUDIO,
            includeDuration = true,
            includeDimensions = false
        )
    }

    suspend fun scanMediaDownloadsAndFiles(): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        if (!permissionManager.hasMediaPermissions()) return@withContext emptyList()
        val uri = MediaStore.Files.getContentUri("external")
        val items = mutableListOf<ScannedFileItem>()
        val projection = mutableListOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.MEDIA_TYPE
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Files.FileColumns.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Files.FileColumns.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
        runCatching {
            context.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                }

                var count = 0
                while (cursor.moveToNext() && count < 1500) {
                    coroutineContext.ensureActive()
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (size <= 0L) continue
                    val id = cursor.getLong(idCol)
                    val name = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: "file_$id"
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val modSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val rel = (if (pathCol >= 0) cursor.getString(pathCol) else null) ?: ""
                    val cat = classifyFileName(name, mime, rel)
                    items.add(
                        ScannedFileItem(
                            id = "ms_file_$id",
                            name = name,
                            uri = ContentUris.withAppendedId(uri, id),
                            filePath = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) rel else null,
                            sizeBytes = size,
                            lastModifiedMs = modSec * 1000L,
                            mimeType = mime,
                            category = cat,
                            displayLocation = rel.ifBlank { "Shared Storage" }
                        )
                    )
                    count++
                }
            }
        }
        items
    }

    private suspend fun queryMediaStore(
        contentUri: Uri,
        category: FileCategory,
        includeDuration: Boolean,
        includeDimensions: Boolean
    ): List<ScannedFileItem> {
        val items = mutableListOf<ScannedFileItem>()
        val projection = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.MediaColumns.DATA)
            }
            if (includeDuration) add(MediaStore.MediaColumns.DURATION)
            if (includeDimensions) {
                add(MediaStore.MediaColumns.WIDTH)
                add(MediaStore.MediaColumns.HEIGHT)
            }
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                contentUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                }
                val durCol = if (includeDuration) cursor.getColumnIndex(MediaStore.MediaColumns.DURATION) else -1
                val wCol = if (includeDimensions) cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH) else -1
                val hCol = if (includeDimensions) cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT) else -1

                var count = 0
                while (cursor.moveToNext() && count < 2000) {
                    coroutineContext.ensureActive()
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (size <= 0L) continue
                    val id = cursor.getLong(idCol)
                    val name = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: "media_$id"
                    val mod = if (dateCol >= 0) cursor.getLong(dateCol) * 1000L else 0L
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val loc = (if (pathCol >= 0) cursor.getString(pathCol) else null) ?: "MediaStore"
                    items.add(
                        ScannedFileItem(
                            id = "ms_${category.name}_$id",
                            name = name,
                            uri = ContentUris.withAppendedId(contentUri, id),
                            filePath = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) loc else null,
                            sizeBytes = size,
                            lastModifiedMs = mod,
                            mimeType = mime,
                            category = category,
                            displayLocation = loc.ifBlank { "MediaStore" },
                            durationMs = if (durCol >= 0) cursor.getLong(durCol) else 0L,
                            width = if (wCol >= 0) cursor.getInt(wCol) else 0,
                            height = if (hCol >= 0) cursor.getInt(hCol) else 0
                        )
                    )
                    count++
                }
            }
        }
        return items
    }

    suspend fun scanSafFolders(folders: List<AuthorizedFolderEntity>): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ScannedFileItem>()
        for (folder in folders) {
            coroutineContext.ensureActive()
            val treeUri = runCatching { Uri.parse(folder.treeUri) }.getOrNull() ?: continue
            val root = DocumentFile.fromTreeUri(context, treeUri) ?: continue
            if (!root.exists() || !root.canRead()) continue
            traverseDocumentTree(root, folder.displayName, results, depth = 0)
        }
        results
    }

    private suspend fun traverseDocumentTree(
        dir: DocumentFile,
        pathPrefix: String,
        out: MutableList<ScannedFileItem>,
        depth: Int
    ) {
        if (depth > 8 || out.size >= 2500) return
        coroutineContext.ensureActive()
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        if (children.isEmpty() && depth > 0) {
            out.add(
                ScannedFileItem(
                    id = "saf_dir_${dir.uri}",
                    name = dir.name ?: "Empty Folder",
                    uri = dir.uri,
                    filePath = null,
                    sizeBytes = 0L,
                    lastModifiedMs = dir.lastModified(),
                    mimeType = null,
                    category = FileCategory.EMPTY_FOLDER,
                    displayLocation = pathPrefix,
                    isSafDocument = true,
                    isDirectory = true,
                    isSafeToSuggestClean = true
                )
            )
            return
        }
        for (child in children) {
            coroutineContext.ensureActive()
            if (out.size >= 2500) break
            val childName = child.name ?: continue
            if (child.isDirectory) {
                if (childName == ".android_secure") continue
                traverseDocumentTree(child, "$pathPrefix/$childName", out, depth + 1)
            } else {
                val cat = classifyFileName(childName, child.type, pathPrefix)
                val safeClean = cat == FileCategory.TEMP || cat == FileCategory.THUMBNAIL || cat == FileCategory.CACHE
                out.add(
                    ScannedFileItem(
                        id = "saf_file_${child.uri}",
                        name = childName,
                        uri = child.uri,
                        filePath = null,
                        sizeBytes = child.length().coerceAtLeast(0L),
                        lastModifiedMs = child.lastModified(),
                        mimeType = child.type,
                        category = cat,
                        displayLocation = pathPrefix,
                        isSafDocument = true,
                        isSafeToSuggestClean = safeClean
                    )
                )
            }
        }
    }

    suspend fun scanOwnAppCache(): List<ScannedFileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<ScannedFileItem>()
        val cacheDirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
        for (dir in cacheDirs) {
            if (!dir.exists()) continue
            collectLocalFiles(dir, "App Cache", FileCategory.CACHE, items, depth = 0)
        }
        items
    }

    private suspend fun collectLocalFiles(
        dir: File,
        location: String,
        defaultCategory: FileCategory,
        out: MutableList<ScannedFileItem>,
        depth: Int
    ) {
        if (depth > 5 || out.size >= 500) return
        coroutineContext.ensureActive()
        val files = dir.listFiles() ?: return
        for (f in files) {
            coroutineContext.ensureActive()
            if (f.isDirectory) {
                if (f.listFiles().isNullOrEmpty()) {
                    out.add(
                        ScannedFileItem(
                            id = "local_dir_${f.absolutePath}",
                            name = f.name,
                            uri = null,
                            filePath = f.absolutePath,
                            sizeBytes = 0L,
                            lastModifiedMs = f.lastModified(),
                            mimeType = null,
                            category = FileCategory.EMPTY_FOLDER,
                            displayLocation = location,
                            isDirectory = true,
                            isSafeToSuggestClean = true
                        )
                    )
                } else {
                    collectLocalFiles(f, "$location/${f.name}", defaultCategory, out, depth + 1)
                }
            } else {
                out.add(
                    ScannedFileItem(
                        id = "local_file_${f.absolutePath}",
                        name = f.name,
                        uri = null,
                        filePath = f.absolutePath,
                        sizeBytes = f.length(),
                        lastModifiedMs = f.lastModified(),
                        mimeType = null,
                        category = defaultCategory,
                        displayLocation = location,
                        isSafeToSuggestClean = true
                    )
                )
            }
        }
    }

    suspend fun scanJunkCategories(
        safFolders: List<AuthorizedFolderEntity>,
        includeThumbnails: Boolean,
        includeEmptyFolders: Boolean,
        includeApks: Boolean
    ): List<JunkCategoryGroup> = withContext(Dispatchers.IO) {
        val cacheItems = scanOwnAppCache().filter { !it.isDirectory }
        val safItems = scanSafFolders(safFolders)
        val msFiles = scanMediaDownloadsAndFiles()
        val allAccessible = (safItems + msFiles).distinctBy { it.uri?.toString() ?: it.id }

        val tempItems = allAccessible.filter { it.category == FileCategory.TEMP }
        val emptyItems = if (includeEmptyFolders) {
            (safItems + scanOwnAppCache()).filter { it.category == FileCategory.EMPTY_FOLDER }
        } else {
            emptyList()
        }
        val apkItems = if (includeApks) allAccessible.filter { it.category == FileCategory.APK } else emptyList()
        val thumbItems = if (includeThumbnails) allAccessible.filter { it.category == FileCategory.THUMBNAIL } else emptyList()
        val downloadItems = allAccessible.filter {
            it.displayLocation.contains("Download", ignoreCase = true) &&
                it.category != FileCategory.TEMP &&
                it.category != FileCategory.APK
        }

        buildList {
            add(
                JunkCategoryGroup(
                    type = JunkCategoryType.APP_CACHE,
                    items = cacheItems,
                    totalBytes = cacheItems.sumOf { it.sizeBytes },
                    isAccessible = true,
                    limitationNote = null
                )
            )
            add(
                JunkCategoryGroup(
                    type = JunkCategoryType.TEMP_FILES,
                    items = tempItems,
                    totalBytes = tempItems.sumOf { it.sizeBytes },
                    isAccessible = safFolders.isNotEmpty() || permissionManager.hasMediaPermissions()
                )
            )
            if (includeEmptyFolders) {
                add(
                    JunkCategoryGroup(
                        type = JunkCategoryType.EMPTY_FOLDERS,
                        items = emptyItems,
                        totalBytes = 0L,
                        isAccessible = safFolders.isNotEmpty()
                    )
                )
            }
            if (includeApks) {
                add(
                    JunkCategoryGroup(
                        type = JunkCategoryType.APK_INSTALLERS,
                        items = apkItems,
                        totalBytes = apkItems.sumOf { it.sizeBytes },
                        isAccessible = safFolders.isNotEmpty() || permissionManager.hasMediaPermissions()
                    )
                )
            }
            if (includeThumbnails) {
                add(
                    JunkCategoryGroup(
                        type = JunkCategoryType.THUMBNAILS,
                        items = thumbItems,
                        totalBytes = thumbItems.sumOf { it.sizeBytes },
                        isAccessible = safFolders.isNotEmpty()
                    )
                )
            }
            add(
                JunkCategoryGroup(
                    type = JunkCategoryType.DOWNLOADS,
                    items = downloadItems,
                    totalBytes = downloadItems.sumOf { it.sizeBytes },
                    isAccessible = safFolders.isNotEmpty() || permissionManager.hasMediaPermissions()
                )
            )
        }
    }

    suspend fun findDuplicates(items: List<ScannedFileItem>): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val sizeBuckets = items
            .filter { !it.isDirectory && it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .filterValues { it.size >= 2 }

        val groups = mutableListOf<DuplicateGroup>()
        for ((sizeBytes, candidates) in sizeBuckets) {
            coroutineContext.ensureActive()
            val hashedItems = mutableListOf<Pair<String, ScannedFileItem>>()
            for (item in candidates) {
                coroutineContext.ensureActive()
                val hash = computeStreamingSha256(item) ?: continue
                hashedItems.add(hash to item.copy(sha256 = hash))
            }
            hashedItems
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size >= 2 }
                .forEach { (hash, dupList) ->
                    groups.add(
                        DuplicateGroup(
                            hash = hash,
                            fileSizeBytes = sizeBytes,
                            files = dupList.sortedBy { it.lastModifiedMs }
                        )
                    )
                }
        }
        groups.sortedByDescending { it.reclaimableBytes }
    }

    suspend fun computeStreamingSha256(item: ScannedFileItem): String? = withContext(Dispatchers.IO) {
        runCatching {
            openItemStream(item)?.use { input ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
        }.getOrNull()
    }

    suspend fun computePerceptualDHash(item: ScannedFileItem): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openItemStream(item)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            val sample = if (maxDim > 64) (maxDim / 32).coerceAtLeast(1) else 1
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = openItemStream(item)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null
            val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            if (scaled !== decoded) decoded.recycle()

            var hash = 0L
            var bit = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val left = luminance(scaled.getPixel(x, y))
                    val right = luminance(scaled.getPixel(x + 1, y))
                    if (left > right) {
                        hash = hash or (1L shl bit)
                    }
                    bit++
                }
            }
            scaled.recycle()
            hash
        }.getOrNull()
    }

    private fun luminance(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    fun findVisuallySimilarImageGroups(
        images: List<ScannedFileItem>,
        maxHammingDistance: Int = 6
    ): List<List<ScannedFileItem>> {
        val withHash = images.filter { it.dHash != null }
        val visited = BooleanArray(withHash.size)
        val groups = mutableListOf<List<ScannedFileItem>>()

        for (i in withHash.indices) {
            if (visited[i]) continue
            val anchor = withHash[i]
            val anchorHash = anchor.dHash ?: continue
            val cluster = mutableListOf(anchor)
            visited[i] = true
            for (j in (i + 1) until withHash.size) {
                if (visited[j]) continue
                val other = withHash[j]
                val otherHash = other.dHash ?: continue
                // Keep exact duplicates out of "similar" if they have identical SHA-256
                if (anchor.sha256 != null && anchor.sha256 == other.sha256) continue
                val distance = java.lang.Long.bitCount(anchorHash xor otherHash)
                if (distance <= maxHammingDistance) {
                    cluster.add(other)
                    visited[j] = true
                }
            }
            if (cluster.size >= 2) {
                groups.add(cluster)
            }
        }
        return groups
    }

    suspend fun deleteItems(items: List<ScannedFileItem>): CleanupResult = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var deletedBytes = 0L
        var failedCount = 0
        var skippedCount = 0
        val failedNames = mutableListOf<String>()

        for (item in items) {
            coroutineContext.ensureActive()
            val deleted = when {
                item.isSafDocument && item.uri != null -> {
                    runCatching {
                        DocumentFile.fromSingleUri(context, item.uri)?.delete() == true
                    }.getOrDefault(false)
                }
                item.filePath != null -> {
                    runCatching { File(item.filePath).delete() }.getOrDefault(false)
                }
                item.uri != null -> {
                    runCatching {
                        context.contentResolver.delete(item.uri, null, null) > 0
                    }.getOrDefault(false)
                }
                else -> {
                    skippedCount++
                    false
                }
            }
            if (deleted) {
                deletedCount++
                deletedBytes += item.sizeBytes
            } else if (item.uri != null || item.filePath != null) {
                failedCount++
                failedNames.add(item.name)
            }
        }

        CleanupResult(
            deletedCount = deletedCount,
            deletedBytes = deletedBytes,
            failedCount = failedCount,
            skippedCount = skippedCount,
            failedNames = failedNames
        )
    }

    suspend fun createSafFolder(parentUri: Uri, folderName: String): Boolean = withContext(Dispatchers.IO) {
        if (folderName.isBlank()) return@withContext false
        runCatching {
            val parent = DocumentFile.fromTreeUri(context, parentUri) ?: return@withContext false
            parent.createDirectory(folderName.trim()) != null
        }.getOrDefault(false)
    }

    suspend fun renameSafItem(item: ScannedFileItem, newName: String): Boolean = withContext(Dispatchers.IO) {
        if (newName.isBlank()) return@withContext false
        if (item.isSafDocument && item.uri != null) {
            return@withContext runCatching {
                DocumentFile.fromSingleUri(context, item.uri)?.renameTo(newName.trim()) == true
            }.getOrDefault(false)
        }
        if (item.filePath != null) {
            return@withContext runCatching {
                val src = File(item.filePath)
                src.renameTo(File(src.parentFile, newName.trim()))
            }.getOrDefault(false)
        }
        false
    }

    suspend fun copyOrMoveToSafFolder(
        item: ScannedFileItem,
        destTreeUri: Uri,
        deleteSourceAfterCopy: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        if (item.isDirectory) return@withContext false
        runCatching {
            val destDir = DocumentFile.fromTreeUri(context, destTreeUri) ?: return@withContext false
            val mime = item.mimeType ?: "application/octet-stream"
            val created = destDir.createFile(mime, item.name) ?: return@withContext false
            val copied = openItemStream(item)?.use { input ->
                context.contentResolver.openOutputStream(created.uri)?.use { output ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                    }
                    true
                } ?: false
            } ?: false
            if (copied && deleteSourceAfterCopy) {
                deleteItems(listOf(item))
            }
            copied
        }.getOrDefault(false)
    }

    fun buildStorageOverview(
        totalBytes: Long,
        usedBytes: Long,
        freeBytes: Long,
        appsBytes: Long,
        isAppStatsAccurate: Boolean,
        allItems: List<ScannedFileItem>
    ): StorageOverview {
        var images = 0L
        var videos = 0L
        var audio = 0L
        var docs = 0L
        var downloads = 0L
        var apks = 0L

        allItems.forEach { item ->
            when {
                item.category == FileCategory.IMAGE -> images += item.sizeBytes
                item.category == FileCategory.VIDEO -> videos += item.sizeBytes
                item.category == FileCategory.AUDIO -> audio += item.sizeBytes
                item.category == FileCategory.APK -> apks += item.sizeBytes
                item.category == FileCategory.DOCUMENT -> docs += item.sizeBytes
                item.displayLocation.contains("Download", ignoreCase = true) -> downloads += item.sizeBytes
            }
        }
        val accounted = appsBytes + images + videos + audio + docs + downloads + apks
        val other = (usedBytes - accounted).coerceAtLeast(0L)

        return StorageOverview(
            totalBytes = totalBytes,
            usedBytes = usedBytes,
            freeBytes = freeBytes,
            appsBytes = appsBytes,
            imagesBytes = images,
            videosBytes = videos,
            audioBytes = audio,
            documentsBytes = docs,
            downloadsBytes = downloads,
            apkBytes = apks,
            otherBytes = other,
            isAppStatsAccurate = isAppStatsAccurate
        )
    }

    private fun openItemStream(item: ScannedFileItem): InputStream? {
        if (item.uri != null) {
            return runCatching { context.contentResolver.openInputStream(item.uri) }.getOrNull()
        }
        if (item.filePath != null) {
            return runCatching { File(item.filePath).inputStream() }.getOrNull()
        }
        return null
    }

    private fun classifyFileName(name: String, mime: String?, location: String): FileCategory {
        val ext = name.substringAfterLast('.', "").lowercase()
        val locLower = location.lowercase()
        return when {
            locLower.contains(".thumbnails") || name.startsWith(".thumbdata", ignoreCase = true) -> FileCategory.THUMBNAIL
            ext in tempExtensions -> FileCategory.TEMP
            ext == "apk" || ext == "apks" || ext == "xapk" -> FileCategory.APK
            mime?.startsWith("image/") == true || ext in setOf("jpg", "jpeg", "png", "webp", "heic", "gif") -> FileCategory.IMAGE
            mime?.startsWith("video/") == true || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") -> FileCategory.VIDEO
            mime?.startsWith("audio/") == true || ext in setOf("mp3", "m4a", "aac", "wav", "ogg", "opus", "flac") -> FileCategory.AUDIO
            ext in docExtensions || mime?.startsWith("text/") == true || mime == "application/pdf" -> FileCategory.DOCUMENT
            locLower.contains("download") -> FileCategory.DOWNLOAD
            else -> FileCategory.OTHER
        }
    }
}
