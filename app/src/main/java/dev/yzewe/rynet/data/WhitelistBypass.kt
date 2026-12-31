package dev.yzewe.rynet.data

import android.content.Context
import android.content.Intent
import android.net.Network
import android.net.VpnService
import dev.yzewe.rynet.core.CaRoots
import dev.yzewe.rynet.core.Native
import dev.yzewe.rynet.tr
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

data class WlCandidate(
    val sub: String,
    val profile: String,
    val name: String,
    val flag: String,
    val subTitle: String,
    val ms: Int,
    val score: Int,
    val slow: Boolean = false
) {
    val ok: Boolean get() = ms >= 0
    val selection: Selection get() = Selection(sub, profile)

    fun toJson(): JSONObject = JSONObject()
        .put("sub", sub)
        .put("profile", profile)
        .put("name", name)
        .put("flag", flag)
        .put("subTitle", subTitle)
        .put("ms", ms)
        .put("score", score)
        .put("slow", slow)

    companion object {
        fun fromJson(o: JSONObject): WlCandidate? {
            val sub = o.optString("sub")
            val profile = o.optString("profile")
            if (sub.isEmpty() || profile.isEmpty()) return null
            return WlCandidate(
                sub = sub,
                profile = profile,
                name = o.optString("name"),
                flag = o.optString("flag"),
                subTitle = o.optString("subTitle"),
                ms = o.optInt("ms", -1),
                score = o.optInt("score", Int.MAX_VALUE),
                slow = o.optBoolean("slow", false)
            )
        }
    }
}

data class WhitelistState(
    val active: Boolean = false,
    val running: Boolean = false,
    val mode: NetMode = NetMode.Free,
    val at: Long = 0L,
    val next: Long = 0L,
    val network: String = "",
    val probes: List<Probe> = emptyList(),
    val candidates: List<WlCandidate> = emptyList(),
    val chainActive: Boolean = false,
    val chainError: String? = null,
    val savedServer: Selection? = null,
    val savedRouting: RoutingMode? = null,
    val savedAutoSelect: Boolean = false,
    val activeServer: Selection? = null,
    val activeChainServer: Selection? = null
) {
    fun toJson(): JSONObject = JSONObject()
        .put("active", active)
        .put("running", running)
        .put("mode", mode.key)
        .put("at", at)
        .put("next", next)
        .put("network", network)
        .put(
            "probes",
            JSONArray(probes.map { JSONObject().put("host", it.host).put("ms", it.ms).put("home", it.home) })
        )
        .put("candidates", JSONArray(candidates.map { it.toJson() }))
        .put("chainActive", chainActive)
        .apply { chainError?.let { put("chainError", it) } }
        .apply {
            savedServer?.let {
                put("savedServer", JSONObject().put("sub", it.sub).put("profile", it.profile))
            }
        }
        .apply { savedRouting?.let { put("savedRouting", it.key) } }
        .put("savedAutoSelect", savedAutoSelect)
        .apply {
            activeServer?.let {
                put("activeServer", JSONObject().put("sub", it.sub).put("profile", it.profile))
            }
        }
        .apply {
            activeChainServer?.let {
                put("activeChainServer", JSONObject().put("sub", it.sub).put("profile", it.profile))
            }
        }

    companion object {
        private fun optSelection(o: JSONObject?, key: String): Selection? = o?.optJSONObject(key)?.let {
            val sub = it.optString("sub")
            val profile = it.optString("profile")
            if (sub.isNotEmpty() && profile.isNotEmpty()) Selection(sub, profile) else null
        }

        fun fromJson(o: JSONObject): WhitelistState = WhitelistState(
            active = o.optBoolean("active", false),
            running = o.optBoolean("running", false),
            mode = NetMode.of(o.optString("mode")) ?: NetMode.Free,
            at = o.optLong("at", 0L),
            next = o.optLong("next", 0L),
            network = o.optString("network"),
            probes = o.optJSONArray("probes")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    a.optJSONObject(i)?.let {
                        Probe(it.optString("host"), it.optInt("ms", -1), it.optBoolean("home", false))
                    }
                }
            }.orEmpty(),
            candidates = o.optJSONArray("candidates")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    a.optJSONObject(i)?.let(WlCandidate::fromJson)
                }
            }.orEmpty(),
            chainActive = o.optBoolean("chainActive", false),
            chainError = o.optString("chainError").takeIf { it.isNotEmpty() },
            savedServer = optSelection(o, "savedServer"),
            savedRouting = o.optString("savedRouting").takeIf { it.isNotEmpty() }?.let { RoutingMode.of(it) },
            savedAutoSelect = o.optBoolean("savedAutoSelect", false),
            activeServer = optSelection(o, "activeServer"),
            activeChainServer = optSelection(o, "activeChainServer")
        )
    }
}

