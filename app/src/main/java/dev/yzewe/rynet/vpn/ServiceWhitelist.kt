package dev.yzewe.rynet.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import dev.yzewe.rynet.data.AutoSelect
import dev.yzewe.rynet.data.ChainConfigBuilder
import dev.yzewe.rynet.data.Diag
import dev.yzewe.rynet.data.NetMode
import dev.yzewe.rynet.data.Probe
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.data.Subscription
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.WhitelistBypass
import dev.yzewe.rynet.data.WhitelistBypassMode
import dev.yzewe.rynet.data.WhitelistState
import dev.yzewe.rynet.data.byRemarks
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.HomeActivity
import dev.yzewe.rynet.ui.SettingsActivity
import dev.yzewe.rynet.ui.SettingsPage
import dev.yzewe.rynet.vpn.RynetService.Companion.AUTO
import dev.yzewe.rynet.vpn.RynetService.Companion.WL_ID
import dev.yzewe.rynet.vpn.RynetService.Companion.underlying
import dev.yzewe.rynet.vpn.RynetService.Live
import dev.yzewe.rynet.vpn.RynetService.WlWhy

internal fun RynetService.wlDelay(s: Settings): Long? = if (s.wlEnabled && s.wlMode == WhitelistBypassMode.Auto && s.wlServer() != null) {
    s.wlInterval.coerceIn(1, 60) * 60_000L
} else {
    null
}

internal fun RynetService.wlResolveOnConnect(requested: Selection, gen: Int): Pair<Selection, Boolean> {
    val s = Settings.load(this)
    val prev = WhitelistBypass.load(this)
    val wlServer = s.wlServer()

    if (prev.active) {
        if (!s.wlEnabled || wlServer == null) {
            val restored = prev.savedServer?.takeIf { Subs.body(this, it.sub) != null } ?: requested
            WhitelistBypass.publish(
                this,
                prev.copy(
                    active = false,
                    running = false,
                    chainActive = false,
                    chainError = null,
                    savedServer = null,
                    savedRouting = null,
                    savedAutoSelect = false,
                    activeServer = null,
                    activeChainServer = null
                )
            )
            Subs.select(this, restored)
            VpnState.publish(this, VpnState(Status.Connecting, restored.profile))
            return restored to false
        }
        return wlServer to true
    }

    if (!s.wlEnabled || wlServer == null) return requested to false

    val now = System.currentTimeMillis()
    if (s.wlMode == WhitelistBypassMode.Always) {
        val netName = AutoSelect.network(this, underlying())
        wlSnapshotActivate(s, prev, requested, emptyList(), netName, now)
        if (gen == generation) {
            Subs.select(this, wlServer)
            VpnState.publish(this, VpnState(Status.Connecting, wlServer.profile))
        }
        return wlServer to true
    }

    if (live == null && SystemClock.elapsedRealtime() >= wlHoldUntil) {
        WhitelistBypass.publish(this, prev.copy(running = true))
        val (mode, probes, netName) = runCatching {
            WhitelistBypass.probeNetwork(this, s, underlying(), quick = true, confirmWhitelist = false)
        }.getOrElse {
            WhitelistBypass.publish(this, prev.copy(running = false))
            return requested to false
        }
        if (gen != generation) {
            WhitelistBypass.publish(this, prev.copy(running = false))
            return requested to false
        }
        val delay = wlDelay(s) ?: 0L
        if (mode == NetMode.Whitelist) {
            wlSnapshotActivate(s, prev, requested, probes, netName, now, delay)
            if (gen == generation) {
                Subs.select(this, wlServer)
                VpnState.publish(this, VpnState(Status.Connecting, wlServer.profile))
                if (s.wlNotify) runCatching { notifyWhitelist(true, wlServer, s.wlChainServer(), requested) }
            }
            Diag.event(this, "wl", "state" to "picked_on_connect", "to" to wlServer.profile)
            return wlServer to true
        } else {
            WhitelistBypass.publish(
                this,
                prev.copy(
                    active = false,
                    running = false,
                    mode = mode,
                    at = now,
                    next = if (delay > 0) now + delay else 0L,
                    network = netName,
                    probes = probes
                )
            )
        }
    }
    return requested to false
}

