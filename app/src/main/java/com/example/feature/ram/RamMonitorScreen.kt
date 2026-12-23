package com.example.feature.ram

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.PulseStatusDot
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiBoostSpeedOrb
import com.example.core.design.XiaomiCircularCheckbox
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.RamOverview
import com.example.feature.apps.AppPackageIcon
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsCoral
import com.example.ui.theme.HyperOsCyanPrimary
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RamMonitorUiState(
    val ram: RamOverview = RamOverview(0, 0, 0, 0, false),
    val historySamples: List<Float> = emptyList(),
    val processes: List<Pair<String, String>> = emptyList(),
    val selectedPackages: Set<String> = emptySet()
)

class RamMonitorViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RamMonitorUiState())
    val state: StateFlow<RamMonitorUiState> = _state.asStateFlow()

    init {
        refreshNow()
        viewModelScope.launch {
            while (isActive) {
                delay(2000L)
                sampleRam()
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            sampleRam()
            val procs = withContext(Dispatchers.IO) { repository.getObservableProcesses() }
            _state.update { cur ->
                val defaultSelected = if (cur.selectedPackages.isEmpty()) {
                    procs.take(2).map { it.first }.toSet()
                } else {
                    cur.selectedPackages
                }
                cur.copy(processes = procs, selectedPackages = defaultSelected)
            }
        }
    }

    fun togglePackageSelection(pkg: String) {
        _state.update { cur ->
            val next = if (pkg in cur.selectedPackages) cur.selectedPackages - pkg else cur.selectedPackages + pkg
            cur.copy(selectedPackages = next)
        }
    }

    private suspend fun sampleRam() {
        val ram = withContext(Dispatchers.IO) { repository.getRamOverview() }
        _state.update { cur ->
            val nextSamples = (cur.historySamples + ram.usedFraction).takeLast(24)
            cur.copy(ram = ram, historySamples = nextSamples)
        }
    }
}

