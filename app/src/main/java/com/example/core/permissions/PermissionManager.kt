package com.example.core.permissions

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import com.example.core.database.AuthorizedFolderDao
import com.example.core.database.AuthorizedFolderEntity
import kotlinx.coroutines.flow.Flow

data class PermissionStatusSnapshot(
    val mediaGranted: Boolean,
    val usageAccessGranted: Boolean,
    val notificationsGranted: Boolean,
    val safFoldersCount: Int
)

class PermissionManager(
    private val context: Context,
    private val authorizedFolderDao: AuthorizedFolderDao
) {
    val authorizedFolders: Flow<List<AuthorizedFolderEntity>> = authorizedFolderDao.observeFolders()

    fun requiredMediaPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun hasMediaPermissions(): Boolean {
        return requiredMediaPermissions().any { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasAllMediaPermissions(): Boolean {
        return requiredMediaPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @Suppress("DEPRECATION")
    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun getSnapshot(): PermissionStatusSnapshot {
        val folders = authorizedFolderDao.getAllFolders()
        return PermissionStatusSnapshot(
            mediaGranted = hasMediaPermissions(),
            usageAccessGranted = hasUsageAccess(),
            notificationsGranted = hasNotificationPermission(),
            safFoldersCount = folders.size
        )
    }

    suspend fun persistSafFolder(uri: Uri, displayName: String) {
        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        authorizedFolderDao.upsert(
            AuthorizedFolderEntity(
                treeUri = uri.toString(),
                displayName = displayName,
                addedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeSafFolder(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        authorizedFolderDao.deleteByUri(uriString)
    }
}
