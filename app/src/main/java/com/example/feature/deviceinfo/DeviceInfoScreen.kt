package com.example.feature.deviceinfo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.DeviceSpecs
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DeviceInfoUiState(
    val specs: DeviceSpecs? = null,
    val totalRamBytes: Long = 0L,
    val totalStorageBytes: Long = 0L
)

class DeviceInfoViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DeviceInfoUiState())
    val state: StateFlow<DeviceInfoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val specs = repository.getDeviceSpecs()
            val ram = repository.getRamOverview()
            val (totalStorage, _, _) = repository.getInternalStorageBytes()
            _state.value = DeviceInfoUiState(specs, ram.totalBytes, totalStorage)
        }
    }
}

@Composable
fun DeviceInfoScreen(
    viewModel: DeviceInfoViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(title = stringResource(R.string.device_title), onBack = onBack)
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val specs = state.specs
            if (specs == null) {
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
                            Text(stringResource(R.string.device_section_hardware), style = NovanexTextStyles.SectionHeading, color = colors.accent)
                            SpecRow("Manufacturer", specs.manufacturer)
                            SpecRow("Brand", specs.brand)
                            SpecRow("Model", specs.model)
                            SpecRow("Device / Board", "${specs.device} / ${specs.board}")
                            SpecRow("Hardware", specs.hardware)
                            SpecRow("Android Version", "${specs.androidVersion} (API ${specs.sdkInt})")
                            SpecRow("Security Patch", specs.securityPatch)
                            SpecRow("Build", specs.buildId)
                        }
                    }

                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.device_section_cpu_mem), style = NovanexTextStyles.SectionHeading, color = colors.secondaryAccent)
                            SpecRow("CPU ABIs", specs.cpuAbis.joinToString(", "))
                            SpecRow("CPU Cores", "${specs.cpuCores}")
                            specs.processorName?.let { SpecRow("Processor", it) }
                            SpecRow("Total RAM", Formatters.formatBytes(state.totalRamBytes))
                            SpecRow("Internal Storage", Formatters.formatBytes(state.totalStorageBytes))
                        }
                    }

                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.device_section_display), style = NovanexTextStyles.SectionHeading, color = colors.accent)
                            SpecRow("Resolution", "${specs.screenWidthPx} × ${specs.screenHeightPx} px")
                            SpecRow("Density", "${specs.densityDpi} dpi")
                            SpecRow("Refresh Rate", String.format("%.0f Hz", specs.refreshRateHz))
                        }
                    }

                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.device_section_features), style = NovanexTextStyles.SectionHeading, color = colors.secondaryAccent)
                            specs.supportedFeatures.forEach { (feature, supported) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(feature, style = NovanexTextStyles.Body, color = colors.textPrimary)
                                    StatusBadge(
                                        text = if (supported) "Supported" else "Unavailable",
                                        color = if (supported) colors.accent else colors.textSecondary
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
private fun SpecRow(label: String, value: String) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = NovanexTextStyles.Body, color = colors.textSecondary)
        Text(value, style = NovanexTextStyles.NumericCompact, color = colors.textPrimary)
    }
}
