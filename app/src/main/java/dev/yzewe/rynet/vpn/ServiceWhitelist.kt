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
import dev.yzewe.rynet.data.WlCandidate
import dev.yzewe.rynet.data.byRemarks
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.SettingsActivity
import dev.yzewe.rynet.ui.SettingsPage
import dev.yzewe.rynet.vpn.RynetService.Companion.AUTO
import dev.yzewe.rynet.vpn.RynetService.Companion.WL_ID
import dev.yzewe.rynet.vpn.RynetService.Companion.underlying
import dev.yzewe.rynet.vpn.RynetService.Live
import dev.yzewe.rynet.vpn.RynetService.WlWhy

internal fun RynetService.wlDelay(s: Settings): Long? {
    if (!s.wlEnabled || !s.hasWlServers()) return null
    val want = s.wlMode == WhitelistBypassMode.Auto || s.wlServerList().size > 1
    return if (want) s.wlInterval.coerceIn(1, 60) * 60_000L else null
}

internal fun RynetService.wlResolveOnConnect(requested: Selection, gen: Int, retry: Int = 0): Pair<Selection, Boolean> {
    val s = Settings.load(this)
    var prev = WhitelistBypass.load(this)
    val pool = s.wlServerList()

    // If the service is starting fresh (live == null && retry == 0), a persisted prev.active == true
    // is leftover state from a killed/crashed process. Clear it so Auto mode probes fresh instead
    // of blindly keeping stale WL state (e.g. after switching back to open Wi-Fi).
    if (live == null && retry == 0 && prev.active) {
        val cleared = prev.copy(
            active = false,
            running = false,
            chainActive = false,
            chainError = null,
            activeServer = null,
            activeChainServer = null
        )
        WhitelistBypass.publish(this, cleared)
        prev = cleared
    }

    if (prev.active) {
        if (!s.wlEnabled || pool.isEmpty()) {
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
            if (gen == generation) {
                Subs.select(this, restored)
                VpnState.publish(this, VpnState(Status.Connecting, restored.profile))
            }
            return restored to false
        }
        val keep = prev.activeServer?.takeIf { it in pool }
        if (keep != null) return keep to true

        val pick = WhitelistBypass.pickBestServer(
            this,
            s,
            current = null,
            service = autoService(),
            prepare = ::autoPrepare,
            quick = true,
            alive = { gen == generation }
        )
        if (gen != generation) return requested to false
        val chosen = pick.chosen ?: pool.first()
        WhitelistBypass.publish(
            this,
            prev.copy(
                candidates = pick.candidates.ifEmpty { prev.candidates },
                activeServer = chosen
            )
        )
        if (gen == generation) {
            Subs.select(this, chosen)
            VpnState.publish(this, VpnState(Status.Connecting, chosen.profile))
        }
        return chosen to true
    }

    if (!s.wlEnabled || pool.isEmpty()) return requested to false

    val now = System.currentTimeMillis()
    if (s.wlMode == WhitelistBypassMode.Always) {
        val netName = AutoSelect.network(this, underlying())
        if (pool.size > 1) WhitelistBypass.publish(this, prev.copy(running = true))
        val picked = WhitelistBypass.pickBestServer(
            this,
            s,
            current = null,
            service = autoService(),
            prepare = ::autoPrepare,
            quick = true,
            alive = { gen == generation }
        )
        if (gen != generation) {
            if (pool.size > 1) WhitelistBypass.publish(this, prev.copy(running = false))
            return requested to false
        }
        val chosen = picked.chosen ?: pool.first()
        val saved = if (requested in pool) prev.savedServer?.takeIf { it !in pool } ?: requested else requested
        wlSnapshotActivate(s, prev, chosen, saved, emptyList(), picked.candidates, netName, now)
        if (gen == generation) {
            Subs.select(this, chosen)
            VpnState.publish(this, VpnState(Status.Connecting, chosen.profile))
        }
        return chosen to true
    }

    if (live == null && SystemClock.elapsedRealtime() >= wlHoldUntil) {
        WhitelistBypass.publish(this, prev.copy(running = true))
        val (mode, probes, netName) = runCatching {
            WhitelistBypass.probeNetwork(
                this,
                s,
                underlying(),
                quick = true,
                confirmWhitelist = false,
                alive = { gen == generation }
            )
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
            val picked = WhitelistBypass.pickBestServer(
                this,
                s,
                current = null,
                service = autoService(),
                prepare = ::autoPrepare,
                quick = true,
                alive = { gen == generation }
            )
            if (gen != generation) {
                WhitelistBypass.publish(this, prev.copy(running = false))
                return requested to false
            }
            val chosen = picked.chosen ?: pool.first()
            val saved = if (requested in pool) prev.savedServer?.takeIf { it !in pool } ?: requested else requested
            wlSnapshotActivate(s, prev, chosen, saved, probes, picked.candidates, netName, now, delay)
            if (gen == generation) {
                Subs.select(this, chosen)
                VpnState.publish(this, VpnState(Status.Connecting, chosen.profile))
                if (s.wlNotify) runCatching { notifyWhitelist(true, chosen, s.wlChainServer(), requested) }
            }
            Diag.event(this, "wl", "state" to "picked_on_connect", "to" to chosen.profile, "pool" to pool.size)
            return chosen to true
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
    chosen: Selection,
    savedServer: Selection,
    probes: List<Probe>,
    candidates: List<WlCandidate>,
    netName: String,
    now: Long,
    delayMs: Long = wlDelay(s) ?: 0L
) {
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
            candidates = candidates.ifEmpty { prev.candidates },
            chainError = null,
            savedServer = savedServer,
            savedRouting = s.routing,
            savedAutoSelect = s.autoSelect,
            activeServer = chosen,
            activeChainServer = s.wlChainServer()
        )
    )
}

