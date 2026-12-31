package dev.yzewe.rynet.vpn

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.IpPrefix
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.os.SystemClock
import dev.yzewe.rynet.Lang
import dev.yzewe.rynet.R
import dev.yzewe.rynet.core.CaRoots
import dev.yzewe.rynet.core.Native
import dev.yzewe.rynet.core.PingSink
import dev.yzewe.rynet.core.SpeedSink
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.AutoSelect
import dev.yzewe.rynet.data.AutoState
import dev.yzewe.rynet.data.CoreProc
import dev.yzewe.rynet.data.CoreStats
import dev.yzewe.rynet.data.Countries
import dev.yzewe.rynet.data.Diag
import dev.yzewe.rynet.data.Geo
import dev.yzewe.rynet.data.GeoDat
import dev.yzewe.rynet.data.Local
import dev.yzewe.rynet.data.NetMode
import dev.yzewe.rynet.data.PingMode
import dev.yzewe.rynet.data.Pings
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Reports
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.SpeedResult
import dev.yzewe.rynet.data.SpeedRun
import dev.yzewe.rynet.data.SpeedTest
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Store
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.data.Subscription
import dev.yzewe.rynet.data.TunRoutes
import dev.yzewe.rynet.data.Tune
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.WhitelistBypass
import dev.yzewe.rynet.data.WhitelistBypassMode
import dev.yzewe.rynet.data.WhitelistMode
import dev.yzewe.rynet.data.WifiAutomation
import dev.yzewe.rynet.data.byRemarks
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.HomeActivity
import dev.yzewe.rynet.ui.Seed
import dev.yzewe.rynet.vpn.RynetService.Companion.ACTION_LOCK_OFF
import dev.yzewe.rynet.vpn.RynetService.Companion.AUTO_NET_MS
import dev.yzewe.rynet.vpn.RynetService.Companion.LOCK_OFF_MS
import dev.yzewe.rynet.vpn.RynetService.Companion.NOTIFICATION_ID
import dev.yzewe.rynet.vpn.RynetService.Companion.WIFI_INITIAL_MS
import dev.yzewe.rynet.vpn.RynetService.Companion.WIFI_SETTLE_MS
import dev.yzewe.rynet.vpn.RynetService.Companion.underlying
import java.net.Inet4Address
import java.net.InetAddress
import org.json.JSONArray
import org.json.JSONObject

internal fun RynetService.watchNetwork() {
    if (netCallback != null) return
    val cm = getSystemService(ConnectivityManager::class.java)
    var current: Network? = null
    val onBest = { network: Network ->
        if (current != null && current != network) {
            val dns = systemDns(network).toString()
            synchronized(lock) { if (handle != 0L) Native.networkChanged(handle, dns, true) }
            Diag.event(this@watchNetwork, "net", "state" to "changed")
            val s = Settings.load(this@watchNetwork)
            wlHoldUntil = 0L
            main.removeCallbacks(wlNet)
            if (s.wlEnabled && s.hasWlServers() && (s.wlMode == WhitelistBypassMode.Auto || s.wlServerList().size > 1)) {
                main.postDelayed(wlNet, AUTO_NET_MS)
            }
            main.removeCallbacks(autoNet)
            if (s.autoSelect && !WhitelistBypass.isActive(this@watchNetwork)) main.postDelayed(autoNet, AUTO_NET_MS)
        }
        current = network
        underlying = network
    }
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .build()
    val cb = if (Build.VERSION.SDK_INT >= 31) {
        object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = onBest(network)
        }
    } else {
        object : ConnectivityManager.NetworkCallback() {
            private val seen = HashMap<Network, NetworkCapabilities>()
            private fun pick() {
                seen.entries.maxByOrNull { (_, c) ->
                    (if (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) 2 else 0) +
                        (if (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) 1 else 0)
                }?.let { onBest(it.key) }
            }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                seen[network] = caps
                pick()
            }
            override fun onLost(network: Network) {
                seen.remove(network)
                pick()
            }
        }
    }
    runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            cm.registerBestMatchingNetworkCallback(request, cb, Handler(Looper.getMainLooper()))
        } else if (Build.VERSION.SDK_INT >= 26) {
            cm.registerNetworkCallback(request, cb, Handler(Looper.getMainLooper()))
        } else {
            cm.registerNetworkCallback(request, cb)
        }
    }.onSuccess { netCallback = cb }
}

internal fun RynetService.lockAlarm(): PendingIntent = PendingIntent.getService(this, 17, Intent(this, RynetService::class.java).setAction(ACTION_LOCK_OFF), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

internal fun RynetService.watchLock() {
    if (lockWatch != null) return
    val r = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val am = getSystemService(AlarmManager::class.java) ?: return
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + LOCK_OFF_MS, lockAlarm())
                Intent.ACTION_USER_PRESENT -> am.cancel(lockAlarm())
                Intent.ACTION_SCREEN_ON -> if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true) am.cancel(lockAlarm())
            }
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_USER_PRESENT)
    }
    runCatching { if (Build.VERSION.SDK_INT >= 33) registerReceiver(r, filter, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(r, filter) }.onSuccess { lockWatch = r }
}

internal fun RynetService.unwatchLock() {
    lockWatch?.let { runCatching { unregisterReceiver(it) } }
    lockWatch = null
    runCatching { getSystemService(AlarmManager::class.java)?.cancel(lockAlarm()) }
}

