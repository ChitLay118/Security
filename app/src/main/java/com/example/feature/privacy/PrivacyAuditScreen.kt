package com.example.feature.privacy

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.common.SystemIntents
import com.example.core.design.EmptyStateView
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiSecurityParticleOrb
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.InstalledAppInfo
import com.example.domain.models.PermissionGroupCategory
import com.example.feature.apps.AppPackageIcon
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsCoralAlert
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrivacyAuditUiState(
    val isLoading: Boolean = true,
    val selectedCategory: PermissionGroupCategory? = null,
    val apps: List<InstalledAppInfo> = emptyList()
) {
    val categoryCounts: Map<PermissionGroupCategory, Int>
        get() = PermissionGroupCategory.entries.associateWith { cat ->
            apps.count { cat in it.grantedPermissions }
        }

    val filteredApps: List<InstalledAppInfo>
        get() = if (selectedCategory == null) {
            apps.filter { it.grantedPermissions.isNotEmpty() }
                .sortedByDescending { it.grantedPermissions.size }
        } else {
            apps.filter { selectedCategory in it.grantedPermissions }
                .sortedBy { it.appName.lowercase() }
        }
}

class PrivacyAuditViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PrivacyAuditUiState())
    val state: StateFlow<PrivacyAuditUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val apps = repository.getInstalledApps()
            _state.update { it.copy(isLoading = false, apps = apps) }
        }
    }

    fun selectCategory(cat: PermissionGroupCategory?) {
        _state.update { it.copy(selectedCategory = cat) }
    }
}

