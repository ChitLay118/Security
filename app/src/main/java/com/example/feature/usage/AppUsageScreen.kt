package com.example.feature.usage

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.design.EmptyStateView
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.PermissionGateCard
import com.example.core.design.StatusBadge
import com.example.core.permissions.PermissionManager
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.InstalledAppInfo
import com.example.feature.apps.AppPackageIcon
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUsageUiState(
    val isLoading: Boolean = true,
    val isFeatureEnabled: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val usedApps: List<InstalledAppInfo> = emptyList(),
    val unusedApps: List<InstalledAppInfo> = emptyList(),
    val totalForegroundMs: Long = 0L
)

class AppUsageViewModel(
    private val repository: DeviceCareRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(AppUsageUiState())
    val state: StateFlow<AppUsageUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun setFeatureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUsageTrackingEnabled(enabled)
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val prefs = preferencesRepository.preferences.first()
            val hasAccess = permissionManager.hasUsageAccess()
            if (!prefs.usageTrackingEnabled || !hasAccess) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isFeatureEnabled = prefs.usageTrackingEnabled,
                        hasUsageAccess = hasAccess,
                        usedApps = emptyList(),
                        unusedApps = emptyList(),
                        totalForegroundMs = 0L
                    )
                }
                return@launch
            }
            val apps = repository.getInstalledApps()
            val used = apps.filter { it.totalForegroundTimeMs > 0L }
                .sortedByDescending { it.totalForegroundTimeMs }
            val unused = apps.filter { !it.isSystemApp && it.totalForegroundTimeMs == 0L }
            _state.update {
                it.copy(
                    isLoading = false,
                    isFeatureEnabled = true,
                    hasUsageAccess = true,
                    usedApps = used,
                    unusedApps = unused,
                    totalForegroundMs = used.sumOf { u -> u.totalForegroundTimeMs }
                )
            }
        }
    }
}

@Composable
fun AppUsageScreen(
    viewModel: AppUsageViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.usage_title),
                actions = {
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
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_usage_opt_in),
                                    style = NovanexTextStyles.CardTitle,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = state.isFeatureEnabled,
                                    onCheckedChange = { viewModel.setFeatureEnabled(it) }
                                )
                            }
                        }
                    }

                    if (!state.isFeatureEnabled) {
                        item {
                            EmptyStateView(
                                title = stringResource(R.string.usage_title),
                                subtitle = stringResource(R.string.usage_disabled_msg),
                                icon = Icons.Rounded.QueryStats
                            )
                        }
                    } else if (!state.hasUsageAccess) {
                        item {
                            PermissionGateCard(
                                title = stringResource(R.string.permissions_usage_title),
                                description = stringResource(R.string.usage_permission_needed),
                                primaryButtonLabel = stringResource(R.string.action_open_settings),
                                onPrimaryAction = { SystemIntents.openUsageAccessSettings(context) }
                            )
                        }
                    } else {
                        item {
                            NovanexCard(elevated = true) {
                                Text(
                                    text = stringResource(R.string.usage_total_screen_time),
                                    style = NovanexTextStyles.SmallMetadata,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatDuration(state.totalForegroundMs),
                                    style = NovanexTextStyles.LargeDashboardHeading,
                                    color = colors.accent
                                )
                            }
                        }

                        if (state.usedApps.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.usage_top_apps),
                                    style = NovanexTextStyles.SectionHeading,
                                    color = colors.textSecondary
                                )
                            }
                            val maxFg = state.usedApps.maxOf { it.totalForegroundTimeMs }.coerceAtLeast(1L)
                            items(state.usedApps.take(20), key = { it.packageName }) { app ->
                                val ratio = (app.totalForegroundTimeMs.toFloat() / maxFg.toFloat()).coerceIn(0f, 1f)
                                NovanexCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { SystemIntents.openAppInfo(context, app.packageName) },
                                    contentPadding = 12.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppPackageIcon(app.packageName, Modifier.size(38.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(app.appName, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                                Text(Formatters.formatDuration(app.totalForegroundTimeMs), style = NovanexTextStyles.NumericCompact, color = colors.accent)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { ratio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(99.dp)),
                                                color = colors.accent,
                                                trackColor = colors.surfaceElevated
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.unusedApps.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.usage_unused_apps),
                                    style = NovanexTextStyles.SectionHeading,
                                    color = colors.textSecondary
                                )
                            }
                            items(state.unusedApps.take(15), key = { "unused_${it.packageName}" }) { app ->
                                NovanexCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { SystemIntents.openAppInfo(context, app.packageName) },
                                    contentPadding = 12.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            AppPackageIcon(app.packageName, Modifier.size(36.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(app.appName, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                        }
                                        StatusBadge(text = Formatters.formatBytes(app.appSizeBytes), color = colors.warning)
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
