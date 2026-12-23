package com.example.core.platform

import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import com.example.core.permissions.PermissionManager
import com.example.domain.models.NetworkOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NetworkMonitorDataSource(
    private val context: Context,
    private val permissionManager: PermissionManager
) {
    @Suppress("DEPRECATION")
    suspend fun getNetworkOverview(): NetworkOverview = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val isConnected = caps != null &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false

        val transportLabel = when {
            caps == null -> "Offline"
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data"
            isEthernet -> "Ethernet"
            else -> "Connected"
        }

        val ips = linkProps?.linkAddresses?.mapNotNull { it.address?.hostAddress } ?: emptyList()
        val dns = linkProps?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifiInfo = if (isWifi) runCatching { wifiManager?.connectionInfo }.getOrNull() else null
        val ssid = wifiInfo?.ssid?.takeIf { it != WifiManager.UNKNOWN_SSID && it != "<unknown ssid>" }
            ?.removePrefix("\"")?.removeSuffix("\"")

        var wifiBytes30d: Long? = null
        var mobileBytes30d: Long? = null
        if (permissionManager.hasUsageAccess()) {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            if (nsm != null) {
                val endMs = System.currentTimeMillis()
                val startMs = endMs - 30L * 24L * 60L * 60L * 1000L
                wifiBytes30d = runCatching {
                    val bucket = nsm.querySummaryForDevice(ConnectivityManager.TYPE_WIFI, null, startMs, endMs)
                    bucket.rxBytes + bucket.txBytes
                }.getOrNull()
                mobileBytes30d = runCatching {
                    val bucket = nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, startMs, endMs)
                    bucket.rxBytes + bucket.txBytes
                }.getOrNull()
            }
        }

        NetworkOverview(
            isConnected = isConnected || caps != null,
            transportLabel = transportLabel,
            isWifi = isWifi,
            isCellular = isCellular,
            isVpnActive = isVpn,
            isMetered = isMetered,
            linkDownstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
            linkUpstreamKbps = caps?.linkUpstreamBandwidthKbps ?: 0,
            wifiSsid = ssid,
            wifiRssiDbm = wifiInfo?.rssi?.takeIf { it != -127 },
            wifiLinkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            wifiFrequencyMhz = wifiInfo?.frequency?.takeIf { it > 0 },
            localIpAddresses = ips,
            dnsServers = dns,
            wifiDataBytes30d = wifiBytes30d,
            mobileDataBytes30d = mobileBytes30d
        )
    }
}
