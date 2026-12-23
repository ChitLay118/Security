package com.example.feature.cleaner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.design.CleanupResultDialog
import com.example.core.design.ConfirmDeleteDialog
import com.example.core.design.EmptyStateView
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.PermissionGateCard
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiCircularCheckbox
import com.example.core.design.XiaomiCleanerWaveOrb
import com.example.core.permissions.PermissionManager
import com.example.domain.models.JunkCategoryGroup
import com.example.domain.models.JunkCategoryType
import com.example.domain.models.ScannedFileItem
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsCoral
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles

@Composable
fun JunkCleanerScreen(
    viewModel: JunkCleanerViewModel,
    permissionManager: PermissionManager,
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshScan()
    }
    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: "Folder"
            viewModel.addSafFolder(uri, name)
        }
    }

    if (state.pendingConfirmDelete) {
        ConfirmDeleteDialog(
            itemCount = state.selectedIds.size,
            totalBytes = state.selectedBytes,
            onConfirm = { viewModel.executeCleanup() },
            onDismiss = { viewModel.dismissConfirmDelete() }
        )
    }

    state.lastCleanupResult?.let { res ->
        CleanupResultDialog(
            result = res,
            onDismiss = { viewModel.dismissCleanupResult() }
        )
    }

    state.previewItem?.let { item ->
        JunkFilePreviewDialog(
            item = item,
            onOpen = { SystemIntents.openFile(context, item) },
            onShare = { SystemIntents.shareFile(context, item) },
            onDismiss = { viewModel.openPreview(null) }
        )
    }

    val isPostCleanState = state.lastCleanupResult != null ||
        (!state.isLoading && state.groups.all { it.items.isEmpty() })

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.tool_cleaner),
                actions = {
                    IconButton(
                        onClick = { safFolderLauncher.launch(null) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = stringResource(R.string.action_add_folder),
                            tint = HyperOsRoyalBlue
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshScan() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = colors.textPrimary
                        )
                    }
                },
                onBack = onBack
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = state.selectedIds.isNotEmpty() && !state.isLoading,
                enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { viewModel.requestConfirmDelete() },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperOsCoral,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("junk_clean_selected_btn")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.cleaner_clean_up_amount,
                                Formatters.formatBytes(state.selectedBytes)
                            ),
                            style = NovanexTextStyles.ButtonText
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.isLoading) {
                LoadingStateView()
            } else {
                val totalFoundBytes = state.groups.sumOf { it.totalBytes }
                val displayBytes = if (state.selectedBytes > 0L) state.selectedBytes else totalFoundBytes
                val formattedTotal = Formatters.formatBytes(displayBytes)
                val splitTotal = formattedTotal.split(" ")
                val orbNum = splitTotal.firstOrNull() ?: "0"
                val orbUnit = splitTotal.getOrNull(1) ?: "B"
                val tickerPath = state.groups
                    .firstOrNull { it.items.isNotEmpty() }
                    ?.items
                    ?.firstOrNull()
                    ?.displayLocation

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            XiaomiCleanerWaveOrb(
                                primaryValue = orbNum,
                                unitLabel = orbUnit,
                                subtitle = stringResource(R.string.cleaner_orb_subtitle),
                                scanPathTicker = tickerPath,
                                isFinished = isPostCleanState && state.lastCleanupResult != null,
                                finishedLabel = stringResource(R.string.cleaner_finished),
                                active = true,
                                orbSize = 204.dp
                            )
                        }
                    }

                    if (!state.hasMediaAccess || state.safFoldersCount == 0) {
                        item {
                            PermissionGateCard(
                                title = stringResource(R.string.permissions_saf_title),
                                description = stringResource(R.string.permissions_saf_desc),
                                primaryButtonLabel = stringResource(R.string.action_add_folder),
                                onPrimaryAction = { safFolderLauncher.launch(null) },
                                secondaryButtonLabel = if (!state.hasMediaAccess) {
                                    stringResource(R.string.action_grant)
                                } else {
                                    null
                                },
                                onSecondaryAction = if (!state.hasMediaAccess) {
                                    { mediaLauncher.launch(permissionManager.requiredMediaPermissions()) }
                                } else {
                                    null
                                }
                            )
                        }
                    }

                    if (state.groups.all { it.items.isEmpty() }) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.state_empty),
                                subtitle = stringResource(R.string.permissions_saf_desc),
                                icon = Icons.Rounded.CleaningServices,
                                actionLabel = stringResource(R.string.action_add_folder),
                                onAction = { safFolderLauncher.launch(null) }
                            )
                        }
                    } else {
                        items(state.groups, key = { it.type.name }) { group ->
                            JunkGroupCard(
                                group = group,
                                expanded = group.type in state.expandedTypes,
                                selectedIds = state.selectedIds,
                                onToggleExpand = { viewModel.toggleGroupExpanded(group.type) },
                                onToggleGroupSelect = { viewModel.toggleGroupSelection(group) },
                                onToggleItem = { viewModel.toggleItemSelection(it) },
                                onPreviewItem = { viewModel.openPreview(it) },
                                onOpenStorageSettings = { SystemIntents.openStorageSettings(context) }
                            )
                        }
                    }

                    // Post-Clean Hub Recommendation Cards
                    item {
                        PostCleanHubSection(
                            groups = state.groups,
                            onNavigate = onNavigate,
                            onScanAgain = {
                                viewModel.dismissCleanupResult()
                                viewModel.refreshScan()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostCleanHubSection(
    groups: List<JunkCategoryGroup>,
    onNavigate: (NovanexRoute) -> Unit,
    onScanAgain: () -> Unit
) {
    val colors = LocalNovanexColors.current
    val cacheBytes = groups.firstOrNull { it.type == JunkCategoryType.APP_CACHE }?.totalBytes ?: 0L
    val apkBytes = groups.firstOrNull { it.type == JunkCategoryType.APK_INSTALLERS }?.totalBytes ?: 0L
    val downloadsBytes = groups.firstOrNull { it.type == JunkCategoryType.DOWNLOADS }?.totalBytes ?: 0L
    val tempBytes = groups.firstOrNull { it.type == JunkCategoryType.TEMP_FILES }?.totalBytes ?: 0L

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.cleaner_post_hub_title),
            style = NovanexTextStyles.SectionHeading,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        // 4-Column Quick Breakdown Card
        NovanexCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BreakdownStatCol(stringResource(R.string.cleaner_col_app_data), Formatters.formatBytes(cacheBytes))
                BreakdownStatCol(stringResource(R.string.cleaner_col_packages), Formatters.formatBytes(apkBytes))
                BreakdownStatCol(stringResource(R.string.cleaner_col_big_files), Formatters.formatBytes(downloadsBytes))
                BreakdownStatCol(stringResource(R.string.cleaner_col_apps), Formatters.formatBytes(tempBytes))
            }
        }

        PostCleanActionCard(
            title = stringResource(R.string.cleaner_post_whatsapp),
            subtitle = stringResource(R.string.cleaner_post_whatsapp_desc),
            icon = Icons.Rounded.Forum,
            tint = HyperOsEmerald,
            onClick = { onNavigate(NovanexRoute.MessengerCleaner) }
        )
        PostCleanActionCard(
            title = stringResource(R.string.cleaner_post_uninstall),
            subtitle = stringResource(R.string.cleaner_post_uninstall_desc),
            icon = Icons.Rounded.Apps,
            tint = HyperOsRoyalBlue,
            onClick = { onNavigate(NovanexRoute.AppManager) }
        )
        PostCleanActionCard(
            title = stringResource(R.string.cleaner_post_security),
            subtitle = stringResource(R.string.cleaner_post_security_desc),
            icon = Icons.Rounded.VerifiedUser,
            tint = HyperOsEmerald,
            onClick = { onNavigate(NovanexRoute.PrivacyAudit) }
        )

        OutlinedButton(
            onClick = onScanAgain,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = HyperOsRoyalBlue)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.cleaner_scan_again), color = HyperOsRoyalBlue, style = NovanexTextStyles.ButtonText)
        }
    }
}

