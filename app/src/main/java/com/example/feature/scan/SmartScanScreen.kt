package com.example.feature.scan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.Formatters
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.HyperOsBlue
import com.example.core.design.HyperOsCyan
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiScoreOrb
import com.example.domain.models.ScanStageState
import com.example.domain.models.ScanStageType
import com.example.domain.models.ScanStatus
import com.example.domain.models.StageStatus
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsRoyalBlueDeep
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles

@Composable
fun SmartScanScreen(
    scanEngine: SmartScanEngine,
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit
) {
    val state by scanEngine.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = state.overallProgress,
        animationSpec = tween(300),
        label = "smart_scan_prog"
    )
    val isActiveScan = state.status == ScanStatus.SCANNING ||
        state.status == ScanStatus.PREPARING ||
        state.status == ScanStatus.PAUSED
    val isCompleted = state.status == ScanStatus.COMPLETED

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.scan_title),
                onBack = onBack
            )
        },
        bottomBar = {
            if (isActiveScan) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { scanEngine.togglePause() },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_pause_resume_btn")
                        ) {
                            Icon(
                                imageVector = if (state.status == ScanStatus.PAUSED) {
                                    Icons.Rounded.PlayArrow
                                } else {
                                    Icons.Rounded.Pause
                                },
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.status == ScanStatus.PAUSED) {
                                    stringResource(R.string.scan_resume)
                                } else {
                                    stringResource(R.string.scan_pause)
                                },
                                color = colors.textPrimary
                            )
                        }
                        Button(
                            onClick = { scanEngine.cancelScan() },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.pillSurface,
                                contentColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_cancel_btn")
                        ) {
                            Text(stringResource(R.string.home_stop), style = NovanexTextStyles.ButtonText)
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3D Cyan Gyroscopic Sphere -> Particle Burst on Completion
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val orbStatus = when (state.status) {
                            ScanStatus.IDLE -> stringResource(R.string.dashboard_scan_now)
                            ScanStatus.PREPARING -> stringResource(R.string.scan_preparing)
                            ScanStatus.SCANNING -> stringResource(R.string.dashboard_scanning)
                            ScanStatus.PAUSED -> stringResource(R.string.scan_pause)
                            ScanStatus.COMPLETED -> stringResource(R.string.home_status_scan_done)
                            ScanStatus.CANCELLED -> stringResource(R.string.dashboard_scan_cancelled)
                            ScanStatus.FAILED -> stringResource(R.string.dashboard_scan_error)
                        }
                        val scoreDisplay = if (isCompleted) 100 else (animatedProgress * 100).toInt()
                        XiaomiScoreOrb(
                            score = scoreDisplay,
                            statusSubtitle = orbStatus,
                            buttonLabel = if (!isActiveScan) {
                                if (state.status == ScanStatus.IDLE) stringResource(R.string.home_optimise)
                                else stringResource(R.string.scan_run_again)
                            } else {
                                null
                            },
                            isScanning = state.status == ScanStatus.SCANNING || state.status == ScanStatus.PREPARING,
                            scanProgress = animatedProgress,
                            isCompleted = isCompleted,
                            ringAccentColor = when (state.status) {
                                ScanStatus.FAILED -> colors.error
                                ScanStatus.CANCELLED -> colors.warning
                                else -> HyperOsCyan
                            },
                            secondaryAccentColor = HyperOsBlue,
                            onOrbOrButtonClick = {
                                if (!isActiveScan) scanEngine.startScan()
                            },
                            orbSize = 228.dp,
                            buttonTestTag = "scan_start_again_btn"
                        )
                    }
                }

                // Completed Summary Grouped Cards
                item {
                    val summary = state.summary
                    AnimatedVisibility(
                        visible = isCompleted && summary != null,
                        enter = expandVertically(tween(320, easing = FastOutSlowInEasing)) + fadeIn(tween(280)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                    ) {
                        if (summary != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                NovanexCard {
                                    Text(
                                        text = stringResource(R.string.scan_summary_title),
                                        style = NovanexTextStyles.ScreenTitle,
                                        color = HyperOsBlue
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        SummaryMetric(
                                            label = stringResource(R.string.scan_duration),
                                            value = Formatters.formatDuration(summary.durationMs)
                                        )
                                        SummaryMetric(
                                            label = stringResource(R.string.scan_items_detected),
                                            value = "${summary.totalItemsDetected}"
                                        )
                                        SummaryMetric(
                                            label = stringResource(R.string.scan_reclaimable),
                                            value = Formatters.formatBytes(summary.totalReclaimableBytes)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.scan_review_categories),
                                        style = NovanexTextStyles.SectionHeading,
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    ReviewRow(
                                        title = stringResource(R.string.cleaner_junk_title),
                                        subtitle = "${summary.junkItemsCount} • ${Formatters.formatBytes(summary.junkBytes)}",
                                        icon = Icons.Rounded.CleaningServices,
                                        onClick = { onNavigate(NovanexRoute.JunkCleaner) }
                                    )
                                    ReviewRow(
                                        title = stringResource(R.string.tool_large_files),
                                        subtitle = "${summary.largeFilesCount} • ${Formatters.formatBytes(summary.largeFilesBytes)}",
                                        icon = Icons.Rounded.FolderSpecial,
                                        onClick = { onNavigate(NovanexRoute.LargeFileFinder) }
                                    )
                                    ReviewRow(
                                        title = stringResource(R.string.tool_duplicates),
                                        subtitle = "${summary.duplicateCount} • ${Formatters.formatBytes(summary.duplicateBytes)}",
                                        icon = Icons.Rounded.ContentCopy,
                                        onClick = { onNavigate(NovanexRoute.DuplicateFinder) }
                                    )
                                    ReviewRow(
                                        title = stringResource(R.string.tool_privacy),
                                        subtitle = "${summary.sensitivePermissionAppsCount} / ${summary.installedAppsCount} apps",
                                        icon = Icons.Rounded.Security,
                                        onClick = { onNavigate(NovanexRoute.PrivacyAudit) }
                                    )
                                    summary.batteryOverview?.let { bat ->
                                        ReviewRow(
                                            title = stringResource(R.string.tool_battery),
                                            subtitle = "${bat.levelPercent}% • ${bat.temperatureCelsius}°C",
                                            icon = Icons.Rounded.BatteryChargingFull,
                                            onClick = { onNavigate(NovanexRoute.BatteryAssistant) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Real-time Sequential Checklist Rows
                items(state.stages, key = { it.type.name }) { stage ->
                    StageRowCard(stage)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    val colors = LocalNovanexColors.current
    Column {
        Text(text = label, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
        Text(text = value, style = NovanexTextStyles.NumericMetric.copy(fontSize = 16.sp), color = colors.textPrimary)
    }
}

@Composable
private fun ReviewRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = LocalNovanexColors.current
    NovanexCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        onClick = onClick,
        elevated = true,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HyperOsRoyalBlueDeep.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = HyperOsRoyalBlueDeep, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                    Text(subtitle, style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                }
            }
            StatusBadge(text = stringResource(R.string.action_preview), color = HyperOsBlue)
        }
    }
}

@Composable
private fun StageRowCard(stage: ScanStageState) {
    val colors = LocalNovanexColors.current
    val titleRes = when (stage.type) {
        ScanStageType.DEVICE_INFO -> R.string.stage_device_info
        ScanStageType.STORAGE_OVERVIEW -> R.string.stage_storage_overview
        ScanStageType.JUNK_SCAN -> R.string.stage_junk_scan
        ScanStageType.LARGE_FILES -> R.string.stage_large_files
        ScanStageType.DUPLICATE_FILES -> R.string.stage_duplicates
        ScanStageType.INSTALLED_APPS -> R.string.stage_apps
        ScanStageType.BATTERY_STATUS -> R.string.stage_battery
        ScanStageType.THERMAL_STATUS -> R.string.stage_thermal
        ScanStageType.PRIVACY_ANALYSIS -> R.string.stage_privacy
        ScanStageType.SCAN_SUMMARY -> R.string.stage_summary
    }

    val badgeColorTarget = when (stage.status) {
        StageStatus.RUNNING -> HyperOsRoyalBlueDeep
        StageStatus.COMPLETED -> HyperOsBlue
        StageStatus.FAILED -> colors.error
        StageStatus.SKIPPED -> colors.warning
        StageStatus.PENDING -> colors.textSecondary
    }
    val badgeColor by animateColorAsState(
        targetValue = badgeColorTarget,
        animationSpec = tween(250),
        label = "stage_color"
    )

    NovanexCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = stage.status == StageStatus.RUNNING,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = stage.status,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = 0.6f)))
                                .togetherWith(fadeOut(tween(140)))
                        },
                        label = "stage_icon"
                    ) { status ->
                        when (status) {
                            StageStatus.RUNNING -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = HyperOsRoyalBlueDeep
                            )
                            StageStatus.COMPLETED -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = HyperOsBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            StageStatus.FAILED -> Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.textSecondary.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(titleRes),
                        style = NovanexTextStyles.CardTitle,
                        color = colors.textPrimary
                    )
                    val detail = when {
                        stage.summaryNote.isNotBlank() -> stage.summaryNote
                        stage.itemsFound > 0 && stage.bytesFound > 0L ->
                            "${stage.itemsFound} • ${Formatters.formatBytes(stage.bytesFound)}"
                        stage.itemsFound > 0 -> stringResource(R.string.label_items_count, stage.itemsFound)
                        stage.errorMessage != null -> stage.errorMessage
                        else -> null
                    }
                    if (!detail.isNullOrBlank()) {
                        Text(
                            text = detail,
                            style = NovanexTextStyles.SmallMetadata,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            val badgeText = when (stage.status) {
                StageStatus.PENDING -> stringResource(R.string.stage_pending)
                StageStatus.RUNNING -> stringResource(R.string.stage_running)
                StageStatus.COMPLETED -> stringResource(R.string.stage_completed)
                StageStatus.SKIPPED -> stringResource(R.string.stage_skipped)
                StageStatus.FAILED -> stringResource(R.string.stage_failed)
            }
            StatusBadge(text = badgeText, color = badgeColor)
        }
    }
}