object WhitelistBypass {
    const val ACTION = "dev.yzewe.rynet.WHITELIST"
    const val CHAIN_TAG = "rynet-app0"
    const val CHAIN_PROFILE = "wl-chain"
    private const val FILE = "wl-state.json"
    private const val LOSS_MS = 150
    private const val SLOW_PENALTY = 5000
    private const val SWITCH_MIN_MS = 80
    private const val SWITCH_SHARE = 25

    data class PickResult(val chosen: Selection?, val candidates: List<WlCandidate>)

    private data class ResolvedEntry(
        val sub: Sub,
        val body: String,
        val p: Profile,
        val sel: Selection
    ) {
        val key: String get() = "${sub.id}\u001f${p.remarks}"
    }

    internal fun scoreSample(samples: List<Int>, slow: Boolean, speedBonus: Int = 0): Pair<Int, Int> {
        val ok = samples.filter { it >= 0 }.sorted()
        if (ok.isEmpty()) return -1 to Int.MAX_VALUE
        val median = ok[ok.size / 2]
        val loss = (samples.size - ok.size) * LOSS_MS
        val slowPenalty = if (slow) SLOW_PENALTY else 0
        val score = (median.toLong() + loss + slowPenalty - speedBonus).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return median to score
    }

    internal fun shouldSwitch(
        best: WlCandidate,
        current: WlCandidate?,
        failed: Boolean,
        quick: Boolean,
        margin: Int = SWITCH_MIN_MS
    ): Boolean {
        if (current == null || !current.ok || failed) return true
        if (current.slow && !best.slow) return true
        if (!current.slow && best.slow) return false
        if (quick) return best.score.toLong() + margin < current.score
        val need = maxOf(margin, SWITCH_MIN_MS, (current.score.toLong() * SWITCH_SHARE / 100).toInt())
        return best.score.toLong() + need < current.score
    }

    internal fun chooseBest(
        candidates: List<WlCandidate>,
        current: Selection?,
        failed: Boolean,
        quick: Boolean
    ): Selection? {
        val ranked = candidates.filter { it.ok }.sortedBy { it.score }
        val best = ranked.firstOrNull() ?: return null
        val cur = ranked.firstOrNull { it.selection == current }
        return if (best.selection == current || !shouldSwitch(best, cur, failed, quick)) {
            cur?.selection ?: best.selection
        } else {
            best.selection
        }
    }

