package com.example.feature.apps

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.design.EmptyStateView
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.core.permissions.PermissionManager
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.InstalledAppInfo
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppFilter { ALL, USER, SYSTEM, LARGE, RECENT, UNUSED }
enum class AppSort { NAME, SIZE, INSTALL_DATE, LAST_UPDATE }

data class AppManagerUiState(
    val isLoading: Boolean = true,
    val apps: List<InstalledAppInfo> = emptyList(),
    val filter: AppFilter = AppFilter.USER,
    val sort: AppSort = AppSort.SIZE,
    val searchQuery: String = "",
    val hasUsageAccess: Boolean = false,
    val selectedApp: InstalledAppInfo? = null
) {
    val visibleApps: List<InstalledAppInfo>
        get() {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
            val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
            val base = when (filter) {
                AppFilter.ALL -> apps
                AppFilter.USER -> apps.filter { !it.isSystemApp }
                AppFilter.SYSTEM -> apps.filter { it.isSystemApp }
                AppFilter.LARGE -> apps.filter { it.appSizeBytes >= 50L * 1024L * 1024L }
                AppFilter.RECENT -> apps.filter { it.firstInstallTimeMs >= thirtyDaysAgo }
                AppFilter.UNUSED -> apps.filter { !it.isSystemApp && it.lastTimeUsedMs in 0L..sevenDaysAgo }
            }
            val searched = if (searchQuery.isBlank()) base else base.filter {
                it.appName.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
            return when (sort) {
                AppSort.NAME -> searched.sortedBy { it.appName.lowercase() }
                AppSort.SIZE -> searched.sortedByDescending { it.appSizeBytes }
                AppSort.INSTALL_DATE -> searched.sortedByDescending { it.firstInstallTimeMs }
                AppSort.LAST_UPDATE -> searched.sortedByDescending { it.lastUpdateTimeMs }
            }
        }
}

class AppManagerViewModel(
    private val repository: DeviceCareRepository,
    private val permissionManager: PermissionManager
) : ViewModel() {

    private val _state = MutableStateFlow(AppManagerUiState())
    val state: StateFlow<AppManagerUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val hasUsage = permissionManager.hasUsageAccess()
            val apps = repository.getInstalledApps()
            _state.update {
                it.copy(
                    isLoading = false,
                    apps = apps,
                    hasUsageAccess = hasUsage
                )
            }
        }
    }

    fun setFilter(filter: AppFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun setSort(sort: AppSort) {
        _state.update { it.copy(sort = sort) }
    }

    fun setSearch(q: String) {
        _state.update { it.copy(searchQuery = q) }
    }

    fun selectApp(app: InstalledAppInfo?) {
        _state.update { it.copy(selectedApp = app) }
    }
}

@Composable
fun AppManagerScreen(
    viewModel: AppManagerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    state.selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { viewModel.selectApp(null) },
            containerColor = colors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppPackageIcon(packageName = app.packageName, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(app.appName, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                        Text(app.packageName, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Version: ${app.versionName} (${app.versionCode})", color = colors.textSecondary, style = NovanexTextStyles.SmallMetadata)
                    Text("Size: ${Formatters.formatBytes(app.appSizeBytes)}", color = colors.textPrimary, style = NovanexTextStyles.Body)
                    if (app.isExactSizeAvailable) {
                        Text("Cache: ${Formatters.formatBytes(app.cacheSizeBytes)}", color = colors.secondaryAccent, style = NovanexTextStyles.SmallMetadata)
                    }
                    Text("Installed: ${Formatters.formatDate(context, app.firstInstallTimeMs)}", color = colors.textSecondary, style = NovanexTextStyles.SmallMetadata)
                    Text("Updated: ${Formatters.formatDate(context, app.lastUpdateTimeMs)}", color = colors.textSecondary, style = NovanexTextStyles.SmallMetadata)
                    if (app.declaredSensitivePermissions.isNotEmpty()) {
                        Text(
                            text = "${stringResource(R.string.apps_action_permissions)}: ${app.declaredSensitivePermissions.joinToString(", ")}",
                            color = colors.warning,
                            style = NovanexTextStyles.SmallMetadata
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { SystemIntents.launchApp(context, app.packageName) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.apps_action_launch), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { SystemIntents.openAppInfo(context, app.packageName) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.apps_action_info), maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { SystemIntents.openStorageSettings(context) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.apps_action_storage), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { SystemIntents.openBatterySettings(context) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BatteryStd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.apps_action_battery), maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                if (!app.isSystemApp && app.packageName != context.packageName) {
                    Button(
                        onClick = {
                            viewModel.selectApp(null)
                            SystemIntents.uninstallApp(context, app.packageName)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.apps_action_uninstall))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectApp(null) }) {
                    Text(stringResource(R.string.action_close), color = colors.textSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.apps_manager_title),
                subtitle = "${state.visibleApps.size} apps",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.setSearch(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_search_input"),
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            placeholder = { Text(stringResource(R.string.apps_manager_title)) },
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
                            listOf(
                                AppFilter.ALL to R.string.apps_filter_all,
                                AppFilter.USER to R.string.apps_filter_user,
                                AppFilter.SYSTEM to R.string.apps_filter_system,
                                AppFilter.LARGE to R.string.apps_filter_large,
                                AppFilter.RECENT to R.string.apps_filter_recent,
                                AppFilter.UNUSED to R.string.apps_filter_unused
                            ).forEach { (f, res) ->
                                FilterChip(
                                    selected = state.filter == f,
                                    onClick = { viewModel.setFilter(f) },
                                    label = { Text(stringResource(res)) }
                                )
                            }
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
                                AppSort.SIZE to R.string.apps_sort_size,
                                AppSort.NAME to R.string.apps_sort_name,
                                AppSort.INSTALL_DATE to R.string.apps_sort_install,
                                AppSort.LAST_UPDATE to R.string.apps_sort_update
                            ).forEach { (s, res) ->
                                FilterChip(
                                    selected = state.sort == s,
                                    onClick = { viewModel.setSort(s) },
                                    label = { Text(stringResource(res)) }
                                )
                            }
                        }
                    }

                    if (state.visibleApps.isEmpty()) {
                        item {
                            EmptyStateView(title = stringResource(R.string.state_empty), icon = Icons.Rounded.Apps)
                        }
                    } else {
                        items(state.visibleApps, key = { it.packageName }) { app ->
                            NovanexCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { viewModel.selectApp(app) },
                                contentPadding = 12.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppPackageIcon(packageName = app.packageName, modifier = Modifier.size(44.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            style = NovanexTextStyles.CardTitle,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${app.versionName} • ${app.packageName}",
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusBadge(
                                            text = Formatters.formatBytes(app.appSizeBytes),
                                            color = colors.secondaryAccent
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StatusBadge(
                                            text = if (app.isSystemApp) {
                                                stringResource(R.string.apps_system_badge)
                                            } else {
                                                stringResource(R.string.apps_user_badge)
                                            },
                                            color = if (app.isSystemApp) colors.textSecondary else colors.accent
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

@Composable
fun AppPackageIcon(
    packageName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalNovanexColors.current
    val bitmap by produceState<Bitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96)
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = packageName,
            modifier = modifier.clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = packageName, tint = colors.textSecondary)
        }
    }
}