@Composable
private fun BreakdownStatCol(label: String, value: String) {
    val colors = LocalNovanexColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = NovanexTextStyles.NumericCompact, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
    }
}

@Composable
private fun PostCleanActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalNovanexColors.current
    NovanexCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                    Text(subtitle, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
        }
    }
}

@Composable
private fun JunkGroupCard(
    group: JunkCategoryGroup,
    expanded: Boolean,
    selectedIds: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleGroupSelect: () -> Unit,
    onToggleItem: (String) -> Unit,
    onPreviewItem: (ScannedFileItem) -> Unit,
    onOpenStorageSettings: () -> Unit
) {
    val colors = LocalNovanexColors.current
    val (titleRes, icon) = when (group.type) {
        JunkCategoryType.APP_CACHE -> R.string.cleaner_cat_app_cache to Icons.Rounded.Cached
        JunkCategoryType.TEMP_FILES -> R.string.cleaner_cat_temp_files to Icons.Rounded.Description
        JunkCategoryType.EMPTY_FOLDERS -> R.string.cleaner_cat_empty_folders to Icons.Rounded.FolderOff
        JunkCategoryType.APK_INSTALLERS -> R.string.cleaner_cat_apk_files to Icons.Rounded.Android
        JunkCategoryType.THUMBNAILS -> R.string.cleaner_cat_thumbnails to Icons.Rounded.Image
        JunkCategoryType.DOWNLOADS -> R.string.cleaner_cat_downloads to Icons.Rounded.Download
        JunkCategoryType.SAF_FOLDERS -> R.string.cleaner_cat_saf_folders to Icons.Rounded.CreateNewFolder
    }
    val allSelected = group.items.isNotEmpty() && group.items.all { it.id in selectedIds }

    NovanexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                XiaomiCircularCheckbox(
                    checked = allSelected,
                    enabled = group.items.isNotEmpty(),
                    checkedColor = HyperOsCoral,
                    onCheckedChange = onToggleGroupSelect
                )
                Icon(imageVector = icon, contentDescription = null, tint = HyperOsCoral)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(titleRes),
                        style = NovanexTextStyles.CardTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.items.size} items • ${Formatters.formatBytes(group.totalBytes)}",
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.textSecondary
                    )
                }
            }
            val chevronRotationState = animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "junk_chevron_rot"
            )
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotationState.value }
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (group.items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.state_empty),
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                    )
                } else {
                    group.items.take(40).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPreviewItem(item) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            XiaomiCircularCheckbox(
                                checked = item.id in selectedIds,
                                checkedColor = HyperOsCoral,
                                onCheckedChange = { onToggleItem(item.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = NovanexTextStyles.Body,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.displayLocation,
                                    style = NovanexTextStyles.SmallMetadata,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusBadge(
                                text = Formatters.formatBytes(item.sizeBytes),
                                color = HyperOsCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JunkFilePreviewDialog(
    item: ScannedFileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNovanexColors.current
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = item.name,
                style = NovanexTextStyles.CardTitle,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${stringResource(R.string.label_size)}: ${Formatters.formatBytes(item.sizeBytes)}", color = colors.textSecondary)
                Text("${stringResource(R.string.label_location)}: ${item.displayLocation}", color = colors.textSecondary)
                Text("${stringResource(R.string.label_modified)}: ${Formatters.formatDateTime(context, item.lastModifiedMs)}", color = colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen) {
                Text(stringResource(R.string.action_open), color = HyperOsRoyalBlue)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onShare) {
                    Text(stringResource(R.string.action_share), color = HyperOsRoyalBlue)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_close), color = colors.textSecondary)
                }
            }
        }
    )
}