    fun pickBestServer(
        ctx: Context,
        settings: Settings,
        current: Selection?,
        service: VpnService? = null,
        prepare: (List<String>) -> Unit = {},
        failed: Boolean = false,
        quick: Boolean = false,
        alive: () -> Boolean = { true }
    ): PickResult {
        val configured = settings.wlServerList()
        if (configured.isEmpty()) return PickResult(null, emptyList())

        val subsById = Subs.list(ctx).associateBy { it.id }
        val bodies = HashMap<String, String>()
        val parsed = HashMap<String, List<Profile>>()
        val resolved = configured.mapNotNull { sel ->
            val sub = subsById[sel.sub] ?: return@mapNotNull null
            val body = bodies.getOrPut(sel.sub) { Subs.body(ctx, sel.sub).orEmpty() }
            if (body.isEmpty()) return@mapNotNull null
            val profiles = parsed.getOrPut(sel.sub) {
                runCatching { Subscription.parse(body) }.getOrDefault(emptyList())
            }
            val p = profiles.byRemarks(sel.profile)?.takeIf { it.supported && !it.placeholder } ?: return@mapNotNull null
            ResolvedEntry(sub, body, p, sel)
        }
        if (resolved.isEmpty()) return PickResult(configured.firstOrNull(), emptyList())
        if (resolved.size == 1 && quick) return PickResult(resolved[0].sel, emptyList())

        val timeout = if (quick) {
            (settings.pingTimeout * 1000).coerceIn(2500, 4000)
        } else {
            (settings.pingTimeout * 1000).coerceIn(3000, 8000)
        }
        runCatching { prepare(resolved.flatMap { it.p.hosts }.distinct()) }
        if (!alive()) return PickResult(current ?: resolved.first().sel, emptyList())
        CaRoots.ensure()
        val tune = Tune.json(ctx, settings, chain = false, exit = null, servers = false).toString()

        val preparedBodies = HashMap<String, JSONObject>()
        for (e in resolved) {
            val prep = ChainConfigBuilder.prepareWlConfig(e.body, e.p.remarks)
            if (prep != null && prep.profileName == ChainConfigBuilder.WL_PRIMARY_PROFILE) {
                runCatching { JSONObject(prep.configJson).put("remarks", e.p.remarks) }.getOrNull()?.let {
                    preparedBodies[e.key] = it
                }
            }
        }

        fun <T> probeVia(
            entries: List<ResolvedEntry>,
            url: String,
            probeTimeout: Int,
            lenient: Boolean,
            read: (Any?) -> T
        ): Map<String, T> {
            if (entries.isEmpty() || !alive()) return emptyMap()
            val sanitizedEntries = entries.filter { it.key in preparedBodies }
            val rawGroups = entries.filterNot { it.key in preparedBodies }.groupBy { it.sub.id }.values.toList()
            val tasks = ArrayList<Pair<String, List<Pair<String, ResolvedEntry>>>>()
            if (sanitizedEntries.isNotEmpty()) {
                val arr = JSONArray()
                val mapped = sanitizedEntries.mapIndexed { idx, entry ->
                    val synName = "wl-cand-$idx"
                    val copy = JSONObject(preparedBodies[entry.key]!!.toString()).put("remarks", synName)
                    arr.put(copy)
                    synName to entry
                }
                tasks += arr.toString() to mapped
            }
            for (group in rawGroups) {
                tasks += group.first().body to group.map { it.p.remarks to it }
            }
            val pool = Executors.newFixedThreadPool(tasks.size.coerceIn(1, 4))
            val waitMs = if (quick) probeTimeout.toLong() + 3000L else probeTimeout * 2L + 6000L
            return try {
                val futures = tasks.map { (pingBody, group) ->
                    pool.submit<Map<String, T>> {
                        if (!alive()) return@submit emptyMap()
                        val names = group.map { it.first }
                        val json = runCatching {
                            JSONObject(
                                Native.ping(
                                    Native.PING_AUTO,
                                    service,
                                    pingBody,
                                    JSONArray(names).toString(),
                                    PingMode.Proxy.code,
                                    names.size.coerceIn(1, settings.pingParallel.coerceAtLeast(1)),
                                    probeTimeout,
                                    null,
                                    url,
                                    tune
                                )
                            )
                        }.getOrNull()
                        if (json == null && lenient) return@submit emptyMap()
                        group.associate { (pingName, e) -> e.key to read(json?.opt(pingName)) }
                    }
                }
                futures.flatMap { f ->
                    runCatching { f.get(waitMs, TimeUnit.MILLISECONDS) }.getOrNull()?.entries.orEmpty()
                }.associate { it.key to it.value }
            } finally {
                pool.shutdownNow()
            }
        }

        val tries = HashMap<String, MutableList<Int>>()
        val first = probeVia(resolved, settings.pingUrl, timeout, lenient = false) { v ->
            (v as? Number)?.toInt()?.let { if (it == 0) 1 else it } ?: -1
        }
        first.forEach { (k, v) -> tries[k] = mutableListOf(v) }

        val answering = resolved.filter { (first[it.key] ?: -1) >= 0 }.sortedBy { first[it.key] ?: Int.MAX_VALUE }
        val topPool = answering.take(4).toMutableList()
        answering.firstOrNull { it.sel == current && it !in topPool }?.let { topPool += it }

        if (!quick && alive() && answering.size > 1) {
            val extra = probeVia(topPool, settings.pingUrl, timeout, lenient = false) { v ->
                (v as? Number)?.toInt()?.let { if (it == 0) 1 else it } ?: -1
            }
            extra.forEach { (k, v) -> tries.getOrPut(k) { mutableListOf() } += v }
        }

        val carryStatus = HashMap<String, AutoSelect.Carry>()
        if (!quick && alive() && answering.size >= 2) {
            val carryTimeout = timeout.coerceAtLeast(AutoSelect.CARRY_MS + 2000)
            val c1 = probeVia(topPool, AutoSelect.CARRY_URL, carryTimeout, lenient = true, AutoSelect::carryOf)
            carryStatus.putAll(c1)
            if (alive()) {
                val unknown = topPool.filter { carryStatus[it.key] == null || carryStatus[it.key] == AutoSelect.Carry.Unknown }
                if (unknown.isNotEmpty()) {
                    val c2 = probeVia(unknown, AutoSelect.CARRY_ALT, carryTimeout, lenient = true, AutoSelect::carryOf)
                    carryStatus.putAll(c2)
                }
            }
        }

        val speeds = if (settings.autoSpeed) {
            SpeedTest.history(ctx).groupBy { it.name }.mapValues { (_, v) -> v.first().download }
        } else {
            emptyMap()
        }

        val candidates = resolved.map { e ->
            val slow = carryStatus[e.key] == AutoSelect.Carry.Slow
            val speedBonus = speeds[e.p.name]?.let { (it / 5).toInt().coerceIn(0, 40) } ?: 0
            val (ms, score) = scoreSample(tries[e.key].orEmpty(), slow = slow, speedBonus = speedBonus)
            WlCandidate(
                sub = e.sub.id,
                profile = e.p.remarks,
                name = e.p.name,
                flag = e.p.flag,
                subTitle = e.sub.info.title.orEmpty(),
                ms = ms,
                score = score,
                slow = slow
            )
        }.sortedWith(compareBy<WlCandidate> { if (it.ok) 0 else 1 }.thenBy { it.score })

        if (alive()) {
            resolved.groupBy { it.sub.id }.forEach { (subId, list) ->
                val map = list.associate { e ->
                    val ms = candidates.firstOrNull { it.selection == e.sel }?.ms ?: -1
                    e.p.remarks to if (ms >= 0) ms else Pings.TIMEOUT
                }
                runCatching { Pings.merge(ctx, subId, map) }
            }
        }

        val picked = chooseBest(candidates, current, failed, quick)
            ?: current?.takeIf { c -> resolved.any { it.sel == c } }
            ?: resolved.first().sel

        return PickResult(picked, candidates)
    }