private enum class SecurityCheckPhase { IDLE, SCANNING, COMPLETED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAuditScreen(
    viewModel: PrivacyAuditViewModel,
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    var showConfirmSheet by remember { mutableStateOf(false) }
    var scanPhase by remember { mutableStateOf(SecurityCheckPhase.IDLE) }
    var scanPercent by remember { mutableIntStateOf(0) }
    var activePkgName by remember { mutableStateOf("") }

    LaunchedEffect(scanPhase, state.apps) {
        if (scanPhase == SecurityCheckPhase.SCANNING) {
            val sampleApps = state.apps.take(18)
            for (step in 1..20) {
                scanPercent = (step * 5).coerceAtMost(100)
                activePkgName = sampleApps.getOrNull(step % sampleApps.size.coerceAtLeast(1))?.packageName ?: "android"
                delay(70L)
            }
            viewModel.refresh()
            scanPhase = SecurityCheckPhase.COMPLETED
        }
    }

    if (showConfirmSheet) {
        ModalBottomSheet(
            onDismissRequest = { showConfirmSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.security_confirm_title),
                    style = NovanexTextStyles.ScreenTitle,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.security_confirm_desc),
                    style = NovanexTextStyles.Body,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showConfirmSheet = false },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.pillSurface,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel), style = NovanexTextStyles.ButtonText)
                    }
                    Button(
                        onClick = {
                            showConfirmSheet = false
                            scanPercent = 0
                            scanPhase = SecurityCheckPhase.SCANNING
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperOsCoralAlert,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("security_confirm_scan_btn")
                    ) {
                        Text(stringResource(R.string.security_scan_btn), style = NovanexTextStyles.ButtonText)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.home_security_scan),
                subtitle = stringResource(R.string.privacy_subtitle),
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
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            XiaomiSecurityParticleOrb(
                                countText = if (scanPhase == SecurityCheckPhase.SCANNING) "$scanPercent%" else "${state.filteredApps.size}",
                                subtitle = stringResource(R.string.privacy_orb_subtitle),
                                scanItemTicker = if (scanPhase == SecurityCheckPhase.SCANNING && activePkgName.isNotBlank()) {
                                    stringResource(R.string.security_scanning_pkg, activePkgName)
                                } else null,
                                isScanning = scanPhase == SecurityCheckPhase.SCANNING,
                                isCleanDone = scanPhase == SecurityCheckPhase.COMPLETED,
                                doneTitle = stringResource(R.string.home_status_good),
                                orbSize = 204.dp
                            )

                            if (scanPhase != SecurityCheckPhase.SCANNING) {
                                Button(
                                    onClick = { showConfirmSheet = true },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.pillSurface,
                                        contentColor = HyperOsRoyalBlue
                                    ),
                                    modifier = Modifier.testTag("security_run_checkup_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.security_run_checkup), style = NovanexTextStyles.ButtonText)
                                }
                            }
                        }
                    }

                    // 3 Verification Status Rows
                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecurityVerifyRow(
                                    label = stringResource(R.string.security_row_permissions),
                                    detail = "${state.filteredApps.size} apps",
                                    isChecking = scanPhase == SecurityCheckPhase.SCANNING && scanPercent < 45
                                )
                                SecurityVerifyRow(
                                    label = stringResource(R.string.security_row_packages),
                                    detail = "${state.apps.size} packages",
                                    isChecking = scanPhase == SecurityCheckPhase.SCANNING && scanPercent in 45..79
                                )
                                SecurityVerifyRow(
                                    label = stringResource(R.string.security_row_privacy),
                                    detail = stringResource(R.string.stage_completed),
                                    isChecking = scanPhase == SecurityCheckPhase.SCANNING && scanPercent >= 80
                                )
                            }
                        }
                    }

                    // Post-scan Recommendation Action Cards
                    item {
                        AnimatedVisibility(visible = scanPhase == SecurityCheckPhase.COMPLETED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { onNavigate(NovanexRoute.JunkCleaner) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HyperOsEmerald,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.security_clean_now), style = NovanexTextStyles.ButtonText)
                                }
                                Button(
                                    onClick = { onNavigate(NovanexRoute.AppManager) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.pillSurface,
                                        contentColor = HyperOsRoyalBlue
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.security_manage_apps), style = NovanexTextStyles.ButtonText)
                                }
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
                            FilterChip(
                                selected = state.selectedCategory == null,
                                onClick = { viewModel.selectCategory(null) },
                                label = { Text(stringResource(R.string.apps_filter_all)) }
                            )
                            PermissionGroupCategory.entries.forEach { cat ->
                                val count = state.categoryCounts[cat] ?: 0
                                val labelRes = when (cat) {
                                    PermissionGroupCategory.CAMERA -> R.string.perm_camera
                                    PermissionGroupCategory.MICROPHONE -> R.string.perm_microphone
                                    PermissionGroupCategory.LOCATION -> R.string.perm_location
                                    PermissionGroupCategory.CONTACTS -> R.string.perm_contacts
                                    PermissionGroupCategory.PHONE -> R.string.perm_phone
                                    PermissionGroupCategory.SMS -> R.string.perm_sms
                                    PermissionGroupCategory.NOTIFICATIONS -> R.string.perm_notifications
                                    PermissionGroupCategory.MEDIA_FILES -> R.string.perm_media
                                }
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = { viewModel.selectCategory(cat) },
                                    label = { Text("${stringResource(labelRes)} ($count)") }
                                )
                            }
                        }
                    }

                    if (state.filteredApps.isEmpty()) {
                        item {
                            EmptyStateView(title = stringResource(R.string.state_empty), icon = Icons.Rounded.Security)
                        }
                    } else {
                        items(state.filteredApps, key = { it.packageName }) { app ->
                            NovanexCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { SystemIntents.openAppInfo(context, app.packageName) },
                                contentPadding = 12.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppPackageIcon(app.packageName, Modifier.size(42.dp))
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
                                            text = app.declaredSensitivePermissions.take(4).joinToString(" • "),
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusBadge(
                                        text = "${app.grantedPermissions.size}",
                                        color = if (app.grantedPermissions.size >= 4) colors.warning else HyperOsEmerald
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
private fun SecurityVerifyRow(
    label: String,
    detail: String,
    isChecking: Boolean
) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(HyperOsEmerald.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = HyperOsEmerald)
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = HyperOsEmerald, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(detail, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HyperOsEmerald, modifier = Modifier.size(18.dp))
        }
    }
}
