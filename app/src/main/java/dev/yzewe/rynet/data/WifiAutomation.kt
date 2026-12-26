package dev.yzewe.rynet.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.core.content.ContextCompat
import dev.yzewe.rynet.tr

enum class WifiPauseMode(val key: String, private val ruTitle: String, private val enTitle: String) {
    Trusted("trusted", "Выбранные Wi-Fi", "Selected Wi-Fi"),
    AnyWifi("any", "Любой Wi-Fi", "Any Wi-Fi");

    val title: String get() = tr(ruTitle, enTitle)

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key }
    }
}

object WifiAutomation {
    sealed interface NetworkSnapshot {
        data class Wifi(val ssid: String?) : NetworkSnapshot
        data class Other(val transport: String) : NetworkSnapshot
        data object Offline : NetworkSnapshot
    }

    sealed interface TrustEvaluation {
        data class Trusted(val ssid: String?) : TrustEvaluation
        data class Untrusted(val reason: String) : TrustEvaluation
        data object UnknownWifi : TrustEvaluation
        data object Offline : TrustEvaluation
    }

    sealed interface Action {
        data object None : Action
        data class Pause(val ssid: String?) : Action
        data class UpdatePausedSsid(val ssid: String?) : Action
        data class Resume(val reason: String) : Action
        data object ClearPaused : Action
        data object ClearOverride : Action
    }

    data class PermissionStatus(
        val fineLocation: Boolean,
        val backgroundLocation: Boolean,
        val locationEnabled: Boolean,
    ) {
        val canReadInForeground: Boolean get() = fineLocation && locationEnabled
        val canReadInBackground: Boolean get() = fineLocation && backgroundLocation && locationEnabled
    }

