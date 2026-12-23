package com.example.feature.largefiles

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Refresh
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
import com.example.core.datastore.UserPreferencesRepository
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
import com.example.domain.models.ScannedFileItem
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LargeFilesUiState(
    val isLoading: Boolean = true,
    val thresholdMb: Int = 50,
    val allItems: List<ScannedFileItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val hasMediaAccess: Boolean = false,
    val pendingConfirmDelete: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val largeFiles: List<ScannedFileItem>
        get() {
            val minBytes = thresholdMb * 1024L * 1024L
            return allItems.filter { !it.isDirectory && it.sizeBytes >= minBytes }
                .sortedByDescending { it.sizeBytes }
        }
    val selectedItems: List<ScannedFileItem> get() = largeFiles.filter { it.id in selectedIds }
    val selectedBytes: Long get() = selectedItems.sumOf { it.sizeBytes }
}

class LargeFileFinderViewModel(
    private val repository: DeviceCareRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(LargeFilesUiState())
    val state: StateFlow<LargeFilesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val defaultThreshold = preferencesRepository.preferences.first().largeFileThresholdMb
            _state.update { it.copy(thresholdMb = defaultThreshold) }
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val items = repository.scanAllAccessibleItems()
            _state.update {
                it.copy(
                    isLoading = false,
                    allItems = items,
                    hasMediaAccess = hasMedia,
                    selectedIds = emptySet()
                )
            }
        }
    }

    fun setThresholdMb(mb: Int) {
        _state.update { it.copy(thresholdMb = mb, selectedIds = emptySet()) }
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
fun LargeFileFinderScreen(
    viewModel: LargeFileFinderViewModel,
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
                title = stringResource(R.string.large_title),
                subtitle = stringResource(R.string.large_threshold, state.thresholdMb),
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
                            modifier = Modifier.testTag("large_delete_btn")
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
                            listOf(10, 25, 50, 100, 250).forEach { mb ->
                                FilterChip(
                                    selected = state.thresholdMb == mb,
                                    onClick = { viewModel.setThresholdMb(mb) },
                                    label = { Text("$mb MB+") }
                                )
                            }
                        }
                    }

                    if (state.largeFiles.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.large_empty, state.thresholdMb),
                                icon = Icons.Rounded.FolderSpecial
                            )
                        }
                    } else {
                        items(state.largeFiles, key = { it.id }) { item ->
                            NovanexCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { SystemIntents.openFile(context, item) },
                                contentPadding = 10.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.id in state.selectedIds,
                                        onCheckedChange = { viewModel.toggleSelect(item.id) },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.accent)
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
                                            text = "${item.category.name} • ${item.displayLocation} • ${Formatters.formatDate(context, item.lastModifiedMs)}",
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusBadge(
                                        text = Formatters.formatBytes(item.sizeBytes),
                                        color = colors.warning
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
