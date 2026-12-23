package com.example.feature.cleaner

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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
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

private data class CleanerModuleEntry(
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val route: NovanexRoute,
    val tag: String
)

@Composable
fun CleanerHubScreen(
    onNavigate: (NovanexRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current
    val modules = listOf(
        CleanerModuleEntry(R.string.cleaner_junk_title, R.string.cleaner_junk_desc, Icons.Rounded.CleaningServices, NovanexRoute.JunkCleaner, "hub_junk"),
        CleanerModuleEntry(R.string.tool_duplicates, R.string.cleaner_dup_desc, Icons.Rounded.ContentCopy, NovanexRoute.DuplicateFinder, "hub_duplicates"),
        CleanerModuleEntry(R.string.tool_large_files, R.string.cleaner_large_desc, Icons.Rounded.FolderSpecial, NovanexRoute.LargeFileFinder, "hub_large_files"),
        CleanerModuleEntry(R.string.tool_photos, R.string.cleaner_photo_desc, Icons.Rounded.PhotoLibrary, NovanexRoute.PhotoCleaner, "hub_photos"),
        CleanerModuleEntry(R.string.tool_videos, R.string.cleaner_video_desc, Icons.Rounded.VideoLibrary, NovanexRoute.VideoCleaner, "hub_videos"),
        CleanerModuleEntry(R.string.tool_messenger, R.string.cleaner_messenger_desc, Icons.Rounded.Chat, NovanexRoute.MessengerCleaner, "hub_messenger")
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
                        text = stringResource(R.string.cleaner_hub_title),
                        style = NovanexTextStyles.LargeDashboardHeading,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.cleaner_hub_subtitle),
                        style = NovanexTextStyles.Body,
                        color = colors.textSecondary
                    )
                }
            }

            items(modules.size) { index ->
                val mod = modules[index]
                StaggeredEntrance(delayIndex = index) {
                    NovanexCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(mod.tag),
                        onClick = { onNavigate(mod.route) },
                        elevated = index == 0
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
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = mod.icon,
                                        contentDescription = stringResource(mod.titleRes),
                                        tint = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(mod.titleRes),
                                        style = NovanexTextStyles.CardTitle,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(mod.descRes),
                                        style = NovanexTextStyles.SmallMetadata,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
