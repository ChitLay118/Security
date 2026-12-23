package com.example.feature.settings

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.datastore.UserPreferences
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.design.NovanexBlueSwitch
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexTopBar
import com.example.core.permissions.PermissionManager
import com.example.core.platform.ScheduledScanScheduler
import com.example.domain.models.AppLanguage
import com.example.domain.models.ScheduledScanFrequency
import com.example.domain.models.ThemeMode
import com.example.navigation.NovanexRoute
import com.example.ui.theme.HyperOsCyanPrimary
import com.example.ui.theme.HyperOsEmerald
import com.example.ui.theme.HyperOsRoyalBlue
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setLargeFileThreshold(mb: Int) {
        viewModelScope.launch { preferencesRepository.setLargeFileThresholdMb(mb) }
    }

    fun setIncludeThumbnails(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setIncludeThumbnails(enabled) }
    }

    fun setIncludeEmptyFolders(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setIncludeEmptyFolders(enabled) }
    }

    fun setIncludeApks(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setIncludeApks(enabled) }
    }

    fun setScheduledScanFrequency(freq: ScheduledScanFrequency) {
        viewModelScope.launch {
            preferencesRepository.setScheduledScanFrequency(freq)
            ScheduledScanScheduler.applySchedule(appContext, freq)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setStorageWarningEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStorageWarningEnabled(enabled) }
    }

    fun setScanCompleteNotifyEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setScanCompleteNotifyEnabled(enabled) }
    }

    fun setTempWarningEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTempWarningEnabled(enabled) }
    }

    fun setTempThreshold(celsius: Float) {
        viewModelScope.launch { preferencesRepository.setTempWarningThresholdC(celsius) }
    }

    fun setUsageTrackingEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUsageTrackingEnabled(enabled) }
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (NovanexRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNovanexColors.current

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                    SettingsLinkCard(
                        title = stringResource(R.string.settings_group_general),
                        subtitle = stringResource(R.string.settings_group_general_desc),
                        icon = Icons.Rounded.Settings,
                        iconTint = HyperOsCyanPrimary,
                        onClick = { onNavigate(NovanexRoute.SettingsGeneral) },
                        testTag = "settings_general_link"
                    )
                }
                item {
                    SettingsLinkCard(
                        title = stringResource(R.string.settings_group_features),
                        subtitle = stringResource(R.string.settings_group_features_desc),
                        icon = Icons.Rounded.Tune,
                        iconTint = HyperOsRoyalBlue,
                        onClick = { onNavigate(NovanexRoute.SettingsFeatures) },
                        testTag = "settings_features_link"
                    )
                }
                item {
                    SettingsLinkCard(
                        title = stringResource(R.string.settings_permissions_manage),
                        subtitle = stringResource(R.string.settings_permissions_desc),
                        icon = Icons.Rounded.Security,
                        iconTint = HyperOsEmerald,
                        onClick = { onNavigate(NovanexRoute.Permissions) },
                        testTag = "settings_permissions_link"
                    )
                }
                item {
                    SettingsLinkCard(
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_desc),
                        icon = Icons.Rounded.Info,
                        iconTint = Color(0xFF64748B),
                        onClick = { onNavigate(NovanexRoute.About) },
                        testTag = "settings_about_link"
                    )
                }
            }
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.settings_group_general),
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colors.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_theme),
                            style = NovanexTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.LIGHT,
                                onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                                label = { Text(stringResource(R.string.settings_theme_light)) },
                                modifier = Modifier.testTag("theme_light_chip")
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.DARK,
                                onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                                label = { Text(stringResource(R.string.settings_theme_dark)) },
                                modifier = Modifier.testTag("theme_dark_chip")
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.SYSTEM,
                                onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                                label = { Text(stringResource(R.string.settings_theme_system)) }
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = colors.cardBorder.copy(alpha = 0.6f)
                        )
                        Text(
                            text = stringResource(R.string.settings_language),
                            style = NovanexTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.language == AppLanguage.ENGLISH,
                                onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                                label = { Text(stringResource(R.string.settings_lang_en)) },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                            FilterChip(
                                selected = prefs.language == AppLanguage.BURMESE,
                                onClick = { viewModel.setLanguage(AppLanguage.BURMESE) },
                                label = { Text(stringResource(R.string.settings_lang_my)) },
                                modifier = Modifier.testTag("lang_my_chip")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureSettingsScreen(
    viewModel: SettingsViewModel,
    permissionManager: PermissionManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = LocalNovanexColors.current

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(
                title = stringResource(R.string.settings_group_features),
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colors.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SectionLabel(stringResource(R.string.settings_scan_prefs))
                    Spacer(modifier = Modifier.height(6.dp))
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.settings_large_threshold),
                            style = NovanexTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25, 50, 100, 250).forEach { mb ->
                                FilterChip(
                                    selected = prefs.largeFileThresholdMb == mb,
                                    onClick = { viewModel.setLargeFileThreshold(mb) },
                                    label = { Text("$mb MB") }
                                )
                            }
                        }

                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_include_thumbnails),
                            checked = prefs.includeThumbnails,
                            onCheckedChange = { viewModel.setIncludeThumbnails(it) }
                        )
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_include_empty),
                            checked = prefs.includeEmptyFolders,
                            onCheckedChange = { viewModel.setIncludeEmptyFolders(it) }
                        )
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_include_apks),
                            checked = prefs.includeApks,
                            onCheckedChange = { viewModel.setIncludeApks(it) }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = colors.cardBorder.copy(alpha = 0.6f)
                        )
                        Text(
                            text = stringResource(R.string.settings_scheduled_scan),
                            style = NovanexTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = prefs.scheduledScanFrequency == ScheduledScanFrequency.MANUAL,
                                onClick = { viewModel.setScheduledScanFrequency(ScheduledScanFrequency.MANUAL) },
                                label = { Text(stringResource(R.string.settings_freq_manual)) }
                            )
                            FilterChip(
                                selected = prefs.scheduledScanFrequency == ScheduledScanFrequency.DAILY,
                                onClick = { viewModel.setScheduledScanFrequency(ScheduledScanFrequency.DAILY) },
                                label = { Text(stringResource(R.string.settings_freq_daily)) }
                            )
                            FilterChip(
                                selected = prefs.scheduledScanFrequency == ScheduledScanFrequency.WEEKLY,
                                onClick = { viewModel.setScheduledScanFrequency(ScheduledScanFrequency.WEEKLY) },
                                label = { Text(stringResource(R.string.settings_freq_weekly)) }
                            )
                        }
                    }
                }

                item {
                    SectionLabel(stringResource(R.string.settings_notifications))
                    Spacer(modifier = Modifier.height(6.dp))
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_notify_master),
                            checked = prefs.notificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionManager.hasNotificationPermission()) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setNotificationsEnabled(wantEnable)
                                }
                            }
                        )
                        if (prefs.notificationsEnabled) {
                            SettingsSwitchRow(
                                label = stringResource(R.string.settings_notify_storage),
                                checked = prefs.storageWarningEnabled,
                                onCheckedChange = { viewModel.setStorageWarningEnabled(it) }
                            )
                            SettingsSwitchRow(
                                label = stringResource(R.string.settings_notify_scan),
                                checked = prefs.scanCompleteNotifyEnabled,
                                onCheckedChange = { viewModel.setScanCompleteNotifyEnabled(it) }
                            )
                            SettingsSwitchRow(
                                label = stringResource(R.string.settings_notify_temp),
                                checked = prefs.tempWarningEnabled,
                                onCheckedChange = { viewModel.setTempWarningEnabled(it) }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${stringResource(R.string.settings_temp_threshold)}: ${String.format("%.0f°C", prefs.tempWarningThresholdC)}",
                                style = NovanexTextStyles.SmallMetadata,
                                color = colors.textSecondary
                            )
                            Slider(
                                value = prefs.tempWarningThresholdC,
                                onValueChange = { viewModel.setTempThreshold(it) },
                                valueRange = 38f..48f,
                                steps = 9,
                                colors = SliderDefaults.colors(
                                    thumbColor = HyperOsRoyalBlue,
                                    activeTrackColor = HyperOsRoyalBlue
                                )
                            )
                        }
                    }
                }

                item {
                    SectionLabel(stringResource(R.string.settings_group_privacy))
                    Spacer(modifier = Modifier.height(6.dp))
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            label = stringResource(R.string.settings_usage_opt_in),
                            checked = prefs.usageTrackingEnabled,
                            onCheckedChange = { viewModel.setUsageTrackingEnabled(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    val colors = LocalNovanexColors.current
    Text(
        text = title,
        style = NovanexTextStyles.SmallMetadata,
        color = colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalNovanexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = NovanexTextStyles.Body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        NovanexBlueSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsLinkCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalNovanexColors.current
    NovanexCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = iconTint)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = NovanexTextStyles.CardTitle,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = NovanexTextStyles.SmallMetadata,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary
            )
        }
    }
}
