package com.example.feature.storage

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.permissions.PermissionManager
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.CleanupResult
import com.example.domain.models.ScannedFileItem
import com.example.domain.models.SortOrder
import com.example.domain.models.StorageOverview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StorageAnalyzerUiState(
    val isLoading: Boolean = true,
    val overview: StorageOverview? = null,
    val files: List<ScannedFileItem> = emptyList(),
    val sortOrder: SortOrder = SortOrder.LARGEST,
    val selectedIds: Set<String> = emptySet(),
    val hasMediaAccess: Boolean = false,
    val previewItem: ScannedFileItem? = null,
    val pendingConfirmDelete: Boolean = false,
    val cleanupResult: CleanupResult? = null
) {
    val selectedItems: List<ScannedFileItem> get() = files.filter { it.id in selectedIds }
    val selectedBytes: Long get() = selectedItems.sumOf { it.sizeBytes }
}

class StorageAnalyzerViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(StorageAnalyzerUiState())
    val state: StateFlow<StorageAnalyzerUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasMedia = permissionManager.hasMediaPermissions()
            val apps = repository.getInstalledApps()
            val allItems = repository.scanAllAccessibleItems().filter { !it.isDirectory }
            val overview = repository.getStorageOverview(apps)
            val sorted = sortList(allItems, _state.value.sortOrder)
            _state.update {
                it.copy(
                    isLoading = false,
                    overview = overview,
                    files = sorted,
                    hasMediaAccess = hasMedia,
                    selectedIds = emptySet()
                )
            }
        }
    }

    fun setSortOrder(order: SortOrder) {
        _state.update { cur ->
            cur.copy(
                sortOrder = order,
                files = sortList(cur.files, order)
            )
        }
    }

    private fun sortList(items: List<ScannedFileItem>, order: SortOrder): List<ScannedFileItem> {
        return when (order) {
            SortOrder.LARGEST -> items.sortedByDescending { it.sizeBytes }
            SortOrder.SMALLEST -> items.sortedBy { it.sizeBytes }
            SortOrder.NEWEST -> items.sortedByDescending { it.lastModifiedMs }
            SortOrder.OLDEST -> items.sortedBy { it.lastModifiedMs }
            SortOrder.NAME -> items.sortedBy { it.name.lowercase() }
        }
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
