package com.cosninja.darts.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.cosninja.darts.model.DiscoveredHost
import com.cosninja.darts.model.GameRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Manages Android NSD service registration (TV Host) and discovery/resolution (Phone Controller)
 * for service type `_cosninja._tcp.`.
 */
class NsdHelper(context: Context) {

    private val appContext = context.applicationContext
    private val nsdManager: NsdManager? =
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager: WifiManager? =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val callbackExecutor = Executors.newSingleThreadExecutor()
    private val activeInfoCallbacks = ConcurrentHashMap<String, Any>()

    private val _registeredServiceName = MutableStateFlow<String?>(null)
    val registeredServiceName: StateFlow<String?> = _registeredServiceName.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredHost>> = _discoveredHosts.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    fun registerHost(serviceName: String, port: Int) {
        unregisterHost()
        val manager = nsdManager ?: return
        acquireMulticastLock()

        val serviceInfo = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = GameRules.NSD_SERVICE_TYPE
            this.port = port
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                _registeredServiceName.value = info.serviceName
                Log.i(TAG, "NSD registered: ${info.serviceName} (${GameRules.NSD_SERVICE_TYPE}) port=$port")
            }

            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD registration failed: code=$errorCode")
                _registeredServiceName.value = null
            }

            override fun onServiceUnregistered(info: NsdServiceInfo) {
                _registeredServiceName.value = null
            }

            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD unregistration failed: code=$errorCode")
            }
        }

        registrationListener = listener
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            Log.e(TAG, "Failed to start NSD registration", it)
        }
    }

    fun unregisterHost() {
        val manager = nsdManager
        val listener = registrationListener
        registrationListener = null
        _registeredServiceName.value = null
        if (manager != null && listener != null) {
            runCatching { manager.unregisterService(listener) }
        }
        releaseMulticastLock()
    }

    fun startDiscovery() {
        stopDiscovery()
        val manager = nsdManager ?: return
        acquireMulticastLock()
        _discoveredHosts.value = emptyList()

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _isDiscovering.value = true
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_cosninja", ignoreCase = true)) return
                resolveServiceCompat(manager, serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val lostName = serviceInfo.serviceName
                unregisterInfoCallback(manager, lostName)
                _discoveredHosts.update { list ->
                    list.filterNot { it.serviceName == lostName }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _isDiscovering.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "NSD start discovery failed: $errorCode")
                _isDiscovering.value = false
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _isDiscovering.value = false
            }
        }

        discoveryListener = listener
        runCatching {
            manager.discoverServices(GameRules.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            Log.e(TAG, "Failed to discover NSD services", it)
            _isDiscovering.value = false
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager
        val listener = discoveryListener
        discoveryListener = null
        _isDiscovering.value = false
        if (manager != null) {
            clearAllInfoCallbacks(manager)
            if (listener != null) {
                runCatching { manager.stopServiceDiscovery(listener) }
            }
        }
        releaseMulticastLock()
    }

    private fun resolveServiceCompat(manager: NsdManager, serviceInfo: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val key = serviceInfo.serviceName
            unregisterInfoCallback(manager, key)
            val callback = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                    Log.w(TAG, "ServiceInfoCallback registration failed: $errorCode")
                }

                override fun onServiceUpdated(updatedInfo: NsdServiceInfo) {
                    val address = updatedInfo.hostAddresses
                        .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                        ?: updatedInfo.hostAddresses.firstOrNull()
                    val ip = address?.hostAddress ?: return
                    if (updatedInfo.port <= 0) return
                    upsertHost(
                        DiscoveredHost(
                            serviceName = updatedInfo.serviceName,
                            hostAddress = ip,
                            port = updatedInfo.port
                        )
                    )
                }

                override fun onServiceLost() {
                    _discoveredHosts.update { list -> list.filterNot { it.serviceName == key } }
                }

                override fun onServiceInfoCallbackUnregistered() = Unit
            }
            activeInfoCallbacks[key] = callback
            runCatching {
                manager.registerServiceInfoCallback(serviceInfo, callbackExecutor, callback)
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                manager.resolveService(
                    serviceInfo,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            Log.w(TAG, "NSD resolve failed: $errorCode")
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val ip = info.host?.hostAddress ?: return
                            if (info.port <= 0) return
                            upsertHost(
                                DiscoveredHost(
                                    serviceName = info.serviceName,
                                    hostAddress = ip,
                                    port = info.port
                                )
                            )
                        }
                    }
                )
            }
        }
    }

    private fun upsertHost(host: DiscoveredHost) {
        _discoveredHosts.update { current ->
            val filtered = current.filterNot {
                it.serviceName == host.serviceName || it.key == host.key
            }
            filtered + host
        }
    }

    private fun unregisterInfoCallback(manager: NsdManager, key: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val existing = activeInfoCallbacks.remove(key) as? NsdManager.ServiceInfoCallback
            if (existing != null) {
                runCatching { manager.unregisterServiceInfoCallback(existing) }
            }
        }
    }

    private fun clearAllInfoCallbacks(manager: NsdManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activeInfoCallbacks.values.forEach { cb ->
                val callback = cb as? NsdManager.ServiceInfoCallback
                if (callback != null) {
                    runCatching { manager.unregisterServiceInfoCallback(callback) }
                }
            }
            activeInfoCallbacks.clear()
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("cosninja_nsd_lock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    companion object {
        private const val TAG = "CosNinjaNsd"
    }
}