internal fun RynetService.wlCheck(why: WlWhy) {
    val l = live ?: return
    val gen = generation
    if (!wlRunning.compareAndSet(false, true)) {
        if (why != WlWhy.Periodic) {
            wlAgain = why
            if (wlRunning.compareAndSet(false, true)) {
                val pending = wlAgain
                wlAgain = null
                if (pending != null) {
                    wlStartThread(l, gen, pending)
                } else {
                    wlRunning.set(false)
                }
            }
        }
        return
    }
    wlStartThread(l, gen, why)
}

private fun RynetService.wlStartThread(l: Live, gen: Int, why: WlWhy) {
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
    val pool = s.wlServerList()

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
    if (!s.wlEnabled || pool.isEmpty()) {
        if (prev.active) {
            wlDeactivate(s, prev, gen, notify = false)
        }
        return
    }

    val delay = wlDelay(s) ?: 0L

    if (s.wlMode == WhitelistBypassMode.Always) {
        if (!prev.active) {
            WhitelistBypass.publish(this, prev.copy(running = true))
            val picked = WhitelistBypass.pickBestServer(
                this,
                s,
                current = null,
                service = autoService(),
                prepare = ::autoPrepare,
                quick = false,
                alive = { gen == generation }
            )
            trimSoon()
            if (gen != generation) return
            val chosen = picked.chosen ?: pool.first()
            wlActivate(
                s,
                prev,
                chosen,
                current,
                emptyList(),
                picked.candidates,
                AutoSelect.network(this, underlying()),
                gen,
                notify = false
            )
        } else if (pool.size > 1 || current !in pool || prev.activeServer !in pool) {
            WhitelistBypass.publish(this, prev.copy(running = true))
            val poolCurrent = current.takeIf { it in pool }
            val failed = why == WlWhy.Failing
            val picked = WhitelistBypass.pickBestServer(
                this,
                s,
                current = poolCurrent,
                service = autoService(),
                prepare = ::autoPrepare,
                failed = failed,
                quick = false,
                alive = { gen == generation }
            )
            trimSoon()
            if (gen != generation) return
            val now = System.currentTimeMillis()
            val chosen = picked.chosen ?: pool.first()
            val held = why != WlWhy.Asked && !failed && poolCurrent != null && SystemClock.elapsedRealtime() < wlHoldUntil
            val netName = prev.network.ifBlank { AutoSelect.network(this, underlying()) }
            when {
                chosen != current && !held -> {
                    wlSwitchServer(
                        s,
                        prev,
                        current,
                        chosen,
                        prev.probes,
                        picked.candidates,
                        netName,
                        gen,
                        failed = failed,
                        notify = s.wlNotify
                    )
                }

                prev.activeChainServer != s.wlChainServer() || WhitelistBypass.chainRules(s) != wlLastChainRules -> {
                    wlLastChainRules = WhitelistBypass.chainRules(s)
                    WhitelistBypass.publish(
                        this,
                        prev.copy(
                            running = false,
                            at = now,
                            next = if (delay > 0) now + delay else 0L,
                            candidates = picked.candidates
                        )
                    )
                    main.post {
                        if (gen != generation) return@post
                        Subs.select(this, current)
                        connectInternal(current)
                    }
                }

                else -> {
                    WhitelistBypass.publish(
                        this,
                        prev.copy(
                            running = false,
                            at = now,
                            next = if (delay > 0) now + delay else 0L,
                            candidates = picked.candidates,
                            network = netName
                        )
                    )
                    later()
                }
            }
        } else if (prev.activeChainServer != s.wlChainServer() || WhitelistBypass.chainRules(s) != wlLastChainRules) {
            wlLastChainRules = WhitelistBypass.chainRules(s)
            main.post {
                if (gen != generation) return@post
                Subs.select(this, current)
                connectInternal(current)
            }
        }
        return
    }

    if (why == WlWhy.Failing && prev.active) {
        WhitelistBypass.publish(this, prev.copy(running = true))
        val poolCurrent = current.takeIf { it in pool }
        val picked = WhitelistBypass.pickBestServer(
            this,
            s,
            current = poolCurrent,
            service = autoService(),
            prepare = ::autoPrepare,
            failed = true,
            quick = false,
            alive = { gen == generation }
        )
        trimSoon()
        if (gen != generation) return
        val chosen = picked.chosen
        if (chosen != null && chosen != current) {
            wlSwitchServer(s, prev, current, chosen, prev.probes, picked.candidates, prev.network, gen, failed = true, notify = s.wlNotify)
        } else {
            val now = System.currentTimeMillis()
            WhitelistBypass.publish(
                this,
                prev.copy(
                    running = false,
                    at = now,
                    next = if (delay > 0) now + delay else 0L,
                    candidates = picked.candidates
                )
            )
            later()
        }
        return
    }

    WhitelistBypass.publish(this, prev.copy(running = true))
    val (mode, probes, netName) = WhitelistBypass.probeNetwork(
        this,
        s,
        underlying(),
        quick = false,
        confirmWhitelist = !prev.active,
        alive = { gen == generation }
    )
    trimSoon()
    if (gen != generation) return
    val now = System.currentTimeMillis()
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
            val picked = WhitelistBypass.pickBestServer(
                this,
                s,
                current = null,
                service = autoService(),
                prepare = ::autoPrepare,
                quick = false,
                alive = { gen == generation }
            )
            trimSoon()
            if (gen != generation) return
            val chosen = picked.chosen ?: pool.first()
            wlActivate(s, prev, chosen, current, probes, picked.candidates, netName, gen, notify = s.wlNotify)
        }

        mode == NetMode.Free && prev.active -> {
            val updated = prev.copy(probes = probes, network = netName, mode = mode, at = now)
            WhitelistBypass.publish(this, updated)
            wlDeactivate(s, updated, gen, notify = s.wlNotify)
        }

        prev.active && (pool.size > 1 || current !in pool) -> {
            val poolCurrent = current.takeIf { it in pool }
            val picked = WhitelistBypass.pickBestServer(
                this,
                s,
                current = poolCurrent,
                service = autoService(),
                prepare = ::autoPrepare,
                failed = false,
                quick = false,
                alive = { gen == generation }
            )
            trimSoon()
            if (gen != generation) return
            val chosen = picked.chosen ?: pool.first()
            if (chosen != current && (!held || poolCurrent == null)) {
                wlSwitchServer(s, prev, current, chosen, probes, picked.candidates, netName, gen, failed = false, notify = s.wlNotify)
            } else {
                WhitelistBypass.publish(
                    this,
                    prev.copy(
                        running = false,
                        mode = mode,
                        at = now,
                        next = if (delay > 0) now + delay else 0L,
                        network = netName,
                        probes = probes,
                        candidates = picked.candidates
                    )
                )
                later()
            }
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
    wlServer: Selection,
    current: Selection,
    probes: List<Probe>,
    candidates: List<WlCandidate>,
    netName: String,
    gen: Int,
    notify: Boolean
) {
    val now = System.currentTimeMillis()
    wlLastChainRules = WhitelistBypass.chainRules(s)
    wlSnapshotActivate(s, prev, wlServer, current, probes, candidates, netName, now)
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

private fun RynetService.wlSwitchServer(
    s: Settings,
    prev: WhitelistState,
    from: Selection,
    to: Selection,
    probes: List<Probe>,
    candidates: List<WlCandidate>,
    netName: String,
    gen: Int,
    failed: Boolean,
    notify: Boolean
) {
    val now = System.currentTimeMillis()
    val delay = wlDelay(s) ?: 0L
    wlLastChainRules = WhitelistBypass.chainRules(s)
    WhitelistBypass.publish(
        this,
        prev.copy(
            active = true,
            running = false,
            mode = NetMode.Whitelist,
            at = now,
            next = if (delay > 0) now + delay else 0L,
            network = netName,
            probes = probes,
            candidates = candidates.ifEmpty { prev.candidates },
            activeServer = to,
            activeChainServer = s.wlChainServer()
        )
    )
    Diag.event(this, "wl", "state" to "switched", "from" to from.profile, "to" to to.profile, "failed" to failed)
    main.post {
        if (gen != generation) return@post
        Subs.select(this, to)
        if (notify) runCatching { notifyWhitelistSwitch(from, to, candidates, failed) }
        connectInternal(to)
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
            val candidates = if (s.wlServerList().size > 1) {
                runCatching {
                    WhitelistBypass.pickBestServer(
                        this,
                        s,
                        current = null,
                        service = autoService(),
                        prepare = ::autoPrepare,
                        quick = false
                    ).candidates
                }.getOrDefault(prev.candidates)
            } else {
                prev.candidates
            }
            if (live == null && connecting.get() == 0) {
                WhitelistBypass.publish(
                    this,
                    prev.copy(
                        active = false,
                        running = false,
                        mode = mode,
                        at = System.currentTimeMillis(),
                        next = 0L,
                        network = netName,
                        probes = probes,
                        candidates = candidates
                    )
                )
            }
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
    val pool = s.wlServerList()
    val rulesNow = WhitelistBypass.chainRules(s)
    val prevWasEnabled = wlWasEnabled
    val prevMode = wlLastMode
    val prevServers = wlLastServers
    wlWasEnabled = s.wlEnabled
    wlLastMode = s.wlMode
    wlLastServers = pool

    var dispatched = false
    when {
        prev.active && (!s.wlEnabled || pool.isEmpty()) -> {
            dispatched = true
            wlCheck(WlWhy.Settings)
        }

        prev.active && (pool != prevServers || prev.activeServer !in pool) -> {
            dispatched = true
            wlCheck(WlWhy.Settings)
        }

        prev.active && (s.wlChainServer() != prev.activeChainServer || rulesNow != wlLastChainRules) -> {
            wlLastChainRules = rulesNow
            val target = prev.activeServer?.takeIf { it in pool } ?: pool.firstOrNull()
            if (target != null) {
                Subs.select(this, target)
                connectInternal(target)
            }
        }

        prev.active && s.wlMode == WhitelistBypassMode.Auto && prevMode == WhitelistBypassMode.Always -> {
            dispatched = true
            wlCheck(WlWhy.Settings)
        }

        !prev.active && s.wlEnabled && pool.isNotEmpty() &&
            (s.wlMode == WhitelistBypassMode.Always || !prevWasEnabled || prevMode != s.wlMode || pool != prevServers) -> {
            dispatched = true
            wlCheck(WlWhy.Settings)
        }
    }
    if (!dispatched) wlLastChainRules = rulesNow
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

internal fun RynetService.notifyWhitelistSwitch(
    from: Selection,
    to: Selection,
    candidates: List<WlCandidate>,
    failed: Boolean
) {
    val nm = getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(AUTO) == null) {
        nm.createNotificationChannel(NotificationChannel(AUTO, tr("Автовыбор", "Auto select"), NotificationManager.IMPORTANCE_LOW))
    }
    val toName = wlSelectionLabel(to)
    val fromName = wlSelectionLabel(from)
    val toMs = candidates.firstOrNull { it.selection == to }?.ms?.takeIf { it >= 0 }
        ?.let { tr(" ($it мс)", " ($it ms)") }.orEmpty()
    val fromSlow = candidates.firstOrNull { it.selection == from }?.slow == true
    val title = if (failed) {
        tr("Сервер БС «$fromName» не отвечает", "Bypass server \"$fromName\" is down")
    } else {
        tr("Обход БС: переключён сервер", "Whitelist bypass switched server")
    }
    val text = when {
        failed -> tr("Переключено на «$toName»$toMs.", "Switched to \"$toName\"$toMs.")
        fromSlow -> tr("«$fromName» режет скорость — выбран «$toName»$toMs.", "\"$fromName\" is throttled — switched to \"$toName\"$toMs.")
        else -> tr("«$toName»$toMs работает стабильнее «$fromName».", "\"$toName\"$toMs performs better than \"$fromName\".")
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