    fun normalizeSsid(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val unquoted = if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
            trimmed.substring(1, trimmed.length - 1).trim()
        } else {
            trimmed
        }
        if (unquoted.isEmpty()) return null
        if (unquoted.equals("<unknown ssid>", ignoreCase = true)) return null
        if (unquoted.equals("0x", ignoreCase = true)) return null
        return unquoted
    }

    fun normalizeList(list: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        val out = mutableListOf<String>()
        for (item in list) {
            val clean = normalizeSsid(item) ?: continue
            if (seen.add(clean.lowercase())) out += clean
        }
        return out
    }

    fun isTrustedSsid(ssid: String?, trusted: List<String>): Boolean {
        val norm = normalizeSsid(ssid) ?: return false
        return trusted.any { normalizeSsid(it)?.equals(norm, ignoreCase = true) == true }
    }

    fun trustKey(ssid: String?): String = normalizeSsid(ssid)?.lowercase() ?: "*"

    fun overrideKey(settings: Settings, evaluation: TrustEvaluation.Trusted): String = if (settings.wifiMode == WifiPauseMode.AnyWifi) "*" else trustKey(evaluation.ssid)

    fun evaluate(settings: Settings, snapshot: NetworkSnapshot): TrustEvaluation {
        if (!settings.wifiPause) return TrustEvaluation.Untrusted("disabled")
        return when (snapshot) {
            NetworkSnapshot.Offline -> TrustEvaluation.Offline
            is NetworkSnapshot.Other -> TrustEvaluation.Untrusted(snapshot.transport)
            is NetworkSnapshot.Wifi -> {
                val clean = normalizeSsid(snapshot.ssid)
                when (settings.wifiMode) {
                    WifiPauseMode.AnyWifi -> TrustEvaluation.Trusted(clean)
                    WifiPauseMode.Trusted -> when {
                        settings.wifiTrustedSsids.isEmpty() -> TrustEvaluation.Untrusted("empty_trusted_list")
                        clean == null -> TrustEvaluation.UnknownWifi
                        isTrustedSsid(clean, settings.wifiTrustedSsids) -> TrustEvaluation.Trusted(clean)
                        else -> TrustEvaluation.Untrusted("wifi:$clean")
                    }
                }
            }
        }
    }

    fun decideAction(
        evaluation: TrustEvaluation,
        vpnActive: Boolean,
        wifiPaused: Boolean,
        pausedSsid: String?,
        autoResume: Boolean,
        manualOverrideKey: String?,
    ): Action = when (evaluation) {
        is TrustEvaluation.Trusted -> {
            val key = trustKey(evaluation.ssid)
            when {
                manualOverrideKey != null && (manualOverrideKey == "*" || manualOverrideKey == key) -> Action.None
                vpnActive -> Action.Pause(evaluation.ssid)
                wifiPaused && pausedSsid != evaluation.ssid -> Action.UpdatePausedSsid(evaluation.ssid)
                else -> Action.None
            }
        }

        is TrustEvaluation.Untrusted -> when {
            wifiPaused && autoResume -> Action.Resume(evaluation.reason)
            wifiPaused -> Action.ClearPaused
            manualOverrideKey != null -> Action.ClearOverride
            else -> Action.None
        }

        TrustEvaluation.UnknownWifi, TrustEvaluation.Offline -> Action.None
    }

    fun ssidFromCapabilities(caps: NetworkCapabilities?): String? {
        if (caps == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val info = runCatching { caps.transportInfo as? WifiInfo }.getOrNull() ?: return null
        return normalizeSsid(info.ssid)
    }

    fun currentSsid(ctx: Context, caps: NetworkCapabilities? = null): String? {
        ssidFromCapabilities(caps)?.let { return it }
        val cm = runCatching { ctx.getSystemService(ConnectivityManager::class.java) }.getOrNull()
        if (cm != null) {
            runCatching {
                cm.activeNetwork?.let { net ->
                    val c = cm.getNetworkCapabilities(net)
                    if (c?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                        ssidFromCapabilities(c)?.let { return it }
                    }
                }
                @Suppress("DEPRECATION")
                for (net in cm.allNetworks) {
                    val c = cm.getNetworkCapabilities(net) ?: continue
                    if (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                        !c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                    ) {
                        ssidFromCapabilities(c)?.let { return it }
                    }
                }
            }
        }
        return runCatching {
            val wm = ctx.applicationContext.getSystemService(WifiManager::class.java)
            @Suppress("DEPRECATION")
            normalizeSsid(wm?.connectionInfo?.ssid)
        }.getOrNull()
    }

    fun snapshotFromCapabilities(
        ctx: Context,
        capsList: Collection<NetworkCapabilities>,
    ): NetworkSnapshot {
        val nonVpn = capsList.filter {
            it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !it.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
        val validated = nonVpn.filter { it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) }
        val pool = validated.ifEmpty { nonVpn }
        val wifiCaps = pool.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }
        if (wifiCaps != null) {
            return NetworkSnapshot.Wifi(currentSsid(ctx, wifiCaps))
        }
        if (pool.any { it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) }) {
            return NetworkSnapshot.Other("cellular")
        }
        if (pool.any { it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) }) {
            return NetworkSnapshot.Other("ethernet")
        }
        if (pool.isNotEmpty()) {
            return NetworkSnapshot.Other("other")
        }
        return NetworkSnapshot.Offline
    }

    fun currentSnapshot(ctx: Context): NetworkSnapshot {
        val cm = runCatching { ctx.getSystemService(ConnectivityManager::class.java) }.getOrNull()
            ?: return NetworkSnapshot.Offline
        val caps = runCatching {
            val list = mutableListOf<NetworkCapabilities>()
            cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }?.let { list += it }
            @Suppress("DEPRECATION")
            for (net in cm.allNetworks) {
                cm.getNetworkCapabilities(net)?.let { list += it }
            }
            list
        }.getOrDefault(emptyList())
        return snapshotFromCapabilities(ctx, caps)
    }

    fun permissionStatus(ctx: Context): PermissionStatus {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val bg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val locOn = runCatching {
            val lm = ctx.getSystemService(LocationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                AndroidSettings.Secure.getInt(
                    ctx.contentResolver,
                    AndroidSettings.Secure.LOCATION_MODE,
                    AndroidSettings.Secure.LOCATION_MODE_OFF,
                ) != AndroidSettings.Secure.LOCATION_MODE_OFF
            }
        }.getOrDefault(true)
        return PermissionStatus(
            fineLocation = fine,
            backgroundLocation = bg,
            locationEnabled = locOn,
        )
    }

    fun scanNearbySsids(ctx: Context): List<String> {
        val perm = permissionStatus(ctx)
        if (!perm.canReadInForeground) return emptyList()
        return runCatching {
            val wm = ctx.applicationContext.getSystemService(WifiManager::class.java) ?: return emptyList()

            @Suppress("DEPRECATION")
            val results = wm.scanResults.orEmpty()
            val out = LinkedHashSet<String>()
            for (r in results) {
                @Suppress("DEPRECATION")
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    r.wifiSsid?.toString() ?: r.SSID
                } else {
                    r.SSID
                }
                normalizeSsid(raw)?.let { out += it }
            }
            out.sortedBy { it.lowercase() }
        }.getOrDefault(emptyList())
    }
}
