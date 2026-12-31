package dev.yzewe.rynet.ui.chumpy.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.SubscriptionRules
import dev.yzewe.rynet.data.WhitelistState
import dev.yzewe.rynet.ui.GrainHomeScreen
import dev.yzewe.rynet.ui.HomeActions
import dev.yzewe.rynet.ui.HomeData
import dev.yzewe.rynet.ui.ServerEdit
import dev.yzewe.rynet.ui.ServerPrefs
import dev.yzewe.rynet.ui.SettingsPage
import dev.yzewe.rynet.ui.SubscriptionRulesSheet
import dev.yzewe.rynet.ui.chumpy.components.ConnectEffectContainer
import dev.yzewe.rynet.ui.chumpy.components.FloatingBottomBar
import dev.yzewe.rynet.ui.chumpy.components.FloatingBottomBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.LocalConnectEffectTrigger
import dev.yzewe.rynet.ui.chumpy.components.MainTab
import dev.yzewe.rynet.ui.chumpy.components.NewYearAtmosphereOverlay
import dev.yzewe.rynet.ui.chumpy.components.RefreshRateRequest
import dev.yzewe.rynet.ui.chumpy.components.SettingsCategory
import dev.yzewe.rynet.ui.chumpy.components.SystemBarsIconsDark
import dev.yzewe.rynet.ui.chumpy.components.isWideScreen
import dev.yzewe.rynet.ui.chumpy.components.recordBehindBar
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiStore
import dev.yzewe.rynet.ui.chumpy.data.ConnectAnimationStyle
import dev.yzewe.rynet.ui.chumpy.data.CustomIconStore
import dev.yzewe.rynet.ui.chumpy.data.HomeStyle
import dev.yzewe.rynet.ui.chumpy.theme.LocalDarkTheme
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarCanFade
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarUnderlay
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalHasWallpaper
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalPageOnStage
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalSurfaceOpacity
import dev.yzewe.rynet.ui.chumpy.wallpapers.MAX_WALLPAPER_BLUR
import dev.yzewe.rynet.ui.chumpy.wallpapers.WallpaperBackdrop
import dev.yzewe.rynet.ui.chumpy.wallpapers.backdropTooDark
import dev.yzewe.rynet.ui.chumpy.wallpapers.offlineDesaturation
import dev.yzewe.rynet.ui.chumpy.wallpapers.rememberDecodedWallpaper
import dev.yzewe.rynet.ui.chumpy.wallpapers.scrimColor
import dev.yzewe.rynet.ui.chumpy.wallpapers.wallpaperZoomTarget

private sealed class ShellTarget {
    data class Tab(val tab: MainTab) : ShellTarget()
    data class Setting(val category: SettingsCategory) : ShellTarget()
}

