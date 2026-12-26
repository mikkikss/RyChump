package dev.yzewe.rynet.data

import dev.yzewe.rynet.core.Native
import dev.yzewe.rynet.tr
import java.net.URLDecoder
import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject

object ChainConfigBuilder {
    const val WL_PRIMARY_PROFILE = "wl-primary"

    data class PreparedWlConfig(
        val configJson: String,
        val profileName: String,
        val routingMode: RoutingMode,
        val exitTag: String?,
        val hasBalancer: Boolean
    )

    data class ExtractedChainEndpoint(
        val outbound: JSONObject,
        val auxOutbounds: List<JSONObject>
    )

    sealed class Result {
        data class Ok(
            val configJson: String,
            val profileName: String,
            val userRules: String,
            val chainServer: Selection,
            val chainProfile: Profile?,
            val validationConfigJson: String = configJson
        ) : Result()

        data class Error(val reason: String) : Result()

        data object None : Result()
    }

    private val UNSUPPORTED_EXIT_PROTOCOLS = setOf(
        "hysteria",
        "hysteria2",
        "hy2",
        "tuic",
        "wireguard",
        "amneziawg",
        "awg"
    )

    private val NON_PROXY_PROTOCOLS = setOf("", "freedom", "blackhole", "dns", "loopback")

    private val CANONICAL_KEYS: Map<String, String> = (
        "remarks outbounds routing dns burstObservatory observatory policy meta serverDescription " +
            "tag protocol settings streamSettings mux proxySettings transportLayer enabled " +
            "xudpProxyUDP443 method network security tlsSettings realitySettings tcpSettings " +
            "rawSettings xhttpSettings splithttpSettings grpcSettings wsSettings httpupgradeSettings " +
            "hysteriaSettings finalmask sockopt serverName alpn fingerprint allowInsecure " +
            "pinnedPeerCertSha256 verifyPeerCertByName spiderX publicKey password mldsa65Verify " +
            "shortId header initial_windows_size initialWindowsSize serviceName authority multiMode " +
            "userAgent user_agent idle_timeout health_check_timeout permit_without_stream path host " +
            "headers heartbeatPeriod auth udpIdleTimeout tcp udp quicParams type congestion " +
            "bbrProfile brutalUp brutalDown udpHop ports interval initStreamReceiveWindow " +
            "maxStreamReceiveWindow initConnectionReceiveWindow maxConnectionReceiveWindow " +
            "maxIdleTimeout keepAlivePeriod disablePathMTUDiscovery tcpKeepAliveIdle " +
            "tcpKeepAliveInterval tcpMaxSeg tcpUserTimeout tcpWindowClamp tcpCongestion " +
            "domainStrategy dialerProxy happyEyeballs tryDelayMs prioritizeIPv6 interleave " +
            "maxConcurrentTry vnext address port users id encryption flow version servers " +
            "fragment packets length maxSplit inboundTag response nonIPQuery blockTypes rules " +
            "domain domains ip sourcePort outboundTag balancerTag balancers selector strategy " +
            "fallbackTag hosts queryStrategy skipFallback finalQuery timeoutMs disableFallback " +
            "disableFallbackIfMatch disableCache levels connIdle maxRTT baselines expected " +
            "tolerance costs match regexp value probeURL subjectSelector pingConfig destination " +
            "sampleCount expectedIPs expectIPs unexpectedIPs serveStale serveExpiredTTL " +
            "enableParallelQuery clientIp useSystemHosts downloadSettings extra mode processName process"
        ).split(' ')
        .filter { it.isNotEmpty() }
        .associateBy { it.lowercase() }

    private val RU_DNS_PREFIXES = listOf(
        "77.88.8.",
        "195.208.4.",
        "195.208.5.",
        "2a02:6b8::feed:"
    )

    private val RU_DOMAIN_HINTS = listOf(
        "geosite:category-ru",
        "geosite:ru",
        "domain:ru",
        "domain:su",
        "domain:xn--p1ai",
        "domain:yandex",
        "domain:vk",
        "domain:mail.ru",
        "domain:ok.ru"
    )

    fun isUnsupportedExitProtocol(protocol: String): Boolean = protocol.trim().lowercase() in UNSUPPORTED_EXIT_PROTOCOLS

    fun isRussianDnsAddress(raw: String): Boolean {
        val cleaned = raw.trim().lowercase()
        if (cleaned.isEmpty()) return false
        val noScheme = cleaned.substringAfter("://", cleaned)
        val noPlus = noScheme.substringAfter("+", noScheme)
        val hostPort = noPlus.substringBefore('/').substringBefore('?')
        val host = if (hostPort.startsWith("[")) {
            hostPort.substringAfter('[').substringBefore(']')
        } else if (hostPort.count { it == ':' } == 1) {
            hostPort.substringBefore(':')
        } else {
            hostPort
        }
        if (host.isEmpty()) return false
        if (RU_DNS_PREFIXES.any { host.startsWith(it) }) return true
        if (host.endsWith(".ru") || host.endsWith(".su") || host.endsWith(".xn--p1ai")) return true
        if (host.contains("yandex") || host.contains("skydns")) return true
        return false
    }

