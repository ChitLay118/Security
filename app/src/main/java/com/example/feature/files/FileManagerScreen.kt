package com.example.feature.files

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
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.database.AuthorizedFolderEntity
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

enum class FileBrowserFilter { ALL, IMAGES, VIDEOS, AUDIO, DOCUMENTS, DOWNLOADS, APK, RECENT, FOLDERS }

data class FileManagerUiState(
    val isLoading: Boolean = true,
    val filter: FileBrowserFilter = FileBrowserFilter.ALL,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val searchQuery: String = "",
    val allFiles: List<ScannedFileItem> = emptyList(),
    val authorizedFolders: List<AuthorizedFolderEntity> = emptyList(),
    val hasMediaAccess: Boolean = false,
    val renameTarget: ScannedFileItem? = null,
    val deleteTarget: ScannedFileItem? = null,
    val copyMoveTarget: Pair<ScannedFileItem, Boolean>? = null, // item to isMove
    val showCreateFolderDialog: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val visibleFiles: List<ScannedFileItem>
        get() {
            val base = when (filter) {
                FileBrowserFilter.ALL -> allFiles
                FileBrowserFilter.IMAGES -> allFiles.filter { it.category == FileCategory.IMAGE }
                FileBrowserFilter.VIDEOS -> allFiles.filter { it.category == FileCategory.VIDEO }
                FileBrowserFilter.AUDIO -> allFiles.filter { it.category == FileCategory.AUDIO }
                FileBrowserFilter.DOCUMENTS -> allFiles.filter { it.category == FileCategory.DOCUMENT }
                FileBrowserFilter.DOWNLOADS -> allFiles.filter { it.displayLocation.contains("Download", ignoreCase = true) }
                FileBrowserFilter.APK -> allFiles.filter { it.category == FileCategory.APK }
                FileBrowserFilter.RECENT -> allFiles.sortedByDescending { it.lastModifiedMs }.take(60)
                FileBrowserFilter.FOLDERS -> emptyList()
            }
            val searched = if (searchQuery.isBlank()) base else base.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.displayLocation.contains(searchQuery, ignoreCase = true)
            }
            return when (sortOrder) {
                SortOrder.LARGEST -> searched.sortedByDescending { it.sizeBytes }
                SortOrder.SMALLEST -> searched.sortedBy { it.sizeBytes }
                SortOrder.NEWEST -> searched.sortedByDescending { it.lastModifiedMs }
                SortOrder.OLDEST -> searched.sortedBy { it.lastModifiedMs }
                SortOrder.NAME -> searched.sortedBy { it.name.lowercase() }
            }
        }
}

class FileManagerViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(FileManagerUiState())
    val state: StateFlow<FileManagerUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val folders = repository.getAuthorizedFolders()
            val items = repository.scanAllAccessibleItems().filter { !it.isDirectory }
            _state.update {
                it.copy(
                    isLoading = false,
                    allFiles = items,
                    authorizedFolders = folders,
                    hasMediaAccess = hasMedia
                )
            }
        }
    }

    fun setFilter(filter: FileBrowserFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun setSortOrder(order: SortOrder) {
        _state.update { it.copy(sortOrder = order) }
    }

    fun setSearchQuery(q: String) {
        _state.update { it.copy(searchQuery = q) }
    }

    fun addSafFolder(uri: Uri, name: String) {
        viewModelScope.launch {
            permissionManager.persistSafFolder(uri, name)
            refresh()
        }
    }

    fun setShowCreateFolder(show: Boolean) {
        _state.update { it.copy(showCreateFolderDialog = show) }
    }

    fun createFolder(parentUri: Uri, name: String) {
        viewModelScope.launch {
            _state.update { it.copy(showCreateFolderDialog = false) }
            repository.createSafFolder(parentUri, name)
            refresh()
        }
    }

    fun setRenameTarget(item: ScannedFileItem?) {
        _state.update { it.copy(renameTarget = item) }
    }

    fun renameItem(item: ScannedFileItem, newName: String) {
        viewModelScope.launch {
            _state.update { it.copy(renameTarget = null) }
            repository.renameItem(item, newName)
            refresh()
        }
    }

    fun setCopyMoveTarget(item: ScannedFileItem?, move: Boolean = false) {
        _state.update { it.copy(copyMoveTarget = item?.let { it to move }) }
    }

    fun executeCopyOrMove(destUri: Uri) {
        val target = _state.value.copyMoveTarget ?: return
        viewModelScope.launch {
            _state.update { it.copy(copyMoveTarget = null, isLoading = true) }
            repository.copyOrMoveItem(target.first, destUri, target.second)
            refresh()
        }
    }

    fun setDeleteTarget(item: ScannedFileItem?) {
        _state.update { it.copy(deleteTarget = item) }
    }

    fun executeDelete() {
        val target = _state.value.deleteTarget ?: return
        viewModelScope.launch {
            _state.update { it.copy(deleteTarget = null, isLoading = true) }
            val res = repository.deleteItems(listOf(target))
            _state.update { it.copy(cleanupResult = res) }
            refresh()
        }
    }

    fun dismissCleanupResult() {
        _state.update { it.copy(cleanupResult = null) }
    }
}

