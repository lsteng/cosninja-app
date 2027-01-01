package com.cosninja.darts.network

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtils {

    /**
     * Returns true when running on Android TV / Leanback hardware.
     */
    fun isAndroidTv(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        val noTouchscreen = !context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        return isTvMode || hasLeanback || noTouchscreen
    }

    /**
     * Finds the best local non-loopback IPv4 address for LAN display & manual IP fallback.
     */
    fun getLocalIpv4Address(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = interfaces
                .filter { it.isUp && !it.isLoopback && !it.isVirtual }
                .flatMap { iface ->
                    iface.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
                        .map { iface.name to (it.hostAddress ?: "") }
                }
                .filter { it.second.isNotBlank() }

            val preferred = candidates.firstOrNull { (name, _) ->
                name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("en")
            } ?: candidates.firstOrNull()

            preferred?.second ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }
}