private fun RynetService.wlSnapshotActivate(
    s: Settings,
    prev: WhitelistState,
    savedServer: Selection,
    probes: List<Probe>,
    netName: String,
    now: Long,
    delayMs: Long = wlDelay(s) ?: 0L
) {
    val wlServer = s.wlServer() ?: return
    main.post {
        main.removeCallbacks(autoTick)
        main.removeCallbacks(autoNet)
    }
    WhitelistBypass.publish(
        this,
        prev.copy(
            active = true,
            running = false,
            mode = NetMode.Whitelist,
            at = now,
            next = if (delayMs > 0) now + delayMs else 0L,
            network = netName,
            probes = probes,
            chainError = null,
            savedServer = savedServer,
            savedRouting = s.routing,
            savedAutoSelect = s.autoSelect,
            activeServer = wlServer,
            activeChainServer = s.wlChainServer()
        )
    )
}

internal fun RynetService.wlCheck(why: WlWhy) {
    val l = live ?: return
    val gen = generation
    if (!wlRunning.compareAndSet(false, true)) {
        if (why != WlWhy.Periodic) wlAgain = why
        return
    }
    Thread({
        try {
            wlRun(l, gen, why)
        } catch (e: Throwable) {
            Diag.event(this, "wl", "state" to "error", "error" to (e.message ?: e.toString()))
        } finally {
            WhitelistBypass.load(this).takeIf { it.running }?.let { WhitelistBypass.publish(this, it.copy(running = false)) }
            wlRunning.set(false)
            wlAgain?.let { again ->
                wlAgain = null
                main.post { wlCheck(again) }
            }
        }
    }, "rynet-wl").start()
}

private fun RynetService.wlRun(l: Live, gen: Int, why: WlWhy) {
    val s = Settings.load(this)
    val prev = WhitelistBypass.load(this)
    val wlServer = s.wlServer()

    fun later() {
        main.post {
            if (gen != generation) return@post
            main.removeCallbacks(wlTick)
            wlDelay(Settings.load(this))?.let { main.postDelayed(wlTick, it) }
        }
    }

    if (why == WlWhy.Periodic && getSystemService(PowerManager::class.java).isDeviceIdleMode) return later()
    if (why == WlWhy.Periodic && !getSystemService(PowerManager::class.java).isInteractive) {
        if (!wlDeferred) Diag.event(this, "wl", "state" to "deferred")
        wlDeferred = true
        val d = wlDelay(s) ?: 0L
        WhitelistBypass.publish(this, prev.copy(next = if (d > 0) System.currentTimeMillis() + d else 0L))
        return later()
    }
    wlDeferred = false

    val current = Selection(l.sub, l.profile)
    if (!s.wlEnabled || wlServer == null) {
        if (prev.active) {
            wlDeactivate(s, prev, gen, notify = false)
        }
        return
    }

    if (s.wlMode == WhitelistBypassMode.Always) {
        if (!prev.active) {
            wlActivate(s, prev, current, emptyList(), AutoSelect.network(this, underlying()), gen, notify = false)
        } else if (prev.activeServer != wlServer || prev.activeChainServer != s.wlChainServer() || WhitelistBypass.chainRules(s) != wlLastChainRules) {
            wlLastChainRules = WhitelistBypass.chainRules(s)
            main.post {
                if (gen != generation) return@post
                Subs.select(this, wlServer)
                connectInternal(wlServer)
            }
        }
        return
    }

    WhitelistBypass.publish(this, prev.copy(running = true))
    val (mode, probes, netName) = WhitelistBypass.probeNetwork(
        this,
        s,
        underlying(),
        quick = false,
        confirmWhitelist = !prev.active
    )
    trimSoon()
    if (gen != generation) return
    val now = System.currentTimeMillis()
    val delay = wlDelay(s) ?: 0L
    val held = why != WlWhy.Asked && SystemClock.elapsedRealtime() < wlHoldUntil

    Diag.event(
        this,
        "wl",
        "state" to "checked",
        "why" to why.name.lowercase(),
        "mode" to mode.key,
        "active" to prev.active,
        "held" to held
    )

    when {
        mode == NetMode.Whitelist && !prev.active && !held -> {
            wlActivate(s, prev, current, probes, netName, gen, notify = s.wlNotify)
        }

        mode == NetMode.Free && prev.active -> {
            WhitelistBypass.publish(this, prev.copy(probes = probes, network = netName, mode = mode, at = now))
            wlDeactivate(s, prev.copy(probes = probes, network = netName, mode = mode, at = now), gen, notify = s.wlNotify)
        }

        else -> {
            WhitelistBypass.publish(
                this,
                prev.copy(
                    running = false,
                    mode = mode,
                    at = now,
                    next = if (delay > 0) now + delay else 0L,
                    network = netName,
                    probes = probes
                )
            )
            later()
        }
    }
}

