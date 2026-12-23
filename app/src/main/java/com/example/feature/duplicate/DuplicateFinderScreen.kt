package com.example.feature.duplicate

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.design.CleanupResultDialog
import com.example.core.design.ConfirmDeleteDialog
import com.example.core.design.EmptyStateView
import com.example.core.design.HonestLimitationBanner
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
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DuplicateFilter { ALL, IMAGES, VIDEOS, DOCUMENTS, AUDIO }

data class DuplicateUiState(
    val isLoading: Boolean = true,
    val filter: DuplicateFilter = DuplicateFilter.ALL,
    val allGroups: List<DuplicateGroup> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val hasMediaAccess: Boolean = false,
    val pendingConfirmDelete: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val visibleGroups: List<DuplicateGroup>
        get() = when (filter) {
            DuplicateFilter.ALL -> allGroups
            DuplicateFilter.IMAGES -> allGroups.filter { it.files.firstOrNull()?.category == FileCategory.IMAGE }
            DuplicateFilter.VIDEOS -> allGroups.filter { it.files.firstOrNull()?.category == FileCategory.VIDEO }
            DuplicateFilter.DOCUMENTS -> allGroups.filter { it.files.firstOrNull()?.category == FileCategory.DOCUMENT }
            DuplicateFilter.AUDIO -> allGroups.filter { it.files.firstOrNull()?.category == FileCategory.AUDIO }
        }

    val selectedItems: List<ScannedFileItem>
        get() = visibleGroups.flatMap { it.files }.filter { it.id in selectedIds }

    val selectedBytes: Long
        get() = selectedItems.sumOf { it.sizeBytes }
}

class DuplicateFinderViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {
    private val _state = MutableStateFlow(DuplicateUiState())
    val state: StateFlow<DuplicateUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val items = repository.scanAllAccessibleItems()
            val groups = repository.findDuplicates(items)
            _state.update {
                it.copy(
                    isLoading = false,
                    allGroups = groups,
                    selectedIds = emptySet(),
                    hasMediaAccess = hasMedia
                )
            }
        }
    }

    fun setFilter(filter: DuplicateFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun selectAllKeepOriginals() {
        val dupIds = _state.value.visibleGroups.flatMap { group ->
            group.files.drop(1).map { it.id }
        }.toSet()
        _state.update { it.copy(selectedIds = dupIds) }
    }

    fun toggleSelect(id: String) {
        _state.update { cur ->
            val next = if (id in cur.selectedIds) cur.selectedIds - id else cur.selectedIds + id
            cur.copy(selectedIds = next)
        }
    }

    fun addSafFolder(uri: Uri, name: String) {
        viewModelScope.launch {
            permissionManager.persistSafFolder(uri, name)
            refresh()
        }
    }

    fun requestConfirmDelete() {
        if (_state.value.selectedIds.isNotEmpty()) {
            _state.update { it.copy(pendingConfirmDelete = true) }
        }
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
fun DuplicateFinderScreen(
    viewModel: DuplicateFinderViewModel,
    permissionManager: PermissionManager,
    onBack: () -> Unit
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

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.dup_title),
                subtitle = stringResource(R.string.dup_subtitle),
                actions = {
                    IconButton(onClick = { safLauncher.launch(null) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.action_add_folder), tint = colors.secondaryAccent)
                    }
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
                            modifier = Modifier.testTag("dup_delete_btn")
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
                            DuplicateFilter.entries.forEach { f ->
                                val label = when (f) {
                                    DuplicateFilter.ALL -> stringResource(R.string.apps_filter_all)
                                    DuplicateFilter.IMAGES -> stringResource(R.string.storage_cat_images)
                                    DuplicateFilter.VIDEOS -> stringResource(R.string.storage_cat_videos)
                                    DuplicateFilter.DOCUMENTS -> stringResource(R.string.storage_cat_docs)
                                    DuplicateFilter.AUDIO -> stringResource(R.string.storage_cat_audio)
                                }
                                FilterChip(
                                    selected = state.filter == f,
                                    onClick = { viewModel.setFilter(f) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    if (state.visibleGroups.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.dup_empty),
                                icon = Icons.Rounded.ContentCopy
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.dup_groups_found, state.visibleGroups.size),
                                    style = NovanexTextStyles.SectionHeading,
                                    color = colors.textPrimary
                                )
                                OutlinedButton(
                                    onClick = { viewModel.selectAllKeepOriginals() },
                                    modifier = Modifier.testTag("dup_select_duplicates_btn")
                                ) {
                                    Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = colors.accent)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.dup_select_duplicates), color = colors.accent)
                                }
                            }
                        }

                        items(state.visibleGroups, key = { "${it.hash}_${it.fileSizeBytes}" }) { group ->
                            NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SHA-256: ${group.hash.take(12)}…",
                                        style = NovanexTextStyles.NumericCompact,
                                        color = colors.secondaryAccent
                                    )
                                    StatusBadge(
                                        text = "${group.files.size} × ${Formatters.formatBytes(group.fileSizeBytes)}",
                                        color = colors.warning
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                group.files.forEachIndexed { idx, file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { SystemIntents.openFile(context, file) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = file.id in state.selectedIds,
                                            onCheckedChange = { viewModel.toggleSelect(file.id) },
                                            colors = CheckboxDefaults.colors(checkedColor = colors.accent)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.name,
                                                style = NovanexTextStyles.Body,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${file.displayLocation} • ${Formatters.formatDate(context, file.lastModifiedMs)}",
                                                style = NovanexTextStyles.SmallMetadata,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        StatusBadge(
                                            text = if (idx == 0) {
                                                stringResource(R.string.dup_original_badge)
                                            } else {
                                                stringResource(R.string.dup_duplicate_badge)
                                            },
                                            color = if (idx == 0) colors.accent else colors.warning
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
}
