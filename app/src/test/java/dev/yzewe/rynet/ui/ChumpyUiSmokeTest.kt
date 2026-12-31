package dev.yzewe.rynet.ui

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.Group
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.ServerInfo
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.SubInfo
import dev.yzewe.rynet.data.ThemeMode
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.caption
import dev.yzewe.rynet.ui.chumpy.components.ConnectEffectContainer
import dev.yzewe.rynet.ui.chumpy.components.LocalConnectEffectTrigger
import dev.yzewe.rynet.ui.chumpy.components.PrideFlag
import dev.yzewe.rynet.ui.chumpy.components.advanceContinuousPhase
import dev.yzewe.rynet.ui.chumpy.components.countryFlagEmoji
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingEmoji
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingFlag
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingPrideFlag
import dev.yzewe.rynet.ui.chumpy.data.Accent
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiSettings
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiStore
import dev.yzewe.rynet.ui.chumpy.data.ConnectAnimationStyle
import dev.yzewe.rynet.ui.chumpy.data.ConnectButtonStyle
import dev.yzewe.rynet.ui.chumpy.data.CustomIconStore
import dev.yzewe.rynet.ui.chumpy.data.DailyTrafficStore
import dev.yzewe.rynet.ui.chumpy.data.FlagStyle
import dev.yzewe.rynet.ui.chumpy.data.GreetingMode
import dev.yzewe.rynet.ui.chumpy.data.HomeStyle
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyAboutScreen
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyConnectionScreen
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyHomeScreen
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyHomeState
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyInterfaceScreen
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyServersScreen
import dev.yzewe.rynet.ui.chumpy.screens.ChumpyStatsScreen
import dev.yzewe.rynet.ui.chumpy.screens.HomeServersDrawerState
import dev.yzewe.rynet.ui.chumpy.theme.ChumpyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ru-w360dp-h800dp-mdpi")
class ChumpyUiSmokeTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun chumpyUiStoreRoundTripsAllPreferences() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ChumpyUiStore.update(ctx) {
            ChumpyUiSettings(
                themeMode = ThemeMode.Amoled,
                accent = Accent.BLUE,
                slowAnimations = true,
                simpleTransitions = true,
                grayscaleOffline = true,
                hapticFeedback = false,
                hideIp = true,
                maskAddresses = true,
                flagStyle = FlagStyle.SYSTEM,
                emojiStickers = false,
                wallpaperDim = 0.25f,
                wallpaperBlur = 0.50f,
                surfaceOpacity = 0.75f,
                navigationBarBlur = true,
                wallpaperUserScale = 1f,
                statsIntervalSec = 5,
                appBrandTitle = "MyVPN",
                appSubtitle = "Custom core",
                greetingMode = GreetingMode.CUSTOM,
                customGreeting = "Привет!",
                greetingMorning = "Бодрое утро",
                greetingAfternoon = "Продуктивный день",
                greetingEvening = "Уютный вечер",
                greetingNight = "Спокойная ночь",
                statusConnectedText = "В сети",
                statusDisconnectedText = "Отдыхает",
                statusConnectingText = "Стартуем",
                homeStyle = HomeStyle.RYNET,
                showHomeBrand = false,
                showHomeUptime = false,
                showHomePing = false,
                showHomeSpeed = true,
                showHomeLoss = false,
                showHomeCustomIcon = true,
                customIconInNotification = false,
            )
        }
        val saved = ChumpyUiStore.current(ctx)
        assertEquals(ThemeMode.Amoled, saved.themeMode)
        assertEquals(Accent.BLUE, saved.accent)
        assertTrue(saved.slowAnimations)
        assertTrue(saved.simpleTransitions)
        assertTrue(saved.grayscaleOffline)
        assertTrue(saved.maskAddresses)
        assertTrue(saved.hideIp)
        assertTrue(saved.navigationBarBlur)
        assertEquals(FlagStyle.SYSTEM, saved.flagStyle)
        assertEquals(5, saved.statsIntervalSec)
        assertEquals(0.75f, saved.surfaceOpacity, 0.001f)
        assertEquals("MyVPN", saved.appBrandTitle)
        assertEquals("Custom core", saved.appSubtitle)
        assertEquals(GreetingMode.CUSTOM, saved.greetingMode)
        assertEquals("Привет!", saved.customGreeting)
        assertEquals("Бодрое утро", saved.greetingMorning)
        assertEquals("Продуктивный день", saved.greetingAfternoon)
        assertEquals("Уютный вечер", saved.greetingEvening)
        assertEquals("Спокойная ночь", saved.greetingNight)
        assertEquals("В сети", saved.statusConnectedText)
        assertEquals("Отдыхает", saved.statusDisconnectedText)
        assertEquals("Стартуем", saved.statusConnectingText)
        assertEquals(HomeStyle.RYNET, saved.homeStyle)
        assertEquals(false, saved.showHomeBrand)
        assertEquals(false, saved.showHomeUptime)
        assertEquals(false, saved.showHomePing)
        assertTrue(saved.showHomeSpeed)
        assertEquals(false, saved.showHomeLoss)
        assertTrue(saved.showHomeCustomIcon)
        assertEquals(false, saved.customIconInNotification)
    }

    @Test
    fun dailyTrafficStoreRecordsAndAggregates() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val week = DailyTrafficStore.addToday(ctx, rx = 1_500_000L, tx = 500_000L)
        assertTrue(week.isNotEmpty())
        val totalRx = week.sumOf { it.rx }
        val totalTx = week.sumOf { it.tx }
        assertTrue(totalRx >= 1_500_000L)
        assertTrue(totalTx >= 500_000L)
    }

    @Test
    fun flagAndStickerSplittersParseProfileNames() {
        assertEquals("\uD83C\uDDEB\uD83C\uDDEE", countryFlagEmoji("FI"))

        val (pride, restPride) = splitLeadingPrideFlag("\uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08 Pride Server")
        assertEquals(PrideFlag.RAINBOW, pride)
        assertEquals("Pride Server", restPride)

        val (flag, restFlag) = splitLeadingFlag("\uD83C\uDDF3\uD83C\uDDF1 \uD83D\uDD25 Нидерланды")
        assertEquals("\uD83C\uDDF3\uD83C\uDDF1", flag)
        val (stickers, clean) = splitLeadingEmoji(restFlag)
        assertEquals(listOf("\uD83D\uDD25"), stickers)
        assertEquals("Нидерланды", clean)
    }

    @Test
    fun homeScreenRendersConnectedAndDisconnected() {
        val sampleProfile = Profile(
            remarks = "finland-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        val subInfo = SubInfo(
            url = "https://sub.example.com/1",
            title = "Invisible Shrimp",
            download = 1024L * 1024L * 500L,
            upload = 1024L * 1024L * 100L,
            total = 0L,
            expire = (System.currentTimeMillis() / 1000L) + 30 * 86_400L,
            updatedAt = System.currentTimeMillis(),
            updateIntervalHours = 12,
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Amoled)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "Invisible Shrimp",
                        sub = subInfo,
                        vpn = VpnState(status = Status.On, since = System.currentTimeMillis() - 15_000L, ping = 57),
                        profile = sampleProfile,
                        ping = 57,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("RyChump").assertIsDisplayed()
        rule.onNodeWithText("Финляндия").assertIsDisplayed()
        rule.onNodeWithText("Подключено").assertIsDisplayed()
    }

    @Test
    fun serversScreenRendersSubscriptionAndServerRows() {
        val sub = Sub(
            id = "sub1",
            info = SubInfo(
                url = "https://sub.example.com/1",
                title = "Invisible Shrimp",
                download = 500_000_000L,
                upload = 100_000_000L,
                total = 0L,
                expire = (System.currentTimeMillis() / 1000L) + 30 * 86_400L,
                updatedAt = System.currentTimeMillis(),
                updateIntervalHours = 24,
            ),
        )
        val profiles = listOf(
            Profile("fi", "🇫🇮 Финляндия", "🇫🇮", Group.Main, "VLESS", true, listOf("fi.example.com"), server = "fi.example.com"),
            Profile("de", "🇩🇪 Германия", "🇩🇪", Group.Main, "VLESS", true, listOf("de.example.com"), server = "de.example.com"),
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyServersScreen(
                    subs = listOf(sub),
                    shownSubId = "sub1",
                    selection = Selection("sub1", "fi"),
                    profiles = profiles,
                    pings = mapOf("fi" to 57, "de" to 62),
                    pingErrors = emptyMap(),
                    pinging = false,
                    pingProgress = 0 to 0,
                    waiting = { false },
                    refreshingIds = emptySet(),
                    tunnelUp = false,
                    settings = Settings(pins = mapOf("sub1" to listOf("fi"))),
                    iconEpoch = 0,
                    onShowSub = {},
                    onRefreshSub = {},
                    onEditSub = {},
                    onCopyAllServers = {},
                    onRemoveDead = {},
                    onDeleteSub = {},
                    onOpenSubRules = {},
                    onAddInput = { _, _ -> },
                    onSelectProfile = { _, _ -> },
                    onPingSub = { _, _ -> },
                    onPingOne = { _, _ -> },
                    onStopPing = {},
                    onSpeedTest = {},
                    onTogglePin = { _, _, _ -> },
                    onSetChainEntry = {},
                    onOpenAutoWhy = {},
                    onToggleAuto = {},
                    onUpdateSettings = {},
                    onDisconnect = {},
                    serverPrefs = null,
                    localEdit = null,
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Invisible Shrimp").assertIsDisplayed()
        rule.onNodeWithText("Финляндия").assertIsDisplayed()
        rule.onNodeWithText("Германия").assertIsDisplayed()
    }

    @Test
    fun statsAndSettingsScreensRenderWithoutCrash() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Light)) {
                ChumpyStatsScreen(
                    tunnelUp = false,
                    intervalSec = 1,
                    onCycleInterval = {},
                    onOpenSpeed = {},
                    onOpenDiag = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Эта неделя").assertIsDisplayed()
        rule.onNodeWithText("Трафик").assertIsDisplayed()
        rule.onNodeWithText("Потери пакетов").assertIsDisplayed()
    }

    @Test
    fun settingsScreensRenderAllThreeCategories() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyInterfaceScreen(
                    uiSettings = ChumpyUiSettings(),
                    settings = Settings(),
                    onUiChange = {},
                    onUpdateSettings = {},
                    onOpenWallpapers = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Цвета").assertIsDisplayed()
        rule.onNodeWithText("Обои").assertIsDisplayed()
        rule.onNodeWithText("Стиль главного экрана").assertExists()
        rule.onNodeWithText("Надписи и приветствия").assertExists()
        rule.onNodeWithText("Не делить на группы").assertExists()
        rule.onNodeWithText("Порядок серверов").assertExists()
        rule.onNodeWithText("Подпись под серверами").assertExists()
        rule.onNodeWithText("Флаг по IP выхода").assertExists()
        assertEquals(dev.yzewe.rynet.data.ServerView.Groups, Settings().view)
    }

    @Test
    fun connectionAndAboutScreensRenderExpectedControls() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyConnectionScreen(
                    settings = Settings(),
                    chainEntryProfile = null,
                    onChange = {},
                    onOpenRules = {},
                    onPickChainEntry = {},
                    onOpenPage = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Правила маршрутизации").assertIsDisplayed()
        rule.onNodeWithText("Автовыбор по пингу").assertIsDisplayed()
        rule.onNodeWithText("Обход белых списков").assertIsDisplayed()
    }

    @Test
    fun aboutScreenRendersMetadata() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyAboutScreen(
                    vpnStatus = Status.Off,
                    onOpenDiag = {},
                    onOpenBackup = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onAllNodesWithText("RyChump")[0].assertIsDisplayed()
        rule.onNodeWithText("Версия").assertIsDisplayed()
        rule.onNodeWithText("mikkikss & Google Antigravity (Gemini)").assertExists()
        rule.onNodeWithText("Язык").assertIsDisplayed()
    }

    @Test
    fun customLabelsAndGreetingRenderOnHomeScreen() {
        val sampleProfile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        val subInfo = SubInfo(
            url = "https://example.com",
            title = "MainSub",
            download = 0L,
            upload = 0L,
            total = 0L,
            expire = 0L,
            updatedAt = 0L,
            updateIntervalHours = 12,
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(
                ChumpyUiSettings(
                    themeMode = ThemeMode.Dark,
                    appBrandTitle = "MyChampi",
                    greetingMode = GreetingMode.CUSTOM,
                    customGreeting = "Погнали",
                    statusDisconnectedText = "Ждёт команды",
                )
            ) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = subInfo,
                        vpn = VpnState(Status.Off),
                        profile = sampleProfile,
                        ping = 48,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("MyChampi").assertIsDisplayed()
        rule.onNodeWithText("Погнали").assertIsDisplayed()
        rule.onNodeWithText("Ждёт команды").assertIsDisplayed()
    }

    @Test
    fun appIconsUseChumpyTileDrawables() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(AppIcon.RyChump, AppIcon.current(ctx))
        assertEquals(dev.yzewe.rynet.R.mipmap.ic_launcher_rychump, AppIcon.RyChump.res)
        assertEquals(dev.yzewe.rynet.R.drawable.rychump_ic_tile_on, AppIcon.RyChump.notif)
        assertEquals(dev.yzewe.rynet.R.drawable.rychump_ic_tile_off, AppIcon.notifOff())
        assertEquals(dev.yzewe.rynet.R.drawable.rychump_ic_tile_on, AppIcon.notif(ctx))
        assertEquals(dev.yzewe.rynet.R.mipmap.ic_launcher_chumpy, AppIcon.Classic.res)
        assertEquals(dev.yzewe.rynet.R.drawable.chumpy_ic_tile_on, AppIcon.Classic.notif)
        assertEquals(dev.yzewe.rynet.R.drawable.chumpy_ic_tile_inverted, AppIcon.ChumpyBlue.notif)
        assertEquals(dev.yzewe.rynet.R.drawable.chumpy_ic_tile_inverted, AppIcon.ChumpyDark.notif)
        assertEquals(dev.yzewe.rynet.R.mipmap.ic_launcher_rynet, AppIcon.Rynet.res)
        assertEquals(dev.yzewe.rynet.R.drawable.ic_notif_rynet, AppIcon.Rynet.notif)
    }

    @Test
    fun customIconMaskAndModeToggleWorkCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // Transparent bitmap with white square in center
        val trans = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        for (y in 20 until 44) for (x in 20 until 44) trans.setPixel(x, y, android.graphics.Color.WHITE)
        val mask1 = CustomIconStore.buildTrayMask(trans)
        assertEquals(96, mask1.width)
        assertEquals(96, mask1.height)
        assertTrue((mask1.getPixel(48, 48) ushr 24) > 200)
        assertEquals(0, mask1.getPixel(4, 4) ushr 24)
        mask1.recycle()
        trans.recycle()

        // Opaque bitmap with solid black backdrop and blue circle foreground
        val opaque = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        opaque.eraseColor(android.graphics.Color.BLACK)
        for (y in 20 until 44) for (x in 20 until 44) opaque.setPixel(x, y, android.graphics.Color.CYAN)
        val mask2 = CustomIconStore.buildTrayMask(opaque)
        assertEquals(96, mask2.width)
        assertEquals(96, mask2.height)
        assertTrue((mask2.getPixel(48, 48) ushr 24) > 200)
        assertEquals(0, mask2.getPixel(4, 4) ushr 24)
        mask2.recycle()
        opaque.recycle()

        // Create custom_icon.png and test toggling between built-in and custom modes
        val sample = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        sample.eraseColor(android.graphics.Color.MAGENTA)
        CustomIconStore.file(ctx).outputStream().use { sample.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        sample.recycle()

        assertTrue(CustomIconStore.selectCustom(ctx))
        assertTrue(CustomIconStore.isActive(ctx))
        assertTrue(ChumpyUiStore.current(ctx).useCustomIcon)
        assertTrue(CustomIconStore.isTrayIconActive(ctx))

        CustomIconStore.selectBuiltIn(ctx)
        assertFalse(CustomIconStore.isActive(ctx))
        assertFalse(ChumpyUiStore.current(ctx).useCustomIcon)
        assertFalse(CustomIconStore.isTrayIconActive(ctx))

        CustomIconStore.clear(ctx)
    }

    @Test
    fun profileCaptionFormatsAllVariantsWithoutHost() {
        val profile = Profile(
            remarks = "fi-1",
            name = "Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("cdn.example.com"),
            description = "Suomi",
            server = "cdn.example.com:443",
        )
        assertEquals("Suomi", profile.caption(ServerInfo.Description))
        assertEquals("VLESS", profile.caption(ServerInfo.Protocol))
        assertEquals("VLESS · 443", profile.caption(ServerInfo.ProtocolPort))
        assertEquals("Порт 443", profile.caption(ServerInfo.Port))
        assertEquals(null, profile.caption(ServerInfo.None))
        for (info in ServerInfo.entries) {
            val cap = profile.caption(info)
            if (cap != null) {
                assertFalse("Host leaked in caption for $info: $cap", cap.contains("cdn.example.com"))
            }
        }
    }

    @Test
    fun autoGroupHasNoWhitelistBlock() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState(),
                    ),
                ) {
                    AutoGroup(settings = Settings(autoFeature = true, autoSelect = true), onChange = {})
                }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Автовыбор по пингу").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("Белые списки").fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodesWithText("Резерв для белых списков").fetchSemanticsNodes().size)
    }

    @Test
    fun whitelistGroupRendersIndependentControls() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState(),
                    ),
                ) {
                    WhitelistGroup(
                        settings = Settings(wlEnabled = true),
                        onChange = {},
                        onOpenRules = {},
                    )
                }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Обход белых списков").assertExists()
        rule.onNodeWithText("Серверы для обхода белых списков").assertExists()
        rule.onNodeWithText("Сервер для цепочки (РФ)").assertExists()
        rule.onNodeWithText("Правила для цепочки").assertExists()
    }

    @Test
    fun homeScreenServerCardExpandsInlineServerListAndSelectsServer() {
        val finland = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        val germany = Profile(
            remarks = "de-1",
            name = "🇩🇪 Германия",
            flag = "🇩🇪",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("de.example.com"),
            server = "de.example.com",
        )
        val sub = Sub(
            id = "sub1",
            info = SubInfo("https://example.com", "MainSub", 0L, 0L, 0L, 0L, 0L, null),
        )
        var selected: Pair<String, Profile>? = null
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = sub.info,
                        vpn = VpnState(Status.Off),
                        profile = finland,
                        ping = 42,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                    serversDrawer = HomeServersDrawerState(
                        subs = listOf(sub),
                        shownSubId = "sub1",
                        selection = Selection("sub1", "fi-1"),
                        profiles = listOf(finland, germany),
                        pings = mapOf("fi-1" to 42, "de-1" to 65),
                        pingErrors = emptyMap(),
                        pinging = false,
                        waiting = { false },
                        settings = Settings(),
                        onShowSub = {},
                        onSelectProfile = { sId, p -> selected = sId to p },
                        onPingSub = { _, _ -> },
                        onStopPing = {},
                    ),
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("home_server_card").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("Германия").fetchSemanticsNodes().size)

        rule.onNodeWithText("Финляндия").performClick()
        rule.mainClock.advanceTimeBy(800)

        rule.onNodeWithText("Германия").assertIsDisplayed()
        rule.onNodeWithText("Германия").performClick()
        rule.mainClock.advanceTimeBy(800)

        assertEquals("sub1", selected?.first)
        assertEquals("de-1", selected?.second?.remarks)
    }

    @Test
    fun homeScreenExpandedServerListScrollsUpWithoutClosingAndCollapsesAtTop() {
        val profiles = (1..24).map { idx ->
            Profile(
                remarks = "srv-$idx",
                name = "🇩🇪 Server $idx",
                flag = "🇩🇪",
                group = Group.Main,
                kind = "VLESS",
                supported = true,
                hosts = listOf("s$idx.example.com"),
                server = "s$idx.example.com",
            )
        }
        val sub = Sub(
            id = "sub1",
            info = SubInfo("https://example.com", "MainSub", 0L, 0L, 0L, 0L, 0L, null),
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = sub.info,
                        vpn = VpnState(Status.Off),
                        profile = profiles.first(),
                        ping = 42,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                    serversDrawer = HomeServersDrawerState(
                        subs = listOf(sub),
                        shownSubId = "sub1",
                        selection = Selection("sub1", "srv-1"),
                        profiles = profiles,
                        pings = profiles.associate { it.remarks to 40 },
                        pingErrors = emptyMap(),
                        pinging = false,
                        waiting = { false },
                        settings = Settings(),
                        onShowSub = {},
                        onSelectProfile = { _, _ -> },
                        onPingSub = { _, _ -> },
                        onStopPing = {},
                    ),
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("home_server_card").assertIsDisplayed()

        rule.onNodeWithText("Server 1").performClick()
        rule.mainClock.advanceTimeBy(800)

        rule.onNodeWithTag("home_server_drawer_list").assertIsDisplayed()
        rule.onNodeWithText("Server 1").assertIsDisplayed()

        // Scroll down through the list twice so Server 1 scrolls off-screen.
        repeat(2) {
            rule.onNodeWithTag("home_server_drawer_list").performTouchInput {
                swipeUp(
                    startY = bottom * 0.85f,
                    endY = top + (bottom - top) * 0.15f,
                    durationMillis = 200,
                )
            }
            rule.mainClock.advanceTimeBy(400)
        }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithTag("home_server_drawer_list").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("Server 1").fetchSemanticsNodes().size)

        // Scroll back up — drawer MUST stay open while scrolling back to the top!
        repeat(3) {
            if (rule.onAllNodesWithText("Server 1").fetchSemanticsNodes().isEmpty()) {
                rule.onNodeWithTag("home_server_drawer_list").performTouchInput {
                    swipeDown(
                        startY = top + (bottom - top) * 0.25f,
                        endY = bottom * 0.80f,
                        durationMillis = 200,
                    )
                }
                rule.mainClock.advanceTimeBy(400)
            }
        }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithTag("home_server_drawer_list").assertIsDisplayed()
        rule.onNodeWithText("Server 1").assertIsDisplayed()

        // Now already at the very top: swiping down collapses the drawer cleanly.
        rule.onNodeWithTag("home_server_drawer_list").performTouchInput {
            swipeDown(
                startY = top + (bottom - top) * 0.2f,
                endY = bottom * 0.9f,
                durationMillis = 200,
            )
        }
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(0, rule.onAllNodesWithTag("home_server_drawer_list").fetchSemanticsNodes().size)
    }

    @Test
    fun homeDrawerDeduplicatesPinnedServersAndTriggersPing() {
        val profiles = (1..5).map { idx ->
            Profile(
                remarks = "srv-$idx",
                name = "🇩🇪 Server $idx",
                flag = "🇩🇪",
                group = Group.Main,
                kind = "VLESS",
                supported = true,
                hosts = listOf("s$idx.example.com"),
                server = "s$idx.example.com",
            )
        }
        val sub = Sub(
            id = "sub1",
            info = SubInfo("https://example.com", "MainSub", 0L, 0L, 0L, 0L, 0L, null),
        )
        var pingedSub: String? = null
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = sub.info,
                        vpn = VpnState(Status.Off),
                        profile = profiles[1],
                        ping = 42,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                    serversDrawer = HomeServersDrawerState(
                        subs = listOf(sub),
                        shownSubId = "sub1",
                        selection = Selection("sub1", "srv-2"),
                        profiles = profiles,
                        pings = profiles.associate { it.remarks to 40 },
                        pingErrors = emptyMap(),
                        pinging = false,
                        waiting = { false },
                        settings = Settings(pins = mapOf("sub1" to listOf("srv-1", "srv-3"))),
                        onShowSub = {},
                        onSelectProfile = { _, _ -> },
                        onPingSub = { subId, _ -> pingedSub = subId },
                        onStopPing = {},
                    ),
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Server 2").performClick()
        rule.mainClock.advanceTimeBy(800)

        rule.onNodeWithTag("home_server_drawer_list").assertIsDisplayed()
        assertEquals(1, rule.onAllNodesWithText("Server 1").fetchSemanticsNodes().size)
        assertEquals(1, rule.onAllNodesWithText("Server 3").fetchSemanticsNodes().size)

        rule.onNodeWithTag("home_drawer_ping_button").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(200)
        assertEquals("sub1", pingedSub)
    }

    private fun verifyHomeButtonAndAnimation(
        buttonStyle: ConnectButtonStyle,
        animStyle: ConnectAnimationStyle,
    ) {
        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        var toggleCount = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val ui = ChumpyUiSettings(
                themeMode = ThemeMode.Dark,
                connectButtonStyle = buttonStyle,
                connectAnimationStyle = animStyle,
            )
            ChumpyTheme(ui) {
                ConnectEffectContainer(style = animStyle) {
                    ChumpyHomeScreen(
                        state = ChumpyHomeState(
                            subscriptionName = "MainSub",
                            sub = null,
                            vpn = VpnState(Status.Off),
                            profile = profile,
                            ping = 38,
                        ),
                        onToggle = { toggleCount++ },
                        onOpenServers = {},
                        onPingCurrent = {},
                        onOpenStats = {},
                        onOpenAutoWhy = {},
                        onOpenChain = {},
                        onGeoDownload = {},
                        onDismissAlert = {},
                        onDismissUiError = {},
                    )
                }
            }
        }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("home_connect_button").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(1100)
        assertEquals("Tap failed for $buttonStyle / $animStyle", 1, toggleCount)
    }

    @Test
    fun connectButtonSettingsPersistAndAllStylesRespondToTap() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ChumpyUiStore.update(ctx) {
            it.copy(
                connectButtonStyle = ConnectButtonStyle.QUANTUM_CORE,
                connectAnimationStyle = ConnectAnimationStyle.EXPLOSION,
            )
        }
        val persisted = ChumpyUiStore.current(ctx)
        assertEquals(ConnectButtonStyle.QUANTUM_CORE, persisted.connectButtonStyle)
        assertEquals(ConnectAnimationStyle.EXPLOSION, persisted.connectAnimationStyle)

        verifyHomeButtonAndAnimation(ConnectButtonStyle.COOKIE_FLOWER, ConnectAnimationStyle.EXPLOSION)
    }

    @Test
    fun connectButtonQuantumCoreAndRippleAnimationWork() {
        verifyHomeButtonAndAnimation(ConnectButtonStyle.QUANTUM_CORE, ConnectAnimationStyle.RIPPLE_RINGS)
    }

    @Test
    fun connectButtonPowerRingAndAuroraAnimationWork() {
        verifyHomeButtonAndAnimation(ConnectButtonStyle.POWER_RING, ConnectAnimationStyle.AURORA_SWEEP)
    }

    @Test
    fun connectButtonTextPillAndStarburstAnimationWork() {
        verifyHomeButtonAndAnimation(ConnectButtonStyle.TEXT_PILL, ConnectAnimationStyle.STARBURST)
    }

    @Test
    fun connectButtonWavePillAndLiquidWaveAnimationWork() {
        verifyHomeButtonAndAnimation(ConnectButtonStyle.PILL_WAVE, ConnectAnimationStyle.LIQUID_WAVE)
    }

    @Test
    fun newMinimalistButtonsAndEffectsWorkAndPersist() {
        assertEquals(11, ConnectButtonStyle.entries.size)
        assertEquals(13, ConnectAnimationStyle.entries.size)
        ConnectButtonStyle.entries.forEach { style ->
            assertTrue("Empty title for $style", style.title().isNotBlank())
            assertTrue("Empty summary for $style", style.summary().isNotBlank())
        }
        ConnectAnimationStyle.entries.forEach { effect ->
            assertTrue("Empty title for $effect", effect.title().isNotBlank())
            assertTrue("Empty summary for $effect", effect.summary().isNotBlank())
        }

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ChumpyUiStore.update(ctx) {
            it.copy(
                connectButtonStyle = ConnectButtonStyle.SQUIRCLE_HALO,
                connectAnimationStyle = ConnectAnimationStyle.EDGE_FRAME,
            )
        }
        val persisted = ChumpyUiStore.current(ctx)
        assertEquals(ConnectButtonStyle.SQUIRCLE_HALO, persisted.connectButtonStyle)
        assertEquals(ConnectAnimationStyle.EDGE_FRAME, persisted.connectAnimationStyle)

        val pairs = listOf(
            ConnectButtonStyle.SQUIRCLE_HALO to ConnectAnimationStyle.SILK_VEIL,
            ConnectButtonStyle.ECLIPSE_DISC to ConnectAnimationStyle.HORIZON_GLOW,
            ConnectButtonStyle.ZEN_RIPPLE to ConnectAnimationStyle.PRISM_RING,
            ConnectButtonStyle.MINIMAL_SWITCH to ConnectAnimationStyle.FINE_MIST,
            ConnectButtonStyle.EQUALIZER_BAR to ConnectAnimationStyle.EDGE_FRAME,
        )
        var buttonStyle by mutableStateOf(pairs.first().first)
        var animStyle by mutableStateOf(pairs.first().second)
        var status by mutableStateOf(Status.Off)
        var toggles = 0
        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(
                ChumpyUiSettings(
                    themeMode = ThemeMode.Dark,
                    connectButtonStyle = buttonStyle,
                    connectAnimationStyle = animStyle,
                ),
            ) {
                ConnectEffectContainer(style = animStyle) {
                    ChumpyHomeScreen(
                        state = ChumpyHomeState(
                            subscriptionName = "MainSub",
                            sub = null,
                            vpn = VpnState(status),
                            profile = profile,
                            ping = 36,
                        ),
                        onToggle = { toggles++ },
                        onOpenServers = {},
                        onPingCurrent = {},
                        onOpenStats = {},
                        onOpenAutoWhy = {},
                        onOpenChain = {},
                        onGeoDownload = {},
                        onDismissAlert = {},
                        onDismissUiError = {},
                    )
                }
            }
        }
        pairs.forEachIndexed { idx, (btn, eff) ->
            rule.runOnUiThread {
                buttonStyle = btn
                animStyle = eff
                status = Status.Off
            }
            rule.mainClock.advanceTimeBy(300)
            rule.waitForIdle()
            rule.onNodeWithTag("home_connect_button").assertIsDisplayed().performClick()
            rule.mainClock.advanceTimeBy(100)
            rule.waitForIdle()
            assertEquals("Tap failed for $btn / $eff", idx + 1, toggles)
            rule.mainClock.advanceTimeBy(350)
            rule.runOnUiThread { status = Status.Connecting }
            rule.mainClock.advanceTimeBy(350)
            rule.runOnUiThread { status = Status.On }
            rule.mainClock.advanceTimeBy(900)
        }
    }

    @Test
    fun connectAnimationNonePlaysCleanly() {
        var anim by mutableStateOf(ConnectAnimationStyle.NONE)
        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        var toggles = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(
                ChumpyUiSettings(
                    themeMode = ThemeMode.Dark,
                    connectButtonStyle = ConnectButtonStyle.COOKIE_FLOWER,
                    connectAnimationStyle = anim,
                ),
            ) {
                ConnectEffectContainer(style = anim) {
                    ChumpyHomeScreen(
                        state = ChumpyHomeState(
                            subscriptionName = "MainSub",
                            sub = null,
                            vpn = VpnState(Status.Off),
                            profile = profile,
                            ping = 38,
                        ),
                        onToggle = { toggles++ },
                        onOpenServers = {},
                        onPingCurrent = {},
                        onOpenStats = {},
                        onOpenAutoWhy = {},
                        onOpenChain = {},
                        onGeoDownload = {},
                        onDismissAlert = {},
                        onDismissUiError = {},
                    )
                }
            }
        }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag("home_connect_button").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(300)
        assertEquals(1, toggles)
    }

    @Test
    fun newYearEditionAtmosphereGlobeAndEffectsWork() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val festiveGreeting = dev.yzewe.rynet.ui.chumpy.screens.resolveHomeGreeting(
            ChumpyUiSettings(newYearMode = true),
            hour = 0,
        )
        assertTrue("Expected 2027 greeting, got $festiveGreeting", festiveGreeting?.contains("2027") == true)
        val regularGreeting = dev.yzewe.rynet.ui.chumpy.screens.resolveHomeGreeting(
            ChumpyUiSettings(newYearMode = false),
            hour = 0,
        )
        assertTrue("Expected regular greeting, got $regularGreeting", regularGreeting?.contains("2027") == false)

        ChumpyUiStore.update(ctx) { it.copy(newYearMode = false) }
        assertEquals(false, ChumpyUiStore.current(ctx).newYearMode)
        ChumpyUiStore.update(ctx) {
            it.copy(
                newYearMode = true,
                connectButtonStyle = ConnectButtonStyle.SNOW_GLOBE,
                connectAnimationStyle = ConnectAnimationStyle.NEW_YEAR_SALUTE,
            )
        }
        assertEquals(true, ChumpyUiStore.current(ctx).newYearMode)

        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        var animStyle by mutableStateOf(ConnectAnimationStyle.WINTER_FLURRY)
        var status by mutableStateOf(Status.Off)
        var toggles = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(
                ChumpyUiSettings(
                    themeMode = ThemeMode.Dark,
                    newYearMode = true,
                    connectButtonStyle = ConnectButtonStyle.SNOW_GLOBE,
                    connectAnimationStyle = animStyle,
                ),
            ) {
                ConnectEffectContainer(style = animStyle) {
                    androidx.compose.foundation.layout.Box {
                        ChumpyHomeScreen(
                            state = ChumpyHomeState(
                                subscriptionName = "MainSub",
                                sub = null,
                                vpn = VpnState(status),
                                profile = profile,
                                ping = 32,
                            ),
                            onToggle = { toggles++ },
                            onOpenServers = {},
                            onPingCurrent = {},
                            onOpenStats = {},
                            onOpenAutoWhy = {},
                            onOpenChain = {},
                            onGeoDownload = {},
                            onDismissAlert = {},
                            onDismissUiError = {},
                        )
                        dev.yzewe.rynet.ui.chumpy.components.NewYearAtmosphereOverlay(
                            enabled = true,
                            vpnUp = status == Status.On,
                            dimmed = false,
                        )
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(300)
        rule.waitForIdle()
        rule.onNodeWithTag("home_connect_button").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(200)
        rule.waitForIdle()
        assertEquals(1, toggles)
        rule.runOnUiThread {
            animStyle = ConnectAnimationStyle.NEW_YEAR_SALUTE
            status = Status.Connecting
        }
        rule.mainClock.advanceTimeBy(450)
        rule.runOnUiThread { status = Status.On }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
        rule.onNodeWithTag("home_connect_button").assertIsDisplayed()
    }

    @Test
    fun connectEffectContainerRespectsDynamicStyleChangesAndNone() {
        var style by mutableStateOf(ConnectAnimationStyle.LIQUID_WAVE)
        var triggeredCount = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ConnectEffectContainer(
                    style = style,
                    onTriggered = { triggeredCount++ },
                ) {
                    val trigger = LocalConnectEffectTrigger.current
                    Button(onClick = { trigger?.invoke(Offset.Unspecified) }) {
                        Text("TriggerEffect")
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("TriggerEffect").performClick()
        rule.mainClock.advanceTimeBy(1700)
        assertEquals(1, triggeredCount)

        rule.runOnUiThread { style = ConnectAnimationStyle.EXPLOSION }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("TriggerEffect").performClick()
        rule.mainClock.advanceTimeBy(1400)
        assertEquals(2, triggeredCount)

        rule.runOnUiThread { style = ConnectAnimationStyle.NONE }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("TriggerEffect").performClick()
        rule.mainClock.advanceTimeBy(500)
        assertEquals(2, triggeredCount)
    }

    @Test
    fun continuousPhaseClockIsMonotonicSmoothAndCoastsToStop() {
        var phase = 0.0
        var speed = 0.0
        val dt = 1.0 / 60.0
        val tau = 2.0 * Math.PI
        var prevWobble: Double? = null
        var prevCometX: Double? = null
        var prevCometY: Double? = null

        // 10s Connecting (2.8x) + 50s On (1.0x) + 3s Off (0.0x) = 3780 frames
        for (frame in 0 until 3780) {
            val target = when {
                frame < 600 -> 2.8
                frame < 3600 -> 1.0
                else -> 0.0
            }
            val (nextPhase, nextSpeed) = advanceContinuousPhase(
                phase = phase,
                speed = speed,
                targetSpeed = target,
                dtSeconds = dt,
                damping = 4.5,
            )
            assertTrue("Phase must never step backwards", nextPhase >= phase)
            phase = nextPhase
            speed = nextSpeed

            // Cookie Flower two-harmonic wobble must have zero wrap discontinuity across 60s
            val w1 = (phase * 1.22) % tau
            val w2 = (phase * 1.59) % tau
            val wobble = 0.13 * kotlin.math.sin(1.0 + w1) + 0.075 * kotlin.math.cos(0.6 - w2)
            prevWobble?.let { prev ->
                assertTrue(
                    "Cookie wobble jumped by ${kotlin.math.abs(wobble - prev)} at frame $frame",
                    kotlin.math.abs(wobble - prev) < 0.04,
                )
            }
            prevWobble = wobble

            // Quantum Core non-integer comet speed (-2.22 rad/s) must never jump across 60s
            val headAngle = (0.5 + 2.094 + phase * -2.22) % tau
            val cx = kotlin.math.cos(headAngle)
            val cy = kotlin.math.sin(headAngle)
            if (prevCometX != null && prevCometY != null) {
                val dist = kotlin.math.hypot(cx - prevCometX, cy - prevCometY)
                assertTrue("Quantum comet jumped by $dist at frame $frame", dist < 0.14)
            }
            prevCometX = cx
            prevCometY = cy
        }

        // After 3s of coasting to 0.0, speed must settle smoothly near zero
        assertTrue("Expected coasted speed < 0.004, got $speed", speed < 0.004)
    }

    @Test
    fun heroConnectButtonsAnimateContinuouslyAcrossStatusTransitions() {
        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        var status by mutableStateOf(Status.Off)
        var buttonStyle by mutableStateOf(ConnectButtonStyle.COOKIE_FLOWER)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(
                ChumpyUiSettings(
                    themeMode = ThemeMode.Dark,
                    connectButtonStyle = buttonStyle,
                ),
            ) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = null,
                        vpn = VpnState(status),
                        profile = profile,
                        ping = 42,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                )
            }
        }

        val animatedStyles = listOf(
            ConnectButtonStyle.COOKIE_FLOWER,
            ConnectButtonStyle.QUANTUM_CORE,
            ConnectButtonStyle.POWER_RING,
            ConnectButtonStyle.PILL_WAVE,
        )
        for (style in animatedStyles) {
            rule.runOnUiThread {
                buttonStyle = style
                status = Status.Connecting
            }
            rule.mainClock.advanceTimeBy(350)
            rule.runOnUiThread { status = Status.On }
            rule.mainClock.advanceTimeBy(600)
            rule.runOnUiThread { status = Status.Off }
            rule.mainClock.advanceTimeBy(350)
            rule.onNodeWithTag("home_connect_button").assertIsDisplayed()
        }
    }

    @Test
    fun chumpyHomeAndConnectionShowWifiAutomationStatus() {
        var openedWifi = false
        val profile = Profile(
            remarks = "fi-1",
            name = "🇫🇮 Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
            server = "fi.example.com",
        )
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = null,
                        vpn = VpnState(status = Status.Off, wifiPausedSsid = "Home_5G"),
                        profile = profile,
                        ping = 35,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                    onOpenWifi = { openedWifi = true },
                )
            }
        }
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Пауза · Home_5G").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(150)
        assertTrue(openedWifi)
    }

    @Test
    fun chumpyServersScreenExpandsAndSelectsBalancerMembers() {
        val m1 = Profile(
            remarks = "nl-grp${Profile.MEMBER_SEP}1",
            name = "Amsterdam #1",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("nl1.example.com"),
            server = "nl1.example.com:443",
        )
        val m2 = Profile(
            remarks = "nl-grp${Profile.MEMBER_SEP}2",
            name = "Amsterdam #2",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "XHTTP",
            supported = true,
            hosts = listOf("nl2.example.com"),
            server = "nl2.example.com:443",
        )
        val balancer = Profile(
            remarks = "nl-grp",
            name = "Нидерланды",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "Balancer",
            supported = true,
            hosts = listOf("nl1.example.com", "nl2.example.com"),
            description = "Nederland, Amsterdam",
            members = listOf(m1, m2),
        )
        val sub = Sub("sub1", SubInfo("https://example.com/sub", "MainSub", 0L, 0L, 0L, 0L, 1L, null))
        var selectedProfile: Profile? = null

        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyServersScreen(
                    subs = listOf(sub),
                    shownSubId = "sub1",
                    selection = Selection("sub1", "nl-grp"),
                    profiles = listOf(balancer),
                    pings = mapOf("nl-grp" to 59, m1.remarks to 59, m2.remarks to 64),
                    pingErrors = emptyMap(),
                    pinging = false,
                    pingProgress = 0 to 0,
                    waiting = { false },
                    refreshingIds = emptySet(),
                    tunnelUp = false,
                    settings = Settings(),
                    iconEpoch = 0,
                    onShowSub = {},
                    onRefreshSub = {},
                    onEditSub = {},
                    onCopyAllServers = {},
                    onRemoveDead = {},
                    onDeleteSub = {},
                    onOpenSubRules = {},
                    onAddInput = { _, _ -> },
                    onSelectProfile = { _, p -> selectedProfile = p },
                    onPingSub = { _, _ -> },
                    onPingOne = { _, _ -> },
                    onStopPing = {},
                    onSpeedTest = {},
                    onTogglePin = { _, _, _ -> },
                    onSetChainEntry = {},
                    onOpenAutoWhy = {},
                    onToggleAuto = {},
                    onUpdateSettings = {},
                    onDisconnect = {},
                    serverPrefs = null,
                    localEdit = null,
                )
            }
        }

        rule.mainClock.advanceTimeBy(300)
        // Members are collapsed initially
        assertEquals(0, rule.onAllNodesWithText("Amsterdam #1").fetchSemanticsNodes().size)
        // Tap small expand arrow
        rule.onNodeWithTag("expand_balancer_nl-grp").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        rule.onNodeWithText("Amsterdam #1").assertIsDisplayed()
        rule.onNodeWithText("Amsterdam #2").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(150)
        assertEquals(m2.remarks, selectedProfile?.remarks)
        // Tapping arrow again collapses members
        rule.onNodeWithTag("expand_balancer_nl-grp").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithText("Amsterdam #1").fetchSemanticsNodes().size)
    }

    @Test
    fun homeDrawerExpandsAndSelectsBalancerMembers() {
        val m1 = Profile(
            remarks = "fi-grp${Profile.MEMBER_SEP}1",
            name = "Helsinki #1",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi1.example.com"),
            server = "fi1.example.com:443",
        )
        val m2 = Profile(
            remarks = "fi-grp${Profile.MEMBER_SEP}2",
            name = "Helsinki #2",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "XHTTP",
            supported = true,
            hosts = listOf("fi2.example.com"),
            server = "fi2.example.com:443",
        )
        val balancer = Profile(
            remarks = "fi-grp",
            name = "Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "Balancer",
            supported = true,
            hosts = listOf("fi1.example.com", "fi2.example.com"),
            description = "Suomi, Helsinki",
            members = listOf(m1, m2),
        )
        val sub = Sub("sub1", SubInfo("https://example.com/sub", "MainSub", 0L, 0L, 0L, 0L, 1L, null))
        var selectedProfile: Profile? = null

        rule.mainClock.autoAdvance = false
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyHomeScreen(
                    state = ChumpyHomeState(
                        subscriptionName = "MainSub",
                        sub = sub.info,
                        vpn = VpnState(Status.Off),
                        profile = balancer,
                        ping = 60,
                    ),
                    onToggle = {},
                    onOpenServers = {},
                    onPingCurrent = {},
                    onOpenStats = {},
                    onOpenAutoWhy = {},
                    onOpenChain = {},
                    onGeoDownload = {},
                    onDismissAlert = {},
                    onDismissUiError = {},
                    serversDrawer = HomeServersDrawerState(
                        subs = listOf(sub),
                        shownSubId = "sub1",
                        selection = Selection("sub1", "fi-grp"),
                        profiles = listOf(balancer),
                        pings = mapOf("fi-grp" to 60, m1.remarks to 60, m2.remarks to 65),
                        pingErrors = emptyMap(),
                        pinging = false,
                        waiting = { false },
                        settings = Settings(),
                        onShowSub = {},
                        onSelectProfile = { _, p -> selectedProfile = p },
                        onPingSub = { _, _ -> },
                        onStopPing = {},
                    ),
                )
            }
        }

        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithText("Финляндия").performClick()
        rule.mainClock.advanceTimeBy(800)
        assertEquals(0, rule.onAllNodesWithText("Helsinki #1").fetchSemanticsNodes().size)
        rule.onNodeWithTag("home_expand_balancer_fi-grp").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(800)
        rule.waitForIdle()
        rule.onNodeWithText("Helsinki #1").assertIsDisplayed()
        rule.onNodeWithText("Helsinki #2").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(150)
        assertEquals(m2.remarks, selectedProfile?.remarks)
    }

    @Test
    fun searchMatchesBalancerMembersAndSortsMembersByPing() {
        val slow = Profile(
            remarks = "nl${Profile.MEMBER_SEP}1",
            name = "Amsterdam Slow",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("nl1.example.com"),
        )
        val fast = Profile(
            remarks = "nl${Profile.MEMBER_SEP}2",
            name = "Rotterdam Fast",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "XHTTP",
            supported = true,
            hosts = listOf("nl2.example.com"),
        )
        val balancer = Profile(
            remarks = "nl",
            name = "Нидерланды",
            flag = "🇳🇱",
            group = Group.Main,
            kind = "Balancer",
            supported = true,
            hosts = listOf("nl1.example.com", "nl2.example.com"),
            members = listOf(slow, fast),
        )
        val sections = listOf(dev.yzewe.rynet.data.Section("Main", listOf(balancer)))

        val found = search(sections, "Rotterdam")
        assertEquals(1, found.size)
        assertEquals("nl", found.first().items.first().remarks)

        val ordered = sorted(sections, dev.yzewe.rynet.data.ServerSort.Ping, mapOf(slow.remarks to 180, fast.remarks to 42))
        assertEquals(listOf(fast.remarks, slow.remarks), ordered.first().items.first().members.map { it.remarks })
    }

    @Test
    fun aboutScreenDisplaysGitHubUpdaterAndStatsMergesTraffic() {
        val merged = dev.yzewe.rynet.ui.chumpy.screens.ChumpyStatsCollector.mergeDayTraffic(
            week = listOf(dev.yzewe.rynet.ui.chumpy.data.DailyTraffic(100L, 1000L, 500L)),
            epochDay = 100L,
            addRx = 2000L,
            addTx = 300L,
        )
        assertEquals(1, merged.size)
        assertEquals(3000L, merged[0].rx)
        assertEquals(800L, merged[0].tx)

        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyAboutScreen(
                    vpnStatus = Status.Off,
                    onOpenDiag = {},
                    onOpenBackup = {},
                )
            }
        }
        rule.onNodeWithText("Проверить обновления").assertIsDisplayed()
        rule.onNodeWithText("GitHub Releases · mikkikss/RyChump").assertIsDisplayed()
    }

    @Test
    fun serversScreenHidesTimedOutAndFailedServersWhenFilterActive() {
        val alive = Profile(
            remarks = "fi-ok",
            name = "Финляндия",
            flag = "🇫🇮",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("fi.example.com"),
        )
        val dead = Profile(
            remarks = "us-dead",
            name = "США Мёртвый",
            flag = "🇺🇸",
            group = Group.Main,
            kind = "VLESS",
            supported = true,
            hosts = listOf("us.example.com"),
        )
        val sub = Sub("sub1", SubInfo("https://example.com/sub", "MainSub", 0L, 0L, 0L, 0L, 1L, null))
        rule.setContent {
            ChumpyTheme(ChumpyUiSettings(themeMode = ThemeMode.Dark)) {
                ChumpyServersScreen(
                    subs = listOf(sub),
                    shownSubId = "sub1",
                    selection = Selection("sub1", "fi-ok"),
                    profiles = listOf(alive, dead),
                    pings = mapOf("fi-ok" to 55, "us-dead" to dev.yzewe.rynet.data.Pings.TIMEOUT),
                    pingErrors = emptyMap(),
                    pinging = false,
                    pingProgress = 0 to 0,
                    waiting = { false },
                    refreshingIds = emptySet(),
                    tunnelUp = false,
                    settings = Settings(),
                    iconEpoch = 0,
                    onShowSub = {},
                    onRefreshSub = {},
                    onEditSub = {},
                    onCopyAllServers = {},
                    onRemoveDead = {},
                    onDeleteSub = {},
                    onOpenSubRules = {},
                    onAddInput = { _, _ -> },
                    onSelectProfile = { _, _ -> },
                    onPingSub = { _, _ -> },
                    onPingOne = { _, _ -> },
                    onStopPing = {},
                    onSpeedTest = {},
                    onTogglePin = { _, _, _ -> },
                    onSetChainEntry = {},
                    onOpenAutoWhy = {},
                    onToggleAuto = {},
                    onUpdateSettings = {},
                    onDisconnect = {},
                    serverPrefs = null,
                    localEdit = null,
                )
            }
        }
        rule.onNodeWithText("США Мёртвый").assertIsDisplayed()
        rule.onNodeWithText(" · таймаут").assertIsDisplayed()
        rule.onNodeWithText("Скрыть мёртвые (1)").assertIsDisplayed().performClick()
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithText("США Мёртвый").fetchSemanticsNodes().size)
        rule.onNodeWithText("Финляндия").assertIsDisplayed()
    }
}
