package dev.yzewe.rynet.data

import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WhitelistBypassTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun settingsWhitelistFieldsRoundTripAndMigrateLegacyHosts() {
        val wl1 = Selection("sub-1", "WL Server 1")
        val wl2 = Selection("sub-2", "WL Server 2")
        val original = Settings(
            wlEnabled = true,
            wlMode = WhitelistBypassMode.Always,
            wlHome = "gosuslugi.ru, ya.ru",
            wlFree = "google.com, example.org",
            wlInterval = 15,
            wlNotify = false,
            wlChainSub = "sub-3",
            wlChainProfile = "RU Server",
            wlChainSetIds = listOf("s1", "s2"),
            wlChainRuleKeys = listOf("domain\u001fvk.com", "app\u001fru.sberbank"),
            wlChainSmartRu = true
        ).withWlServers(listOf(wl1, wl2))
        val restored = Settings.fromJson(original.toJson())
        assertEquals(original, restored)
        assertEquals(listOf(wl1, wl2), restored.wlServerList())
        assertEquals(wl1, restored.wlServer())
        assertEquals(Selection("sub-3", "RU Server"), restored.wlChainServer())

        val legacyJson = JSONObject()
            .put("autoHome", "mail.ru")
            .put("autoFree", "cloudflare.com")
            .put("wlServerSub", "legacy-sub")
            .put("wlServerProfile", "Legacy WL")
        val migrated = Settings.fromJson(legacyJson)
        assertEquals("mail.ru", migrated.wlHome)
        assertEquals("cloudflare.com", migrated.wlFree)
        assertEquals(listOf(Selection("legacy-sub", "Legacy WL")), migrated.wlServerList())
        assertEquals(Selection("legacy-sub", "Legacy WL"), migrated.wlServer())
    }

    @Test
    fun toggleWlServerSupportsMultiSelectAndClearsConflictingChain() {
        val wl1 = Selection("s1", "LTE-1")
        val wl2 = Selection("s2", "LTE-2")
        val ru = Selection("s3", "Moscow RU")
        var s = Settings(wlChainSub = ru.sub, wlChainProfile = ru.profile)
        s = s.toggleWlServer(wl1)
        s = s.toggleWlServer(wl2)
        assertEquals(listOf(wl1, wl2), s.wlServerList())
        assertEquals(wl1, s.wlServer())
        assertEquals(ru, s.wlChainServer())

        // Adding a server that matches wlChainServer clears wlChainServer
        s = s.toggleWlServer(ru)
        assertEquals(listOf(wl1, wl2, ru), s.wlServerList())
        assertNull(s.wlChainServer())

        // Toggling off removes only that server and updates primary fallback
        s = s.toggleWlServer(wl1)
        assertEquals(listOf(wl2, ru), s.wlServerList())
        assertEquals(wl2, s.wlServer())
    }

    @Test
    fun onlySubsClearsRemovedWhitelistAndChainServers() {
        val wlGone = Selection("gone", "WL-1")
        val wlKept = Selection("kept", "WL-2")
        val s = Settings(
            wlEnabled = true,
            wlChainSub = "kept",
            wlChainProfile = "RU"
        ).withWlServers(listOf(wlGone, wlKept))
        val filtered = s.onlySubs(setOf("kept"))
        assertEquals(listOf(wlKept), filtered.wlServerList())
        assertEquals(wlKept, filtered.wlServer())
        assertEquals("kept", filtered.wlServerSub)
        assertEquals("WL-2", filtered.wlServerProfile)
        assertEquals(Selection("kept", "RU"), filtered.wlChainServer())

        val clearedBoth = s.onlySubs(setOf("other"))
        assertTrue(clearedBoth.wlServerList().isEmpty())
        assertNull(clearedBoth.wlServer())
        assertNull(clearedBoth.wlChainServer())
    }

    @Test
    fun serviceDiffersDetectsWhitelistSettingsChanges() {
        val base = Settings()
        assertFalse(base.serviceDiffers(Settings()))
        assertTrue(base.serviceDiffers(base.copy(wlEnabled = true)))
        assertTrue(base.serviceDiffers(base.copy(wlMode = WhitelistBypassMode.Always)))
        val withOne = base.withWlServers(listOf(Selection("sub", "wl-1")))
        val withTwo = base.withWlServers(listOf(Selection("sub", "wl-1"), Selection("sub", "wl-2")))
        assertTrue(base.serviceDiffers(withOne))
        assertTrue(withOne.serviceDiffers(withTwo))
        assertTrue(base.serviceDiffers(base.copy(wlChainSub = "sub", wlChainProfile = "ru")))
        assertTrue(base.serviceDiffers(base.copy(wlChainSmartRu = true)))
        assertTrue(base.serviceDiffers(base.copy(wlChainSetIds = listOf("set-1"))))
    }

    @Test
    fun whitelistStateRoundTripsThroughStore() {
        val c1 = WlCandidate("wl", "LTE-1", "LTE 1", "🇷🇺", "Sub", ms = 42, score = 42, slow = false)
        val c2 = WlCandidate("wl", "LTE-2", "LTE 2", "🇫🇮", "Sub", ms = 35, score = 5035, slow = true)
        val c3 = WlCandidate("wl", "LTE-3", "LTE 3", "🇩🇪", "Sub", ms = -1, score = Int.MAX_VALUE, slow = false)
        val state = WhitelistState(
            active = true,
            running = false,
            mode = NetMode.Whitelist,
            at = 123456L,
            next = 789012L,
            network = "Wi-Fi",
            probes = listOf(Probe("yandex.ru", 22, true), Probe("google.com", -1, false)),
            candidates = listOf(c1, c2, c3),
            chainActive = true,
            chainError = null,
            savedServer = Selection("main", "DE"),
            savedRouting = RoutingMode.Smart,
            savedAutoSelect = true,
            activeServer = Selection("wl", "LTE-1"),
            activeChainServer = Selection("ru", "Moscow")
        )
        WhitelistBypass.publish(ctx, state)
        assertEquals(state, WhitelistBypass.load(ctx))
    }

    @Test
    fun scoreAndChooseBestPreferFastCleanServerAndHandleFailover() {
        val (deadMs, deadScore) = WhitelistBypass.scoreSample(listOf(-1, -1), slow = false)
        assertEquals(-1, deadMs)
        assertEquals(Int.MAX_VALUE, deadScore)

        val (medMs, lossScore) = WhitelistBypass.scoreSample(listOf(40, -1, 60), slow = false, speedBonus = 10)
        assertEquals(60, medMs)
        assertEquals(60 + 150 - 10, lossScore)

        val fastClean = WlCandidate("s", "fast", "Fast", "", "Sub", ms = 50, score = 50, slow = false)
        val closeClean = WlCandidate("s", "close", "Close", "", "Sub", ms = 75, score = 75, slow = false)
        val slowerClean = WlCandidate("s", "slowish", "Slowish", "", "Sub", ms = 220, score = 220, slow = false)
        val throttled = WlCandidate("s", "dpi", "Throttled", "", "Sub", ms = 25, score = 5025, slow = true)
        val throttled2 = WlCandidate("s", "dpi2", "Throttled2", "", "Sub", ms = 40, score = 5040, slow = true)
        val dead = WlCandidate("s", "dead", "Dead", "", "Sub", ms = -1, score = Int.MAX_VALUE, slow = false)

        // Picks fastest clean server over dead and low-ping DPI-throttled server
        assertEquals(
            fastClean.selection,
            WhitelistBypass.chooseBest(listOf(dead, throttled, slowerClean, fastClean), current = null, failed = false, quick = false)
        )

        // Hysteresis keeps current clean server when difference is small
        assertEquals(
            closeClean.selection,
            WhitelistBypass.chooseBest(listOf(fastClean, closeClean), current = closeClean.selection, failed = false, quick = false)
        )

        // Switches when current is noticeably slower (>25% & >80ms)
        assertEquals(
            fastClean.selection,
            WhitelistBypass.chooseBest(listOf(fastClean, slowerClean), current = slowerClean.selection, failed = false, quick = false)
        )

        // Immediately switches off a DPI-throttled current server to a clean server even if clean server has higher ping
        assertEquals(
            slowerClean.selection,
            WhitelistBypass.chooseBest(listOf(throttled, slowerClean), current = throttled.selection, failed = false, quick = false)
        )

        // Never switches from a clean server to a throttled server even if ping looks lower
        assertEquals(
            slowerClean.selection,
            WhitelistBypass.chooseBest(listOf(throttled, slowerClean), current = slowerClean.selection, failed = false, quick = false)
        )

        // Switches immediately when failed = true or current is dead
        assertEquals(
            fastClean.selection,
            WhitelistBypass.chooseBest(listOf(fastClean, closeClean), current = closeClean.selection, failed = true, quick = false)
        )
        assertEquals(
            fastClean.selection,
            WhitelistBypass.chooseBest(listOf(fastClean, dead), current = dead.selection, failed = false, quick = false)
        )

        // Falls back to slow working server if all answering servers are slow
        assertEquals(
            throttled.selection,
            WhitelistBypass.chooseBest(listOf(dead, throttled2, throttled), current = null, failed = false, quick = false)
        )

        // Returns null when every candidate is unreachable
        assertNull(WhitelistBypass.chooseBest(listOf(dead), current = dead.selection, failed = false, quick = false))
    }

    @Test
    fun chainRulesForceSelectedSetsRulesAndSmartRuToChainTag() {
        val pickedSet = RuleSet(
            id = "set-ru",
            name = "RU banks",
            action = RuleAction.Direct,
            enabled = true,
            domains = listOf("sberbank.ru"),
            apps = listOf("ru.sberbankmobile"),
            ips = listOf("185.157.96.0/22"),
            geosite = listOf("category-gov-ru")
        )
        val unpickedSet = RuleSet(
            id = "set-other",
            name = "Other",
            action = RuleAction.Proxy,
            enabled = true,
            domains = listOf("example.com")
        )
        val directRule = Rule(RuleKind.Domain, "gosuslugi.ru", RuleAction.Direct)
        val blockRule = Rule(RuleKind.Ip, "194.87.0.50", RuleAction.Block)
        val serverRule = Rule(RuleKind.App, "com.example.bank", RuleAction.Server, Selection("s", "p"))
        val unpickedRule = Rule(RuleKind.Domain, "youtube.com", RuleAction.Proxy)

        val settings = Settings(
            sets = listOf(pickedSet, unpickedSet),
            rules = listOf(directRule, blockRule, serverRule, unpickedRule),
            wlChainSetIds = listOf("set-ru"),
            wlChainRuleKeys = listOf(directRule.wlKey(), blockRule.wlKey(), serverRule.wlKey()),
            wlChainSmartRu = true
        )

        val rules = WhitelistBypass.chainRules(settings).lines()
        val tag = WhitelistBypass.CHAIN_TAG
        assertTrue("DOMAIN-SUFFIX,sberbank.ru,$tag" in rules)
        assertTrue("PROCESS-NAME,ru.sberbankmobile,$tag" in rules)
        assertTrue("IP-CIDR,185.157.96.0/22,$tag,no-resolve" in rules)
        assertTrue("GEOSITE,category-gov-ru,$tag" in rules)
        assertTrue("DOMAIN-SUFFIX,gosuslugi.ru,$tag" in rules)
        assertTrue("IP-CIDR,194.87.0.50/32,$tag,no-resolve" in rules)
        assertTrue("PROCESS-NAME,com.example.bank,$tag" in rules)
        assertTrue("GEOSITE,category-ru,$tag" in rules)
        assertTrue("GEOIP,ru,$tag,no-resolve" in rules)

        assertFalse(rules.any { it.contains("geoip:private", ignoreCase = true) || it.contains("GEOIP,private", ignoreCase = true) })
        assertFalse(rules.any { it.contains("example.com") })
        assertFalse(rules.any { it.contains("youtube.com") })
    }

    @Test
    fun composeXrayConfigBuildsTwoHopChainAndPreservesAuxHops() {
        val wlOutbound = JSONObject()
            .put("tag", "proxy")
            .put("protocol", "vless")
            .put(
                "streamSettings",
                JSONObject().put(
                    "sockopt",
                    JSONObject().put("dialerProxy", "relay")
                )
            )
        val ruOutbound = JSONObject()
            .put("tag", "ru-exit")
            .put("protocol", "trojan")
        val auxHop = JSONObject()
            .put("tag", "wl-hop-relay")
            .put("protocol", "vless")

        val res = ChainConfigBuilder.composeXrayConfig(wlOutbound, ruOutbound, listOf(auxHop), "wl-chain")
        assertTrue(res is ChainConfigBuilder.Result.Ok)
        val ok = res as ChainConfigBuilder.Result.Ok
        val root = JSONObject(ok.configJson)
        assertEquals("wl-chain", root.getString("remarks"))

        val outbounds = root.getJSONArray("outbounds")
        val byTag = (0 until outbounds.length()).map { outbounds.getJSONObject(it) }.associateBy { it.getString("tag") }
        assertEquals("wl-entry", byTag["proxy"]!!.getJSONObject("streamSettings").getJSONObject("sockopt").getString("dialerProxy"))
        assertEquals("wl-hop-relay", byTag["wl-entry"]!!.getJSONObject("streamSettings").getJSONObject("sockopt").getString("dialerProxy"))
        assertTrue(byTag.containsKey("wl-hop-relay"))
        assertEquals("freedom", byTag["direct"]!!.getString("protocol"))
        assertEquals("blackhole", byTag["block"]!!.getString("protocol"))
    }

    @Test
    fun composeXrayConfigRejectsUdpProtocolsOnChainExit() {
        val wlOutbound = JSONObject().put("tag", "wl").put("protocol", "vless")
        for (proto in listOf("hysteria2", "hy2", "tuic", "wireguard", "amneziawg")) {
            val ruOutbound = JSONObject().put("tag", "ru").put("protocol", proto)
            val res = ChainConfigBuilder.composeXrayConfig(wlOutbound, ruOutbound)
            assertTrue("Expected error for $proto", res is ChainConfigBuilder.Result.Error)
        }
    }

    @Test
    fun composeXrayConfigRejectsXhttpHttp3OnChainExit() {
        val wlOutbound = JSONObject().put("tag", "wl").put("protocol", "vless")
        val ruOutbound = JSONObject()
            .put("tag", "ru")
            .put("protocol", "vless")
            .put(
                "streamSettings",
                JSONObject()
                    .put("network", "xhttp")
                    .put("security", "tls")
                    .put("tlsSettings", JSONObject().put("alpn", JSONArray().put("h3")))
            )
        val res = ChainConfigBuilder.composeXrayConfig(wlOutbound, ruOutbound)
        assertTrue(res is ChainConfigBuilder.Result.Error)
    }

    @Test
    fun prepareWlConfigPreservesCascadeExitAndStripsDirectRulesAndRuDns() {
        // Reversed-order cascade: RU relay is outbounds[0] (and even named "proxy"!), FI exit dials via it.
        val rawConfig = JSONObject()
            .put("Remarks", "Конфиг '2.1' [wlte]")
            .put(
                "OUTBOUNDS",
                JSONArray()
                    .put(JSONObject().put("Tag", "proxy").put("Protocol", "vless"))
                    .put(
                        JSONObject()
                            .put("Tag", "fi-exit")
                            .put("Protocol", "vless")
                            .put(
                                "StreamSettings",
                                JSONObject().put("SockOpt", JSONObject().put("DialerProxy", "proxy"))
                            )
                    )
                    .put(JSONObject().put("Tag", "direct").put("Protocol", "freedom"))
                    .put(JSONObject().put("Tag", "block").put("Protocol", "blackhole"))
            )
            .put(
                "Routing",
                JSONObject().put(
                    "Rules",
                    JSONArray()
                        .put(JSONObject().put("type", "field").put("domain", JSONArray().put("geosite:category-ru")).put("outboundTag", "direct"))
                        .put(JSONObject().put("type", "field").put("network", "tcp,udp").put("outboundTag", "fi-exit"))
                )
            )
            .put(
                "Dns",
                JSONObject().put(
                    "Servers",
                    JSONArray()
                        .put("77.88.8.8")
                        .put("localhost")
                        .put(JSONObject().put("address", "localhost").put("domains", JSONArray().put("geosite:category-ru")))
                        .put(JSONObject().put("address", "localhost").put("domains", JSONArray().put("domain:lan")))
                )
            )

        // Encode the JSON subscription in Base64 (matching real panel subscriptions)
        val b64Body = java.util.Base64.getEncoder().encodeToString(rawConfig.toString().toByteArray(Charsets.UTF_8))

        val prepared = ChainConfigBuilder.prepareWlConfig(b64Body, "Конфиг '2.1' [wlte]")
        assertTrue(prepared != null)
        assertEquals(RoutingMode.Subscription, prepared!!.routingMode)
        assertEquals("fi-exit", prepared.exitTag)
        assertFalse(prepared.hasBalancer)

        val out = JSONObject(prepared.configJson)
        val obs = out.getJSONArray("outbounds")
        // True FI exit is promoted to index 0, and old "proxy" relay is renamed so main_outbound() picks fi-exit!
        assertEquals("fi-exit", obs.getJSONObject(0).getString("tag"))
        val fiDialer = obs.getJSONObject(0).getJSONObject("streamSettings").getJSONObject("sockopt").getString("dialerProxy")
        assertEquals("wl-orig-proxy", fiDialer)
        assertTrue((0 until obs.length()).any { obs.getJSONObject(it).getString("tag") == "wl-orig-proxy" })
        assertFalse((0 until obs.length()).any { obs.getJSONObject(it).getString("tag") == "proxy" })

        // Only a single catch-all rule pointing to fi-exit (no direct rules left!)
        val rules = out.getJSONObject("routing").getJSONArray("rules")
        assertEquals(1, rules.length())
        assertEquals("fi-exit", rules.getJSONObject(0).getString("outboundTag"))

        // RU/bare-localhost DNS stripped; since no general tunnel DNS remained, servers removed so tunnel_dns injects 1.1.1.1
        assertFalse(out.getJSONObject("dns").has("servers"))
    }

    @Test
    fun prepareWlConfigPreservesBalancerAndStripsDirectRules() {
        val rawConfig = JSONObject()
            .put("remarks", "WL Balancer")
            .put(
                "outbounds",
                JSONArray()
                    .put(JSONObject().put("tag", "node-mts").put("protocol", "vless"))
                    .put(JSONObject().put("tag", "node-mf").put("protocol", "vless"))
                    .put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
            )
            .put(
                "routing",
                JSONObject()
                    .put(
                        "balancers",
                        JSONArray().put(
                            JSONObject()
                                .put("tag", "auto")
                                .put("selector", JSONArray().put("node-"))
                                .put("strategy", JSONObject().put("type", "leastPing"))
                        )
                    )
                    .put(
                        "rules",
                        JSONArray()
                            .put(JSONObject().put("type", "field").put("ip", JSONArray().put("geoip:ru")).put("outboundTag", "direct"))
                            .put(JSONObject().put("type", "field").put("network", "tcp,udp").put("balancerTag", "auto"))
                    )
            )

        val prepared = ChainConfigBuilder.prepareWlConfig(rawConfig.toString(), "WL Balancer")!!
        assertTrue(prepared.hasBalancer)
        assertEquals(RoutingMode.Subscription, prepared.routingMode)
        val out = JSONObject(prepared.configJson)
        assertEquals(1, out.getJSONObject("routing").getJSONArray("balancers").length())
        val rules = out.getJSONObject("routing").getJSONArray("rules")
        assertEquals(1, rules.length())
        assertEquals("auto", rules.getJSONObject(0).getString("balancerTag"))
    }

    @Test
    fun extractOutboundAndAuxHandlesBase64CascadeAndProxySettingsAndXhttpDownloadSettings() {
        val wlCascade = JSONObject()
            .put("remarks", "WL Cascade")
            .put(
                "outbounds",
                JSONArray()
                    .put(JSONObject().put("tag", "ru-relay").put("protocol", "vless"))
                    .put(
                        JSONObject()
                            .put("tag", "fi-exit")
                            .put("protocol", "vless")
                            .put("proxySettings", JSONObject().put("tag", "ru-relay").put("transportLayer", true))
                    )
            )
        val wlB64 = java.util.Base64.getEncoder().encodeToString(wlCascade.toString().toByteArray(Charsets.UTF_8))

        val wlEp = ChainConfigBuilder.extractOutboundAndAux(wlB64, "WL Cascade")!!
        // Must pick fi-exit (NOT ru-relay!) and preserve ru-relay as wl-hop-ru-relay!
        assertEquals("fi-exit", wlEp.outbound.getString("tag"))
        assertEquals(1, wlEp.auxOutbounds.size)
        assertEquals("wl-hop-ru-relay", wlEp.auxOutbounds[0].getString("tag"))

        // RU exit with proxySettings, ForceIPv4, and XHTTP downloadSettings
        val ruOutbound = JSONObject()
            .put("tag", "ru-xhttp")
            .put("protocol", "vless")
            .put("proxySettings", JSONObject().put("tag", "stale-hop").put("transportLayer", false))
            .put(
                "streamSettings",
                JSONObject()
                    .put("network", "xhttp")
                    .put("sockopt", JSONObject().put("domainStrategy", "ForceIPv4"))
                    .put(
                        "xhttpSettings",
                        JSONObject().put(
                            "extra",
                            JSONObject().put(
                                "downloadSettings",
                                JSONObject()
                                    .put("address", "ru.example.com")
                                    .put("port", 443)
                                    .put("network", "xhttp")
                                    .put("sockopt", JSONObject().put("domainStrategy", "ForceIPv4"))
                            )
                        )
                    )
            )

        val composed = ChainConfigBuilder.composeXrayConfig(
            wlOutbound = wlEp.outbound,
            ruOutbound = ruOutbound,
            wlAuxOutbounds = wlEp.auxOutbounds,
            profileName = WhitelistBypass.CHAIN_PROFILE,
            pinTag = WhitelistBypass.CHAIN_TAG
        ) as ChainConfigBuilder.Result.Ok

        // Verify runtime config (pinned for rynet-app0)
        val rtRoot = JSONObject(composed.configJson)
        val rtObs = rtRoot.getJSONArray("outbounds")
        val rtByTag = (0 until rtObs.length()).map { rtObs.getJSONObject(it) }.associateBy { it.getString("tag") }
        val rtRu = rtByTag["proxy"]!!
        assertFalse(rtRu.has("proxySettings"))
        val rtRuSock = rtRu.getJSONObject("streamSettings").getJSONObject("sockopt")
        assertEquals("wl-entry", rtRuSock.getString("dialerProxy"))
        assertFalse(rtRuSock.has("domainStrategy"))
        val rtDlSock = rtRu.getJSONObject("streamSettings")
            .getJSONObject("xhttpSettings")
            .getJSONObject("extra")
            .getJSONObject("downloadSettings")
            .getJSONObject("sockopt")
        assertEquals("rynet-app0-wl-entry", rtDlSock.getString("dialerProxy"))
        assertFalse(rtDlSock.has("domainStrategy"))

        // Verify wl-entry preserved its hop to wl-hop-ru-relay!
        val rtWl = rtByTag["wl-entry"]!!
        assertFalse(rtWl.has("proxySettings"))
        assertEquals("wl-hop-ru-relay", rtWl.getJSONObject("streamSettings").getJSONObject("sockopt").getString("dialerProxy"))
        assertTrue(rtByTag.containsKey("wl-hop-ru-relay"))

        // Verify standalone validation config uses unprefixed "wl-entry" inside downloadSettings
        val valRoot = JSONObject(composed.validationConfigJson)
        val valRu = valRoot.getJSONArray("outbounds").getJSONObject(0)
        val valDlSock = valRu.getJSONObject("streamSettings")
            .getJSONObject("xhttpSettings")
            .getJSONObject("extra")
            .getJSONObject("downloadSettings")
            .getJSONObject("sockopt")
        assertEquals("wl-entry", valDlSock.getString("dialerProxy"))
    }

    @Test
    fun chainRulesRejectCatchAllAndNegatedEntries() {
        val dangerousSet = RuleSet(
            id = "bad",
            name = "Bad",
            action = RuleAction.Direct,
            domains = listOf("sberbank.ru"),
            ips = listOf("0.0.0.0/0", "::/0", "185.157.96.0/22"),
            geosite = listOf("!cn", "category-ru")
        )
        val s = Settings(
            sets = listOf(dangerousSet),
            wlChainSetIds = listOf("bad")
        )
        val lines = WhitelistBypass.chainRules(s).lines()
        assertTrue("DOMAIN-SUFFIX,sberbank.ru,${WhitelistBypass.CHAIN_TAG}" in lines)
        assertTrue("IP-CIDR,185.157.96.0/22,${WhitelistBypass.CHAIN_TAG},no-resolve" in lines)
        assertTrue("GEOSITE,category-ru,${WhitelistBypass.CHAIN_TAG}" in lines)
        assertFalse(lines.any { it.contains("0.0.0.0/0") || it.contains("::/0") })
        assertFalse(lines.any { it.contains("!cn") })
        assertFalse(WhitelistBypass.isSafeChainRule("MATCH,rynet-app0"))
        assertFalse(WhitelistBypass.isSafeChainRule("GEOIP,!ru,rynet-app0,no-resolve"))
        assertFalse(WhitelistBypass.isSafeChainRule("GEOIP,private,rynet-app0,no-resolve"))
    }

    @Test
    fun geoWarnNeedsFilesForWlSmartRuEvenInSubscriptionMode() {
        assertTrue(GeoWarn.needed(RoutingMode.Subscription, emptySet(), wlSmartRu = true))
        assertFalse(GeoWarn.needed(RoutingMode.Subscription, emptySet(), wlSmartRu = false))
        assertFalse(GeoWarn.needed(RoutingMode.Subscription, setOf("geosite-category-ru.list", "geoip-ru.list"), wlSmartRu = true))
    }
}
