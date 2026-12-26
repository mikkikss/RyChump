package dev.yzewe.rynet.data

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
class WifiAutomationTest {
    @Test
    fun normalizeSsidStripsQuotesAndRejectsUnknownMarkers() {
        assertEquals("Home_5G", WifiAutomation.normalizeSsid("\"Home_5G\""))
        assertEquals("Office WiFi", WifiAutomation.normalizeSsid("  \"Office WiFi\"  "))
        assertEquals("MyRouter", WifiAutomation.normalizeSsid("MyRouter"))
        assertNull(WifiAutomation.normalizeSsid("<unknown ssid>"))
        assertNull(WifiAutomation.normalizeSsid("\"<unknown ssid>\""))
        assertNull(WifiAutomation.normalizeSsid("0x"))
        assertNull(WifiAutomation.normalizeSsid("   "))
        assertNull(WifiAutomation.normalizeSsid(null))
    }

    @Test
    fun normalizeListDeduplicatesCaseInsensitively() {
        val list = WifiAutomation.normalizeList(listOf("\"Home_5G\"", "home_5g", "Office", "<unknown ssid>", "  "))
        assertEquals(listOf("Home_5G", "Office"), list)
    }

    @Test
    fun evaluateTrustedWifiVsOtherWifiVsCellular() {
        val s = Settings(
            wifiPause = true,
            wifiMode = WifiPauseMode.Trusted,
            wifiTrustedSsids = listOf("Home_5G", "Home_2.4G"),
            wifiAutoResume = true,
        )

        assertEquals(
            WifiAutomation.TrustEvaluation.Trusted("Home_5G"),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Wifi("\"Home_5G\"")),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Trusted("home_2.4g"),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Wifi("home_2.4g")),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Untrusted("wifi:Cafe_Free"),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Wifi("Cafe_Free")),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Untrusted("cellular"),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Other("cellular")),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.UnknownWifi,
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Wifi(null)),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Offline,
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Offline),
        )
    }

    @Test
    fun evaluateAnyWifiModeDoesNotNeedSsid() {
        val s = Settings(
            wifiPause = true,
            wifiMode = WifiPauseMode.AnyWifi,
            wifiAutoResume = true,
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Trusted(null),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Wifi(null)),
        )
        assertEquals(
            WifiAutomation.TrustEvaluation.Untrusted("cellular"),
            WifiAutomation.evaluate(s, WifiAutomation.NetworkSnapshot.Other("cellular")),
        )
    }

    @Test
    fun decideActionCoversFullPauseResumeSwitchAndManualOverrideLifecycle() {
        // 1. VPN active on 4G -> joins Home_5G -> Pause
        assertEquals(
            WifiAutomation.Action.Pause("Home_5G"),
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Trusted("Home_5G"),
                vpnActive = true,
                wifiPaused = false,
                pausedSsid = null,
                autoResume = true,
                manualOverrideKey = null,
            ),
        )

        // 2. Paused on Home_5G -> switches to another trusted Home_2.4G -> UpdatePausedSsid
        assertEquals(
            WifiAutomation.Action.UpdatePausedSsid("Home_2.4G"),
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Trusted("Home_2.4G"),
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = true,
                manualOverrideKey = null,
            ),
        )

        // 3. Paused on Home_5G -> switches to another Wi-Fi (Cafe_Free) -> Resume
        assertEquals(
            WifiAutomation.Action.Resume("wifi:Cafe_Free"),
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Untrusted("wifi:Cafe_Free"),
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = true,
                manualOverrideKey = null,
            ),
        )

        // 4. Paused on Home_5G -> switches to mobile network -> Resume
        assertEquals(
            WifiAutomation.Action.Resume("cellular"),
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Untrusted("cellular"),
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = true,
                manualOverrideKey = null,
            ),
        )

        // 5. Paused on Home_5G -> temporary UnknownWifi or Offline -> None (no false reconnect)
        assertEquals(
            WifiAutomation.Action.None,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.UnknownWifi,
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = true,
                manualOverrideKey = null,
            ),
        )
        assertEquals(
            WifiAutomation.Action.None,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Offline,
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = true,
                manualOverrideKey = null,
            ),
        )

        // 6. User manually connects VPN while on Home_5G -> stays connected (None), clears override on leaving
        assertEquals(
            WifiAutomation.Action.None,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Trusted("Home_5G"),
                vpnActive = true,
                wifiPaused = false,
                pausedSsid = null,
                autoResume = true,
                manualOverrideKey = WifiAutomation.trustKey("Home_5G"),
            ),
        )
        assertEquals(
            WifiAutomation.Action.ClearOverride,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Untrusted("cellular"),
                vpnActive = true,
                wifiPaused = false,
                pausedSsid = null,
                autoResume = true,
                manualOverrideKey = WifiAutomation.trustKey("Home_5G"),
            ),
        )

        // 6b. AnyWifi mode override key "*" overrides any Wi-Fi SSID (even when Android 12+ reveals real SSID later)
        assertEquals(
            WifiAutomation.Action.None,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Trusted("Home_5G"),
                vpnActive = true,
                wifiPaused = false,
                pausedSsid = null,
                autoResume = true,
                manualOverrideKey = "*",
            ),
        )

        // 7. autoResume = false -> leaving trusted Wi-Fi clears paused standby cleanly instead of leaving stale notification
        assertEquals(
            WifiAutomation.Action.ClearPaused,
            WifiAutomation.decideAction(
                evaluation = WifiAutomation.TrustEvaluation.Untrusted("cellular"),
                vpnActive = false,
                wifiPaused = true,
                pausedSsid = "Home_5G",
                autoResume = false,
                manualOverrideKey = null,
            ),
        )
    }

    @Test
    fun settingsRoundTripAndLegacyMigrationForWifiPause() {
        val configured = Settings(
            wifiPause = true,
            wifiMode = WifiPauseMode.Trusted,
            wifiTrustedSsids = listOf("Home_5G", "Work_WiFi"),
            wifiAutoResume = false,
        )
        val restored = Settings.fromJson(configured.toJson())
        assertTrue(restored.wifiPause)
        assertEquals(WifiPauseMode.Trusted, restored.wifiMode)
        assertEquals(listOf("Home_5G", "Work_WiFi"), restored.wifiTrustedSsids)
        assertFalse(restored.wifiAutoResume)
        assertTrue(restored.hasWifiRule())

        // Legacy JSON had only wifiPause=true without wifiMode -> keeps AnyWifi behavior
        val legacy = Settings.fromJson(JSONObject().put("wifiPause", true))
        assertTrue(legacy.wifiPause)
        assertEquals(WifiPauseMode.AnyWifi, legacy.wifiMode)
        assertTrue(legacy.wifiAutoResume)
        assertTrue(legacy.hasWifiRule())

        // Trusted mode with empty list has no active rule yet
        assertFalse(Settings(wifiPause = true, wifiMode = WifiPauseMode.Trusted, wifiTrustedSsids = emptyList()).hasWifiRule())

        // Backup Part.App includes all Wi-Fi automation keys
        val appKeys = Backup.Part.App.settingsKeys
        assertTrue("wifiPause" in appKeys)
        assertTrue("wifiMode" in appKeys)
        assertTrue("wifiTrustedSsids" in appKeys)
        assertTrue("wifiAutoResume" in appKeys)
    }
}