private fun RynetService.wlActivate(
    s: Settings,
    prev: WhitelistState,
    current: Selection,
    probes: List<Probe>,
    netName: String,
    gen: Int,
    notify: Boolean
) {
    val wlServer = s.wlServer() ?: return
    val now = System.currentTimeMillis()
    wlLastChainRules = WhitelistBypass.chainRules(s)
    wlSnapshotActivate(s, prev, current, probes, netName, now)
    Diag.event(this, "wl", "state" to "activated", "saved" to current.profile, "to" to wlServer.profile, "chain" to (s.wlChainServer()?.profile ?: ""))
    main.post {
        if (gen != generation) return@post
        main.removeCallbacks(autoTick)
        main.removeCallbacks(autoNet)
        Subs.select(this, wlServer)
        if (notify) runCatching { notifyWhitelist(true, wlServer, s.wlChainServer(), current) }
        connectInternal(wlServer)
    }
}

private fun RynetService.wlDeactivate(
    s: Settings,
    prev: WhitelistState,
    gen: Int,
    notify: Boolean
) {
    val fallback = Subs.selection(this)
    val restore = prev.savedServer?.takeIf { Subs.body(this, it.sub) != null } ?: fallback
    val resumeAuto = prev.savedAutoSelect && s.autoSelect
    val now = System.currentTimeMillis()
    val delay = wlDelay(s) ?: 0L
    wlLastChainRules = ""
    WhitelistBypass.publish(
        this,
        prev.copy(
            active = false,
            running = false,
            chainActive = false,
            chainError = null,
            at = now,
            next = if (delay > 0) now + delay else 0L,
            savedServer = null,
            savedRouting = null,
            savedAutoSelect = false,
            activeServer = null,
            activeChainServer = null
        )
    )
    Diag.event(this, "wl", "state" to "deactivated", "restore" to (restore?.profile ?: ""), "resumeAuto" to resumeAuto)
    main.post {
        if (gen != generation) return@post
        if (restore != null) {
            Subs.select(this, restore)
            if (notify) prev.activeServer?.let { runCatching { notifyWhitelist(false, it, null, restore) } }
            connectInternal(restore)
            if (resumeAuto) {
                main.removeCallbacks(autoTick)
                main.postDelayed(autoTick, 3000L)
            }
        } else {
            schedule(Settings.load(this))
        }
    }
}

internal fun RynetService.wlLook(startId: Int) {
    if (!wlRunning.compareAndSet(false, true)) return
    Thread({
        try {
            val s = Settings.load(this)
            val prev = WhitelistBypass.load(this)
            WhitelistBypass.publish(this, prev.copy(running = true))
            val (mode, probes, netName) = runCatching {
                WhitelistBypass.probeNetwork(this, s, underlying(), quick = false, confirmWhitelist = false)
            }.getOrElse {
                Triple(prev.mode, prev.probes, prev.network)
            }
            WhitelistBypass.publish(
                this,
                prev.copy(
                    active = false,
                    running = false,
                    mode = mode,
                    at = System.currentTimeMillis(),
                    next = 0L,
                    network = netName,
                    probes = probes
                )
            )
            trimSoon()
        } finally {
            wlRunning.set(false)
            main.post {
                val again = wlAgain.also { wlAgain = null }
                if (again != null) wlCheck(again)
                if (idle()) stopSelf(startId)
            }
        }
    }, "rynet-wl").start()
}

