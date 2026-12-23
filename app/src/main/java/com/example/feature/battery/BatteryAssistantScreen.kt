package com.example.feature.battery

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.SystemIntents
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.design.BatteryChartSample
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.core.design.XiaomiBatteryCapacityBlock
import com.example.core.design.XiaomiBatteryDischargeChart
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.BatteryOverview
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BatteryUiState(
    val battery: BatteryOverview? = null,
    val tempThresholdC: Float = 42.0f,
    val observedSamples: List<BatteryChartSample> = emptyList()
)

class BatteryAssistantViewModel(
    repository: DeviceCareRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _samples = MutableStateFlow<List<BatteryChartSample>>(emptyList())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        viewModelScope.launch {
            repository.observeBattery().collect { bat ->
                val label = timeFormat.format(Date())
                _samples.update { current ->
                    val next = BatteryChartSample(levelPercent = bat.levelPercent, timestampLabel = label)
                    if (current.isEmpty()) {
                        listOf(next)
                    } else if (current.last().levelPercent != bat.levelPercent || current.size < 2) {
                        (current + next).takeLast(24)
                    } else {
                        current.dropLast(1) + next
                    }
                }
            }
        }
    }

    val state: StateFlow<BatteryUiState> = combine(
        repository.observeBattery(),
        preferencesRepository.preferences,
        _samples
    ) { battery, prefs, samples ->
        BatteryUiState(
            battery = battery,
            tempThresholdC = prefs.tempWarningThresholdC,
            observedSamples = samples
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BatteryUiState())
}

@Composable
fun BatteryAssistantScreen(
    viewModel: BatteryAssistantViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current
    val bat = uiState.battery

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.battery_header),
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
                if (bat != null) {
                    val isHot = bat.temperatureCelsius >= uiState.tempThresholdC
                    item {
                        XiaomiBatteryCapacityBlock(
                            levelPercent = bat.levelPercent,
                            statusLabel = if (bat.isCharging) "${bat.statusLabel} (${bat.chargingSource.name})" else bat.statusLabel,
                            subtitle = "${String.format("%.1f°C", bat.temperatureCelsius)} • ${bat.voltageMillivolts} mV • ${bat.technology}",
                            isCharging = bat.isCharging
                        )
                    }

                    // Interactive Session Power Trace Canvas Chart
                    if (uiState.observedSamples.isNotEmpty()) {
                        item {
                            NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(R.string.battery_curve_title),
                                    style = NovanexTextStyles.CardTitle,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                XiaomiBatteryDischargeChart(samples = uiState.observedSamples)
                            }
                        }
                    }

                    item {
                        NovanexCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = String.format("%.1f°C", bat.temperatureCelsius),
                                        style = NovanexTextStyles.LargeDashboardHeading,
                                        color = if (isHot) colors.warning else colors.textPrimary
                                    )
                                    Text(
                                        text = if (isHot) {
                                            stringResource(R.string.battery_temp_warning, uiState.tempThresholdC)
                                        } else {
                                            stringResource(R.string.battery_checkup_good)
                                        },
                                        style = NovanexTextStyles.SmallMetadata,
                                        color = if (isHot) colors.warning else colors.textSecondary
                                    )
                                }
                                StatusBadge(
                                    text = if (bat.isCharging) "${bat.statusLabel} (${bat.chargingSource.name})" else bat.statusLabel,
                                    color = if (bat.isCharging) HyperOsEmerald else HyperOsRoyalBlue
                                )
                            }
                        }
                    }

                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            BatterySpecRow(stringResource(R.string.battery_status), bat.statusLabel)
                            BatterySpecRow(stringResource(R.string.battery_source), bat.chargingSource.name)
                            BatterySpecRow(stringResource(R.string.battery_temp), String.format("%.1f °C", bat.temperatureCelsius))
                            BatterySpecRow(stringResource(R.string.battery_voltage), "${bat.voltageMillivolts} mV")
                            BatterySpecRow(stringResource(R.string.battery_health), bat.health.name)
                            BatterySpecRow(stringResource(R.string.battery_tech), bat.technology)
                            bat.chargeCounterMicroAh?.let { uah ->
                                BatterySpecRow(stringResource(R.string.battery_capacity), "${uah / 1000} mAh")
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { SystemIntents.openBatterySettings(context) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HyperOsRoyalBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.battery_open_settings), style = NovanexTextStyles.ButtonText)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatterySpecRow(label: String, value: String) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = NovanexTextStyles.Body, color = colors.textSecondary)
        Text(value, style = NovanexTextStyles.NumericCompact, color = colors.textPrimary)
    }
}
