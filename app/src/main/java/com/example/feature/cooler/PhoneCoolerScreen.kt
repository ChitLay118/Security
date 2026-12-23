package com.example.feature.cooler

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.SystemIntents
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.PulseStatusDot
import com.example.core.design.StatusBadge
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.ThermalLevel
import com.example.domain.models.ThermalOverview
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ThermalMonitorUiState(
    val thermal: ThermalOverview? = null,
    val tempHistory: List<Float> = emptyList()
)

class PhoneCoolerViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ThermalMonitorUiState())
    val state: StateFlow<ThermalMonitorUiState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            while (isActive) {
                delay(3000L)
                sample()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { sample() }
    }

    private suspend fun sample() {
        val overview = repository.getThermalOverview()
        _state.update { cur ->
            val next = (cur.tempHistory + overview.batteryTempCelsius).takeLast(20)
            cur.copy(thermal = overview, tempHistory = next)
        }
    }
}

@Composable
fun PhoneCoolerScreen(
    viewModel: PhoneCoolerViewModel,
    onOpenApps: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current
    val thermal = state.thermal

    val temp = thermal?.batteryTempCelsius ?: 0f
    val isElevated = temp >= 41.0f ||
        thermal?.osThermalLevel == ThermalLevel.MODERATE ||
        thermal?.osThermalLevel == ThermalLevel.SEVERE ||
        thermal?.osThermalLevel == ThermalLevel.CRITICAL
    val statusColor = when {
        temp >= 44.0f || thermal?.osThermalLevel == ThermalLevel.SEVERE || thermal?.osThermalLevel == ThermalLevel.CRITICAL -> colors.error
        isElevated -> colors.warning
        else -> colors.accent
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.cooler_title),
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (thermal != null) {
                    item {
                        NovanexCard(elevated = true, accentBorder = statusColor.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = statusColor)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.cooler_battery_temp),
                                            style = NovanexTextStyles.SmallMetadata,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = String.format("%.1f °C", thermal.batteryTempCelsius),
                                            style = NovanexTextStyles.LargeDashboardHeading,
                                            color = statusColor
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PulseStatusDot(color = statusColor, active = isElevated, dotSize = 10.dp)
                                    StatusBadge(
                                        text = "${stringResource(R.string.cooler_thermal_status)}: ${thermal.osThermalLevel.name}",
                                        color = statusColor
                                    )
                                }
                            }

                            thermal.cpuSensorCelsius?.let { cpuTemp ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${stringResource(R.string.cooler_cpu_temp)} (${thermal.sensorLabel ?: "Zone"}): ${String.format("%.1f °C", cpuTemp)}",
                                    style = NovanexTextStyles.Body,
                                    color = colors.secondaryAccent
                                )
                            }

                            if (state.tempHistory.size >= 2) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp)
                                ) {
                                    val pts = state.tempHistory
                                    val minT = (pts.minOrNull() ?: 25f) - 2f
                                    val maxT = (pts.maxOrNull() ?: 45f) + 2f
                                    val span = (maxT - minT).coerceAtLeast(1f)
                                    val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                                    val path = Path()
                                    val fillPath = Path()
                                    var lastX = 0f
                                    var lastY = size.height
                                    pts.forEachIndexed { idx, t ->
                                        val norm = ((t - minT) / span).coerceIn(0f, 1f)
                                        val x = idx * stepX
                                        val y = size.height - (norm * (size.height - 10.dp.toPx())) - 5.dp.toPx()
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
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            listOf(statusColor.copy(alpha = 0.25f), statusColor.copy(alpha = 0f))
                                        )
                                    )
                                    drawPath(
                                        path = path,
                                        brush = Brush.horizontalGradient(listOf(colors.secondaryAccent, statusColor)),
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
                }

                item {
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.cooler_recommendations),
                            style = NovanexTextStyles.SectionHeading,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        listOf(
                            R.string.cooler_tip_games,
                            R.string.cooler_tip_brightness,
                            R.string.cooler_tip_charger,
                            R.string.cooler_tip_cool
                        ).forEach { tipRes ->
                            Text(
                                text = "• ${stringResource(tipRes)}",
                                style = NovanexTextStyles.Body,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { SystemIntents.openDisplaySettings(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Brightness6, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.cooler_open_display), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { SystemIntents.openBatterySettings(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BatteryStd, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.tool_battery), maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onOpenApps,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF042215))
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.apps_manager_title), style = NovanexTextStyles.ButtonText)
                        }
                    }
                }
            }
        }
    }
}