@Composable
fun ChumpyMainShell(
    homeState: ChumpyHomeState,
    subs: List<Sub>,
    shownSubId: String?,
    selection: Selection?,
    profiles: List<Profile>,
    pings: Map<String, Int>,
    pingErrors: Map<String, String>,
    pinging: Boolean,
    pingProgress: Pair<Int, Int>,
    waiting: (String) -> Boolean,
    refreshingIds: Set<String>,
    settings: Settings,
    iconEpoch: Int,
    chainEntryProfile: Profile?,
    onToggle: () -> Unit,
    onPingCurrent: () -> Unit,
    onOpenAutoWhy: () -> Unit,
    onOpenChain: () -> Unit,
    onGeoDownload: () -> Unit,
    onDismissAlert: (String) -> Unit,
    onDismissUiError: () -> Unit,
    onShowSub: (String) -> Unit,
    onRefreshSub: (Sub) -> Unit,
    onEditSub: (Sub) -> Unit,
    onCopyAllServers: (Sub) -> Unit,
    onRemoveDead: (Sub) -> Unit,
    onDeleteSub: (Sub) -> Unit,
    onAddInput: (String, (String?) -> Unit) -> Unit,
    onSelectProfile: (String, Profile) -> Unit,
    onPingSub: (String, List<String>?) -> Unit,
    onPingOne: (String, Profile) -> Unit,
    onStopPing: () -> Unit,
    onSpeedTest: (Selection) -> Unit,
    onTogglePin: (String, Profile, Boolean) -> Unit,
    onSetChainEntry: (Selection) -> Unit,
    onToggleAuto: (Boolean) -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    onDisconnect: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenDiag: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettingsPage: (SettingsPage) -> Unit,
    serverPrefs: ServerPrefs?,
    localEdit: ServerEdit?,
    wlState: WhitelistState = WhitelistState(),
    onOpenWhitelist: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val uiSettings = LocalUiSettings.current
    val motion = MaterialTheme.motionScheme

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.INTERFACE) }
    var subRulesPreview by remember { mutableStateOf<SubscriptionRules?>(null) }

    subRulesPreview?.let { rules ->
        SubscriptionRulesSheet(rules = rules, onDismiss = { subRulesPreview = null })
    }

    val vpnUp = homeState.vpn.status == Status.On && !homeState.vpn.blocked
    val currentVpnUp by rememberUpdatedState(vpnUp)
    val currentInterval by rememberUpdatedState(uiSettings.statsIntervalSec)
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            ChumpyStatsCollector.runLoop(
                context = context,
                vpnUp = { currentVpnUp },
                intervalSec = { currentInterval },
            )
        }
    }

    BackHandler(enabled = settingsOpen || selectedTab != MainTab.HOME) {
        if (settingsOpen) {
            settingsOpen = false
        } else {
            selectedTab = MainTab.HOME
        }
    }

    val wallpaper = rememberDecodedWallpaper()
    val hasWallpaper = wallpaper != null
    val wide = isWideScreen()
    val onHome = !settingsOpen && (selectedTab == MainTab.HOME || wide)
    val zoomed = !onHome && uiSettings.wallpaperPageZoom
    val targetZoom = wallpaperZoomTarget(uiSettings.wallpaperBlur) * uiSettings.wallpaperUserScale
    val scale by animateFloatAsState(
        targetValue = if (zoomed) targetZoom else uiSettings.wallpaperUserScale,
        animationSpec = motion.defaultSpatialSpec(),
        label = "shell wallpaper scale",
    )
    val blur by animateDpAsState(
        targetValue = if (onHome) 0.dp else MAX_WALLPAPER_BLUR * uiSettings.wallpaperBlur,
        animationSpec = motion.defaultSpatialSpec(),
        label = "shell wallpaper blur",
    )
    val scrim = scrimColor(uiSettings.wallpaperDimTone)
    val scrimAlpha by animateFloatAsState(
        targetValue = if (onHome) uiSettings.wallpaperDim else uiSettings.wallpaperDimScreens,
        animationSpec = motion.defaultEffectsSpec(),
        label = "shell wallpaper dim",
    )
    val barsDark = wallpaper?.let {
        backdropTooDark(it.luminance, if (onHome) uiSettings.wallpaperDim else uiSettings.wallpaperDimScreens, scrim)
    } ?: false
    SystemBarsIconsDark(dark = LocalDarkTheme.current || barsDark)

    val surfaceOpacity = if (hasWallpaper) uiSettings.surfaceOpacity else 1f
    val barCoverage = remember { mutableStateOf(false) }
    val barUnderlay = remember { mutableStateOf(false) }
    val frost = uiSettings.navigationBarBlur && !wide
    val behindBar = rememberGraphicsLayer()
    var externalEffectEpoch by remember { mutableIntStateOf(0) }
    var lastTapTriggerMs by remember { mutableLongStateOf(0L) }
    var tapInitiatedConnect by remember { mutableStateOf(false) }
    var prevVpnStatus by remember { mutableStateOf(homeState.vpn.status) }
    LaunchedEffect(homeState.vpn.status, onHome, uiSettings.connectAnimationStyle) {
        val current = homeState.vpn.status
        if (current == Status.Off || current == Status.Error) {
            tapInitiatedConnect = false
        } else if (current == Status.On && (prevVpnStatus == Status.Off || prevVpnStatus == Status.Connecting)) {
            if (
                onHome &&
                uiSettings.connectAnimationStyle != ConnectAnimationStyle.NONE &&
                !tapInitiatedConnect &&
                System.currentTimeMillis() - lastTapTriggerMs > 10_000L
            ) {
                externalEffectEpoch++
            }
            tapInitiatedConnect = false
        }
        prevVpnStatus = current
    }

    CompositionLocalProvider(
        LocalSurfaceOpacity provides surfaceOpacity,
        LocalBarCoverage provides barCoverage,
        LocalBarUnderlay provides barUnderlay,
        LocalBarCanFade provides onHome,
        LocalHasWallpaper provides hasWallpaper,
    ) {
        ConnectEffectContainer(
            style = uiSettings.connectAnimationStyle,
            externalTriggerKey = externalEffectEpoch,
            externalOriginFraction = Offset(0.5f, 0.8f),
            onTriggered = {
                lastTapTriggerMs = System.currentTimeMillis()
                tapInitiatedConnect = true
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().recordBehindBar(behindBar, frost)) {
                    val desaturate = offlineDesaturation(vpnUp)
                    wallpaper?.let { decoded ->
                        WallpaperBackdrop(
                            wallpaper = decoded,
                            scale = { scale },
                            blur = { blur },
                            scrim = scrim,
                            scrimAlpha = { scrimAlpha },
                            desaturate = { desaturate.value },
                            offsetX = { uiSettings.wallpaperOffsetX },
                            offsetY = { uiSettings.wallpaperOffsetY },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    val currentTarget: ShellTarget = remember(settingsOpen, selectedTab, selectedCategory, wide) {
                        when {
                            settingsOpen -> ShellTarget.Setting(selectedCategory)
                            wide && selectedTab == MainTab.HOME -> ShellTarget.Tab(MainTab.SERVERS)
                            else -> ShellTarget.Tab(selectedTab)
                        }
                    }

                    val renderHome: @Composable () -> Unit = {
                        CompositionLocalProvider(LocalPageOnStage provides (wide || (!settingsOpen && selectedTab == MainTab.HOME))) {
                            when (uiSettings.homeStyle) {
                                HomeStyle.CHUMPY -> ChumpyHomeScreen(
                                    state = homeState,
                                    onToggle = onToggle,
                                    onOpenServers = {
                                        settingsOpen = false
                                        selectedTab = MainTab.SERVERS
                                    },
                                    onPingCurrent = onPingCurrent,
                                    onOpenStats = {
                                        settingsOpen = false
                                        selectedTab = MainTab.STATS
                                    },
                                    onOpenAutoWhy = onOpenAutoWhy,
                                    onOpenChain = onOpenChain,
                                    onGeoDownload = onGeoDownload,
                                    onDismissAlert = onDismissAlert,
                                    onDismissUiError = onDismissUiError,
                                    onOpenWhitelist = onOpenWhitelist,
                                    onOpenWifi = { onOpenSettingsPage(SettingsPage.Wifi) },
                                    serversDrawer = HomeServersDrawerState(
                                        subs = subs,
                                        shownSubId = shownSubId,
                                        selection = selection,
                                        profiles = profiles,
                                        pings = pings,
                                        pingErrors = pingErrors,
                                        pinging = pinging,
                                        waiting = waiting,
                                        settings = settings,
                                        onShowSub = onShowSub,
                                        onSelectProfile = onSelectProfile,
                                        onPingSub = onPingSub,
                                        onStopPing = onStopPing,
                                        pingProgress = pingProgress,
                                    ),
                                )
                                HomeStyle.RYNET -> {
                                    val clock = remember { mutableLongStateOf(System.currentTimeMillis()) }
                                    LaunchedEffect(vpnUp) {
                                        while (true) {
                                            clock.longValue = System.currentTimeMillis()
                                            kotlinx.coroutines.delay(if (vpnUp) 1_000L else 15_000L)
                                        }
                                    }
                                    val customBmp = remember(uiSettings.useCustomIcon, uiSettings.customIconEpoch) {
                                        if (uiSettings.useCustomIcon) CustomIconStore.loadBitmap(context)?.asImageBitmap() else null
                                    }
                                    val activeSubIndex = subs.indexOfFirst { it.id == shownSubId }.coerceAtLeast(0)
                                    val rynetData = HomeData(
                                        title = homeState.subscriptionName ?: "RyChump",
                                        sub = homeState.sub,
                                        vpn = homeState.vpn,
                                        profile = homeState.profile,
                                        ping = homeState.ping,
                                        info = settings.serverInfo,
                                        alert = homeState.alert,
                                        geoWarn = homeState.geoWarn,
                                        geoBusy = homeState.geoBusy,
                                        exit = if (uiSettings.hideIp) null else homeState.exitIp,
                                        via = homeState.viaProfile,
                                        chain = homeState.chainOn,
                                        chainOn = homeState.chainOn,
                                        pingWaiting = homeState.pingWaiting,
                                        subIndex = activeSubIndex,
                                        subCount = subs.size.coerceAtLeast(1),
                                        autoOn = homeState.autoOn,
                                        autoSub = homeState.autoStatus,
                                        bg = settings.homeBg,
                                    )
                                    val rynetTrigger = LocalConnectEffectTrigger.current
                                    val rynetActions = HomeActions(
                                        onToggle = {
                                            if (homeState.vpn.status == Status.Off || homeState.vpn.status == Status.Error) {
                                                rynetTrigger?.invoke(Offset.Unspecified)
                                            }
                                            onToggle()
                                        },
                                        onServers = {
                                            settingsOpen = false
                                            selectedTab = MainTab.SERVERS
                                        },
                                        onSettings = {
                                            selectedCategory = SettingsCategory.INTERFACE
                                            settingsOpen = true
                                        },
                                        onSpeed = onOpenSpeed,
                                        onChain = onOpenChain,
                                        onChainSwitch = { checked ->
                                            onUpdateSettings(settings.copy(chain = checked))
                                        },
                                        onDismissAlert = onDismissAlert,
                                        onGeoDownload = onGeoDownload,
                                        onPing = onPingCurrent,
                                        onAutoSettings = onOpenAutoWhy,
                                    )
                                    GrainHomeScreen(
                                        d = rynetData,
                                        act = rynetActions,
                                        clock = clock,
                                        pane = wide,
                                        brandTitle = if (uiSettings.showHomeBrand) uiSettings.appBrandTitle.ifBlank { "RyChump" } else "",
                                        customGreeting = rememberGreetingText(uiSettings),
                                        customIcon = customBmp,
                                        bottomBarInset = if (wide) 0.dp else LocalBarReservedHeight.current,
                                        transparentBg = hasWallpaper,
                                        statusConnected = uiSettings.statusConnectedText,
                                        statusDisconnected = uiSettings.statusDisconnectedText,
                                        statusConnecting = uiSettings.statusConnectingText,
                                    )
                                }
                            }
                        }
                    }

                    val renderTarget: @Composable (ShellTarget) -> Unit = { target ->
                        when (target) {
                            is ShellTarget.Tab -> when (target.tab) {
                                MainTab.HOME -> if (!wide) renderHome()
                                MainTab.SERVERS -> ChumpyServersScreen(
                                    subs = subs,
                                    shownSubId = shownSubId,
                                    selection = selection,
                                    profiles = profiles,
                                    pings = pings,
                                    pingErrors = pingErrors,
                                    pinging = pinging,
                                    pingProgress = pingProgress,
                                    waiting = waiting,
                                    refreshingIds = refreshingIds,
                                    tunnelUp = vpnUp,
                                    settings = settings,
                                    iconEpoch = iconEpoch,
                                    onShowSub = onShowSub,
                                    onRefreshSub = onRefreshSub,
                                    onEditSub = onEditSub,
                                    onCopyAllServers = onCopyAllServers,
                                    onRemoveDead = onRemoveDead,
                                    onDeleteSub = onDeleteSub,
                                    onOpenSubRules = { sub ->
                                        sub.info.routing?.let { SubscriptionRules.parse(it) }?.let { subRulesPreview = it }
                                    },
                                    onAddInput = onAddInput,
                                    onSelectProfile = onSelectProfile,
                                    onPingSub = onPingSub,
                                    onPingOne = onPingOne,
                                    onStopPing = onStopPing,
                                    onSpeedTest = onSpeedTest,
                                    onTogglePin = onTogglePin,
                                    onSetChainEntry = onSetChainEntry,
                                    onOpenAutoWhy = onOpenAutoWhy,
                                    onToggleAuto = onToggleAuto,
                                    onUpdateSettings = onUpdateSettings,
                                    onDisconnect = onDisconnect,
                                    serverPrefs = serverPrefs,
                                    localEdit = localEdit,
                                )
                                MainTab.STATS -> ChumpyStatsScreen(
                                    tunnelUp = vpnUp,
                                    intervalSec = uiSettings.statsIntervalSec,
                                    onCycleInterval = {
                                        val next = when (uiSettings.statsIntervalSec) {
                                            1 -> 2
                                            2 -> 5
                                            else -> 1
                                        }
                                        ChumpyUiStore.update(context) { it.copy(statsIntervalSec = next) }
                                    },
                                    onOpenSpeed = onOpenSpeed,
                                    onOpenDiag = onOpenDiag,
                                )
                            }
                            is ShellTarget.Setting -> when (target.category) {
                                SettingsCategory.INTERFACE -> ChumpyInterfaceScreen(
                                    uiSettings = uiSettings,
                                    settings = settings,
                                    onUiChange = { transform -> ChumpyUiStore.update(context, transform) },
                                    onUpdateSettings = onUpdateSettings,
                                    onOpenWallpapers = onOpenWallpapers,
                                )
                                SettingsCategory.CONNECTION -> ChumpyConnectionScreen(
                                    settings = settings,
                                    chainEntryProfile = chainEntryProfile,
                                    onChange = onUpdateSettings,
                                    onOpenRules = onOpenRules,
                                    onPickChainEntry = onOpenChain,
                                    onOpenPage = onOpenSettingsPage,
                                    wlState = wlState,
                                    vpnState = homeState.vpn,
                                )
                                SettingsCategory.ABOUT -> ChumpyAboutScreen(
                                    vpnStatus = homeState.vpn.status,
                                    onOpenDiag = onOpenDiag,
                                    onOpenBackup = { onOpenSettingsPage(SettingsPage.App) },
                                )
                            }
                        }
                    }

                    if (wide) {
                        Row(
                            Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                        ) {
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                CompositionLocalProvider(LocalBarReservedHeight provides FloatingBottomBarReservedHeight) {
                                    renderHome()
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                CompositionLocalProvider(
                                    LocalBarReservedHeight provides 0.dp,
                                    LocalBarCoverage provides remember { mutableStateOf(false) },
                                    LocalBarUnderlay provides remember { mutableStateOf(false) },
                                ) {
                                    ShellPager(
                                        target = currentTarget,
                                        simpleTransitions = uiSettings.simpleTransitions,
                                        content = renderTarget,
                                    )
                                }
                            }
                        }
                    } else {
                        ShellPager(
                            target = currentTarget,
                            simpleTransitions = uiSettings.simpleTransitions,
                            content = renderTarget,
                        )
                    }
                }

                if (wallpaper == null && !onHome) {
                    AnimatedVisibility(
                        visible = !onHome,
                        enter = fadeIn(motion.defaultEffectsSpec()),
                        exit = fadeOut(motion.fastEffectsSpec()),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            val surface = MaterialTheme.colorScheme.surface
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp)
                                    .drawBehind {
                                        drawRect(
                                            Brush.verticalGradient(
                                                listOf(surface.copy(alpha = 0.97f), surface.copy(alpha = 0f)),
                                            ),
                                        )
                                    },
                            )
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(
                                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                            FloatingBottomBarReservedHeight + 8.dp,
                                    )
                                    .drawBehind {
                                        drawRect(
                                            Brush.verticalGradient(
                                                listOf(surface.copy(alpha = 0f), surface.copy(alpha = 0.97f)),
                                            ),
                                        )
                                    },
                            )
                        }
                    }
                }

                val bar: @Composable BoxScope.() -> Unit = {
                    FloatingBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        settingsOpen = settingsOpen,
                        onSettingsOpenChange = { settingsOpen = it },
                        selectedCategory = selectedCategory,
                        onCategorySelected = { selectedCategory = it },
                        backdrop = if (frost) behindBar else null,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
                if (wide) {
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                            .fillMaxWidth(0.5f),
                    ) {
                        bar()
                    }
                } else {
                    bar()
                }

                NewYearAtmosphereOverlay(
                    enabled = uiSettings.newYearMode,
                    vpnUp = vpnUp,
                    dimmed = !onHome,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ShellPager(
    target: ShellTarget,
    simpleTransitions: Boolean,
    content: @Composable (ShellTarget) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            if (simpleTransitions) {
                fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
            } else {
                (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 4 })
                    .togetherWith(fadeOut(motion.fastEffectsSpec()))
            }
        },
        label = "main shell pager",
    ) { pageTarget ->
        RefreshRateRequest(active = transition.isRunning)
        CompositionLocalProvider(LocalPageOnStage provides (transition.currentState == EnterExitState.Visible)) {
            content(pageTarget)
        }
    }
}
