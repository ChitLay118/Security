package com.example.feature.apps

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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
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

private data class AppsHubEntry(
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector,
    val route: NovanexRoute,
    val tag: String
)

@Composable
fun AppsHubScreen(
    onNavigate: (NovanexRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val entries = listOf(
        AppsHubEntry(R.string.apps_manager_title, R.string.apps_manager_desc, Icons.Rounded.Apps, NovanexRoute.AppManager, "hub_app_manager"),
        AppsHubEntry(R.string.usage_title, R.string.usage_permission_needed, Icons.Rounded.QueryStats, NovanexRoute.AppUsage, "hub_app_usage"),
        AppsHubEntry(R.string.privacy_title, R.string.privacy_subtitle, Icons.Rounded.Security, NovanexRoute.PrivacyAudit, "hub_privacy_audit")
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
                Text(
                    text = stringResource(R.string.apps_hub_title),
                    style = NovanexTextStyles.LargeDashboardHeading,
                    color = colors.textPrimary
                )
            }
            items(entries.size) { index ->
                val item = entries[index]
                StaggeredEntrance(delayIndex = index) {
                    NovanexCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(item.tag),
                        onClick = { onNavigate(item.route) },
                        elevated = index == 0
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.secondaryAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(item.icon, contentDescription = stringResource(item.titleRes), tint = colors.secondaryAccent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(stringResource(item.titleRes), style = NovanexTextStyles.CardTitle, color = colors.textPrimary)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(stringResource(item.subtitleRes), style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