private fun createWifiCallback(
    cm: ConnectivityManager,
    onUpdate: (Network, NetworkCapabilities) -> Unit,
    onGone: (Network) -> Unit,
): ConnectivityManager.NetworkCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
        override fun onAvailable(network: Network) {
            runCatching { cm.getNetworkCapabilities(network) }
                .getOrNull()
                ?.let { caps -> onUpdate(network, caps) }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            onUpdate(network, caps)
        }

        override fun onLost(network: Network) {
            onGone(network)
        }
    }
} else {
    object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runCatching { cm.getNetworkCapabilities(network) }
                .getOrNull()
                ?.let { caps -> onUpdate(network, caps) }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            onUpdate(network, caps)
        }

        override fun onLost(network: Network) {
            onGone(network)
        }
    }
}

internal fun RynetService.watchWifi(settings: Settings) {
    if (!settings.hasWifiRule()) {
        unwatchWifi()
        return
    }
    if (wifiWatch != null) {
        main.removeCallbacks(wifiCheck)
        main.post(wifiCheck)
        return
    }
    val cm = getSystemService(ConnectivityManager::class.java)
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .build()
    val cb = createWifiCallback(
        cm = cm,
        onUpdate = { network, caps ->
            main.post {
                nonVpnNets[network] = caps
                settleWifi()
            }
        },
        onGone = { network ->
            main.post {
                if (nonVpnNets.remove(network) != null) settleWifi()
            }
        },
    )
    runCatching {
        if (Build.VERSION.SDK_INT >= 26) {
            cm.registerNetworkCallback(request, cb, main)
        } else {
            cm.registerNetworkCallback(request, cb)
        }
    }.onSuccess { wifiWatch = cb }
    main.removeCallbacks(wifiCheck)
    main.postDelayed(wifiCheck, WIFI_INITIAL_MS)
}

internal fun RynetService.settleWifi() {
    main.removeCallbacks(wifiCheck)
    main.postDelayed(wifiCheck, if (wifiTrust == null) WIFI_INITIAL_MS else WIFI_SETTLE_MS)
}

internal fun RynetService.unwatchWifi() {
    main.removeCallbacks(wifiCheck)
    wifiWatch?.let { cb -> runCatching { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(cb) } }
    wifiWatch = null
    nonVpnNets.clear()
    wifiTrust = null
    wifiPaused = null
    wifiPausedSsid = null
    wifiOverrideKey = null
}

internal fun RynetService.pauseForWifi(sel: Selection, ssid: String?) {
    if (Build.VERSION.SDK_INT >= 29 && isLockdownEnabled) return
    if (WhitelistBypass.isActive(this)) {
        wlClearOnDisconnect(restoreSelection = true)
    }
    val target = Subs.selection(this) ?: sel
    wifiPaused = target
    wifiPausedSsid = ssid
    generation++
    stopWaitingNetwork()
    stopCore()
    closeTun()
    Diag.event(this, "vpn", "state" to "off", "reason" to "wifi", "ssid" to (ssid ?: "*"))
    VpnState.publish(this, VpnState(Status.Off, wifiPausedSsid = ssid ?: "*"))
    val n = pausedNotification(target, wifi = true, wifiSsid = ssid)
    runCatching {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, n, fgsType())
        } else {
            startForeground(NOTIFICATION_ID, n)
        }
    }
}

internal fun RynetService.checkWifi() {
    if (destroyed) return
    val settings = Settings.load(this)
    if (!settings.hasWifiRule()) return
    val snapshot = if (nonVpnNets.isNotEmpty()) {
        WifiAutomation.snapshotFromCapabilities(this, nonVpnNets.values)
    } else {
        WifiAutomation.currentSnapshot(this)
    }
    val eval = WifiAutomation.evaluate(settings, snapshot)
    wifiTrust = eval
    val vpnActive = live != null || connecting.get() > 0
    val action = WifiAutomation.decideAction(
        evaluation = eval,
        vpnActive = vpnActive,
        wifiPaused = wifiPaused != null,
        pausedSsid = wifiPausedSsid,
        autoResume = settings.wifiAutoResume,
        manualOverrideKey = wifiOverrideKey,
    )
    when (action) {
        is WifiAutomation.Action.Pause -> {
            val sel = live?.let { Selection(it.sub, it.profile) } ?: Subs.selection(this) ?: return
            pauseForWifi(sel, action.ssid)
        }

        is WifiAutomation.Action.UpdatePausedSsid -> {
            val sel = wifiPaused ?: return
            wifiPausedSsid = action.ssid
            VpnState.publish(this, VpnState(Status.Off, wifiPausedSsid = action.ssid ?: "*"))
            val n = pausedNotification(sel, wifi = true, wifiSsid = action.ssid)
            runCatching {
                if (Build.VERSION.SDK_INT >= 34) {
                    startForeground(NOTIFICATION_ID, n, fgsType())
                } else {
                    startForeground(NOTIFICATION_ID, n)
                }
            }
        }

        is WifiAutomation.Action.Resume -> {
            val sel = wifiPaused ?: return
            wifiOverrideKey = null
            wifiPaused = null
            wifiPausedSsid = null
            if (RynetService.consent(this) != null) {
                disconnect("wifi no consent")
                return
            }
            Diag.event(this, "vpn", "state" to "resume", "reason" to action.reason)
            connect(sel, auto = settings.autoSelect)
        }

        WifiAutomation.Action.ClearPaused -> {
            disconnect("wifi left no resume")
        }

        WifiAutomation.Action.ClearOverride -> {
            wifiOverrideKey = null
        }

        WifiAutomation.Action.None -> Unit
    }
}
