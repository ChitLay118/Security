package com.example.feature.cleaner

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.ScanHistoryEntity
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.permissions.PermissionManager
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.CleanupResult
import com.example.domain.models.JunkCategoryGroup
import com.example.domain.models.JunkCategoryType
import com.example.domain.models.ScanStatus
import com.example.domain.models.ScannedFileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JunkCleanerUiState(
    val isLoading: Boolean = true,
    val groups: List<JunkCategoryGroup> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val expandedTypes: Set<JunkCategoryType> = setOf(JunkCategoryType.APP_CACHE, JunkCategoryType.TEMP_FILES),
    val hasMediaAccess: Boolean = false,
    val safFoldersCount: Int = 0,
    val pendingConfirmDelete: Boolean = false,
    val lastCleanupResult: CleanupResult? = null,
    val previewItem: ScannedFileItem? = null
) {
    val selectedItems: List<ScannedFileItem>
        get() = groups.flatMap { it.items }.filter { it.id in selectedIds }

    val selectedBytes: Long
        get() = selectedItems.sumOf { it.sizeBytes }
}

class JunkCleanerViewModel(
    private val repository: DeviceCareRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(JunkCleanerUiState())
    val state: StateFlow<JunkCleanerUiState> = _state.asStateFlow()

    init {
        refreshScan()
    }

    fun refreshScan() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val prefs = preferencesRepository.preferences.first()
            val snap = permissionManager.getSnapshot()
            val groups = repository.scanJunkCategories(
                includeThumbnails = prefs.includeThumbnails,
                includeEmptyFolders = prefs.includeEmptyFolders,
                includeApks = prefs.includeApks
            )
            // Pre-select ONLY safe cache/temp/empty items, never personal Downloads or APKs automatically
            val safeDefaultIds = groups
                .filter {
                    it.type == JunkCategoryType.APP_CACHE ||
                        it.type == JunkCategoryType.TEMP_FILES ||
                        it.type == JunkCategoryType.EMPTY_FOLDERS ||
                        it.type == JunkCategoryType.THUMBNAILS
                }
                .flatMap { it.items }
                .map { it.id }
                .toSet()

            _state.update {
                it.copy(
                    isLoading = false,
                    groups = groups,
                    selectedIds = safeDefaultIds,
                    hasMediaAccess = snap.mediaGranted,
                    safFoldersCount = snap.safFoldersCount
                )
            }
        }
    }

    fun toggleGroupExpanded(type: JunkCategoryType) {
        _state.update { cur ->
            val next = if (type in cur.expandedTypes) cur.expandedTypes - type else cur.expandedTypes + type
            cur.copy(expandedTypes = next)
        }
    }

    fun toggleGroupSelection(group: JunkCategoryGroup) {
        val groupIds = group.items.map { it.id }.toSet()
        _state.update { cur ->
            val allSelected = groupIds.isNotEmpty() && groupIds.all { it in cur.selectedIds }
            val next = if (allSelected) cur.selectedIds - groupIds else cur.selectedIds + groupIds
            cur.copy(selectedIds = next)
        }
    }

    fun toggleItemSelection(id: String) {
        _state.update { cur ->
            val next = if (id in cur.selectedIds) cur.selectedIds - id else cur.selectedIds + id
            cur.copy(selectedIds = next)
        }
    }

    fun addSafFolder(uri: Uri, name: String) {
        viewModelScope.launch {
            permissionManager.persistSafFolder(uri, name)
            refreshScan()
        }
    }

    fun openPreview(item: ScannedFileItem?) {
        _state.update { it.copy(previewItem = item) }
    }

    fun requestConfirmDelete() {
        if (_state.value.selectedIds.isNotEmpty()) {
            _state.update { it.copy(pendingConfirmDelete = true) }
        }
    }

    fun dismissConfirmDelete() {
        _state.update { it.copy(pendingConfirmDelete = false) }
    }

    fun executeCleanup() {
        val targets = _state.value.selectedItems
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            _state.update { it.copy(pendingConfirmDelete = false, isLoading = true) }
            val result = repository.deleteItems(targets)
            repository.saveScanHistory(
                ScanHistoryEntity(
                    timestampMs = started,
                    durationMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
                    categoriesSummary = "Junk Cleanup",
                    detectedFilesCount = targets.size,
                    detectedBytes = targets.sumOf { it.sizeBytes },
                    deletedFilesCount = result.deletedCount,
                    deletedBytes = result.deletedBytes,
                    errorsSummary = result.failedNames.joinToString(", "),
                    status = ScanStatus.COMPLETED.name
                )
            )
            _state.update { it.copy(lastCleanupResult = result) }
            refreshScan()
        }
    }

    fun dismissCleanupResult() {
        _state.update { it.copy(lastCleanupResult = null) }
    }
}