    fun isLocalhostDnsAddress(raw: String): Boolean {
        val cleaned = raw.trim().lowercase()
        return cleaned == "localhost" || cleaned == "localhost:53" || cleaned == "local"
    }

    fun isXhttpHttp3(outbound: JSONObject): Boolean {
        val norm = normalizeJsonObject(outbound)
        val stream = norm.optJSONObject("streamSettings") ?: return false
        if (streamIsXhttpHttp3(stream)) return true
        for (dl in downloadSettingsObjects(stream)) {
            if (streamIsXhttpHttp3(dl)) return true
        }
        return false
    }

    private fun streamIsXhttpHttp3(stream: JSONObject): Boolean {
        val net = stream.optString("network").trim().lowercase()
        if (net != "xhttp" && net != "splithttp") return false
        val sec = stream.optString("security").trim().lowercase()
        if (sec != "tls") return false
        val tls = stream.optJSONObject("tlsSettings") ?: return false
        val alpn = readStringList(tls.opt("alpn")).map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return alpn == listOf("h3")
    }

    /**
     * Sanitizes a Whitelist Bypass primary profile so that:
     * 1. Normal direct/RU rules inside the WL JSON config are stripped (never leaking to direct under whitelists).
     * 2. Multi-outbound cascades (e.g. [ru-relay, fi-exit]) keep their true exit outbound instead of falling onto
     *    outbounds[0] (which is often a Russian relay when RoutingMode.Global discards routing.rules!).
     * 3. Balancer WL configs keep their routing.balancers + observatory intact while removing all direct rules.
     * 4. Broken/Russian/ISP DNS servers inside the WL config are sanitized so DNS doesn't loop into rynet-app0.
     */
    fun prepareWlConfig(body: String, remarks: String): PreparedWlConfig? {
        val obj = findXrayConfigObject(body, remarks)
        if (obj == null) {
            if (isSingBoxBalancer(body, remarks)) {
                return PreparedWlConfig(
                    configJson = body,
                    profileName = remarks,
                    routingMode = RoutingMode.Subscription,
                    exitTag = null,
                    hasBalancer = true
                )
            }
            return null
        }

        val sanitized = normalizeJsonObject(obj)
        val outbounds = sanitized.optJSONArray("outbounds") ?: return null
        val memberTag = Profile.parentOf(remarks)?.let { remarks.substringAfter(Profile.MEMBER_SEP) }
        val target = resolveExitTarget(sanitized, memberTag) ?: return null

        val routing = sanitized.optJSONObject("routing") ?: JSONObject().also { sanitized.put("routing", it) }

        if (target.balancerTag != null && memberTag == null) {
            routing.put(
                "rules",
                JSONArray().put(
                    JSONObject()
                        .put("type", "field")
                        .put("network", "tcp,udp")
                        .put("balancerTag", target.balancerTag)
                )
            )
            ensureDirectAndBlock(outbounds)
            sanitizeWlDns(sanitized)
            sanitized.put("remarks", WL_PRIMARY_PROFILE)
            return PreparedWlConfig(
                configJson = sanitized.toString(),
                profileName = WL_PRIMARY_PROFILE,
                routingMode = RoutingMode.Subscription,
                exitTag = target.exitTag,
                hasBalancer = true
            )
        }

        val exitTag = target.exitTag ?: return null
        routing.remove("balancers")

        val list = (0 until outbounds.length()).mapNotNull { outbounds.optJSONObject(it) }.toMutableList()
        val exitIndex = list.indexOfFirst { it.optString("tag") == exitTag }
        if (exitIndex < 0) return null

        // If another outbound (such as an entry relay) is literally named "proxy" while exitTag != "proxy",
        // rename that other outbound so Rust's Profile::main_outbound() (which checks tag == "proxy" first)
        // resolves to our true exitTag at index 0.
        if (exitTag != "proxy" && list.any { it.optString("tag") == "proxy" }) {
            val usedTags = list.map { it.optString("tag") }.toSet()
            var renamed = "wl-orig-proxy"
            var n = 2
            while (renamed in usedTags) {
                renamed = "wl-orig-proxy-$n"
                n++
            }
            for (ob in list) {
                if (ob.optString("tag") == "proxy") ob.put("tag", renamed)
                rewriteOutboundRefs(ob) { ref -> if (ref == "proxy") renamed else ref }
            }
        }

        val exitOb = list.removeAt(exitIndex)
        list.add(0, exitOb)
        val reordered = JSONArray()
        for (ob in list) reordered.put(ob)
        ensureDirectAndBlock(reordered)
        sanitized.put("outbounds", reordered)

        routing.put(
            "rules",
            JSONArray().put(
                JSONObject()
                    .put("type", "field")
                    .put("network", "tcp,udp")
                    .put("outboundTag", exitTag)
            )
        )

        sanitizeWlDns(sanitized)
        sanitized.put("remarks", WL_PRIMARY_PROFILE)

        return PreparedWlConfig(
            configJson = sanitized.toString(),
            profileName = WL_PRIMARY_PROFILE,
            routingMode = RoutingMode.Subscription,
            exitTag = exitTag,
            hasBalancer = false
        )
    }

