package com.example.feature.history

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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.database.ScanHistoryEntity
import com.example.core.design.EmptyStateView
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.data.repositories.DeviceCareRepository
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ScanHistoryViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {
    val history: StateFlow<List<ScanHistoryEntity>> = repository.observeScanHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearAllHistory() }
    }
}

@Composable
fun ScanHistoryScreen(
    viewModel: ScanHistoryViewModel,
    onBack: () -> Unit
) {
    val items by viewModel.history.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.history_title),
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearAll() },
                            modifier = Modifier.testTag("history_clear_all_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = colors.error)
                            Text(stringResource(R.string.history_clear_all), color = colors.error)
                        }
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HonestLimitationBanner(text = stringResource(R.string.history_local_note))
                }
                if (items.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = stringResource(R.string.history_empty),
                            icon = Icons.Rounded.History
                        )
                    }
                } else {
                    items(items, key = { it.id }) { entry ->
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = Formatters.formatDateTime(context, entry.timestampMs),
                                        style = NovanexTextStyles.CardTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = entry.categoriesSummary,
                                        style = NovanexTextStyles.SmallMetadata,
                                        color = colors.textSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(text = entry.status, color = colors.accent)
                                    IconButton(
                                        onClick = { viewModel.deleteItem(entry.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = colors.textSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Duration: ${Formatters.formatDuration(entry.durationMs)} • Detected: ${entry.detectedFilesCount} (${Formatters.formatBytes(entry.detectedBytes)})",
                                style = NovanexTextStyles.SmallMetadata,
                                color = colors.textSecondary
                            )
                            if (entry.deletedFilesCount > 0) {
                                Text(
                                    text = "Deleted: ${entry.deletedFilesCount} (${Formatters.formatBytes(entry.deletedBytes)})",
                                    style = NovanexTextStyles.SmallMetadata,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
