package com.example.navigation

import kotlinx.serialization.Serializable

sealed interface NovanexRoute {
    // 5 Main Bottom/Rail Destinations
    @Serializable data object Home : NovanexRoute
    @Serializable data object Cleaner : NovanexRoute
    @Serializable data object Apps : NovanexRoute
    @Serializable data object Tools : NovanexRoute
    @Serializable data object Settings : NovanexRoute

    // Feature Sub-Destinations
    @Serializable data object SmartScan : NovanexRoute
    @Serializable data object JunkCleaner : NovanexRoute
    @Serializable data object StorageAnalyzer : NovanexRoute
    @Serializable data object DuplicateFinder : NovanexRoute
    @Serializable data object LargeFileFinder : NovanexRoute
    @Serializable data object PhotoCleaner : NovanexRoute
    @Serializable data object VideoCleaner : NovanexRoute
    @Serializable data object MessengerCleaner : NovanexRoute
    @Serializable data object AppManager : NovanexRoute
    @Serializable data object AppUsage : NovanexRoute
    @Serializable data object PrivacyAudit : NovanexRoute
    @Serializable data object RamMonitor : NovanexRoute
    @Serializable data object BatteryAssistant : NovanexRoute
    @Serializable data object PhoneCooler : NovanexRoute
    @Serializable data object NetworkTools : NovanexRoute
    @Serializable data object DeviceInfo : NovanexRoute
    @Serializable data object FileManager : NovanexRoute
    @Serializable data object SettingsGeneral : NovanexRoute
    @Serializable data object SettingsFeatures : NovanexRoute
    @Serializable data object Permissions : NovanexRoute
    @Serializable data object About : NovanexRoute
}
