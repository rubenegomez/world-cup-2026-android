package com.example.worldcup2026.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress

object AdBlockerDetector {

    private val AD_TEST_HOSTS = listOf(
        "auction.unityads.unity3d.com",
        "www.highrevenueformat.com"
    )
    private const val CONTROL_HOST = "ellocodelpedal.duckdns.org"

    private val SINKHOLE_IPS = setOf(
        "0.0.0.0",
        "127.0.0.1",
        "::",
        "::1",
        "0:0:0:0:0:0:0:0",
        "0:0:0:0:0:0:0:1"
    )

    internal fun isSinkholeIp(ip: String?): Boolean {
        val normalized = ip?.trim()?.lowercase() ?: return false
        return normalized in SINKHOLE_IPS
    }

    internal fun evaluateProbe(
        adResolvedIps: List<String?>,
        controlResolvedIp: String?,
        hasValidatedInternet: Boolean
    ): Boolean {
        if (!hasValidatedInternet) return false
        if (adResolvedIps.any { isSinkholeIp(it) }) return true
        val anyAdFailed = adResolvedIps.any { it == null }
        if (anyAdFailed) {
            return controlResolvedIp != null && !isSinkholeIp(controlResolvedIp)
        }
        return false
    }

    /**
     * Revisa si hay un bloqueador de publicidad activo (AdBlock DNS, Pi-hole, AdGuard DNS).
     * Exige red validada, evita falsos positivos IPv6 (::ffff:...) y contrasta fallos DNS
     * con un host de control para no bloquear en portales cautivos o cortes momentáneos.
     */
    suspend fun isAdBlockerActive(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!isInternetAvailable(context)) return@withContext false

            val resolvedIps = AD_TEST_HOSTS.map { host -> resolveHostIp(host) }
            val controlIp = if (resolvedIps.any { it == null }) resolveHostIp(CONTROL_HOST) else null

            evaluateProbe(
                adResolvedIps = resolvedIps,
                controlResolvedIp = controlIp,
                hasValidatedInternet = true
            )
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveHostIp(host: String): String? {
        return try {
            InetAddress.getByName(host).hostAddress
        } catch (_: Exception) {
            null
        }
    }

    private fun isInternetAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }
}