@Composable
fun FileManagerScreen(
    viewModel: FileManagerViewModel,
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

    val destFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.executeCopyOrMove(uri)
        } else {
            viewModel.setCopyMoveTarget(null)
        }
    }

    state.copyMoveTarget?.let {
        AlertDialog(
            onDismissRequest = { viewModel.setCopyMoveTarget(null) },
            containerColor = colors.surface,
            title = {
                Text(
                    text = if (it.second) stringResource(R.string.files_move) else stringResource(R.string.files_copy),
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = it.first.name,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { destFolderLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF042215))
                ) {
                    Text(stringResource(R.string.action_add_folder))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setCopyMoveTarget(null) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    state.renameTarget?.let { item ->
        var nameInput by remember(item.id) { mutableStateOf(item.name) }
        AlertDialog(
            onDismissRequest = { viewModel.setRenameTarget(null) },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.files_rename), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.renameItem(item, nameInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF042215))
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setRenameTarget(null) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    if (state.showCreateFolderDialog && state.authorizedFolders.isNotEmpty()) {
        var folderName by remember { mutableStateOf("") }
        val targetRoot = state.authorizedFolders.first()
        AlertDialog(
            onDismissRequest = { viewModel.setShowCreateFolder(false) },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.files_create_folder), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(targetRoot.displayName, style = NovanexTextStyles.SmallMetadata, color = colors.accent)
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text(stringResource(R.string.files_folder_name_hint)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.createFolder(Uri.parse(targetRoot.treeUri), folderName) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF042215))
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowCreateFolder(false) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    state.deleteTarget?.let { item ->
        ConfirmDeleteDialog(
            itemCount = 1,
            totalBytes = item.sizeBytes,
            onConfirm = { viewModel.executeDelete() },
            onDismiss = { viewModel.setDeleteTarget(null) }
        )
    }

    state.cleanupResult?.let { res ->
        CleanupResultDialog(result = res, onDismiss = { viewModel.dismissCleanupResult() })
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.files_title),
                actions = {
                    if (state.authorizedFolders.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setShowCreateFolder(true) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.files_create_folder), tint = colors.accent)
                        }
                    }
                    IconButton(onClick = { safLauncher.launch(null) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.action_add_folder), tint = colors.secondaryAccent)
                    }
                    IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh), tint = colors.textPrimary)
                    }
                },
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
                    item {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("files_search_input"),
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            placeholder = { Text(stringResource(R.string.files_search_hint)) },
                            singleLine = true
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val chips = listOf(
                                FileBrowserFilter.ALL to R.string.apps_filter_all,
                                FileBrowserFilter.IMAGES to R.string.storage_cat_images,
                                FileBrowserFilter.VIDEOS to R.string.storage_cat_videos,
                                FileBrowserFilter.AUDIO to R.string.storage_cat_audio,
                                FileBrowserFilter.DOCUMENTS to R.string.storage_cat_docs,
                                FileBrowserFilter.DOWNLOADS to R.string.storage_cat_downloads,
                                FileBrowserFilter.APK to R.string.storage_cat_apk,
                                FileBrowserFilter.RECENT to R.string.files_recent,
                                FileBrowserFilter.FOLDERS to R.string.files_folders
                            )
                            chips.forEach { (f, res) ->
                                FilterChip(
                                    selected = state.filter == f,
                                    onClick = { viewModel.setFilter(f) },
                                    label = { Text(stringResource(res)) }
                                )
                            }
                        }
                    }

                    if (!state.hasMediaAccess && state.authorizedFolders.isEmpty()) {
                        item {
                            PermissionGateCard(
                                title = stringResource(R.string.permissions_saf_title),
                                description = stringResource(R.string.files_no_saf_folders),
                                primaryButtonLabel = stringResource(R.string.action_add_folder),
                                onPrimaryAction = { safLauncher.launch(null) },
                                secondaryButtonLabel = stringResource(R.string.action_grant),
                                onSecondaryAction = { mediaLauncher.launch(permissionManager.requiredMediaPermissions()) }
                            )
                        }
                    }

                    if (state.filter == FileBrowserFilter.FOLDERS) {
                        if (state.authorizedFolders.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = stringResource(R.string.files_no_saf_folders),
                                    icon = Icons.Rounded.Folder,
                                    actionLabel = stringResource(R.string.action_add_folder),
                                    onAction = { safLauncher.launch(null) }
                                )
                            }
                        } else {
                            items(state.authorizedFolders, key = { it.treeUri }) { folder ->
                                NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = colors.accent)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(folder.displayName, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                                Text(folder.treeUri, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        StatusBadge(text = stringResource(R.string.permissions_granted), color = colors.accent)
                                    }
                                }
                            }
                        }
                    } else if (state.visibleFiles.isEmpty()) {
                        item {
                            EmptyStateView(title = stringResource(R.string.state_empty), icon = Icons.Rounded.FolderOpen)
                        }
                    } else {
                        items(state.visibleFiles.take(250), key = { it.id }) { item ->
                            var menuOpen by remember { mutableStateOf(false) }
                            NovanexCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { SystemIntents.openFile(context, item) },
                                contentPadding = 12.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = NovanexTextStyles.CardTitle,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${Formatters.formatBytes(item.sizeBytes)} • ${item.displayLocation}",
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_open), tint = colors.textSecondary)
                                        }
                                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_share)) },
                                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                                onClick = {
                                                    menuOpen = false
                                                    SystemIntents.shareFile(context, item)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.files_copy)) },
                                                leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null) },
                                                onClick = {
                                                    menuOpen = false
                                                    viewModel.setCopyMoveTarget(item, move = false)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.files_move)) },
                                                leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
                                                onClick = {
                                                    menuOpen = false
                                                    viewModel.setCopyMoveTarget(item, move = true)
                                                }
                                            )
                                            if (item.isSafDocument || item.filePath != null) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.files_rename)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                    onClick = {
                                                        menuOpen = false
                                                        viewModel.setRenameTarget(item)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_delete), color = colors.error) },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error) },
                                                onClick = {
                                                    menuOpen = false
                                                    viewModel.setDeleteTarget(item)
                                                }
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
}