    fun extractOutboundAndAux(
        body: String,
        remarks: String,
        pings: Map<String, Int> = emptyMap(),
        hopPrefix: String = "wl-hop-"
    ): ExtractedChainEndpoint? {
        val fromXray = extractFromXrayJson(body, remarks, pings, hopPrefix)
        if (fromXray != null) return fromXray

        val nativeJson = runCatching {
            val details = Native.details(body, remarks)
            JSONObject(details).optString("json").takeIf { it.isNotBlank() }?.let { normalizeJsonObject(JSONObject(it)) }
        }.getOrNull() ?: return null
        return ExtractedChainEndpoint(nativeJson, emptyList())
    }

    fun extractOutboundJson(body: String, remarks: String): JSONObject? {
        val fromXray = extractFromXrayJson(body, remarks)
        if (fromXray != null) return fromXray.outbound
        return runCatching {
            val details = Native.details(body, remarks)
            JSONObject(details).optString("json").takeIf { it.isNotBlank() }?.let { normalizeJsonObject(JSONObject(it)) }
        }.getOrNull()
    }

    fun extractAuxOutbounds(
        body: String,
        remarks: String,
        startTag: String,
        hopPrefix: String = "wl-hop-"
    ): List<JSONObject> {
        if (startTag.isBlank()) return emptyList()
        val configObj = findXrayConfigObject(body, remarks) ?: return emptyList()
        val norm = normalizeJsonObject(configObj)
        val outbounds = norm.optJSONArray("outbounds") ?: return emptyList()
        val byTag = HashMap<String, JSONObject>()
        for (i in 0 until outbounds.length()) {
            val ob = outbounds.optJSONObject(i) ?: continue
            val tag = ob.optString("tag")
            if (tag.isNotEmpty()) byTag[tag] = ob
        }
        return collectAuxOutbounds(byTag, listOf(startTag), hopPrefix)
    }

    fun composeXrayConfig(
        wlOutbound: JSONObject,
        ruOutbound: JSONObject,
        wlAuxOutbounds: List<JSONObject> = emptyList(),
        profileName: String = WhitelistBypass.CHAIN_PROFILE,
        ruAuxOutbounds: List<JSONObject> = emptyList(),
        pinTag: String = ""
    ): Result {
        val ruNorm = normalizeJsonObject(ruOutbound)
        val wlNorm = normalizeJsonObject(wlOutbound)

        val ruProto = ruNorm.optString("protocol")
        if (isUnsupportedExitProtocol(ruProto)) {
            return Result.Error(
                tr(
                    "Hysteria 2 / UDP нельзя использовать как второй узел цепочки — выберите TCP-сервер",
                    "Hysteria 2 / UDP cannot be used as the chain exit — pick a TCP server"
                )
            )
        }
        if (isXhttpHttp3(ruNorm)) {
            return Result.Error(
                tr(
                    "Сервер цепочки использует XHTTP HTTP/3 (QUIC) — выберите TCP/H2-сервер",
                    "Chain server uses XHTTP HTTP/3 (QUIC) — pick a TCP/H2 server"
                )
            )
        }

        val validationJson = buildComposedJson(
            wlBase = wlNorm,
            ruBase = ruNorm,
            wlAux = wlAuxOutbounds,
            ruAux = ruAuxOutbounds,
            profileName = profileName,
            pinTag = ""
        )
        val runtimeJson = if (pinTag.isBlank()) {
            validationJson
        } else {
            buildComposedJson(
                wlBase = wlNorm,
                ruBase = ruNorm,
                wlAux = wlAuxOutbounds,
                ruAux = ruAuxOutbounds,
                profileName = profileName,
                pinTag = pinTag
            )
        }

        return Result.Ok(
            configJson = runtimeJson,
            profileName = profileName,
            userRules = "",
            chainServer = Selection("", ""),
            chainProfile = null,
            validationConfigJson = validationJson
        )
    }

