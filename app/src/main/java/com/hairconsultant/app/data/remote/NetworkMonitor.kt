package com.hairconsultant.app.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

/**
 * Whether the phone has a network that can reach the internet, for the offline bar.
 *
 * Only the INTERNET capability is checked, not VALIDATED: networks that block Google's
 * connectivity check (some VPNs and office Wi-Fi) would otherwise look offline while the app works.
 * If the system can't be asked, the phone counts as online, so a fault never shows a false alarm.
 */
class NetworkMonitor(context: Context) {

    private val connectivity: ConnectivityManager? = context.getSystemService(ConnectivityManager::class.java)

    /** The answer now, then every change, until collection stops. */
    val isOnline: Flow<Boolean> = callbackFlow {
        val manager = connectivity
        if (manager == null) {
            trySend(true)
            awaitClose()
            return@callbackFlow
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }
        trySend(isOnlineNow())
        val registered = runCatching { manager.registerDefaultNetworkCallback(callback) }.isSuccess
        if (!registered) trySend(true)
        awaitClose { if (registered) runCatching { manager.unregisterNetworkCallback(callback) } }
    }.distinctUntilChanged()

    private fun isOnlineNow(): Boolean = runCatching {
        val manager = connectivity ?: return true
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
}

/**
 * Turns online/offline into "show the offline bar": hidden at once when the connection is back,
 * shown only once it has been gone for [grace], so the hand-over between Wi-Fi and mobile data
 * (a moment with no network at all) doesn't flash it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<Boolean>.offlineAfter(grace: Duration): Flow<Boolean> =
    transformLatest { online ->
        if (online) {
            emit(false)
        } else {
            delay(grace)
            emit(true)
        }
    }.distinctUntilChanged()
