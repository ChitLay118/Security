package com.example.feature.messenger

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CreateNewFolder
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
import com.example.domain.models.FileCategory
import com.example.domain.models.ScannedFileItem
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MessengerTab { IMAGES, VIDEOS, AUDIO, VOICE, DOCUMENTS }

data class MessengerUiState(
    val isLoading: Boolean = true,
    val activeTab: MessengerTab = MessengerTab.IMAGES,
    val items: List<ScannedFileItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val hasMediaAccess: Boolean = false,
    val pendingConfirmDelete: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val visibleItems: List<ScannedFileItem>
        get() = when (activeTab) {
            MessengerTab.IMAGES -> items.filter { it.category == FileCategory.IMAGE }
            MessengerTab.VIDEOS -> items.filter { it.category == FileCategory.VIDEO }
            MessengerTab.AUDIO -> items.filter {
                it.category == FileCategory.AUDIO && !it.displayLocation.contains("Voice", ignoreCase = true)
            }
            MessengerTab.VOICE -> items.filter {
                it.category == FileCategory.AUDIO &&
                    (it.displayLocation.contains("Voice", ignoreCase = true) ||
                        it.name.endsWith(".opus", ignoreCase = true) ||
                        it.name.contains("PTT", ignoreCase = true))
            }
            MessengerTab.DOCUMENTS -> items.filter { it.category == FileCategory.DOCUMENT }
        }

    val selectedItems: List<ScannedFileItem> get() = visibleItems.filter { it.id in selectedIds }
    val selectedBytes: Long get() = selectedItems.sumOf { it.sizeBytes }
}

class MessengerCleanerViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(MessengerUiState())
    val state: StateFlow<MessengerUiState> = _state.asStateFlow()

    private val messengerKeywords = listOf("whatsapp", "telegram", "messenger", "viber", "line", "wechat")

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val all = repository.scanAllAccessibleItems()
            val messengerMedia = all.filter { item ->
                val loc = item.displayLocation.lowercase()
                messengerKeywords.any { kw -> loc.contains(kw) }
            }.sortedByDescending { it.sizeBytes }

            _state.update {
                it.copy(
                    isLoading = false,
                    items = messengerMedia,
                    selectedIds = emptySet(),
                    hasMediaAccess = hasMedia
                )
            }
        }
    }

    fun setTab(tab: MessengerTab) {
        _state.update { it.copy(activeTab = tab) }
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
fun MessengerCleanerScreen(
    viewModel: MessengerCleanerViewModel,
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
            val name = DocumentFile.fromTreeUri(context, uri)?.name ?: "Messenger Folder"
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
                title = stringResource(R.string.messenger_title),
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
                            modifier = Modifier.testTag("messenger_delete_btn")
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
                                title = stringResource(R.string.permissions_saf_title),
                                description = stringResource(R.string.permissions_saf_desc),
                                primaryButtonLabel = stringResource(R.string.action_add_folder),
                                onPrimaryAction = { safLauncher.launch(null) },
                                secondaryButtonLabel = stringResource(R.string.action_grant),
                                onSecondaryAction = { mediaLauncher.launch(permissionManager.requiredMediaPermissions()) }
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
                            val tabs = listOf(
                                MessengerTab.IMAGES to R.string.messenger_tab_images,
                                MessengerTab.VIDEOS to R.string.messenger_tab_videos,
                                MessengerTab.AUDIO to R.string.messenger_tab_audio,
                                MessengerTab.VOICE to R.string.messenger_tab_voice,
                                MessengerTab.DOCUMENTS to R.string.messenger_tab_docs
                            )
                            tabs.forEach { (tab, labelRes) ->
                                FilterChip(
                                    selected = state.activeTab == tab,
                                    onClick = { viewModel.setTab(tab) },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                    }

                    if (state.visibleItems.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.state_empty),
                                subtitle = stringResource(R.string.messenger_empty_hint),
                                icon = Icons.Rounded.Chat,
                                actionLabel = stringResource(R.string.action_add_folder),
                                onAction = { safLauncher.launch(null) }
                            )
                        }
                    } else {
                        items(state.visibleItems, key = { it.id }) { item ->
                            NovanexCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { SystemIntents.openFile(context, item) },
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
                                            text = item.displayLocation,
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusBadge(text = Formatters.formatBytes(item.sizeBytes), color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
