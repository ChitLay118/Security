package com.example.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.design.NovanexEmeraldSplashOverlay
import com.example.di.AppContainer
import com.example.di.NovanexViewModelFactory
import com.example.feature.apps.AppManagerScreen
import com.example.feature.apps.AppManagerViewModel
import com.example.feature.apps.AppsHubScreen
import com.example.feature.battery.BatteryAssistantScreen
import com.example.feature.battery.BatteryAssistantViewModel
import com.example.feature.cleaner.CleanerHubScreen
import com.example.feature.cleaner.JunkCleanerScreen
import com.example.feature.cleaner.JunkCleanerViewModel
import com.example.feature.cooler.PhoneCoolerScreen
import com.example.feature.cooler.PhoneCoolerViewModel
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.dashboard.DashboardViewModel
import com.example.feature.deviceinfo.DeviceInfoScreen
import com.example.feature.deviceinfo.DeviceInfoViewModel
import com.example.feature.duplicate.DuplicateFinderScreen
import com.example.feature.duplicate.DuplicateFinderViewModel
import com.example.feature.files.FileManagerScreen
import com.example.feature.files.FileManagerViewModel
import com.example.feature.largefiles.LargeFileFinderScreen
import com.example.feature.largefiles.LargeFileFinderViewModel
import com.example.feature.messenger.MessengerCleanerScreen
import com.example.feature.messenger.MessengerCleanerViewModel
import com.example.feature.network.NetworkToolsScreen
import com.example.feature.network.NetworkToolsViewModel
import com.example.feature.photos.PhotoCleanerScreen
import com.example.feature.photos.PhotoCleanerViewModel
import com.example.feature.privacy.PrivacyAuditScreen
import com.example.feature.privacy.PrivacyAuditViewModel
import com.example.feature.ram.RamMonitorScreen
import com.example.feature.ram.RamMonitorViewModel
import com.example.feature.scan.SmartScanScreen
import com.example.feature.settings.AboutScreen
import com.example.feature.settings.FeatureSettingsScreen
import com.example.feature.settings.GeneralSettingsScreen
import com.example.feature.settings.PermissionsScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.feature.storage.StorageAnalyzerScreen
import com.example.feature.storage.StorageAnalyzerViewModel
import com.example.feature.tools.ToolsHubScreen
import com.example.feature.usage.AppUsageScreen
import com.example.feature.usage.AppUsageViewModel
import com.example.feature.videos.VideoCleanerScreen
import com.example.feature.videos.VideoCleanerViewModel
import com.example.ui.theme.LocalNovanexColors

@Composable
fun NovanexAppShell(container: AppContainer) {
    val navController = rememberNavController()
    val colors = LocalNovanexColors.current
    val appContext = LocalContext.current.applicationContext

    val navigateToRoute: (NovanexRoute) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = NovanexRoute.Home,
                    enterTransition = {
                        slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it } +
                            fadeIn(tween(240, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 5 } +
                            fadeOut(tween(260, easing = FastOutSlowInEasing), targetAlpha = 0.92f)
                    },
                    popEnterTransition = {
                        slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 5 } +
                            fadeIn(tween(260, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it } +
                            fadeOut(tween(220, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    composable<NovanexRoute.Home> {
                        val vm: DashboardViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                DashboardViewModel(container.repository, container.smartScanEngine)
                            }
                        )
                        DashboardScreen(viewModel = vm, onNavigate = navigateToRoute)
                    }
                    composable<NovanexRoute.Cleaner> {
                        CleanerHubScreen(onNavigate = navigateToRoute)
                    }
                    composable<NovanexRoute.Apps> {
                        AppsHubScreen(onNavigate = navigateToRoute)
                    }
                    composable<NovanexRoute.Tools> {
                        ToolsHubScreen(onNavigate = navigateToRoute)
                    }
                    composable<NovanexRoute.Settings> {
                        SettingsScreen(
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.SettingsGeneral> {
                        val vm: SettingsViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                SettingsViewModel(appContext, container.preferencesRepository)
                            }
                        )
                        GeneralSettingsScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.SettingsFeatures> {
                        val vm: SettingsViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                SettingsViewModel(appContext, container.preferencesRepository)
                            }
                        )
                        FeatureSettingsScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.SmartScan> {
                        SmartScanScreen(
                            scanEngine = container.smartScanEngine,
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.JunkCleaner> {
                        val vm: JunkCleanerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                JunkCleanerViewModel(container.repository, container.preferencesRepository, container.permissionManager)
                            }
                        )
                        JunkCleanerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.StorageAnalyzer> {
                        val vm: StorageAnalyzerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                StorageAnalyzerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        StorageAnalyzerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.DuplicateFinder> {
                        val vm: DuplicateFinderViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                DuplicateFinderViewModel(container.repository, container.permissionManager)
                            }
                        )
                        DuplicateFinderScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.LargeFileFinder> {
                        val vm: LargeFileFinderViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                LargeFileFinderViewModel(container.repository, container.preferencesRepository, container.permissionManager)
                            }
                        )
                        LargeFileFinderScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.PhotoCleaner> {
                        val vm: PhotoCleanerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                PhotoCleanerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        PhotoCleanerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.VideoCleaner> {
                        val vm: VideoCleanerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                VideoCleanerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        VideoCleanerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.MessengerCleaner> {
                        val vm: MessengerCleanerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                MessengerCleanerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        MessengerCleanerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.AppManager> {
                        val vm: AppManagerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                AppManagerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        AppManagerScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.AppUsage> {
                        val vm: AppUsageViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                AppUsageViewModel(container.repository, container.preferencesRepository, container.permissionManager)
                            }
                        )
                        AppUsageScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.PrivacyAudit> {
                        val vm: PrivacyAuditViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                PrivacyAuditViewModel(container.repository)
                            }
                        )
                        PrivacyAuditScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.RamMonitor> {
                        val vm: RamMonitorViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                RamMonitorViewModel(container.repository)
                            }
                        )
                        RamMonitorScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() },
                            onNavigate = navigateToRoute
                        )
                    }
                    composable<NovanexRoute.BatteryAssistant> {
                        val vm: BatteryAssistantViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                BatteryAssistantViewModel(container.repository, container.preferencesRepository)
                            }
                        )
                        BatteryAssistantScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.PhoneCooler> {
                        val vm: PhoneCoolerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                PhoneCoolerViewModel(container.repository)
                            }
                        )
                        PhoneCoolerScreen(
                            viewModel = vm,
                            onOpenApps = { navigateToRoute(NovanexRoute.AppManager) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.NetworkTools> {
                        val vm: NetworkToolsViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                NetworkToolsViewModel(container.repository)
                            }
                        )
                        NetworkToolsScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.DeviceInfo> {
                        val vm: DeviceInfoViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                DeviceInfoViewModel(container.repository)
                            }
                        )
                        DeviceInfoScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.FileManager> {
                        val vm: FileManagerViewModel = viewModel(
                            factory = NovanexViewModelFactory {
                                FileManagerViewModel(container.repository, container.permissionManager)
                            }
                        )
                        FileManagerScreen(
                            viewModel = vm,
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.Permissions> {
                        PermissionsScreen(
                            permissionManager = container.permissionManager,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<NovanexRoute.About> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }

        // Full-bleed Emerald Splash Reveal (#45AE81)
        NovanexEmeraldSplashOverlay(appName = stringResource(R.string.app_name))
    }
}
