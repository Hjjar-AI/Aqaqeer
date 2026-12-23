package com.aqaqeer.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Connectivity observation for the whole ViewModel: the validated-network flag, the API-24+
 * default callback and the API-23 legacy receiver, plus the "has any network" check commands use.
 */
internal class ConnectivityMonitor(private val context: Context, private val scope: CoroutineScope,
    private val onChange: suspend (Boolean) -> Unit) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val state = MutableStateFlow(defaultNetworkValidated())
    val onlineFlow: StateFlow<Boolean> = state.asStateFlow()
    val online: Boolean get() = state.value

    fun hasActiveNetwork(): Boolean = connectivity.activeNetwork != null

    private fun defaultNetworkValidated(): Boolean = connectivity.activeNetwork?.let {
        connectivity.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } == true

    private val networkObserver = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (Build.VERSION.SDK_INT < 24) reconcileConnectivity()
        }
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            if (Build.VERSION.SDK_INT < 24) reconcileConnectivity()
            else scope.launch { updateConnectivity(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) }
        }
        override fun onLost(network: Network) { reconcileConnectivity() }
    }
    private val legacyNetworkReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { reconcileConnectivity() }
    }

    private fun reconcileConnectivity() {
        scope.launch { updateConnectivity(defaultNetworkValidated()) }
    }

    private suspend fun updateConnectivity(available: Boolean) {
        if (available == state.value) return
        state.value = available
        onChange(available)
    }

    /** API 23 has no capability callback, so foreground re-entry re-reads the default route. */
    fun recheckLegacy() { state.value = defaultNetworkValidated() }

    @Suppress("DEPRECATION") // API 23 delivers default route changes through this protected system broadcast.
    fun observe() {
        if (Build.VERSION.SDK_INT >= 24) {
            connectivity.registerDefaultNetworkCallback(networkObserver)
            return
        }
        ContextCompat.registerReceiver(context, legacyNetworkReceiver, IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
            ContextCompat.RECEIVER_EXPORTED)
        try {
            connectivity.registerNetworkCallback(NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build(), networkObserver)
        } catch (error: RuntimeException) {
            context.unregisterReceiver(legacyNetworkReceiver)
            throw error
        }
    }

    fun close() {
        if (Build.VERSION.SDK_INT < 24) context.unregisterReceiver(legacyNetworkReceiver)
        connectivity.unregisterNetworkCallback(networkObserver)
    }
}