    fun load(ctx: Context): WhitelistState = Store.read(ctx, FILE)?.let {
        runCatching { WhitelistState.fromJson(JSONObject(it)) }.getOrNull()
    } ?: WhitelistState()

    fun publish(ctx: Context, state: WhitelistState) {
        Store.write(ctx, FILE, state.toJson().toString())
        ctx.sendBroadcast(Intent(ACTION).setPackage(ctx.packageName))
    }

    fun isActive(ctx: Context): Boolean = load(ctx).active

    internal fun isSafeChainRule(line: String): Boolean {
        val trimmed = line.trim().removePrefix("-").trim()
        if (trimmed.isEmpty()) return false
        val parts = trimmed.split(',').map { it.trim() }
        val kind = parts.firstOrNull()?.uppercase().orEmpty()
        if (kind.isEmpty() || kind == "MATCH" || kind == "FINAL") return false
        val value = parts.getOrNull(1).orEmpty()
        if (value.isEmpty()) return false
        return when (kind) {
            "IP-CIDR", "IP-CIDR6" -> {
                val prefix = value.substringAfter('/', "").toIntOrNull()
                prefix == null || prefix > 0
            }

            "GEOIP" -> !value.equals("private", ignoreCase = true) && !value.startsWith("!")

            "GEOSITE" -> !value.startsWith("!")

            else -> true
        }
    }