    private fun buildComposedJson(
        wlBase: JSONObject,
        ruBase: JSONObject,
        wlAux: List<JSONObject>,
        ruAux: List<JSONObject>,
        profileName: String,
        pinTag: String
    ): String {
        val ru = JSONObject(ruBase.toString())
        val wl = JSONObject(wlBase.toString())
        val wlEntryTag = "wl-entry"
        val pinPrefix = if (pinTag.isBlank()) "" else "$pinTag-"

        // Normalize proxySettings on wl and aux outbounds into canonical streamSettings.sockopt.dialerProxy
        foldProxySettingsIntoStream(wl)
        val wlAuxCopies = wlAux.map { copy ->
            normalizeJsonObject(copy).also { foldProxySettingsIntoStream(it) }
        }
        val wlAuxTags = wlAuxCopies.map { it.optString("tag") }.toSet()

        // Preserve any proxy hops on the RU chain server (dropping freedom/fragment hops because fragmenting
        // inside an outer proxy tunnel is unsupported/meaningless). Never let stale proxySettings wipe
        // ru's own streamSettings when replacing dialerProxy!
        val ruOrigDialer = primaryDialerProxy(ru)
        ru.remove("proxySettings")
        val ruProxyAux = ruAux
            .map { normalizeJsonObject(it).also { copy -> foldProxySettingsIntoStream(copy) } }
            .filter { it.optString("protocol").lowercase() !in NON_PROXY_PROTOCOLS }
        val ruAuxTags = ruProxyAux.map { it.optString("tag") }.toSet()

        val ruDialerTarget = if (!ruOrigDialer.isNullOrEmpty() && "ru-hop-$ruOrigDialer" in ruAuxTags) {
            "ru-hop-$ruOrigDialer"
        } else {
            wlEntryTag
        }

        ru.put("tag", "proxy")
        ru.remove("proxySettings")
        val ruStream = ensureObject(ru, "streamSettings")
        val ruSockopt = ensureObject(ruStream, "sockopt")
        ruSockopt.put("dialerProxy", ruDialerTarget)
        ruSockopt.remove("domainStrategy")
        for (dl in downloadSettingsObjects(ruStream)) {
            val dlSockopt = ensureObject(dl, "sockopt")
            dlSockopt.put("dialerProxy", "$pinPrefix$ruDialerTarget")
            dlSockopt.remove("domainStrategy")
        }

        // Chain the leaf RU proxy hop(s) onto wl-entry
        for (aux in ruProxyAux) {
            aux.remove("proxySettings")
            val auxStream = ensureObject(aux, "streamSettings")
            val auxSockopt = ensureObject(auxStream, "sockopt")
            val cur = auxSockopt.optString("dialerProxy")
            val next = if (cur.isNotEmpty() && cur in ruAuxTags) cur else wlEntryTag
            auxSockopt.put("dialerProxy", next)
            auxSockopt.remove("domainStrategy")
            for (dl in downloadSettingsObjects(auxStream)) {
                val dlSockopt = ensureObject(dl, "sockopt")
                val dlCur = dlSockopt.optString("dialerProxy")
                val dlNext = if (dlCur.isNotEmpty() && dlCur in ruAuxTags) dlCur else next
                dlSockopt.put("dialerProxy", "$pinPrefix$dlNext")
                dlSockopt.remove("domainStrategy")
            }
        }

        wl.put("tag", wlEntryTag)
        wl.remove("proxySettings")
        val wlStream = wl.optJSONObject("streamSettings")
        val wlSockopt = wlStream?.optJSONObject("sockopt")
        val wlDialer = wlSockopt?.optString("dialerProxy").orEmpty()
        if (wlDialer.isNotEmpty()) {
            val mapped = if (wlDialer in wlAuxTags) wlDialer else "wl-hop-$wlDialer"
            if (mapped in wlAuxTags) {
                wlSockopt?.put("dialerProxy", mapped)
            } else {
                wlSockopt?.remove("dialerProxy")
            }
        }
        if (wlStream != null) {
            for (dl in downloadSettingsObjects(wlStream)) {
                val dlSockopt = dl.optJSONObject("sockopt") ?: continue
                val d = dlSockopt.optString("dialerProxy")
                if (d.isNotEmpty()) {
                    val mapped = if (d in wlAuxTags) d else "wl-hop-$d"
                    if (mapped in wlAuxTags) {
                        dlSockopt.put("dialerProxy", "$pinPrefix$mapped")
                    } else {
                        dlSockopt.remove("dialerProxy")
                    }
                }
            }
        }

        for (aux in wlAuxCopies) {
            aux.remove("proxySettings")
            val auxStream = aux.optJSONObject("streamSettings") ?: continue
            for (dl in downloadSettingsObjects(auxStream)) {
                val dlSockopt = dl.optJSONObject("sockopt") ?: continue
                val d = dlSockopt.optString("dialerProxy")
                if (d.isNotEmpty()) {
                    val mapped = if (d in wlAuxTags) d else "wl-hop-$d"
                    if (mapped in wlAuxTags) {
                        dlSockopt.put("dialerProxy", "$pinPrefix$mapped")
                    } else {
                        dlSockopt.remove("dialerProxy")
                    }
                }
            }
        }

        val outbounds = JSONArray()
            .put(ru)
        for (aux in ruProxyAux) outbounds.put(aux)
        outbounds.put(wl)
        for (aux in wlAuxCopies) outbounds.put(aux)
        outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
        outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))

        return JSONObject()
            .put("remarks", profileName)
            .put("outbounds", outbounds)
            .toString()
    }

    private data class ExitTarget(
        val exitTag: String?,
        val balancerTag: String? = null
    )

    private fun resolveExitTarget(
        configObj: JSONObject,
        memberTag: String?,
        pings: Map<String, Int> = emptyMap(),
        parentRemarks: String = ""
    ): ExitTarget? {
        val outbounds = configObj.optJSONArray("outbounds") ?: return null
        val list = (0 until outbounds.length()).mapNotNull { outbounds.optJSONObject(it) }
        val byTag = LinkedHashMap<String, JSONObject>()
        val proxies = ArrayList<JSONObject>()
        for (ob in list) {
            val tag = ob.optString("tag")
            if (tag.isNotEmpty() && tag !in byTag) byTag[tag] = ob
            val proto = ob.optString("protocol").lowercase()
            if (proto !in NON_PROXY_PROTOCOLS) proxies += ob
        }
        if (proxies.isEmpty()) return null
        val proxyTags = proxies.map { it.optString("tag") }.filter { it.isNotEmpty() }.toSet()

        if (!memberTag.isNullOrEmpty() && memberTag in proxyTags) {
            return ExitTarget(exitTag = memberTag)
        }

        // Collect all tags referenced as dialerProxy / proxySettings / downloadSettings hops by any proxy outbound
        val referencedAsHop = HashSet<String>()
        for (ob in proxies) {
            for (ref in outboundRefs(ob)) {
                if (ref.isNotEmpty()) referencedAsHop += ref
            }
        }

        // Parse balancers from routing.balancers
        val routing = configObj.optJSONObject("routing")
        val balancers = LinkedHashMap<String, List<String>>()
        routing?.optJSONArray("balancers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val bTag = b.optString("tag")
                if (bTag.isEmpty()) continue
                val selectors = readStringList(b.opt("selector"))
                val matched = proxies
                    .map { it.optString("tag") }
                    .filter { t -> t.isNotEmpty() && selectors.any { sel -> t.startsWith(sel) } }
                if (matched.isNotEmpty()) balancers[bTag] = matched
            }
        }

        fun pickBalancerMember(members: List<String>): String {
            val preferred = members.filter { it !in referencedAsHop }.ifEmpty { members }
            if (pings.isNotEmpty()) {
                val best = preferred
                    .mapNotNull { tag ->
                        val ms = pings["$parentRemarks${Profile.MEMBER_SEP}$tag"] ?: pings[tag]
                        if (ms != null && ms >= 0) tag to ms else null
                    }
                    .minByOrNull { it.second }
                    ?.first
                if (best != null) return best
            }
            return preferred.first()
        }

        // Check routing.rules for a catch-all rule pointing to a balancer or proxy outbound
        val rules = routing?.optJSONArray("rules")
        if (rules != null) {
            for (i in 0 until rules.length()) {
                val r = rules.optJSONObject(i) ?: continue
                if (!isCatchAllRule(r)) continue
                val bTag = r.optString("balancerTag")
                if (bTag.isNotEmpty() && bTag in balancers) {
                    return ExitTarget(exitTag = pickBalancerMember(balancers[bTag]!!), balancerTag = bTag)
                }
                val oTag = r.optString("outboundTag")
                if (oTag.isNotEmpty() && oTag in proxyTags) {
                    return ExitTarget(exitTag = oTag)
                }
            }
            // If no catch-all rule matched, check if any non-direct rule targets a balancer
            for (i in 0 until rules.length()) {
                val r = rules.optJSONObject(i) ?: continue
                val bTag = r.optString("balancerTag")
                if (bTag.isNotEmpty() && bTag in balancers) {
                    return ExitTarget(exitTag = pickBalancerMember(balancers[bTag]!!), balancerTag = bTag)
                }
            }
        }

        // Otherwise pick the outermost exit outbound (NEVER a hop/relay referenced by another proxy outbound!)
        if ("proxy" in proxyTags && "proxy" !in referencedAsHop) {
            return ExitTarget(exitTag = "proxy")
        }
        val leafExit = proxies.firstOrNull { ob ->
            val t = ob.optString("tag")
            t.isNotEmpty() && t !in referencedAsHop
        }
        if (leafExit != null) {
            return ExitTarget(exitTag = leafExit.optString("tag"))
        }
        if (balancers.isNotEmpty()) {
            val first = balancers.entries.first()
            return ExitTarget(exitTag = pickBalancerMember(first.value), balancerTag = first.key)
        }
        val fallback = proxies.firstOrNull { it.optString("tag") == "proxy" } ?: proxies.first()
        return ExitTarget(exitTag = fallback.optString("tag").ifEmpty { null })
    }

    private fun isCatchAllRule(rule: JSONObject): Boolean {
        val restrictiveKeys = listOf("domain", "domains", "ip", "port", "sourcePort", "protocol", "inboundTag", "processName", "process")
        for (k in restrictiveKeys) {
            val v = rule.opt(k) ?: continue
            if (v == JSONObject.NULL) continue
            when (v) {
                is JSONArray -> if (v.length() > 0) return false
                is String -> if (v.isNotBlank()) return false
                else -> return false
            }
        }
        return true
    }

    private fun extractFromXrayJson(
        body: String,
        remarks: String,
        pings: Map<String, Int> = emptyMap(),
        hopPrefix: String = "wl-hop-"
    ): ExtractedChainEndpoint? {
        val obj = findXrayConfigObject(body, remarks) ?: return null
        val norm = normalizeJsonObject(obj)
        val outbounds = norm.optJSONArray("outbounds") ?: return null
        val byTag = LinkedHashMap<String, JSONObject>()
        for (i in 0 until outbounds.length()) {
            val ob = outbounds.optJSONObject(i) ?: continue
            val tag = ob.optString("tag")
            if (tag.isNotEmpty() && tag !in byTag) byTag[tag] = ob
        }
        val parentRemarks = Profile.parentOf(remarks) ?: remarks
        val memberTag = Profile.parentOf(remarks)?.let { remarks.substringAfter(Profile.MEMBER_SEP) }
        val target = resolveExitTarget(norm, memberTag, pings, parentRemarks) ?: return null
        val exitTag = target.exitTag ?: return null
        val main = byTag[exitTag] ?: return null
        val mainCopy = JSONObject(main.toString())
        foldProxySettingsIntoStream(mainCopy)
        val initialRefs = outboundRefs(mainCopy)
        val aux = collectAuxOutbounds(byTag, initialRefs, hopPrefix)
        return ExtractedChainEndpoint(mainCopy, aux)
    }

    private fun collectAuxOutbounds(
        byTag: Map<String, JSONObject>,
        startTags: List<String>,
        hopPrefix: String
    ): List<JSONObject> {
        val collected = mutableListOf<JSONObject>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        for (t in startTags) {
            if (t.isNotEmpty() && visited.add(t)) queue.addLast(t)
        }
        while (queue.isNotEmpty()) {
            val tag = queue.removeFirst()
            val ob = byTag[tag] ?: continue
            val proto = ob.optString("protocol").lowercase()
            if (proto == "blackhole" || proto == "dns" || proto == "loopback") continue
            val copy = normalizeJsonObject(ob)
            foldProxySettingsIntoStream(copy)
            copy.put("tag", "$hopPrefix$tag")

            val refs = outboundRefs(copy)
            for (next in refs) {
                if (next.isNotEmpty() && next in byTag && visited.add(next)) {
                    queue.addLast(next)
                }
            }
            rewriteOutboundRefs(copy) { ref ->
                if (ref.isNotEmpty() && ref in byTag) "$hopPrefix$ref" else null
            }
            collected += copy
        }
        return collected
    }

    private fun foldProxySettingsIntoStream(ob: JSONObject) {
        val ps = ob.optJSONObject("proxySettings") ?: return
        val psTag = ps.optString("tag").trim()
        val transportLayer = ps.optBoolean("transportLayer", false)
        ob.remove("proxySettings")
        if (psTag.isEmpty()) return
        if (!transportLayer) {
            ob.put("streamSettings", JSONObject().put("sockopt", JSONObject().put("dialerProxy", psTag)))
        } else {
            val stream = ensureObject(ob, "streamSettings")
            val sockopt = ensureObject(stream, "sockopt")
            if (sockopt.optString("dialerProxy").isEmpty()) {
                sockopt.put("dialerProxy", psTag)
            }
        }
    }

    private fun primaryDialerProxy(ob: JSONObject): String? {
        val dp = ob.optJSONObject("streamSettings")?.optJSONObject("sockopt")?.optString("dialerProxy")
        if (!dp.isNullOrEmpty()) return dp
        val ps = ob.optJSONObject("proxySettings")?.optString("tag")
        if (!ps.isNullOrEmpty()) return ps
        return null
    }

    private fun outboundRefs(ob: JSONObject): List<String> {
        val refs = LinkedHashSet<String>()
        primaryDialerProxy(ob)?.let { if (it.isNotEmpty()) refs += it }
        val stream = ob.optJSONObject("streamSettings") ?: return refs.toList()
        for (dl in downloadSettingsObjects(stream)) {
            val d = dl.optJSONObject("sockopt")?.optString("dialerProxy").orEmpty()
            if (d.isNotEmpty()) refs += d
        }
        return refs.toList()
    }

    private fun rewriteOutboundRefs(ob: JSONObject, transform: (String) -> String?) {
        val stream = ob.optJSONObject("streamSettings")
        stream?.optJSONObject("sockopt")?.let { so ->
            val dp = so.optString("dialerProxy")
            if (dp.isNotEmpty()) {
                val mapped = transform(dp)
                if (mapped.isNullOrEmpty()) so.remove("dialerProxy") else so.put("dialerProxy", mapped)
            }
        }
        ob.optJSONObject("proxySettings")?.let { ps ->
            val tag = ps.optString("tag")
            if (tag.isNotEmpty()) {
                val mapped = transform(tag)
                if (mapped.isNullOrEmpty()) ps.remove("tag") else ps.put("tag", mapped)
            }
        }
        if (stream != null) {
            for (dl in downloadSettingsObjects(stream)) {
                val so = dl.optJSONObject("sockopt") ?: continue
                val dp = so.optString("dialerProxy")
                if (dp.isNotEmpty()) {
                    val mapped = transform(dp)
                    if (mapped.isNullOrEmpty()) so.remove("dialerProxy") else so.put("dialerProxy", mapped)
                }
            }
        }
    }

    private fun downloadSettingsObjects(stream: JSONObject): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        for (key in listOf("xhttpSettings", "splithttpSettings")) {
            val x = stream.optJSONObject(key) ?: continue
            x.optJSONObject("downloadSettings")?.let { out += it }
            x.optJSONObject("extra")?.optJSONObject("downloadSettings")?.let { out += it }
        }
        return out
    }

    private fun ensureDirectAndBlock(outbounds: JSONArray) {
        var hasDirect = false
        var hasBlock = false
        for (i in 0 until outbounds.length()) {
            val ob = outbounds.optJSONObject(i) ?: continue
            val proto = ob.optString("protocol").lowercase()
            if (proto == "freedom" && ob.optJSONObject("settings")?.optJSONObject("fragment") == null) {
                hasDirect = true
            }
            if (proto == "blackhole") {
                hasBlock = true
            }
        }
        if (!hasDirect) outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
        if (!hasBlock) outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))
    }

    private fun sanitizeWlDns(configObj: JSONObject) {
        val dns = configObj.optJSONObject("dns") ?: return
        val servers = dns.optJSONArray("servers") ?: return
        val kept = JSONArray()
        var hasFallbackTunnelDns = false
        for (i in 0 until servers.length()) {
            val item = servers.opt(i) ?: continue
            when (item) {
                is String -> {
                    val addr = item.trim()
                    if (addr.isEmpty() || isLocalhostDnsAddress(addr) || isRussianDnsAddress(addr)) continue
                    kept.put(addr)
                    if (!addr.equals("fakedns", ignoreCase = true)) hasFallbackTunnelDns = true
                }

                is JSONObject -> {
                    val addr = item.optString("address").trim()
                    if (addr.isEmpty() || isRussianDnsAddress(addr)) continue
                    val domains = readStringList(item.opt("domains")).map { it.lowercase() }
                    val hasRuDomain = domains.any { d -> RU_DOMAIN_HINTS.any { hint -> d.startsWith(hint) } }
                    if (isLocalhostDnsAddress(addr)) {
                        if (domains.isEmpty() || hasRuDomain) continue
                        kept.put(item)
                    } else {
                        if (hasRuDomain && domains.isNotEmpty()) continue
                        kept.put(item)
                        val skipFallback = item.optBoolean("skipFallback", false)
                        if (domains.isEmpty() && !skipFallback && !addr.equals("fakedns", ignoreCase = true)) {
                            hasFallbackTunnelDns = true
                        }
                    }
                }
            }
        }
        if (!hasFallbackTunnelDns) {
            dns.remove("servers")
            dns.remove("disableFallback")
            dns.remove("disableFallbackIfMatch")
        } else {
            dns.put("servers", kept)
        }
    }

    private fun isSingBoxBalancer(body: String, remarks: String): Boolean {
        if (Profile.parentOf(remarks) != null) return false
        val t = decodeJsonSubscriptionText(body) ?: return false
        val root = runCatching {
            if (t.startsWith("[")) JSONArray(t).optJSONObject(0) else JSONObject(t)
        }.getOrNull() ?: return false
        if (!isSingBoxObject(root)) return false
        val obs = root.optJSONArray("outbounds") ?: return false
        for (i in 0 until obs.length()) {
            val o = obs.optJSONObject(i) ?: continue
            if (o.optString("type").equals("urltest", ignoreCase = true) && o.optString("tag") == remarks) {
                return true
            }
        }
        return false
    }

    private fun isSingBoxObject(obj: JSONObject): Boolean {
        val obs = obj.optJSONArray("outbounds") ?: return false
        if (obs.length() == 0) return false
        for (i in 0 until obs.length()) {
            val o = obs.optJSONObject(i) ?: return false
            if (!o.has("type") || o.has("protocol")) return false
        }
        return true
    }

    private fun decodeJsonSubscriptionText(body: String): String? {
        var t = body.trimStart('\uFEFF').trim()
        if (!t.startsWith("{") && !t.startsWith("[") && !t.contains("://")) {
            val compact = t.filterNot { it.isWhitespace() }
            if (compact.isEmpty()) return null
            val b64 = compact.replace('-', '+').replace('_', '/').trimEnd('=')
            val decoded = runCatching {
                String(Base64.getDecoder().decode(b64 + "=".repeat((4 - b64.length % 4) % 4)), Charsets.UTF_8)
            }.getOrNull()?.trimStart('\uFEFF')?.trim() ?: return null
            if (!decoded.startsWith("{") && !decoded.startsWith("[")) return null
            t = decoded
        }
        return if (t.startsWith("{") || t.startsWith("[")) t else null
    }

    private fun findXrayConfigObject(body: String, remarks: String): JSONObject? {
        val t = decodeJsonSubscriptionText(body) ?: return null
        val entries: List<Pair<String, JSONObject?>> = runCatching {
            if (t.startsWith("[")) {
                val arr = JSONArray(t)
                if (arr.length() > 0 && arr.optJSONObject(0)?.let(::isSingBoxObject) == true) return null
                (0 until arr.length()).mapNotNull { idx ->
                    when (val item = arr.opt(idx)) {
                        is JSONObject -> {
                            val norm = normalizeJsonObject(item)
                            norm.optString("remarks") to norm
                        }

                        is String -> {
                            val linkRemark = extractLinkRemark(item)
                            linkRemark to null
                        }

                        else -> null
                    }
                }
            } else {
                val obj = JSONObject(t)
                if (isSingBoxObject(obj)) return null
                val norm = normalizeJsonObject(obj)
                listOf(norm.optString("remarks") to norm)
            }
        }.getOrNull() ?: return null

        // Deduplicate remarks identically to Rust's rv_config::unique_remarks
        val seen = HashSet<String>()
        val next = HashMap<String, Int>()
        val deduped = entries.map { (rawRemark, obj) ->
            val unique = if (seen.add(rawRemark)) {
                rawRemark
            } else {
                val key = rawRemark.trimStart()
                var n = next[key] ?: 2
                var candidate: String
                while (true) {
                    candidate = "$rawRemark ($n)".trim()
                    n++
                    if (candidate !in seen) break
                }
                next[key] = n
                seen.add(candidate)
                candidate
            }
            unique to obj
        }

        val parentRemarks = Profile.parentOf(remarks)
        return deduped.firstOrNull { it.first == remarks && it.second != null }?.second
            ?: parentRemarks?.let { p -> deduped.firstOrNull { it.first == p && it.second != null }?.second }
            ?: deduped.takeIf { it.size == 1 }?.firstOrNull()?.second
    }

    private fun extractLinkRemark(link: String): String {
        val frag = link.substringAfter('#', "")
        if (frag.isEmpty()) return ""
        return runCatching { URLDecoder.decode(frag.replace("+", "%2B"), "UTF-8") }.getOrDefault(frag)
    }

    internal fun normalizeJsonObject(obj: JSONObject): JSONObject {
        val out = JSONObject()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val key = CANONICAL_KEYS[rawKey.lowercase()] ?: rawKey
            val value = obj.opt(rawKey)
            val normalizedVal = if (key == "headers" || key == "hosts") {
                deepCopyValue(value)
            } else {
                normalizeValue(value)
            }
            out.put(key, normalizedVal)
        }
        return out
    }

    private fun normalizeValue(v: Any?): Any? = when (v) {
        is JSONObject -> normalizeJsonObject(v)
        is JSONArray -> JSONArray().apply {
            for (i in 0 until v.length()) put(normalizeValue(v.opt(i)))
        }
        else -> v
    }

    private fun deepCopyValue(v: Any?): Any? = when (v) {
        is JSONObject -> JSONObject(v.toString())
        is JSONArray -> JSONArray(v.toString())
        else -> v
    }

    private fun readStringList(v: Any?): List<String> = when (v) {
        is JSONArray -> (0 until v.length()).mapNotNull { v.optString(it).takeIf { s -> s.isNotBlank() } }
        is String -> v.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        else -> emptyList()
    }

    private fun ensureObject(parent: JSONObject, key: String): JSONObject = parent.optJSONObject(key) ?: JSONObject().also { parent.put(key, it) }
}
