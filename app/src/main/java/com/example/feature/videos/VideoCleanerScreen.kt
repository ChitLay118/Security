package com.example.feature.videos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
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
import com.example.core.permissions.PermissionManager
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.CleanupResult
import com.example.domain.models.DuplicateGroup
import com.example.domain.models.FileCategory
import com.example.domain.models.ScannedFileItem
import com.example.domain.models.SortOrder
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VideoTab { ALL, LARGE, DUPLICATES }

data class VideoCleanerUiState(
    val isLoading: Boolean = true,
    val activeTab: VideoTab = VideoTab.ALL,
    val sortOrder: SortOrder = SortOrder.LARGEST,
    val allVideos: List<ScannedFileItem> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val hasMediaAccess: Boolean = false,
    val pendingConfirmDelete: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val visibleVideos: List<ScannedFileItem>
        get() {
            val base = when (activeTab) {
                VideoTab.ALL -> allVideos
                VideoTab.LARGE -> allVideos.filter { it.sizeBytes >= 25L * 1024L * 1024L }
                VideoTab.DUPLICATES -> emptyList()
            }
            return when (sortOrder) {
                SortOrder.LARGEST -> base.sortedByDescending { it.sizeBytes }
                SortOrder.SMALLEST -> base.sortedBy { it.sizeBytes }
                SortOrder.NEWEST -> base.sortedByDescending { it.lastModifiedMs }
                SortOrder.OLDEST -> base.sortedBy { it.lastModifiedMs }
                SortOrder.NAME -> base.sortedBy { it.name.lowercase() }
            }
        }
    val selectedItems: List<ScannedFileItem> get() = allVideos.filter { it.id in selectedIds }
    val selectedBytes: Long get() = selectedItems.sumOf { it.sizeBytes }
}

class VideoCleanerViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(VideoCleanerUiState())
    val state: StateFlow<VideoCleanerUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val mediaVideos = repository.scanMediaVideos()
            val safVideos = repository.scanSafFolders().filter { it.category == FileCategory.VIDEO }
            val combined = (mediaVideos + safVideos).distinctBy { it.uri?.toString() ?: it.id }
            val dups = repository.findDuplicates(combined)
            _state.update {
                it.copy(
                    isLoading = false,
                    allVideos = combined,
                    duplicateGroups = dups,
                    selectedIds = emptySet(),
                    hasMediaAccess = hasMedia
                )
            }
        }
    }

    fun setTab(tab: VideoTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun setSortOrder(order: SortOrder) {
        _state.update { it.copy(sortOrder = order) }
    }

    fun toggleSelect(id: String) {
        _state.update { cur ->
            val next = if (id in cur.selectedIds) cur.selectedIds - id else cur.selectedIds + id
            cur.copy(selectedIds = next)
        }
    }

    fun requestConfirmDelete() {
        if (_state.value.selectedIds.isNotEmpty()) _state.update { it.copy(pendingConfirmDelete = true) }
    }

    fun dismissConfirmDelete() {
        _state.update { it.copy(pendingConfirmDelete = false) }
    }

    fun executeDelete() {
        val targets = _state.value.selectedItems
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(pendingConfirmDelete = false, isLoading = true) }
            val res = repository.deleteItems(targets)
            _state.update { it.copy(cleanupResult = res) }
            refresh()
        }
    }

    fun dismissCleanupResult() {
        _state.update { it.copy(cleanupResult = null) }
    }
}

@Composable
fun VideoCleanerScreen(
    viewModel: VideoCleanerViewModel,
    permissionManager: PermissionManager,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refresh() }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            SystemIntents.openFile(
                context,
                ScannedFileItem(
                    id = uri.toString(),
                    name = "Selected Video",
                    uri = uri,
                    filePath = null,
                    sizeBytes = 0L,
                    lastModifiedMs = 0L,
                    mimeType = "video/*",
                    category = FileCategory.VIDEO,
                    displayLocation = "Photo Picker"
                )
            )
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

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.video_title),
                actions = {
                    IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.minimumInteractiveComponentSize()) {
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
                            colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = Color.White),
                            modifier = Modifier.testTag("video_delete_btn")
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
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.hasMediaAccess) {
                        item {
                            PermissionGateCard(
                                title = stringResource(R.string.permissions_media_title),
                                description = stringResource(R.string.permissions_media_desc),
                                primaryButtonLabel = stringResource(R.string.action_grant),
                                onPrimaryAction = { mediaLauncher.launch(permissionManager.requiredMediaPermissions()) },
                                secondaryButtonLabel = stringResource(R.string.action_pick_media),
                                onSecondaryAction = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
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
                            listOf(
                                VideoTab.ALL to R.string.video_tab_all,
                                VideoTab.LARGE to R.string.video_tab_large,
                                VideoTab.DUPLICATES to R.string.video_tab_duplicates
                            ).forEach { (tab, labelRes) ->
                                FilterChip(
                                    selected = state.activeTab == tab,
                                    onClick = { viewModel.setTab(tab) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                            FilterChip(
                                selected = state.sortOrder == SortOrder.LARGEST,
                                onClick = {
                                    val next = if (state.sortOrder == SortOrder.LARGEST) SortOrder.NEWEST else SortOrder.LARGEST
                                    viewModel.setSortOrder(next)
                                },
                                label = {
                                    Text(
                                        if (state.sortOrder == SortOrder.LARGEST) {
                                            stringResource(R.string.sort_largest)
                                        } else {
                                            stringResource(R.string.sort_newest)
                                        }
                                    )
                                }
                            )
                        }
                    }

                    if (state.activeTab == VideoTab.DUPLICATES) {
                        if (state.duplicateGroups.isEmpty()) {
                            item {
                                EmptyStateView(title = stringResource(R.string.dup_empty), icon = Icons.Rounded.VideoLibrary)
                            }
                        } else {
                            items(state.duplicateGroups, key = { it.hash }) { group ->
                                NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${group.files.size} × ${Formatters.formatBytes(group.fileSizeBytes)}",
                                        style = NovanexTextStyles.SectionHeading,
                                        color = colors.warning
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    group.files.forEach { item ->
                                        VideoRowItem(
                                            item = item,
                                            selected = item.id in state.selectedIds,
                                            onToggle = { viewModel.toggleSelect(item.id) },
                                            onOpen = { SystemIntents.openFile(context, item) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val list = state.visibleVideos
                        if (list.isEmpty()) {
                            item {
                                EmptyStateView(title = stringResource(R.string.state_empty), icon = Icons.Rounded.VideoLibrary)
                            }
                        } else {
                            items(list, key = { it.id }) { item ->
                                NovanexCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                                    VideoRowItem(
                                        item = item,
                                        selected = item.id in state.selectedIds,
                                        onToggle = { viewModel.toggleSelect(item.id) },
                                        onOpen = { SystemIntents.openFile(context, item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoRowItem(
    item: ScannedFileItem,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = colors.accent)
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = colors.secondaryAccent)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = NovanexTextStyles.CardTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val dur = if (item.durationMs > 0L) "${Formatters.formatDuration(item.durationMs)} • " else ""
            val res = if (item.width > 0 && item.height > 0) "${item.width}×${item.height} • " else ""
            Text(
                text = "$dur$res${item.displayLocation}",
                style = NovanexTextStyles.SmallMetadata,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        StatusBadge(text = Formatters.formatBytes(item.sizeBytes), color = colors.warning)
    }
}
