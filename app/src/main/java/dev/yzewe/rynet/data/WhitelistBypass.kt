package dev.yzewe.rynet.data

import android.content.Context
import android.content.Intent
import android.net.Network
import dev.yzewe.rynet.tr
import org.json.JSONArray
import org.json.JSONObject

data class WhitelistState(
    val active: Boolean = false,
    val running: Boolean = false,
    val mode: NetMode = NetMode.Free,
    val at: Long = 0L,
    val next: Long = 0L,
    val network: String = "",
    val probes: List<Probe> = emptyList(),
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

    fun load(ctx: Context): WhitelistState = Store.read(ctx, FILE)?.let {
        runCatching { WhitelistState.fromJson(JSONObject(it)) }.getOrNull()
    } ?: WhitelistState()

    fun publish(ctx: Context, state: WhitelistState) {
        Store.write(ctx, FILE, state.toJson().toString())
        ctx.sendBroadcast(Intent(ACTION).setPackage(ctx.packageName))
    }

    fun isActive(ctx: Context): Boolean = load(ctx).active

    fun chainRules(settings: Settings, target: String = CHAIN_TAG): String {
        val out = LinkedHashSet<String>()
        val setIds = settings.wlChainSetIds.toSet()
        for (set in settings.sets) {
            if (set.id in setIds) {
                out.addAll(set.mihomoForced(target))
            }
        }
        val ruleKeys = settings.wlChainRuleKeys.toSet()
        for (rule in settings.rules) {
            if (rule.wlKey() in ruleKeys) {
                rule.mihomoForced(target)?.let { out.add(it) }
            }
        }
        if (settings.wlChainSmartRu) {
            for (entry in ModeRules.smart()) {
                if (entry.action != RuleAction.Direct) continue
                when (entry.kind) {
                    ModeEntry.Kind.GeoSite -> out.add("GEOSITE,${entry.value},$target")
                    ModeEntry.Kind.Suffix -> out.add("DOMAIN-SUFFIX,${entry.value},$target")
                    ModeEntry.Kind.Full -> out.add("DOMAIN,${entry.value},$target")
                    ModeEntry.Kind.Keyword -> out.add("DOMAIN-KEYWORD,${entry.value},$target")
                    ModeEntry.Kind.Regex -> out.add("DOMAIN-REGEX,${entry.value},$target")
                    ModeEntry.Kind.GeoIp -> if (entry.value != "private") out.add("GEOIP,${entry.value},$target,no-resolve")
                    ModeEntry.Kind.Cidr -> out.add("IP-CIDR,${entry.value},$target,no-resolve")
                    ModeEntry.Kind.App, ModeEntry.Kind.Protocol -> {}
                }
            }
        }
        return out.joinToString("\n")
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

        val wlOutbound = ChainConfigBuilder.extractOutboundJson(wlBody, wlSel.profile)
            ?: return ChainConfigBuilder.Result.Error(
                tr("Не удалось разобрать конфиг сервера обхода БС", "Could not parse whitelist bypass server config")
            )
        val ruOutbound = ChainConfigBuilder.extractOutboundJson(ruBody, ruSel.profile)
            ?: return ChainConfigBuilder.Result.Error(
                tr("Не удалось разобрать конфиг сервера цепочки", "Could not parse chain server config")
            )
        val wlDialer = wlOutbound.optJSONObject("streamSettings")?.optJSONObject("sockopt")?.optString("dialerProxy").orEmpty()
        val wlAux = if (wlDialer.isNotEmpty()) ChainConfigBuilder.extractAuxOutbounds(wlBody, wlSel.profile, wlDialer) else emptyList()

        val composed = ChainConfigBuilder.composeXrayConfig(wlOutbound, ruOutbound, wlAux, CHAIN_PROFILE)
        return when (composed) {
            is ChainConfigBuilder.Result.Ok -> composed.copy(
                userRules = rules,
                chainServer = ruSel,
                chainProfile = ruProfile
            )
            else -> composed
        }
    }

    fun probeNetwork(
        ctx: Context,
        settings: Settings,
        network: Network?,
        quick: Boolean = false,
        confirmWhitelist: Boolean = false
    ): Triple<NetMode, List<Probe>, String> {
        val netName = AutoSelect.network(ctx, network)
        val homeHosts = AutoSelect.hosts(settings.wlHome)
        val freeHosts = AutoSelect.hosts(settings.wlFree)
        var probes = AutoSelect.probe(network, homeHosts, freeHosts, early = quick)
        var mode = AutoSelect.classify(probes)
        if (confirmWhitelist && mode == NetMode.Whitelist) {
            val again = AutoSelect.probe(network, emptyList(), freeHosts)
            if (again.any { it.ok }) {
                probes = probes.filter { it.home } + again
                mode = NetMode.Free
            }
        }
        return Triple(mode, probes, netName)
    }
}
