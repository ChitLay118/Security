package com.example.feature.tools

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PermDeviceInformation
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.NovanexCard
import com.example.core.design.StaggeredEntrance
import com.example.navigation.NovanexRoute
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles

private data class ToolEntry(
    val titleRes: Int,
    val icon: ImageVector,
    val route: NovanexRoute,
    val tag: String
)

@Composable
fun ToolsHubScreen(
    onNavigate: (NovanexRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val tools = listOf(
        ToolEntry(R.string.storage_title, Icons.Rounded.PieChart, NovanexRoute.StorageAnalyzer, "tools_storage"),
        ToolEntry(R.string.ram_title, Icons.Rounded.Memory, NovanexRoute.RamMonitor, "tools_ram"),
        ToolEntry(R.string.battery_title, Icons.Rounded.BatteryChargingFull, NovanexRoute.BatteryAssistant, "tools_battery"),
        ToolEntry(R.string.cooler_title, Icons.Rounded.Thermostat, NovanexRoute.PhoneCooler, "tools_cooler"),
        ToolEntry(R.string.network_title, Icons.Rounded.Wifi, NovanexRoute.NetworkTools, "tools_network"),
        ToolEntry(R.string.device_title, Icons.Rounded.PermDeviceInformation, NovanexRoute.DeviceInfo, "tools_device_info"),
        ToolEntry(R.string.files_title, Icons.Rounded.Folder, NovanexRoute.FileManager, "tools_files")
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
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
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = stringResource(R.string.tools_hub_title),
                        style = NovanexTextStyles.LargeDashboardHeading,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.tools_hub_subtitle),
                        style = NovanexTextStyles.Body,
                        color = colors.textSecondary
                    )
                }
            }
            items(tools.size) { idx ->
                val tool = tools[idx]
                StaggeredEntrance(delayIndex = idx) {
                    NovanexCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(tool.tag),
                        onClick = { onNavigate(tool.route) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tool.icon, contentDescription = stringResource(tool.titleRes), tint = colors.accent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = stringResource(tool.titleRes),
                                    style = NovanexTextStyles.CardTitle,
                                    color = colors.textPrimary
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