    fun chainRules(settings: Settings, target: String = CHAIN_TAG): String {
        val out = LinkedHashSet<String>()
        fun addSafe(line: String?) {
            if (line != null && isSafeChainRule(line)) out.add(line)
        }
        val setIds = settings.wlChainSetIds.toSet()
        for (set in settings.sets) {
            if (set.id in setIds) {
                for (line in set.mihomoForced(target)) addSafe(line)
            }
        }
        val ruleKeys = settings.wlChainRuleKeys.toSet()
        for (rule in settings.rules) {
            if (rule.wlKey() in ruleKeys) {
                addSafe(rule.mihomoForced(target))
            }
        }
        if (settings.wlChainSmartRu) {
            for (entry in ModeRules.smart()) {
                if (entry.action != RuleAction.Direct) continue
                when (entry.kind) {
                    ModeEntry.Kind.GeoSite -> addSafe("GEOSITE,${entry.value},$target")
                    ModeEntry.Kind.Suffix -> addSafe("DOMAIN-SUFFIX,${entry.value},$target")
                    ModeEntry.Kind.Full -> addSafe("DOMAIN,${entry.value},$target")
                    ModeEntry.Kind.Keyword -> addSafe("DOMAIN-KEYWORD,${entry.value},$target")
                    ModeEntry.Kind.Regex -> addSafe("DOMAIN-REGEX,${entry.value},$target")
                    ModeEntry.Kind.GeoIp -> if (entry.value != "private") addSafe("GEOIP,${entry.value},$target,no-resolve")
                    ModeEntry.Kind.Cidr -> addSafe("IP-CIDR,${entry.value},$target,no-resolve")
                    ModeEntry.Kind.App, ModeEntry.Kind.Protocol -> {}
                }
            }
        }
        return out.joinToString("\n")
    }

    private fun validateChainConfig(validationJson: String): String? {
        return try {
            val arr = JSONArray(Native.describe(validationJson))
            val first = arr.optJSONObject(0) ?: return tr("Ядро не распознало конфиг цепочки", "Core could not parse chain config")
            if (first.optBoolean("supported", false)) {
                null
            } else {
                first.optString("reason")
                    .takeIf { it.isNotBlank() }
                    ?: tr("Сервер цепочки несовместим с обходом БС", "Chain server is incompatible with whitelist bypass")
            }
        } catch (_: UnsatisfiedLinkError) {
            null
        } catch (e: Throwable) {
            e.message?.takeIf { it.isNotBlank() } ?: e.toString()
        }
    }

