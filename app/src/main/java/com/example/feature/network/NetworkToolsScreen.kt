package com.example.feature.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.Formatters
import com.example.core.common.SystemIntents
import com.example.core.design.HonestLimitationBanner
import com.example.core.design.LoadingStateView
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.design.StatusBadge
import com.example.data.repositories.DeviceCareRepository
import com.example.domain.models.NetworkOverview
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NetworkToolsViewModel(
    private val repository: DeviceCareRepository
) : ViewModel() {
    private val _state = MutableStateFlow<NetworkOverview?>(null)
    val state: StateFlow<NetworkOverview?> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = repository.getNetworkOverview()
        }
    }
}

@Composable
fun NetworkToolsScreen(
    viewModel: NetworkToolsViewModel,
    onBack: () -> Unit
) {
    val net by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current
    val context = LocalContext.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.network_title),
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
            if (net == null) {
                LoadingStateView()
            } else {
                val info = net!!
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NovanexCard(elevated = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(stringResource(R.string.network_status), style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                                    Text(
                                        text = info.transportLabel,
                                        style = NovanexTextStyles.LargeDashboardHeading,
                                        color = if (info.isConnected) colors.accent else colors.error
                                    )
                                }
                                StatusBadge(
                                    text = if (info.isMetered) "Metered" else "Unmetered",
                                    color = if (info.isMetered) colors.warning else colors.secondaryAccent
                                )
                            }
                            if (info.linkDownstreamKbps > 0) {
                                Text(
                                    text = "Link Capability: ↓ ${info.linkDownstreamKbps / 1000} Mbps  ↑ ${info.linkUpstreamKbps / 1000} Mbps",
                                    style = NovanexTextStyles.NumericCompact,
                                    color = colors.textSecondary
                                )
                            }
                            if (info.isVpnActive) {
                                Text("VPN Transport Active", style = NovanexTextStyles.SmallMetadata, color = colors.secondaryAccent)
                            }
                        }
                    }

                    if (info.isWifi) {
                        item {
                            NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.network_wifi_info), style = NovanexTextStyles.SectionHeading, color = colors.textPrimary)
                                NetRow("SSID", info.wifiSsid ?: "Restricted by OS location policy")
                                NetRow("Signal (RSSI)", info.wifiRssiDbm?.let { "$it dBm" } ?: "—")
                                NetRow("Link Speed", info.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "—")
                                NetRow("Frequency", info.wifiFrequencyMhz?.let { "$it MHz" } ?: "—")
                            }
                        }
                    }

                    item {
                        NovanexCard(modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.network_ip_info), style = NovanexTextStyles.SectionHeading, color = colors.textPrimary)
                            NetRow("Local IP", info.localIpAddresses.joinToString(", ").ifBlank { "—" })
                            NetRow("DNS", info.dnsServers.joinToString(", ").ifBlank { "—" })
                        }
                    }

                    if (info.wifiDataBytes30d != null || info.mobileDataBytes30d != null) {
                        item {
                            NovanexCard(modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.network_data_usage), style = NovanexTextStyles.SectionHeading, color = colors.textPrimary)
                                info.wifiDataBytes30d?.let { NetRow("Wi-Fi", Formatters.formatBytes(it)) }
                                info.mobileDataBytes30d?.let { NetRow("Mobile Data", Formatters.formatBytes(it)) }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { SystemIntents.openWifiSettings(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Wifi, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.network_wifi_settings), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { SystemIntents.openMobileNetworkSettings(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.network_mobile_settings), maxLines = 1)
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { SystemIntents.openWirelessSettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.SettingsEthernet, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.network_all_settings))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetRow(label: String, value: String) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = NovanexTextStyles.Body, color = colors.textSecondary)
        Text(value, style = NovanexTextStyles.NumericCompact, color = colors.textPrimary)
    }
}