@Composable
fun RamMonitorScreen(
    viewModel: RamMonitorViewModel,
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    var phaseTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        phaseTarget = 1f
    }

    var accordionExpanded by remember { mutableStateOf(true) }

    val statusText = when {
        state.ram.isLowMemory -> stringResource(R.string.ram_status_low)
        state.ram.usedFraction > 0.78f -> stringResource(R.string.ram_status_moderate)
        else -> stringResource(R.string.ram_status_healthy)
    }
    val statusColor = when {
        state.ram.isLowMemory -> colors.error
        state.ram.usedFraction > 0.78f -> colors.warning
        else -> HyperOsCyanPrimary
    }

    val availBytes = state.ram.availableBytes
    val (orbNumber, orbUnit) = if (availBytes >= 1024L * 1024L * 1024L) {
        String.format("%.1f", availBytes / (1024.0 * 1024.0 * 1024.0)) to "GB"
    } else {
        "${(availBytes / (1024L * 1024L)).coerceAtLeast(0L)}" to "MB"
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.ram_boost_header),
                actions = {
                    IconButton(
                        onClick = {
                            phaseTarget = 0f
                            viewModel.refreshNow()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh), tint = colors.textPrimary)
                    }
                },
                onBack = onBack
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val primaryTargetPkg = state.selectedPackages.firstOrNull() ?: state.processes.firstOrNull()?.first
                Button(
                    onClick = {
                        if (primaryTargetPkg != null) {
                            SystemIntents.openAppInfo(context, primaryTargetPkg)
                        } else {
                            onNavigate(NovanexRoute.AppManager)
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HyperOsRoyalBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (primaryTargetPkg != null) {
                            stringResource(R.string.ram_open_selected)
                        } else {
                            stringResource(R.string.ram_manage_apps)
                        },
                        style = NovanexTextStyles.ButtonText
                    )
                }
            }
        }
    ) { padding ->
        LaunchedEffect(phaseTarget) {
            if (phaseTarget == 0f) {
                delay(180L)
                phaseTarget = 1f
            }
        }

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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        XiaomiBoostSpeedOrb(
                            primaryNumber = orbNumber,
                            unitSuffix = orbUnit,
                            subtitle = stringResource(R.string.ram_orb_unit_label),
                            phaseProgress = phaseTarget,
                            ringColor = statusColor,
                            orbSize = 212.dp
                        )
                    }
                }

                item {
                    NovanexCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PulseStatusDot(color = statusColor, active = true, dotSize = 10.dp)
                                    StatusBadge(text = statusText, color = statusColor)
                                }
                                Text(
                                    text = Formatters.formatPercent(state.ram.usedFraction),
                                    style = NovanexTextStyles.NumericCompact,
                                    color = statusColor
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${stringResource(R.string.ram_total)}: ${Formatters.formatBytes(state.ram.totalBytes)}", style = NovanexTextStyles.SmallMetadata, color = colors.textPrimary)
                                Text("${stringResource(R.string.ram_used)}: ${Formatters.formatBytes(state.ram.usedBytes)}", style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                            }
                        }

                        if (state.historySamples.size >= 2) {
                            Spacer(modifier = Modifier.height(14.dp))
                            val latestSampleState = animateFloatAsState(
                                targetValue = state.historySamples.lastOrNull() ?: 0f,
                                animationSpec = tween(450, easing = FastOutSlowInEasing),
                                label = "ram_chart_tip"
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                            ) {
                                val pts = state.historySamples
                                val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                                val path = Path()
                                val fillPath = Path()
                                var lastX = 0f
                                var lastY = size.height
                                pts.forEachIndexed { idx, rawV ->
                                    val v = if (idx == pts.lastIndex) latestSampleState.value else rawV
                                    val x = idx * stepX
                                    val y = size.height - (v.coerceIn(0f, 1f) * (size.height - 10.dp.toPx())) - 5.dp.toPx()
                                    if (idx == 0) {
                                        path.moveTo(x, y)
                                        fillPath.moveTo(x, size.height)
                                        fillPath.lineTo(x, y)
                                    } else {
                                        path.lineTo(x, y)
                                        fillPath.lineTo(x, y)
                                    }
                                    lastX = x
                                    lastY = y
                                }
                                fillPath.lineTo(lastX, size.height)
                                fillPath.close()

                                drawLine(
                                    color = colors.cardBorder,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        listOf(statusColor.copy(alpha = 0.25f), statusColor.copy(alpha = 0f))
                                    )
                                )
                                drawPath(
                                    path = path,
                                    brush = Brush.horizontalGradient(listOf(HyperOsRoyalBlue, statusColor)),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawCircle(
                                    color = statusColor,
                                    radius = 4.dp.toPx(),
                                    center = Offset(lastX, lastY)
                                )
                            }
                        }
                    }
                }

                // Expandable Running / Observable Apps Accordion with Circular Blue Checkboxes
                item {
                    val chevronRot by animateFloatAsState(
                        targetValue = if (accordionExpanded) 180f else 0f,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "ram_acc_chevron"
                    )
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { accordionExpanded = !accordionExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ram_recent_processes),
                                    style = NovanexTextStyles.CardTitle,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.label_items_count, state.processes.size),
                                    style = NovanexTextStyles.SmallMetadata,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRot }
                            )
                        }

                        AnimatedVisibility(
                            visible = accordionExpanded,
                            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.processes.forEach { (pkg, label) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { SystemIntents.openAppInfo(context, pkg) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            XiaomiCircularCheckbox(
                                                checked = pkg in state.selectedPackages,
                                                checkedColor = HyperOsRoyalBlue,
                                                onCheckedChange = { viewModel.togglePackageSelection(pkg) }
                                            )
                                            AppPackageIcon(pkg, Modifier.size(36.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = label,
                                                    style = NovanexTextStyles.CardTitle,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = pkg,
                                                    style = NovanexTextStyles.SmallMetadata,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        StatusBadge(text = stringResource(R.string.apps_action_info), color = HyperOsRoyalBlue)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Navigation Links
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigate(NovanexRoute.JunkCleaner) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = HyperOsCoral, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.tool_cleaner), color = colors.textPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(NovanexRoute.AppManager) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = HyperOsRoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ram_manage_apps), color = colors.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