    fun buildChain(ctx: Context, settings: Settings, wlSel: Selection): ChainConfigBuilder.Result {
        val ruSel = settings.wlChainServer() ?: return ChainConfigBuilder.Result.None
        if (ruSel == wlSel) return ChainConfigBuilder.Result.None
        val rules = chainRules(settings, CHAIN_TAG)
        if (rules.isBlank()) return ChainConfigBuilder.Result.None

        val wlBody = Subs.body(ctx, wlSel.sub)
            ?: return ChainConfigBuilder.Result.Error(
                tr("Сервер обхода БС не найден", "Whitelist bypass server not found")
            )
        val ruBody = Subs.body(ctx, ruSel.sub)
            ?: return ChainConfigBuilder.Result.Error(
                tr("Сервер цепочки (РФ) не найден", "Chain server (RU) not found")
            )
        val ruProfile = runCatching { Subscription.parse(ruBody) }.getOrNull()?.byRemarks(ruSel.profile)
            ?: return ChainConfigBuilder.Result.Error(
                tr("Профиль «${ruSel.profile}» для цепочки не найден", "Chain profile \"${ruSel.profile}\" not found")
            )
        if (!ruProfile.supported) {
            return ChainConfigBuilder.Result.Error(
                tr("Сервер цепочки «${ruProfile.name}» не поддерживается", "Chain server \"${ruProfile.name}\" is not supported")
            )
        }
        if (AutoSelect.isUdp(ruProfile)) {
            return ChainConfigBuilder.Result.Error(
                tr(
                    "«${ruProfile.name}» использует UDP (Hysteria/QUIC) — для выхода цепочки нужен TCP-сервер",
                    "\"${ruProfile.name}\" uses UDP (Hysteria/QUIC) — pick a TCP server for the chain exit"
                )
            )
        }

        val wlPings = runCatching { Pings.forSub(ctx, wlSel.sub).results }.getOrDefault(emptyMap())
        val ruPings = runCatching { Pings.forSub(ctx, ruSel.sub).results }.getOrDefault(emptyMap())
        val wlEndpoint = ChainConfigBuilder.extractOutboundAndAux(wlBody, wlSel.profile, wlPings, hopPrefix = "wl-hop-")
            ?: return ChainConfigBuilder.Result.Error(
                tr("Не удалось разобрать конфиг сервера обхода БС", "Could not parse whitelist bypass server config")
            )
        val ruEndpoint = ChainConfigBuilder.extractOutboundAndAux(ruBody, ruSel.profile, ruPings, hopPrefix = "ru-hop-")
            ?: return ChainConfigBuilder.Result.Error(
                tr("Не удалось разобрать конфиг сервера цепочки", "Could not parse chain server config")
            )

        val composed = ChainConfigBuilder.composeXrayConfig(
            wlOutbound = wlEndpoint.outbound,
            ruOutbound = ruEndpoint.outbound,
            wlAuxOutbounds = wlEndpoint.auxOutbounds,
            profileName = CHAIN_PROFILE,
            ruAuxOutbounds = ruEndpoint.auxOutbounds,
            pinTag = CHAIN_TAG
        )
        return when (composed) {
            is ChainConfigBuilder.Result.Ok -> {
                val err = validateChainConfig(composed.validationConfigJson)
                if (err != null) {
                    ChainConfigBuilder.Result.Error(
                        tr("Цепочка РФ несовместима: $err", "RU chain incompatible: $err")
                    )
                } else {
                    composed.copy(
                        userRules = rules,
                        chainServer = ruSel,
                        chainProfile = ruProfile
                    )
                }
            }

            else -> composed
        }
    }

    fun probeNetwork(
        ctx: Context,
        settings: Settings,
        network: Network?,
        quick: Boolean = false,
        confirmWhitelist: Boolean = false,
        alive: () -> Boolean = { true }
    ): Triple<NetMode, List<Probe>, String> {
        val netName = AutoSelect.network(ctx, network)
        val homeHosts = AutoSelect.hosts(settings.wlHome)
        val freeHosts = AutoSelect.hosts(settings.wlFree)
        val timeout = if (quick) 2500 else 3500
        var probes = AutoSelect.probe(network, homeHosts, freeHosts, timeout = timeout, early = quick, alive = alive)
        var mode = AutoSelect.classify(probes)
        if (confirmWhitelist && mode == NetMode.Whitelist && alive()) {
            val again = AutoSelect.probe(network, emptyList(), freeHosts, timeout = 3500, alive = alive)
            if (again.any { it.ok }) {
                probes = probes.filter { it.home } + again
                mode = NetMode.Free
            }
        }
        return Triple(mode, probes, netName)
    }
}
