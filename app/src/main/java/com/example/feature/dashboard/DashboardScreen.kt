package com.example.feature.dashboard

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.Formatters
import com.example.core.design.NovanexSkeletonBox
import com.example.core.design.StaggeredEntrance
import com.example.core.design.XiaomiScoreOrb
import com.example.domain.models.ScanStatus
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsAmber
import com.example.ui.theme.HyperOsCoral
import com.example.ui.theme.HyperOsCoralAlert
import com.example.ui.theme.HyperOsCyanPrimary
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigate: (NovanexRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current

    val isRobolectric = remember { Build.FINGERPRINT.contains("robolectric", ignoreCase = true) }
    var showBriefSkeleton by remember { mutableStateOf(!isRobolectric && overview.storageTotalBytes == 0L) }
    LaunchedEffect(Unit) {
        if (!isRobolectric) {
            delay(260L)
            showBriefSkeleton = false
        }
    }

    val isScanning = scanState.status == ScanStatus.SCANNING ||
        scanState.status == ScanStatus.PREPARING ||
        scanState.status == ScanStatus.PAUSED
    val isCompleted = scanState.status == ScanStatus.COMPLETED

    val orbSubtitle = when (scanState.status) {
        ScanStatus.PREPARING -> stringResource(R.string.scan_preparing)
        ScanStatus.SCANNING -> stringResource(R.string.dashboard_scanning)
        ScanStatus.PAUSED -> stringResource(R.string.scan_pause)
        ScanStatus.COMPLETED -> stringResource(R.string.home_status_scan_done)
        ScanStatus.CANCELLED -> stringResource(R.string.dashboard_scan_cancelled)
        ScanStatus.FAILED -> stringResource(R.string.dashboard_scan_error)
        ScanStatus.IDLE -> if (overview.hasActiveAlert || overview.healthScore < 90) {
            stringResource(R.string.home_status_attention)
        } else {
            stringResource(R.string.home_status_good)
        }
    }

    val ringColor = when (scanState.status) {
        ScanStatus.FAILED -> colors.error
        ScanStatus.CANCELLED -> colors.warning
        else -> if (overview.hasActiveAlert) colors.warning else HyperOsCyanPrimary
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal HyperOS Top Header: right-aligned Settings gear only (no noti or scan history icons)
            item {
                StaggeredEntrance(delayIndex = 0) {
                    DashboardHeader(
                        deviceName = overview.deviceName,
                        onOpenSettings = { onNavigate(NovanexRoute.Settings) }
                    )
                }
            }

            // Centerpiece 3D Gyroscopic Health Sphere & Optimise Pill CTA
            item {
                StaggeredEntrance(delayIndex = 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        XiaomiScoreOrb(
                            score = overview.healthScore,
                            statusSubtitle = orbSubtitle,
                            buttonLabel = if (isScanning) {
                                stringResource(R.string.home_stop)
                            } else {
                                stringResource(R.string.home_optimise)
                            },
                            isScanning = isScanning,
                            scanProgress = scanState.overallProgress,
                            isCompleted = isCompleted,
                            ringAccentColor = ringColor,
                            secondaryAccentColor = HyperOsRoyalBlue,
                            onOrbOrButtonClick = {
                                if (isScanning) {
                                    viewModel.cancelScan()
                                } else {
                                    viewModel.startOrToggleScan()
                                    onNavigate(NovanexRoute.SmartScan)
                                }
                            },
                            orbSize = 236.dp,
                            buttonTestTag = "smart_scan_orb_button"
                        )

                        AnimatedVisibility(
                            visible = isScanning || isCompleted,
                            enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                        ) {
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onNavigate(NovanexRoute.SmartScan) },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("hero_view_summary_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_view_full_report),
                                        color = HyperOsRoyalBlue,
                                        style = NovanexTextStyles.SmallMetadata
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x3 Primary Feature Card Grid (16dp radius, 0dp elevation)
            item {
                StaggeredEntrance(delayIndex = 2) {
                    PrimaryFeatureGrid(
                        overview = overview,
                        isWide = isWide,
                        showSkeleton = showBriefSkeleton && overview.storageTotalBytes == 0L,
                        onNavigate = onNavigate
                    )
                }
            }

            // Common Features Card
            item {
                StaggeredEntrance(delayIndex = 3) {
                    FeatureShortcutSectionCard(
                        sectionTitle = stringResource(R.string.home_common_features),
                        entries = rememberCommonFeatureEntries(),
                        isWide = isWide,
                        cardTestTag = "common_features_card",
                        onNavigate = onNavigate
                    )
                }
            }

            // Popular Features Card (remaining toolkit utilities, zero dead-end items)
            item {
                StaggeredEntrance(delayIndex = 4) {
                    FeatureShortcutSectionCard(
                        sectionTitle = stringResource(R.string.home_popular_features),
                        entries = rememberPopularFeatureEntries(),
                        isWide = isWide,
                        cardTestTag = "popular_features_card",
                        onNavigate = onNavigate
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun DashboardHeader(
    deviceName: String,
    onOpenSettings: () -> Unit
) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (deviceName.isNotBlank()) {
                Text(
                    text = deviceName,
                    style = NovanexTextStyles.SmallMetadata,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dashboard_settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.nav_settings),
                tint = colors.textPrimary,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

private data class FeatureTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val route: NovanexRoute,
    val testTag: String,
    val highlightAlert: Boolean = false
)

@Composable
private fun PrimaryFeatureGrid(
    overview: DashboardOverviewState,
    isWide: Boolean,
    showSkeleton: Boolean,
    onNavigate: (NovanexRoute) -> Unit
) {
    val storagePct = Formatters.formatPercent(overview.storageFraction)
    val batteryText = overview.batteryOverview?.let { "${it.levelPercent}% • ${it.statusLabel}" }
        ?: stringResource(R.string.home_battery_desc_loading)
    val appsSubtitle = overview.installedAppsCount?.let {
        stringResource(R.string.home_manage_apps_desc, it)
    } ?: stringResource(R.string.home_manage_apps_desc_loading)
    val ramHigh = overview.ramOverview.isLowMemory || overview.ramOverview.usedFraction >= 0.75f
    val ramSubtitle = if (ramHigh) {
        stringResource(R.string.ram_alert_pressure)
    } else {
        stringResource(R.string.home_boost_desc, Formatters.formatBytes(overview.ramOverview.availableBytes))
    }

    val cards = listOf(
        FeatureTileSpec(
            title = stringResource(R.string.tool_cleaner),
            subtitle = stringResource(R.string.home_cleaner_desc, storagePct),
            icon = Icons.Rounded.DeleteOutline,
            iconTint = HyperOsCoral,
            route = NovanexRoute.JunkCleaner,
            testTag = "dashboard_storage_card",
            highlightAlert = overview.storageFraction >= 0.85f
        ),
        FeatureTileSpec(
            title = stringResource(R.string.home_security_scan),
            subtitle = stringResource(R.string.home_security_desc),
            icon = Icons.Rounded.VerifiedUser,
            iconTint = HyperOsEmerald,
            route = NovanexRoute.PrivacyAudit,
            testTag = "dashboard_security_card"
        ),
        FeatureTileSpec(
            title = stringResource(R.string.dashboard_battery),
            subtitle = batteryText,
            icon = Icons.Rounded.BatteryChargingFull,
            iconTint = HyperOsEmerald,
            route = NovanexRoute.BatteryAssistant,
            testTag = "dashboard_battery_card",
            highlightAlert = (overview.batteryOverview?.temperatureCelsius ?: 0f) >= 42.0f
        ),
        FeatureTileSpec(
            title = stringResource(R.string.home_boost_speed),
            subtitle = ramSubtitle,
            icon = Icons.Rounded.RocketLaunch,
            iconTint = HyperOsCyanPrimary,
            route = NovanexRoute.RamMonitor,
            testTag = "dashboard_ram_card",
            highlightAlert = ramHigh
        ),
        FeatureTileSpec(
            title = stringResource(R.string.home_manage_apps),
            subtitle = appsSubtitle,
            icon = Icons.Rounded.GridView,
            iconTint = HyperOsRoyalBlue,
            route = NovanexRoute.AppManager,
            testTag = "dashboard_apps_card"
        ),
        FeatureTileSpec(
            title = stringResource(R.string.home_deep_clean),
            subtitle = stringResource(
                R.string.home_deep_clean_desc,
                Formatters.formatBytes(overview.storageUsedBytes),
                Formatters.formatBytes(overview.storageTotalBytes)
            ),
            icon = Icons.Rounded.CleaningServices,
            iconTint = HyperOsAmber,
            route = NovanexRoute.StorageAnalyzer,
            testTag = "dashboard_deep_clean_card"
        )
    )

    val columns = if (isWide) 3 else 2
    val rows = cards.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { spec ->
                    XiaomiFeatureTileCard(
                        spec = spec,
                        showSkeleton = showSkeleton,
                        onClick = { onNavigate(spec.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size < columns) {
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun XiaomiFeatureTileCard(
    spec: FeatureTileSpec,
    showSkeleton: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.965f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "xiaomi_tile_press"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(spec.testTag),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (showSkeleton) {
                    NovanexSkeletonBox(modifier = Modifier.size(28.dp), cornerRadius = 8.dp)
                } else {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = spec.iconTint,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (spec.highlightAlert && !showSkeleton) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(HyperOsCoralAlert)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = spec.title,
                    style = NovanexTextStyles.CardTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showSkeleton) {
                    NovanexSkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(14.dp),
                        cornerRadius = 6.dp
                    )
                } else {
                    Text(
                        text = spec.subtitle,
                        style = NovanexTextStyles.SmallMetadata,
                        color = if (spec.highlightAlert) HyperOsCoralAlert else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class CommonFeatureEntry(
    val titleRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val route: NovanexRoute,
    val tag: String
)

@Composable
private fun rememberCommonFeatureEntries(): List<CommonFeatureEntry> = remember {
    listOf(
        CommonFeatureEntry(R.string.scan_title, Icons.Rounded.MedicalServices, HyperOsAmber, NovanexRoute.SmartScan, "common_smart_scan"),
        CommonFeatureEntry(R.string.tool_duplicates, Icons.Rounded.ContentCopy, HyperOsRoyalBlue, NovanexRoute.DuplicateFinder, "common_duplicates"),
        CommonFeatureEntry(R.string.tool_large_files, Icons.Rounded.FolderSpecial, Color(0xFF6B5CE7), NovanexRoute.LargeFileFinder, "common_large_files"),
        CommonFeatureEntry(R.string.tool_photos, Icons.Rounded.PhotoLibrary, HyperOsEmerald, NovanexRoute.PhotoCleaner, "common_photos"),
        CommonFeatureEntry(R.string.tool_videos, Icons.Rounded.VideoLibrary, HyperOsCoral, NovanexRoute.VideoCleaner, "common_videos"),
        CommonFeatureEntry(R.string.tool_messenger, Icons.Rounded.Forum, Color(0xFF26C266), NovanexRoute.MessengerCleaner, "common_messenger")
    )
}

@Composable
private fun rememberPopularFeatureEntries(): List<CommonFeatureEntry> = remember {
    listOf(
        CommonFeatureEntry(R.string.tool_cooler, Icons.Rounded.Thermostat, HyperOsCyanPrimary, NovanexRoute.PhoneCooler, "common_cooler"),
        CommonFeatureEntry(R.string.tool_network, Icons.Rounded.Wifi, HyperOsRoyalBlue, NovanexRoute.NetworkTools, "common_network"),
        CommonFeatureEntry(R.string.tool_files, Icons.Rounded.Folder, HyperOsAmber, NovanexRoute.FileManager, "common_files"),
        CommonFeatureEntry(R.string.tool_app_usage, Icons.Rounded.QueryStats, Color(0xFF7C4DFF), NovanexRoute.AppUsage, "common_usage"),
        CommonFeatureEntry(R.string.tool_device_info, Icons.Rounded.Devices, Color(0xFF64748B), NovanexRoute.DeviceInfo, "common_device_info")
    )
}

@Composable
private fun FeatureShortcutSectionCard(
    sectionTitle: String,
    entries: List<CommonFeatureEntry>,
    isWide: Boolean,
    cardTestTag: String,
    onNavigate: (NovanexRoute) -> Unit
) {
    val colors = LocalNovanexColors.current
    val columns = if (isWide) 6 else 3
    val rows = entries.chunked(columns)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = sectionTitle,
                style = NovanexTextStyles.SectionHeading.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )

            rows.forEach { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rowEntries.forEach { entry ->
                        CommonFeatureIconCell(
                            entry = entry,
                            onClick = { onNavigate(entry.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowEntries.size < columns) {
                        repeat(columns - rowEntries.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommonFeatureIconCell(
    entry: CommonFeatureEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val title = stringResource(entry.titleRes)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(entry.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(entry.tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = title,
                tint = entry.tint,
                modifier = Modifier.size(23.dp)
            )
        }
        Text(
            text = title,
            style = NovanexTextStyles.SmallMetadata,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
