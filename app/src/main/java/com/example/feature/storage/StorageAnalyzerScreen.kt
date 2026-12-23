package com.example.feature.storage

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.core.design.ChartSlice
import com.example.core.design.CleanupResultDialog
import com.example.core.design.ConfirmDeleteDialog
import com.example.core.design.DonutStorageChart
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.PermissionGateCard
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiCircularCheckbox
import com.example.core.design.XiaomiStorageSegmentedBar
import com.example.core.permissions.PermissionManager
import com.example.domain.models.SortOrder
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsAmber
import com.example.ui.theme.HyperOsCoral
import com.example.ui.theme.HyperOsCyanPrimary
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles

@Composable
fun StorageAnalyzerScreen(
    viewModel: StorageAnalyzerViewModel,
    permissionManager: PermissionManager,
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refresh() }

    val safLauncher = rememberLauncherForActivityResult(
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
            onConfirm = { viewModel.executeDelete() },
            onDismiss = { viewModel.dismissConfirmDelete() }
        )
    }

    state.cleanupResult?.let { res ->
        CleanupResultDialog(result = res, onDismiss = { viewModel.dismissCleanupResult() })
    }

    state.previewItem?.let { item ->
        AlertDialog(
            onDismissRequest = { viewModel.openPreview(null) },
            containerColor = colors.surface,
            title = { Text(item.name, style = NovanexTextStyles.CardTitle, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${stringResource(R.string.label_size)}: ${Formatters.formatBytes(item.sizeBytes)}", color = colors.textSecondary)
                    Text("${stringResource(R.string.label_location)}: ${item.displayLocation}", color = colors.textSecondary)
                    Text("${stringResource(R.string.label_modified)}: ${Formatters.formatDateTime(context, item.lastModifiedMs)}", color = colors.textSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { SystemIntents.openFile(context, item) }) {
                    Text(stringResource(R.string.action_open), color = HyperOsRoyalBlue)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { SystemIntents.shareFile(context, item) }) {
                        Text(stringResource(R.string.action_share), color = HyperOsRoyalBlue)
                    }
                    TextButton(onClick = { viewModel.openPreview(null) }) {
                        Text(stringResource(R.string.action_close), color = colors.textSecondary)
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.deep_clean_header),
                actions = {
                    IconButton(
                        onClick = { safLauncher.launch(null) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.action_add_folder), tint = HyperOsRoyalBlue)
                    }
                    IconButton(
                        onClick = { viewModel.refresh() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh), tint = colors.textPrimary)
                    }
                },
                onBack = onBack
            )
        },
        bottomBar = {
            if (state.selectedIds.isNotEmpty()) {
                Surface(color = colors.surface, tonalElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.label_selected_summary,
                                state.selectedIds.size,
                                Formatters.formatBytes(state.selectedBytes)
                            ),
                            style = NovanexTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Button(
                            onClick = { viewModel.requestConfirmDelete() },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HyperOsCoral, contentColor = Color.White),
                            modifier = Modifier.testTag("storage_delete_btn")
                        ) {
                            Text(stringResource(R.string.action_delete))
                        }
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
                val overview = state.overview
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (overview != null) {
                        item {
                            val slices = listOf(
                                ChartSlice(stringResource(R.string.storage_cat_apps), overview.appsBytes, colors.chartApps),
                                ChartSlice(stringResource(R.string.storage_cat_images), overview.imagesBytes, colors.chartImages),
                                ChartSlice(stringResource(R.string.storage_cat_videos), overview.videosBytes, colors.chartVideos),
                                ChartSlice(stringResource(R.string.storage_cat_audio), overview.audioBytes, colors.chartAudio),
                                ChartSlice(stringResource(R.string.storage_cat_docs), overview.documentsBytes, colors.chartDocs),
                                ChartSlice(stringResource(R.string.storage_cat_downloads), overview.downloadsBytes, colors.chartDownloads),
                                ChartSlice(stringResource(R.string.storage_cat_apk), overview.apkBytes, colors.chartApk),
                                ChartSlice(stringResource(R.string.storage_cat_other), overview.otherBytes, colors.chartOther)
                            )
                            val totalSafe = overview.totalBytes.coerceAtLeast(1L).toFloat()
                            val accessibleShare = (state.files.sumOf { it.sizeBytes }.toFloat() / totalSafe).coerceIn(0f, 0.35f)
                            NovanexCard {
                                XiaomiStorageSegmentedBar(
                                    usedPercentText = Formatters.formatPercent(overview.usedFraction),
                                    occupiedLabel = stringResource(R.string.storage_occupied_label),
                                    availableText = stringResource(R.string.storage_available_label, Formatters.formatBytes(overview.freeBytes)),
                                    usedFraction = (overview.usedFraction - accessibleShare * 0.4f).coerceIn(0f, 1f),
                                    accessibleFraction = accessibleShare * 0.4f,
                                    occupiedLegend = stringResource(R.string.storage_occupied_dot),
                                    availableLegend = stringResource(R.string.storage_freeable_dot)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    DonutStorageChart(
                                        slices = slices,
                                        centerValue = Formatters.formatPercent(overview.usedFraction),
                                        centerLabel = stringResource(R.string.storage_used),
                                        size = 132.dp,
                                        strokeWidth = 16.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${stringResource(R.string.storage_total)}: ${Formatters.formatBytes(overview.totalBytes)}", style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                        Text("${stringResource(R.string.storage_used)}: ${Formatters.formatBytes(overview.usedBytes)}", style = NovanexTextStyles.Body, color = HyperOsRoyalBlue)
                                        Text("${stringResource(R.string.storage_free)}: ${Formatters.formatBytes(overview.freeBytes)}", style = NovanexTextStyles.Body, color = HyperOsEmerald)
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.storage_breakdown),
                                    style = NovanexTextStyles.SectionHeading,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                slices.forEach { slice ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(slice.color)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(slice.label, style = NovanexTextStyles.Body, color = colors.textPrimary)
                                        }
                                        Text(
                                            text = Formatters.formatBytes(slice.valueBytes),
                                            style = NovanexTextStyles.NumericCompact,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // 6 HyperOS Color-Badged Deep Clean Action Categories
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_packages),
                                    sizeText = Formatters.formatBytes(overview.apkBytes),
                                    icon = Icons.Rounded.Android,
                                    badgeColor = HyperOsAmber,
                                    onClick = { onNavigate(NovanexRoute.JunkCleaner) }
                                )
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_videos),
                                    sizeText = Formatters.formatBytes(overview.videosBytes),
                                    icon = Icons.Rounded.VideoLibrary,
                                    badgeColor = HyperOsCoral,
                                    onClick = { onNavigate(NovanexRoute.VideoCleaner) }
                                )
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_apps),
                                    sizeText = Formatters.formatBytes(overview.appsBytes),
                                    icon = Icons.Rounded.Apps,
                                    badgeColor = HyperOsRoyalBlue,
                                    onClick = { onNavigate(NovanexRoute.AppManager) }
                                )
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_data),
                                    sizeText = Formatters.formatBytes(overview.downloadsBytes),
                                    icon = Icons.Rounded.CleaningServices,
                                    badgeColor = HyperOsCyanPrimary,
                                    onClick = { onNavigate(NovanexRoute.JunkCleaner) }
                                )
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_big_files),
                                    sizeText = Formatters.formatBytes(overview.documentsBytes),
                                    icon = Icons.Rounded.FolderSpecial,
                                    badgeColor = Color(0xFF7C4DFF),
                                    onClick = { onNavigate(NovanexRoute.LargeFileFinder) }
                                )
                                DeepCleanActionRow(
                                    title = stringResource(R.string.deep_clean_photos),
                                    sizeText = Formatters.formatBytes(overview.imagesBytes),
                                    icon = Icons.Rounded.PhotoLibrary,
                                    badgeColor = HyperOsEmerald,
                                    onClick = { onNavigate(NovanexRoute.PhotoCleaner) }
                                )
                            }
                        }
                    }

                    if (!state.hasMediaAccess) {
                        item {
                            PermissionGateCard(
                                title = stringResource(R.string.permissions_media_title),
                                description = stringResource(R.string.permissions_media_desc),
                                primaryButtonLabel = stringResource(R.string.action_grant),
                                onPrimaryAction = { mediaLauncher.launch(permissionManager.requiredMediaPermissions()) },
                                secondaryButtonLabel = stringResource(R.string.action_add_folder),
                                onSecondaryAction = { safLauncher.launch(null) }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val sortOptions = listOf(
                                SortOrder.LARGEST to R.string.sort_largest,
                                SortOrder.SMALLEST to R.string.sort_smallest,
                                SortOrder.NEWEST to R.string.sort_newest,
                                SortOrder.OLDEST to R.string.sort_oldest,
                                SortOrder.NAME to R.string.sort_name
                            )
                            sortOptions.forEach { (order, labelRes) ->
                                FilterChip(
                                    selected = state.sortOrder == order,
                                    onClick = { viewModel.setSortOrder(order) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                    }

                    items(state.files.take(200), key = { it.id }) { item ->
                        NovanexCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewModel.openPreview(item) },
                            contentPadding = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                XiaomiCircularCheckbox(
                                    checked = item.id in state.selectedIds,
                                    checkedColor = HyperOsRoyalBlue,
                                    onCheckedChange = { viewModel.toggleSelect(item.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = NovanexTextStyles.CardTitle,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.category.name} • ${item.displayLocation}",
                                        style = NovanexTextStyles.SmallMetadata,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusBadge(
                                    text = Formatters.formatBytes(item.sizeBytes),
                                    color = HyperOsRoyalBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeepCleanActionRow(
    title: String,
    sizeText: String,
    icon: ImageVector,
    badgeColor: Color,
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
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(21.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, style = NovanexTextStyles.CardTitle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sizeText, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
        }
    }
}
