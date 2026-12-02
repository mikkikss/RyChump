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
        val original = Settings(
            wlEnabled = true,
            wlMode = WhitelistBypassMode.Always,
            wlHome = "gosuslugi.ru, ya.ru",
            wlFree = "google.com, example.org",
            wlInterval = 15,
            wlNotify = false,
            wlServerSub = "sub-1",
            wlServerProfile = "WL Server",
            wlChainSub = "sub-2",
            wlChainProfile = "RU Server",
            wlChainSetIds = listOf("s1", "s2"),
            wlChainRuleKeys = listOf("domain\u001fvk.com", "app\u001fru.sberbank"),
            wlChainSmartRu = true
        )
        val restored = Settings.fromJson(original.toJson())
        assertEquals(original, restored)
        assertEquals(Selection("sub-1", "WL Server"), restored.wlServer())
        assertEquals(Selection("sub-2", "RU Server"), restored.wlChainServer())

        val legacyJson = JSONObject()
            .put("autoHome", "mail.ru")
            .put("autoFree", "cloudflare.com")
        val migrated = Settings.fromJson(legacyJson)
        assertEquals("mail.ru", migrated.wlHome)
        assertEquals("cloudflare.com", migrated.wlFree)
    }

    @Test
    fun onlySubsClearsRemovedWhitelistAndChainServers() {
        val s = Settings(
            wlEnabled = true,
            wlServerSub = "gone",
            wlServerProfile = "WL",
            wlChainSub = "kept",
            wlChainProfile = "RU"
        )
        val filtered = s.onlySubs(setOf("kept"))
        assertNull(filtered.wlServer())
        assertEquals("", filtered.wlServerSub)
        assertEquals("", filtered.wlServerProfile)
        assertEquals(Selection("kept", "RU"), filtered.wlChainServer())

        val clearedBoth = s.onlySubs(setOf("other"))
        assertNull(clearedBoth.wlServer())
        assertNull(clearedBoth.wlChainServer())
    }

    @Test
    fun serviceDiffersDetectsWhitelistSettingsChanges() {
        val base = Settings()
        assertFalse(base.serviceDiffers(Settings()))
        assertTrue(base.serviceDiffers(base.copy(wlEnabled = true)))
        assertTrue(base.serviceDiffers(base.copy(wlMode = WhitelistBypassMode.Always)))
        assertTrue(base.serviceDiffers(base.copy(wlServerSub = "sub", wlServerProfile = "wl")))
        assertTrue(base.serviceDiffers(base.copy(wlChainSub = "sub", wlChainProfile = "ru")))
        assertTrue(base.serviceDiffers(base.copy(wlChainSmartRu = true)))
        assertTrue(base.serviceDiffers(base.copy(wlChainSetIds = listOf("set-1"))))
    }

    @Test
    fun whitelistStateRoundTripsThroughStore() {
        val state = WhitelistState(
            active = true,
            running = false,
            mode = WhitelistBypassMode.Auto.let { NetMode.Whitelist },
            at = 123456L,
            next = 789012L,
            network = "Wi-Fi",
            probes = listOf(Probe("yandex.ru", 22, true), Probe("google.com", -1, false)),
            chainActive = true,
            chainError = null,
            savedServer = Selection("main", "DE"),
            savedRouting = RoutingMode.Smart,
            savedAutoSelect = true,
            activeServer = Selection("wl", "LTE"),
            activeChainServer = Selection("ru", "Moscow")
        )
        WhitelistBypass.publish(ctx, state)
        assertEquals(state, WhitelistBypass.load(ctx))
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
        for (proto in listOf("hysteria2", "tuic", "wireguard", "amneziawg")) {
            val ruOutbound = JSONObject().put("tag", "ru").put("protocol", proto)
            val res = ChainConfigBuilder.composeXrayConfig(wlOutbound, ruOutbound)
            assertTrue("Expected error for $proto", res is ChainConfigBuilder.Result.Error)
        }
    }
}