internal fun RynetService.wlHandleSettings(s: Settings) {
    val prev = WhitelistBypass.load(this)
    val wlServer = s.wlServer()
    val rulesNow = WhitelistBypass.chainRules(s)
    val prevWasEnabled = wlWasEnabled
    val prevMode = wlLastMode
    val prevServer = wlLastServer
    wlWasEnabled = s.wlEnabled
    wlLastMode = s.wlMode
    wlLastServer = wlServer

    when {
        prev.active && (!s.wlEnabled || wlServer == null) -> {
            wlCheck(WlWhy.Settings)
        }

        prev.active && (wlServer != prev.activeServer || s.wlChainServer() != prev.activeChainServer || rulesNow != wlLastChainRules) -> {
            wlLastChainRules = rulesNow
            if (wlServer != null) {
                Subs.select(this, wlServer)
                connectInternal(wlServer)
            }
        }

        prev.active && s.wlMode == WhitelistBypassMode.Auto && prevMode == WhitelistBypassMode.Always -> {
            wlCheck(WlWhy.Settings)
        }

        !prev.active && s.wlEnabled && wlServer != null && (s.wlMode == WhitelistBypassMode.Always || !prevWasEnabled || prevMode != s.wlMode || wlServer != prevServer) -> {
            wlCheck(WlWhy.Settings)
        }
    }
    wlLastChainRules = rulesNow
}

internal fun RynetService.wlClearOnDisconnect(restoreSelection: Boolean = true) {
    val st = WhitelistBypass.load(this)
    if (!st.active) return
    if (restoreSelection) {
        st.savedServer?.takeIf { Subs.body(this, it.sub) != null }?.let { Subs.select(this, it) }
    }
    WhitelistBypass.publish(
        this,
        st.copy(
            active = false,
            running = false,
            chainActive = false,
            chainError = null,
            savedServer = null,
            savedRouting = null,
            savedAutoSelect = false,
            activeServer = null,
            activeChainServer = null
        )
    )
}

internal fun RynetService.wlSyncLiveChainState(
    s: Settings,
    wlSel: Selection,
    wlChain: ChainConfigBuilder.Result?
) {
    val st = WhitelistBypass.load(this)
    if (!st.active) return
    val okChain = wlChain as? ChainConfigBuilder.Result.Ok
    val errChain = wlChain as? ChainConfigBuilder.Result.Error
    wlLastChainRules = WhitelistBypass.chainRules(s)
    WhitelistBypass.publish(
        this,
        st.copy(
            chainActive = okChain != null,
            chainError = errChain?.reason,
            activeServer = wlSel,
            activeChainServer = s.wlChainServer()
        )
    )
}

internal fun RynetService.wlSelectionLabel(sel: Selection): String {
    val body = Subs.body(this, sel.sub) ?: return sel.profile
    val p = runCatching { Subscription.parse(body) }.getOrNull()?.byRemarks(sel.profile) ?: return sel.profile
    return listOf(p.flag, p.name).filter { it.isNotBlank() }.joinToString(" ").ifBlank { sel.profile }
}

internal fun RynetService.notifyWhitelist(
    activated: Boolean,
    wlServer: Selection,
    chainServer: Selection?,
    otherServer: Selection?
) {
    val nm = getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(AUTO) == null) {
        nm.createNotificationChannel(NotificationChannel(AUTO, tr("Автовыбор", "Auto select"), NotificationManager.IMPORTANCE_LOW))
    }
    val wlName = wlSelectionLabel(wlServer)
    val chainName = chainServer?.let { wlSelectionLabel(it) }
    val restoredName = otherServer?.let { wlSelectionLabel(it) }
    val (title, text) = if (activated) {
        val body = if (chainName != null) {
            tr(
                "Зарубежные сайты недоступны напрямую. Сервер: «$wlName», цепочка РФ → «$chainName».",
                "Foreign sites are unreachable directly. Server: \"$wlName\", RU chain → \"$chainName\"."
            )
        } else {
            tr(
                "Зарубежные сайты недоступны напрямую. Подключено к «$wlName».",
                "Foreign sites are unreachable directly. Switched to \"$wlName\"."
            )
        }
        tr("Включён обход белых списков", "Whitelist bypass activated") to body
    } else {
        val back = restoredName?.let { tr("Возврат на «$it».", "Restored \"$it\".") }.orEmpty()
        tr("Обычный интернет вернулся", "Open internet is back") to
            tr("Зарубежные сайты снова доступны напрямую. $back", "Foreign sites are reachable again. $back").trim()
    }
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    val open = PendingIntent.getActivity(
        this,
        11,
        SettingsActivity.intent(this, SettingsActivity.page(SettingsPage.Whitelist)).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        flags
    )
    val n = applySmallIcon(builder(AUTO), off = false)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(Notification.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    nm.notify(WL_ID, n)
}
