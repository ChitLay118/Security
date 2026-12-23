package com.example.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.SystemIntents
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.core.permissions.PermissionManager
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.launch

@Composable
fun PermissionsScreen(
    permissionManager: PermissionManager,
    onBack: () -> Unit
) {
    val colors = LocalNovanexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safFolders by permissionManager.authorizedFolders.collectAsStateWithLifecycle(initialValue = emptyList())
    var refreshTick by remember { mutableIntStateOf(0) }

    val mediaGranted = remember(refreshTick) { permissionManager.hasMediaPermissions() }
    val usageGranted = remember(refreshTick) { permissionManager.hasUsageAccess() }
    val notifGranted = remember(refreshTick) { permissionManager.hasNotificationPermission() }

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick++ }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: "Folder"
            scope.launch { permissionManager.persistSafFolder(uri, name) }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.permissions_title),
                subtitle = stringResource(R.string.permissions_subtitle),
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PermissionItemCard(
                        title = stringResource(R.string.permissions_media_title),
                        description = stringResource(R.string.permissions_media_desc),
                        granted = mediaGranted,
                        actionLabel = if (mediaGranted) stringResource(R.string.action_open_settings) else stringResource(R.string.action_grant),
                        onAction = {
                            if (mediaGranted) SystemIntents.openAppInfo(context, context.packageName)
                            else mediaLauncher.launch(permissionManager.requiredMediaPermissions())
                        }
                    )
                }

                item {
                    PermissionItemCard(
                        title = stringResource(R.string.permissions_usage_title),
                        description = stringResource(R.string.permissions_usage_desc),
                        granted = usageGranted,
                        actionLabel = stringResource(R.string.action_open_settings),
                        onAction = { SystemIntents.openUsageAccessSettings(context) }
                    )
                }

                item {
                    PermissionItemCard(
                        title = stringResource(R.string.permissions_notif_title),
                        description = stringResource(R.string.permissions_notif_desc),
                        granted = notifGranted,
                        actionLabel = if (notifGranted) stringResource(R.string.action_open_settings) else stringResource(R.string.action_grant),
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                SystemIntents.openNotificationSettings(context)
                            }
                        }
                    )
                }

                item {
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.permissions_saf_title), style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                Text(stringResource(R.string.permissions_saf_desc), style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                            }
                            StatusBadge(
                                text = stringResource(R.string.permissions_folders_count, safFolders.size),
                                color = colors.secondaryAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { safLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF042215))
                        ) {
                            Text(stringResource(R.string.action_add_folder))
                        }
                    }
                }

                items(safFolders, key = { it.treeUri }) { folder ->
                    NovanexCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder.displayName, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                Text(folder.treeUri, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                            }
                            IconButton(
                                onClick = { scope.launch { permissionManager.removeSafFolder(folder.treeUri) } },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = colors.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = LocalNovanexColors.current
    NovanexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = NovanexTextStyles.CardTitle, color = colors.textPrimary, modifier = Modifier.weight(1f))
            StatusBadge(
                text = if (granted) stringResource(R.string.permissions_granted) else stringResource(R.string.permissions_not_granted),
                color = if (granted) colors.accent else colors.warning
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(description, style = NovanexTextStyles.Body, color = colors.textSecondary)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(onClick = onAction) {
            Text(actionLabel, color = colors.accent)
        }
    }
}
