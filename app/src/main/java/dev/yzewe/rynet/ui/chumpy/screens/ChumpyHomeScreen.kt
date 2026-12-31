package dev.yzewe.rynet.ui.chumpy.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.ExitIp
import dev.yzewe.rynet.data.ExpiryAlert
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Section
import dev.yzewe.rynet.data.Selection
import dev.yzewe.rynet.data.ServerInfo
import dev.yzewe.rynet.data.ServerSort
import dev.yzewe.rynet.data.ServerView
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Sub
import dev.yzewe.rynet.data.SubInfo
import dev.yzewe.rynet.data.Subscription
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.caption
import dev.yzewe.rynet.data.pinnedBy
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.components.CookieBackdrop
import dev.yzewe.rynet.ui.chumpy.components.EmojiFlag
import dev.yzewe.rynet.ui.chumpy.components.EmojiStickers
import dev.yzewe.rynet.ui.chumpy.components.ErrorCard
import dev.yzewe.rynet.ui.chumpy.components.HomeConnectButton
import dev.yzewe.rynet.ui.chumpy.components.InfoChip
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.PrideFlagIcon
import dev.yzewe.rynet.ui.chumpy.components.isSmallScreen
import dev.yzewe.rynet.ui.chumpy.components.rememberHapticPoke
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingEmoji
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingFlag
import dev.yzewe.rynet.ui.chumpy.components.splitLeadingPrideFlag
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiSettings
import dev.yzewe.rynet.ui.chumpy.data.CustomIconStore
import dev.yzewe.rynet.ui.chumpy.data.FlagStyle
import dev.yzewe.rynet.ui.chumpy.data.GreetingMode
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.theme.backdropScheme
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalPageOnStage
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalSurfaceOpacity
import dev.yzewe.rynet.ui.chumpy.wallpapers.ReportBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.wallpaperBareTextDark
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity
import dev.yzewe.rynet.ui.sorted
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ChumpyHomeState(
    val subscriptionName: String?,
    val sub: SubInfo?,
    val vpn: VpnState,
    val profile: Profile?,
    val ping: Int?,
    val pingWaiting: Boolean = false,
    val exitIp: ExitIp? = null,
    val exitFlags: Boolean = true,
    val autoOn: Boolean = false,
    val autoStatus: String? = null,
    val wlActive: Boolean = false,
    val wlChainActive: Boolean = false,
    val wlChainName: String? = null,
    val chainOn: Boolean = false,
    val viaProfile: Profile? = null,
    val alert: ExpiryAlert? = null,
    val geoWarn: Boolean = false,
    val geoBusy: Boolean = false,
    val uiError: String? = null,
)

@Stable
data class HomeServersDrawerState(
    val subs: List<Sub>,
    val shownSubId: String?,
    val selection: Selection?,
    val profiles: List<Profile>,
    val pings: Map<String, Int>,
    val pingErrors: Map<String, String>,
    val pinging: Boolean,
    val waiting: (String) -> Boolean,
    val settings: Settings,
    val onShowSub: (String) -> Unit,
    val onSelectProfile: (String, Profile) -> Unit,
    val onPingSub: (String, List<String>?) -> Unit,
    val onStopPing: () -> Unit,
    val pingProgress: Pair<Int, Int> = 0 to 0,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChumpyHomeScreen(
    state: ChumpyHomeState,
    onToggle: () -> Unit,
    onOpenServers: () -> Unit,
    onPingCurrent: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAutoWhy: () -> Unit,
    onOpenChain: () -> Unit,
    onGeoDownload: () -> Unit,
    onDismissAlert: (String) -> Unit,
    onDismissUiError: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenWhitelist: () -> Unit = {},
    onOpenWifi: () -> Unit = {},
    serversDrawer: HomeServersDrawerState? = null,
) {
    val textScheme = backdropScheme(darkTheme = wallpaperBareTextDark())
    val titleColor by animateColorAsState(
        targetValue = textScheme.primary,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "home title color",
    )
    val greetingColor by animateColorAsState(
        targetValue = textScheme.onSurface,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "home greeting color",
    )

    val scroll = rememberScrollState()
    val drawerProgress = remember { Animatable(0f) }
    var drawerExpandedMode by remember { mutableStateOf(false) }
    val drawerOpen by remember { derivedStateOf { drawerProgress.value > 0.01f } }
    val contentUnderBar by remember {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    ReportBarCoverage(contentUnderBar, underlaid = false)

    val scope = rememberCoroutineScope()
    val poke = rememberHapticPoke()
    val density = LocalDensity.current
    val onStage = LocalPageOnStage.current
    val ui = LocalUiSettings.current
    val buttonStyle = ui.connectButtonStyle
    val connectStatusLabel = when {
        state.vpn.status == Status.On || state.vpn.blocked ->
            ui.statusConnectedText.trim().ifEmpty { tr("Подключено", "Connected") }
        state.vpn.status == Status.Connecting ->
            ui.statusConnectingText.trim().ifEmpty { tr("Подключение…", "Connecting…") }
        else -> tr("Подключить", "Connect")
    }

    LaunchedEffect(onStage) {
        if (!onStage && (drawerProgress.value > 0f || drawerExpandedMode)) {
            drawerProgress.snapTo(0f)
            drawerExpandedMode = false
        }
    }

    val drawerSpring = remember {
        spring<Float>(dampingRatio = 0.90f, stiffness = 320f)
    }

    suspend fun settleDrawer(target: Float, velocityPx: Float = 0f, rangePx: Float = 1f) {
        val wantExpanded = target > 0.5f
        if (drawerExpandedMode != wantExpanded) poke()
        drawerExpandedMode = wantExpanded
        val initialVel = if (rangePx > 1f) (-velocityPx / rangePx).coerceIn(-8f, 8f) else 0f
        drawerProgress.animateTo(
            targetValue = target,
            animationSpec = drawerSpring,
            initialVelocity = initialVel,
        )
    }

    BackHandler(enabled = serversDrawer != null && drawerOpen) {
        scope.launch { settleDrawer(0f) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = if (isSmallScreen()) 16.dp else 32.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (buttonStyle.isHeroCentered) {
                        Modifier
                            .navigationBarsPadding()
                            .padding(bottom = LocalBarReservedHeight.current + 8.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            var collapsedHeightPx by remember { mutableIntStateOf(0) }
            val collapsedHeight = if (collapsedHeightPx > 0) {
                with(density) { collapsedHeightPx.toDp() }
            } else {
                84.dp
            }
            val bottomGap = 16.dp
            val topClearance = statusBarTop + 14.dp
            val expandedHeight = (maxHeight - topClearance - bottomGap)
                .coerceAtLeast((collapsedHeight + 180.dp).coerceAtMost(maxHeight - bottomGap))
            val expandedHeightPx = with(density) { expandedHeight.roundToPx() }
            val dragRangeDp = (expandedHeight - collapsedHeight).coerceAtLeast(120.dp)
            val dragRangePx = with(density) { dragRangeDp.toPx() }.coerceAtLeast(1f)

            fun applyDragDelta(deltaPx: Float): Float {
                if (serversDrawer == null) return 0f
                val current = drawerProgress.value
                val next = (current - deltaPx / dragRangePx).coerceIn(0f, 1f)
                val consumedPx = (current - next) * dragRangePx
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    drawerProgress.snapTo(next)
                }
                return consumedPx
            }

            fun finishDrag(velocityPx: Float) {
                if (serversDrawer == null) return
                scope.launch {
                    val p = drawerProgress.value
                    val target = if (drawerExpandedMode) {
                        when {
                            velocityPx > 450f -> 0f
                            velocityPx < -450f -> 1f
                            p < 0.72f -> 0f
                            else -> 1f
                        }
                    } else {
                        when {
                            velocityPx < -450f -> 1f
                            velocityPx > 450f -> 0f
                            p > 0.28f -> 1f
                            else -> 0f
                        }
                    }
                    settleDrawer(target, velocityPx, dragRangePx)
                }
            }

            val heroNestedScroll = remember(dragRangePx, drawerExpandedMode) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (serversDrawer == null || drawerExpandedMode || source != NestedScrollSource.UserInput) {
                            return Offset.Zero
                        }
                        if (drawerProgress.value > 0.001f) {
                            return Offset(0f, applyDragDelta(available.y))
                        }
                        return Offset.Zero
                    }

                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (serversDrawer == null || drawerExpandedMode || source != NestedScrollSource.UserInput) {
                            return Offset.Zero
                        }
                        if (available.y < 0f && drawerProgress.value < 1f) {
                            return Offset(0f, applyDragDelta(available.y))
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (serversDrawer == null || drawerExpandedMode) return Velocity.Zero
                        if (drawerProgress.value > 0.001f) {
                            finishDrag(available.y)
                            return available
                        }
                        return Velocity.Zero
                    }
                }
            }

            val areaDragState = rememberDraggableState { delta ->
                applyDragDelta(delta)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (serversDrawer != null) {
                            Modifier.draggable(
                                orientation = Orientation.Vertical,
                                state = areaDragState,
                                enabled = !drawerExpandedMode,
                                onDragStopped = { velocity -> finishDrag(velocity) },
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val heroMaxShiftPx = with(density) { 40.dp.toPx() }
                val heroMotionModifier = Modifier.graphicsLayer {
                    val p = drawerProgress.value.coerceIn(0f, 1f)
                    alpha = (1f - p * 2.2f).coerceIn(0f, 1f)
                    val s = lerpFloat(1f, 0.93f, p)
                    scaleX = s
                    scaleY = s
                    translationY = -heroMaxShiftPx * p
                }
                val renderHeroDetails: @Composable (Modifier) -> Unit = { colMod ->
                    Column(modifier = colMod) {
                        val context = LocalContext.current
                        val customIcon = remember(ui.useCustomIcon, ui.customIconEpoch) {
                            if (ui.useCustomIcon) CustomIconStore.loadBitmap(context)?.asImageBitmap() else null
                        }
                        val currentIcon = remember(ui.useCustomIcon, ui.customIconEpoch) {
                            AppIcon.current(context)
                        }
                        val brand = ui.appBrandTitle.trim()
                        val showBrandRow = ui.showHomeBrand && brand.isNotEmpty()
                        if (showBrandRow) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (customIcon != null) {
                                    Image(
                                        bitmap = customIcon,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(7.dp)),
                                    )
                                } else {
                                    BuiltInAppIconBadge(
                                        variant = currentIcon,
                                        modifier = Modifier.size(24.dp),
                                        shape = RoundedCornerShape(7.dp),
                                        borderWidth = 0.dp,
                                    )
                                }
                                Text(
                                    text = brand,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = titleColor,
                                )
                                if (ui.newYearMode) {
                                    Surface(
                                        shape = CircleShape,
                                        color = textScheme.primaryContainer.copy(alpha = 0.78f),
                                        contentColor = textScheme.onPrimaryContainer,
                                    ) {
                                        Text(
                                            text = "❄ 2027",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                        val greeting = rememberGreetingText(ui)
                        if (!greeting.isNullOrBlank()) {
                            if (showBrandRow) {
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.displayMedium,
                                color = greetingColor,
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        HomeInfoChips(
                            state = state,
                            onPingCurrent = onPingCurrent,
                            onOpenStats = onOpenStats,
                            onOpenAutoWhy = onOpenAutoWhy,
                            onOpenChain = onOpenChain,
                            onOpenWhitelist = onOpenWhitelist,
                            onOpenWifi = onOpenWifi,
                        )

                        Spacer(Modifier.height(12.dp))
                        val activeError = state.uiError ?: state.vpn.error
                        HomeAppear(visible = activeError != null) {
                            activeError?.let { msg ->
                                ErrorCard(
                                    message = msg,
                                    supporting = tr("Подробности в Статистике → Логи ядра", "See details in Stats → Core logs"),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                        .then(
                                            if (state.uiError != null) Modifier.clickable(onClick = onDismissUiError) else Modifier,
                                        ),
                                )
                            }
                        }
                        HomeAppear(visible = state.geoWarn) {
                            GeoWarnCard(
                                busy = state.geoBusy,
                                onDownload = onGeoDownload,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                        }
                        HomeAppear(visible = state.alert != null) {
                            state.alert?.let { alert ->
                                ExpiryAlertCard(
                                    alert = alert,
                                    onDismiss = { onDismissAlert(alert.sub) },
                                    modifier = Modifier.padding(bottom = 10.dp),
                                )
                            }
                        }
                    }
                }

                val heroScrollModifier = Modifier
                    .fillMaxWidth()
                    .then(if (serversDrawer != null) Modifier.nestedScroll(heroNestedScroll) else Modifier)
                    .verticalScroll(scroll, enabled = !drawerExpandedMode)

                if (buttonStyle.isHeroCentered) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = collapsedHeight + bottomGap)
                            .then(heroMotionModifier),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(top = statusBarTop + 16.dp, bottom = 18.dp),
                            contentAlignment = BiasAlignment(0f, 0.42f),
                        ) {
                            HomeConnectButton(
                                style = buttonStyle,
                                status = state.vpn.status,
                                blocked = state.vpn.blocked,
                                statusLabel = connectStatusLabel,
                                onToggle = onToggle,
                            )
                        }
                        renderHeroDetails(heroScrollModifier)
                    }
                } else {
                    renderHeroDetails(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = collapsedHeight + bottomGap)
                            .then(heroScrollModifier)
                            .then(heroMotionModifier),
                    )
                }

                HomeExpandableServerCard(
                    state = state,
                    serversDrawer = serversDrawer,
                    currentProgress = { drawerProgress.value },
                    drawerExpandedMode = drawerExpandedMode,
                    collapsedHeightPx = collapsedHeightPx,
                    expandedHeight = expandedHeight,
                    expandedHeightPx = expandedHeightPx,
                    onMeasureCollapsedHeight = { h ->
                        if (drawerProgress.value < 0.01f && h > 0 && h != collapsedHeightPx) {
                            collapsedHeightPx = h
                        }
                    },
                    onDragDelta = ::applyDragDelta,
                    onDragEnd = ::finishDrag,
                    onExpand = {
                        if (serversDrawer != null) {
                            scope.launch { settleDrawer(1f) }
                        } else {
                            onOpenServers()
                        }
                    },
                    onCollapse = { scope.launch { settleDrawer(0f) } },
                    onOpenFullServers = {
                        scope.launch {
                            drawerProgress.snapTo(0f)
                            drawerExpandedMode = false
                            onOpenServers()
                        }
                    },
                    onSelectProfile = { subId, profile ->
                        serversDrawer?.onSelectProfile?.invoke(subId, profile)
                        scope.launch { settleDrawer(0f) }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomGap),
                )
            }
        }

        if (!buttonStyle.isHeroCentered) {
            HomeConnectButton(
                style = buttonStyle,
                status = state.vpn.status,
                blocked = state.vpn.blocked,
                statusLabel = connectStatusLabel,
                onToggle = onToggle,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = LocalBarReservedHeight.current + 8.dp),
            )
        }
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

private fun lerpInt(start: Int, stop: Int, fraction: Float): Int = (start + (stop - start) * fraction).roundToInt()

@Composable
internal fun rememberGreetingText(ui: ChumpyUiSettings): String? {
    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (isActive) {
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(30_000L)
        }
    }
    return resolveHomeGreeting(ui, hour)
}

internal fun resolveHomeGreeting(ui: ChumpyUiSettings, hour: Int): String? {
    fun defaultByHour(h: Int): String = if (ui.newYearMode) {
        when (h) {
            in 0..4 -> tr("С Новым 2027 годом", "Happy New Year 2027")
            in 5..11 -> tr("Снежного утра · 2027", "Snowy morning · 2027")
            in 12..16 -> tr("С Новым годом", "Happy New Year")
            else -> tr("Уютного вечера · 2027", "Cozy evening · 2027")
        }
    } else {
        when (h) {
            in 5..11 -> tr("Доброе утро", "Good morning")
            in 12..16 -> tr("Добрый день", "Good afternoon")
            in 17..22 -> tr("Добрый вечер", "Good evening")
            else -> tr("Доброй ночи", "Good night")
        }
    }
    return when (ui.greetingMode) {
        GreetingMode.HIDDEN -> null
        GreetingMode.CUSTOM -> ui.customGreeting.trim().ifEmpty { defaultByHour(hour) }
        GreetingMode.TIME_OF_DAY -> when (hour) {
            in 5..11 -> ui.greetingMorning.trim().ifEmpty { defaultByHour(hour) }
            in 12..16 -> ui.greetingAfternoon.trim().ifEmpty { defaultByHour(hour) }
            in 17..22 -> ui.greetingEvening.trim().ifEmpty { defaultByHour(hour) }
            else -> ui.greetingNight.trim().ifEmpty { defaultByHour(hour) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeInfoChips(
    state: ChumpyHomeState,
    onPingCurrent: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAutoWhy: () -> Unit,
    onOpenChain: () -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenWifi: () -> Unit = {},
) {
    val up = state.vpn.status == Status.On && !state.vpn.blocked
    val connecting = state.vpn.status == Status.Connecting
    val colors = MaterialTheme.colorScheme
    val ui = LocalUiSettings.current
    val stats by ChumpyStatsCollector.snapshot.collectAsStateWithLifecycleSafe()
    val poke = rememberHapticPoke()

    val statusLabel = when {
        state.vpn.blocked -> tr("Заблокировано", "Blocked")
        up -> ui.statusConnectedText.trim().ifEmpty { tr("Подключено", "Connected") }
        connecting -> ui.statusConnectingText.trim().ifEmpty { tr("Подключение…", "Connecting…") }
        state.vpn.status == Status.Error -> tr("Ошибка", "Error")
        else -> ui.statusDisconnectedText.trim().ifEmpty { tr("Не подключено", "Disconnected") }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        InfoChip(
            value = statusLabel,
            leading = { StatusDot(up = up) },
            container = when {
                state.vpn.blocked || state.vpn.status == Status.Error -> colors.errorContainer.withSurfaceOpacity()
                up -> colors.secondaryContainer.withSurfaceOpacity()
                else -> colors.surfaceContainerLow.withSurfaceOpacity()
            },
            content = when {
                state.vpn.blocked || state.vpn.status == Status.Error -> colors.onErrorContainer
                up -> colors.onSecondaryContainer
                else -> colors.onSurfaceVariant
            },
        )

        val expired = state.sub?.expire?.let { it in 1L..(System.currentTimeMillis() / 1000L) } == true
        if (expired) {
            InfoChip(
                value = tr("Подписка истекла", "Subscription expired"),
                container = colors.errorContainer.withSurfaceOpacity(),
                content = colors.onErrorContainer,
            )
        }

        if (up) {
            if (ui.showHomeUptime) {
                InfoChip(
                    value = uptimeText(state.vpn.since.takeIf { it > 0L }),
                    icon = R.drawable.chumpy_ic_clock,
                )
            }

            if (ui.showHomePing) {
                val pingVal = state.ping?.takeIf { it >= 0 }
                val pingSlow = (pingVal ?: 0) >= 250
                val pingText = when {
                    state.pingWaiting -> "..."
                    pingVal != null -> tr("$pingVal мс", "${pingVal}ms")
                    else -> "..."
                }
                InfoChip(
                    value = pingText,
                    animateValue = true,
                    container = if (pingSlow) colors.errorContainer.withSurfaceOpacity() else colors.surfaceContainerLow.withSurfaceOpacity(),
                    content = if (pingSlow) colors.onErrorContainer else colors.onSurface,
                    onClick = {
                        poke()
                        onPingCurrent()
                    },
                )
            }

            if (ui.showHomeSpeed) {
                InfoChip(
                    value = "↓ ${formatRate(stats?.liveDownBps ?: 0L)} · ↑ ${formatRate(stats?.liveUpBps ?: 0L)}",
                    icon = R.drawable.chumpy_ic_speed_normal,
                    onClick = {
                        poke()
                        onOpenStats()
                    },
                )
            }

            state.exitIp?.let { exit ->
                if (!ui.hideIp) {
                    val context = LocalContext.current
                    val useFlag = state.exitFlags && exit.flag.isNotEmpty() && ui.flagStyle != FlagStyle.GLOBE
                    InfoChip(
                        value = exit.ip,
                        icon = if (!useFlag) R.drawable.chumpy_ic_public else null,
                        leading = if (useFlag) {
                            {
                                EmojiFlag(
                                    emoji = exit.flag,
                                    twemoji = ui.flagStyle == FlagStyle.TWEMOJI,
                                    size = 16.dp,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            poke()
                            (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                                ?.setPrimaryClip(ClipData.newPlainText("Exit IP", exit.ip))
                            Toast.makeText(context, tr("IP скопирован: ${exit.ip}", "IP copied: ${exit.ip}"), Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }

            if (ui.showHomeLoss) {
                stats?.recentLossPercent?.let { loss ->
                    InfoChip(
                        value = tr("Потери ${loss.roundToInt()}%", "${loss.roundToInt()}% loss"),
                        icon = R.drawable.chumpy_ic_scan_delete,
                        container = colors.errorContainer.withSurfaceOpacity(),
                        content = colors.onErrorContainer,
                        animateValue = true,
                        onClick = {
                            poke()
                            onOpenStats()
                        },
                    )
                }
            }
        }

        if (state.vpn.wifiPausedSsid != null && !up && !connecting) {
            val pausedLabel = state.vpn.wifiPausedSsid.takeIf { it != "*" }
            InfoChip(
                value = if (pausedLabel != null) tr("Пауза · $pausedLabel", "Paused · $pausedLabel") else tr("Пауза · Wi-Fi", "Paused · Wi-Fi"),
                icon = R.drawable.chumpy_ic_wifi,
                container = colors.tertiaryContainer.withSurfaceOpacity(),
                content = colors.onTertiaryContainer,
                onClick = {
                    poke()
                    onOpenWifi()
                },
            )
        }

        if (state.wlActive) {
            val wlText = when {
                state.wlChainActive && !state.wlChainName.isNullOrBlank() -> tr("Обход БС · → ${state.wlChainName}", "WL bypass · → ${state.wlChainName}")
                state.wlChainActive -> tr("Обход БС · цепочка РФ", "WL bypass · RU chain")
                else -> tr("Обход БС", "WL bypass")
            }
            InfoChip(
                value = wlText,
                icon = R.drawable.chumpy_ic_directions_alt,
                onClick = {
                    poke()
                    onOpenWhitelist()
                },
            )
        }

        if (state.autoOn) {
            val autoText = if (state.wlActive) {
                tr("Авто · пауза", "Auto · paused")
            } else {
                state.autoStatus?.let { tr("Авто · $it", "Auto · $it") } ?: tr("Автовыбор", "Auto select")
            }
            InfoChip(
                value = autoText,
                icon = R.drawable.chumpy_ic_explore,
                onClick = {
                    poke()
                    onOpenAutoWhy()
                },
            )
        }

        if (state.chainOn) {
            val viaLabel = state.viaProfile?.name ?: tr("выбрать вход", "pick entry")
            InfoChip(
                value = tr("Цепочка: $viaLabel", "Chain: $viaLabel"),
                icon = R.drawable.chumpy_ic_directions,
                onClick = {
                    poke()
                    onOpenChain()
                },
            )
        }
    }
}

@Composable
private fun androidx.compose.runtime.State<StatsSnapshot>.collectAsStateWithLifecycleSafe() = this

@Composable
private fun kotlinx.coroutines.flow.StateFlow<StatsSnapshot>.collectAsStateWithLifecycleSafe(): androidx.compose.runtime.State<StatsSnapshot?> = androidx.compose.runtime.produceState<StatsSnapshot?>(initialValue = value, this) {
    collect { value = it }
}

@Composable
private fun HomeAppear(visible: Boolean, content: @Composable () -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motion.defaultEffectsSpec()) +
            expandVertically(motion.defaultSpatialSpec()) +
            slideInVertically(motion.defaultSpatialSpec()) { it / 3 },
        exit = fadeOut(motion.defaultEffectsSpec()) +
            shrinkVertically(motion.defaultSpatialSpec()) +
            slideOutVertically(motion.defaultSpatialSpec()) { it / 3 },
    ) {
        content()
    }
}

@Composable
private fun StatusDot(up: Boolean) {
    val color = LocalContentColor.current
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .then(
                if (up) Modifier.background(color)
                else Modifier.border(1.5.dp, color, CircleShape),
            ),
    )
}

@Composable
private fun uptimeText(uptimeStartMillis: Long?): String {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uptimeStartMillis) {
        if (uptimeStartMillis == null) return@LaunchedEffect
        while (isActive) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val uptime = uptimeStartMillis?.let { start -> (now - start).coerceAtLeast(0L) }
    return uptime?.let(::formatUptime) ?: "..."
}

private fun formatUptime(millis: Long): String {
    val totalSeconds = millis / 1_000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
}

private data class HomeServerFace(
    val subscription: String?,
    val title: String,
    val flag: String?,
    val stickers: List<String>,
)

private const val HOME_HIGH_PING_MS = 150

@Stable
private data class PreparedHomeDrawerData(
    val shownSub: Sub?,
    val activeSubId: String?,
    val selectedRemarks: String?,
    val orderedSections: List<Section>,
    val pinnedProfiles: List<Profile>,
    val pinnedSet: Set<String>,
    val totalCount: Int,
)

@Composable
private fun HomeExpandableServerCard(
    state: ChumpyHomeState,
    serversDrawer: HomeServersDrawerState?,
    currentProgress: () -> Float,
    drawerExpandedMode: Boolean,
    collapsedHeightPx: Int,
    expandedHeight: Dp,
    expandedHeightPx: Int,
    onMeasureCollapsedHeight: (Int) -> Unit,
    onDragDelta: (Float) -> Float,
    onDragEnd: (Float) -> Unit,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onOpenFullServers: () -> Unit,
    onSelectProfile: (String, Profile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ui = LocalUiSettings.current
    val flagStyle = ui.flagStyle
    val density = LocalDensity.current

    val rawTitle = state.profile?.name ?: tr("Выбрать сервер", "Choose a server")
    val (pride, prideStripped) = remember(rawTitle) { splitLeadingPrideFlag(rawTitle) }
    val (extractedFlag, flagStripped) = remember(prideStripped) { splitLeadingFlag(prideStripped) }
    val (stickers, cleanName) = remember(flagStripped, ui.emojiStickers) {
        if (ui.emojiStickers) splitLeadingEmoji(flagStripped) else emptyList<String>() to flagStripped
    }
    val exitFlag = state.exitIp?.flag?.takeIf { it.isNotEmpty() && state.exitFlags && state.vpn.status == Status.On }
    val resolvedFlag = exitFlag ?: state.profile?.flag?.ifBlank { null } ?: extractedFlag
    val displayTitle = cleanName.ifBlank { state.profile?.server ?: rawTitle }
    val subLabel = when {
        state.wlActive -> if (state.wlChainActive) tr("Обход БС · цепочка РФ", "WL bypass · RU chain") else tr("Обход белых списков", "Whitelist bypass")
        state.autoOn -> tr("Автовыбор по пингу", "Ping auto select")
        else -> state.subscriptionName
    }

    val drawerEnabled = serversDrawer != null
    val preparedData = if (serversDrawer != null) {
        val shownSub = remember(serversDrawer.subs, serversDrawer.shownSubId) {
            serversDrawer.subs.firstOrNull { it.id == serversDrawer.shownSubId } ?: serversDrawer.subs.firstOrNull()
        }
        val activeSubId = shownSub?.id
        val selectedRemarks = serversDrawer.selection?.takeIf { it.sub == activeSubId }?.profile
        val grouped = remember(serversDrawer.profiles, serversDrawer.settings.view) {
            if (serversDrawer.settings.view == ServerView.Single) {
                val raw = serversDrawer.profiles.filterNot { it.placeholder }
                if (raw.isEmpty()) emptyList() else listOf(Section("", raw))
            } else {
                Subscription.sections(serversDrawer.profiles)
            }
        }
        val orderedSections = remember(grouped, serversDrawer.settings.sort, serversDrawer.pings) {
            sorted(grouped, serversDrawer.settings.sort, serversDrawer.pings)
        }
        val pinnedRemarks = remember(activeSubId, serversDrawer.settings.pins) {
            activeSubId?.let { serversDrawer.settings.pinned(it) }.orEmpty()
        }
        val pinnedProfiles = remember(serversDrawer.profiles, pinnedRemarks) {
            serversDrawer.profiles.pinnedBy(pinnedRemarks)
        }
        val pinnedSet = remember(pinnedRemarks) { pinnedRemarks.toSet() }
        val dedupedSections = remember(orderedSections, pinnedSet) {
            if (pinnedSet.isEmpty()) {
                orderedSections
            } else {
                orderedSections.mapNotNull { sec ->
                    val remaining = sec.items.filterNot { it.remarks in pinnedSet }
                    if (remaining.isEmpty()) null else sec.copy(items = remaining)
                }
            }
        }
        val totalCount = remember(serversDrawer.profiles) {
            serversDrawer.profiles.count { it.supported && !it.placeholder }
        }
        remember(
            shownSub,
            activeSubId,
            selectedRemarks,
            dedupedSections,
            pinnedProfiles,
            pinnedSet,
            totalCount,
        ) {
            PreparedHomeDrawerData(
                shownSub = shownSub,
                activeSubId = activeSubId,
                selectedRemarks = selectedRemarks,
                orderedSections = dedupedSections,
                pinnedProfiles = pinnedProfiles,
                pinnedSet = pinnedSet,
                totalCount = totalCount,
            )
        }
    } else {
        null
    }

    val compactVisible by remember { derivedStateOf { currentProgress() < 0.30f } }
    val contentMounted by remember { derivedStateOf { currentProgress() > 0.01f } }

    val baseOpacity = LocalSurfaceOpacity.current
    val expandedOpacity = max(baseOpacity, 0.94f)
    val collapsedBg = colors.surfaceContainer
    val expandedBg = colors.surfaceContainerHigh
    val outlineColor = colors.outlineVariant
    val cardDragState = rememberDraggableState { delta -> onDragDelta(delta) }
    val compactShiftPx = with(density) { 10.dp.toPx() }
    val contentShiftPx = with(density) { 12.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_server_card")
            .layout { measurable, constraints ->
                val p = currentProgress().coerceIn(0f, 1f)
                val targetConstraints = if (drawerEnabled && collapsedHeightPx > 0) {
                    val targetH = lerpInt(collapsedHeightPx, expandedHeightPx, p)
                        .coerceIn(constraints.minHeight, constraints.maxHeight)
                    constraints.copy(minHeight = targetH, maxHeight = targetH)
                } else {
                    constraints
                }
                val placeable = measurable.measure(targetConstraints)
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(0, 0)
                }
            }
            .graphicsLayer {
                val p = currentProgress().coerceIn(0f, 1f)
                val r = lerp(24.dp, 28.dp, p).toPx()
                shape = RoundedCornerShape(r)
                clip = true
            }
            .drawWithContent {
                val p = currentProgress().coerceIn(0f, 1f)
                val cardAlpha = lerpFloat(baseOpacity, expandedOpacity, (p * 1.4f).coerceIn(0f, 1f))
                val bg = lerpColor(collapsedBg, expandedBg, p).copy(alpha = cardAlpha)
                drawRect(color = bg)
                drawContent()
                val borderAlpha = 0.28f * p
                if (borderAlpha > 0.01f) {
                    val cornerPx = lerp(24.dp, 28.dp, p).toPx()
                    val strokePx = 1.dp.toPx()
                    drawRoundRect(
                        color = outlineColor.copy(alpha = borderAlpha),
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius(
                            (cornerPx - strokePx / 2f).coerceAtLeast(0f),
                            (cornerPx - strokePx / 2f).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = strokePx),
                    )
                }
            }
            .then(
                if (drawerEnabled) {
                    Modifier.draggable(
                        orientation = Orientation.Vertical,
                        state = cardDragState,
                        enabled = !drawerExpandedMode,
                        onDragStopped = { v -> onDragEnd(v) },
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            if (compactVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .onSizeChanged { onMeasureCollapsedHeight(it.height) }
                        .clickable(enabled = !drawerExpandedMode, onClick = onExpand)
                        .graphicsLayer {
                            val p = currentProgress().coerceIn(0f, 1f)
                            alpha = (1f - p / 0.28f).coerceIn(0f, 1f)
                            translationY = -p * compactShiftPx
                        },
                ) {
                    if (drawerEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.onSurfaceVariant.copy(alpha = 0.26f)),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (drawerEnabled) 8.dp else 16.dp,
                            bottom = 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    pride != null -> PrideFlagIcon(pride = pride, twemoji = flagStyle == FlagStyle.TWEMOJI)
                                    resolvedFlag != null && flagStyle != FlagStyle.GLOBE -> EmojiFlag(
                                        emoji = resolvedFlag,
                                        twemoji = flagStyle == FlagStyle.TWEMOJI,
                                    )
                                    else -> Icon(
                                        painter = painterResource(R.drawable.chumpy_ic_public),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = colors.onSecondaryContainer,
                                    )
                                }
                            }
                            if (stickers.isNotEmpty()) {
                                EmojiStickers(emojis = stickers, twemoji = flagStyle == FlagStyle.TWEMOJI)
                            }
                        }

                        val motion = MaterialTheme.motionScheme
                        AnimatedContent(
                            targetState = HomeServerFace(subLabel, displayTitle, resolvedFlag, stickers),
                            transitionSpec = {
                                (
                                    fadeIn(motion.defaultEffectsSpec()) +
                                        slideInVertically(motion.defaultSpatialSpec()) { it / 2 }
                                    ) togetherWith
                                    fadeOut(motion.defaultEffectsSpec())
                            },
                            label = "server header",
                            modifier = Modifier.weight(1f),
                        ) { face ->
                            Column {
                                if (face.subscription != null) {
                                    Text(
                                        text = "${face.subscription} →",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = face.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_chevron_right),
                            contentDescription = if (drawerEnabled) tr("Список серверов", "Server list") else null,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    rotationZ = if (drawerEnabled) -90f else 0f
                                },
                            tint = colors.onSurfaceVariant,
                        )
                    }
                }
            }

            if (serversDrawer != null && preparedData != null && contentMounted) {
                HomeInlineServersContent(
                    drawer = serversDrawer,
                    prepared = preparedData,
                    vpnStatus = state.vpn.status,
                    blocked = state.vpn.blocked,
                    drawerExpandedMode = drawerExpandedMode,
                    onDragDelta = onDragDelta,
                    onDragEnd = onDragEnd,
                    onCollapse = onCollapse,
                    onOpenFullServers = onOpenFullServers,
                    onSelectProfile = onSelectProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .height(expandedHeight)
                        .graphicsLayer {
                            val p = currentProgress().coerceIn(0f, 1f)
                            val reveal = ((p - 0.30f) / 0.48f).coerceIn(0f, 1f)
                            alpha = reveal
                            translationY = (1f - reveal) * contentShiftPx
                        },
                )
            }
        }
    }
}

@Composable
private fun HomeInlineServersContent(
    drawer: HomeServersDrawerState,
    prepared: PreparedHomeDrawerData,
    vpnStatus: Status,
    blocked: Boolean,
    drawerExpandedMode: Boolean,
    onDragDelta: (Float) -> Float,
    onDragEnd: (Float) -> Unit,
    onCollapse: () -> Unit,
    onOpenFullServers: () -> Unit,
    onSelectProfile: (String, Profile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val poke = rememberHapticPoke()
    val shownSub = prepared.shownSub
    val activeSubId = prepared.activeSubId
    val selectedRemarks = prepared.selectedRemarks
    val tunnelUp = vpnStatus == Status.On && !blocked

    val orderedSections = prepared.orderedSections
    val pinnedProfiles = prepared.pinnedProfiles
    val pinnedSet = prepared.pinnedSet
    val totalCount = prepared.totalCount
    val expandedBalancers = rememberSaveable(activeSubId) { mutableStateOf(ArrayList<String>()) }
    val expandedSnapshot = expandedBalancers.value
    val isBalancerExpanded: (String) -> Boolean = remember(expandedBalancers, expandedSnapshot) {
        { key -> key in expandedBalancers.value }
    }
    val toggleBalancer: (String) -> Unit = remember(expandedBalancers) {
        { key ->
            val current = expandedBalancers.value
            expandedBalancers.value = if (key in current) {
                ArrayList(current).apply { remove(key) }
            } else {
                ArrayList(current).apply { add(key) }
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeSubId) {
        listState.scrollToItem(0)
    }

    var dragStartedAtTop by remember { mutableStateOf(true) }
    var listDraggingDrawer by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && listDraggingDrawer) {
            listDraggingDrawer = false
            onDragEnd(0f)
        }
    }

    val listNestedScroll = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (listDraggingDrawer) {
                    val consumedY = onDragDelta(available.y)
                    if (available.y < 0f && consumedY == 0f) {
                        listDraggingDrawer = false
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (consumed.y != 0f) {
                    dragStartedAtTop = false
                    return Offset.Zero
                }
                if (dragStartedAtTop && available.y > 0f && !listState.canScrollBackward) {
                    listDraggingDrawer = true
                    val consumedY = onDragDelta(available.y)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (listDraggingDrawer) {
                    listDraggingDrawer = false
                    onDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val spinAngle = if (drawer.pinging) {
        rememberInfiniteTransition(label = "home ping spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "home ping spin angle",
        )
    } else null

    val headerDragState = rememberDraggableState { delta -> onDragDelta(delta) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .draggable(
                    orientation = Orientation.Vertical,
                    state = headerDragState,
                    enabled = drawerExpandedMode,
                    onDragStopped = { v -> onDragEnd(v) },
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.onSurfaceVariant.copy(alpha = 0.45f)),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = shownSub?.title ?: tr("Серверы", "Servers"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tr("Серверов: $totalCount", "Servers: $totalCount"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }

                if (activeSubId != null) {
                    HomeDrawerPingButton(
                        pinging = drawer.pinging,
                        pingProgress = drawer.pingProgress,
                        rotationDeg = spinAngle?.value ?: 0f,
                        onClick = {
                            poke()
                            if (drawer.pinging) drawer.onStopPing() else drawer.onPingSub(activeSubId, null)
                        },
                    )
                }

                HomeHeaderIconButton(
                    icon = R.drawable.chumpy_ic_servers,
                    contentDescription = tr("Все настройки серверов", "Open Servers screen"),
                    onClick = {
                        poke()
                        onOpenFullServers()
                    },
                )

                HomeHeaderIconButton(
                    icon = R.drawable.chumpy_ic_chevron_right,
                    contentDescription = tr("Свернуть", "Collapse"),
                    rotationDeg = 90f,
                    onClick = {
                        poke()
                        onCollapse()
                    },
                )
            }

            if (drawer.subs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    drawer.subs.forEach { sub ->
                        val active = sub.id == activeSubId
                        Surface(
                            onClick = {
                                if (!active) {
                                    poke()
                                    drawer.onShowSub(sub.id)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) colors.primaryContainer else colors.surfaceContainer,
                            contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.height(32.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (drawer.profiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = headerDragState,
                        enabled = drawerExpandedMode,
                        onDragStopped = { v -> onDragEnd(v) },
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = tr("Список серверов пуст", "No servers yet"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurfaceVariant,
                    )
                    InfoChip(
                        value = tr("Открыть «Серверы»", "Open Servers"),
                        onClick = onOpenFullServers,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_server_drawer_list")
                    .pointerInput(listState) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                dragStartedAtTop = !listState.canScrollBackward
                                listDraggingDrawer = false
                            }
                        }
                    }
                    .nestedScroll(listNestedScroll),
            ) {
                var isFirstSection = true
                if (pinnedProfiles.isNotEmpty()) {
                    homeDrawerSectionItems(
                        keyPrefix = "home-pinned",
                        title = tr("Закреплённые", "Pinned"),
                        items = pinnedProfiles,
                        isFirstSection = true,
                        selectedRemarks = selectedRemarks,
                        pinnedRemarks = pinnedSet,
                        pings = drawer.pings,
                        pingErrors = drawer.pingErrors,
                        waiting = drawer.waiting,
                        info = drawer.settings.serverInfo,
                        tunnelUp = tunnelUp,
                        isExpanded = isBalancerExpanded,
                        onToggleExpand = toggleBalancer,
                        onSelect = { profile ->
                            val targetSub = activeSubId ?: return@homeDrawerSectionItems
                            poke()
                            onSelectProfile(targetSub, profile)
                        },
                    )
                    isFirstSection = false
                }
                orderedSections.forEachIndexed { secIdx, section ->
                    homeDrawerSectionItems(
                        keyPrefix = "home-sec-$secIdx-${section.title}",
                        title = section.title.takeIf { it.isNotEmpty() },
                        items = section.items,
                        isFirstSection = isFirstSection,
                        selectedRemarks = selectedRemarks,
                        pinnedRemarks = pinnedSet,
                        pings = drawer.pings,
                        pingErrors = drawer.pingErrors,
                        waiting = drawer.waiting,
                        info = drawer.settings.serverInfo,
                        tunnelUp = tunnelUp,
                        isExpanded = isBalancerExpanded,
                        onToggleExpand = toggleBalancer,
                        onSelect = { profile ->
                            val targetSub = activeSubId ?: return@homeDrawerSectionItems
                            poke()
                            onSelectProfile(targetSub, profile)
                        },
                    )
                    isFirstSection = false
                }
            }
        }
    }
}

@Composable
private fun HomeDrawerPingButton(
    pinging: Boolean,
    pingProgress: Pair<Int, Int>,
    rotationDeg: Float,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val label = when {
        pinging && pingProgress.second > 0 -> "${pingProgress.first}/${pingProgress.second}"
        pinging -> tr("Стоп", "Stop")
        else -> tr("Пинг", "Ping")
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (pinging) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (pinging) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = Modifier
            .height(34.dp)
            .testTag("home_drawer_ping_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(if (pinging) R.drawable.chumpy_ic_renew else R.drawable.chumpy_ic_speed_normal),
                contentDescription = if (pinging) tr("Остановить пинг", "Stop ping") else tr("Проверить пинг", "Ping servers"),
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = if (pinging) rotationDeg else 0f },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeHeaderIconButton(
    icon: Int,
    contentDescription: String,
    active: Boolean = false,
    rotationDeg: Float = 0f,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = Modifier.size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = rotationDeg },
            )
        }
    }
}

private fun LazyListScope.homeDrawerSectionItems(
    keyPrefix: String,
    title: String?,
    items: List<Profile>,
    isFirstSection: Boolean,
    selectedRemarks: String?,
    pinnedRemarks: Set<String>,
    pings: Map<String, Int>,
    pingErrors: Map<String, String>,
    waiting: (String) -> Boolean,
    info: ServerInfo,
    tunnelUp: Boolean,
    isExpanded: (String) -> Boolean,
    onToggleExpand: (String) -> Unit,
    onSelect: (Profile) -> Unit,
) {
    if (title != null) {
        item(key = "$keyPrefix-hdr", contentType = "section_header") {
            Text(
                text = "$title · ${items.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = 6.dp,
                    top = if (isFirstSection) 2.dp else 10.dp,
                    bottom = 4.dp,
                ),
            )
        }
    } else if (!isFirstSection) {
        item(key = "$keyPrefix-spacer", contentType = "section_spacer") {
            Spacer(Modifier.height(8.dp))
        }
    }
    itemsIndexed(
        items = items,
        key = { idx, profile -> "$keyPrefix:${profile.remarks}:$idx" },
        contentType = { _, _ -> "server_row" },
    ) { idx, profile ->
        val isFirst = idx == 0
        val isLast = idx == items.lastIndex
        val hasMembers = profile.members.isNotEmpty()
        val isRowExpanded = hasMembers && isExpanded(profile.remarks)
        val motion = MaterialTheme.motionScheme
        val bottomCorner by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isLast && !isRowExpanded) 18.dp else 6.dp,
            animationSpec = motion.defaultSpatialSpec(),
            label = "home drawer row bottom",
        )
        val rowShape = RoundedCornerShape(
            topStart = if (isFirst) 18.dp else 6.dp,
            topEnd = if (isFirst) 18.dp else 6.dp,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner,
        )
        val hasSelectedMember = profile.members.any { it.remarks == selectedRemarks }
        val guideColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            HomeDrawerServerRow(
                profile = profile,
                ping = pings[profile.remarks],
                error = pingErrors[profile.remarks],
                waiting = waiting(profile.remarks),
                selected = profile.remarks == selectedRemarks,
                pinned = profile.remarks in pinnedRemarks,
                tunnelUp = tunnelUp,
                info = info,
                shape = rowShape,
                expanded = isRowExpanded,
                hasSelectedMember = hasSelectedMember,
                onToggleExpand = { onToggleExpand(profile.remarks) },
                onClick = { onSelect(profile) },
            )
            if (hasMembers) {
                AnimatedVisibility(
                    visible = isRowExpanded,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val lineX = 10.dp.toPx()
                                val topY = 8.dp.toPx()
                                val bottomY = (size.height - 8.dp.toPx()).coerceAtLeast(topY)
                                drawLine(
                                    color = guideColor,
                                    start = Offset(lineX, topY),
                                    end = Offset(lineX, bottomY),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                            .padding(start = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        profile.members.forEachIndexed { mIdx, member ->
                            val isLastMember = mIdx == profile.members.lastIndex
                            val memberBottom = if (isLast && isLastMember) 18.dp else 6.dp
                            HomeDrawerServerRow(
                                profile = member,
                                ping = pings[member.remarks],
                                error = pingErrors[member.remarks],
                                waiting = waiting(member.remarks),
                                selected = member.remarks == selectedRemarks,
                                pinned = member.remarks in pinnedRemarks,
                                tunnelUp = tunnelUp,
                                info = info,
                                shape = RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 6.dp,
                                    bottomStart = memberBottom,
                                    bottomEnd = memberBottom,
                                ),
                                compact = true,
                                onClick = { onSelect(member) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDrawerServerRow(
    profile: Profile,
    ping: Int?,
    error: String?,
    waiting: Boolean,
    selected: Boolean,
    pinned: Boolean,
    tunnelUp: Boolean,
    info: ServerInfo,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    compact: Boolean = false,
    expanded: Boolean = false,
    hasSelectedMember: Boolean = false,
    onToggleExpand: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val ui = LocalUiSettings.current
    val flagStyle = ui.flagStyle
    val masked = ui.maskAddresses

    val (pride, prideStripped) = remember(profile.name) { splitLeadingPrideFlag(profile.name) }
    val (flag, flagStripped) = remember(prideStripped) { splitLeadingFlag(prideStripped) }
    val (stickers, stickerStripped) = remember(flagStripped, ui.emojiStickers) {
        if (ui.emojiStickers) splitLeadingEmoji(flagStripped) else emptyList<String>() to flagStripped
    }
    val resolvedFlag = profile.flag.ifBlank { flag }
    val displayTitle = stickerStripped.ifEmpty { if (masked) tr("Сервер", "Server") else profile.name }

    val selectionProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "home drawer row selection",
    )
    val baseContainer = if (compact) colors.surfaceContainerLow else colors.surfaceContainer
    val containerColor = lerpColor(baseContainer, colors.primaryContainer, selectionProgress)
    val contentColor = lerpColor(colors.onSurface, colors.onPrimaryContainer, selectionProgress)
    val supportingColor = lerpColor(colors.onSurfaceVariant, colors.onPrimaryContainer.copy(alpha = 0.78f), selectionProgress)
    val iconContainerColor = lerpColor(colors.secondaryContainer, colors.primary, selectionProgress)
    val iconContentColor = lerpColor(colors.onSecondaryContainer, colors.onPrimary, selectionProgress)

    val caption = remember(profile, info, masked) {
        if (masked) null else profile.caption(info)
    }

    Surface(
        onClick = onClick,
        enabled = profile.supported,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 50.dp else 58.dp)
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        ) {
            Box(
                modifier = Modifier.size(if (compact) 30.dp else 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                CookieBackdrop(
                    selected = selected,
                    color = iconContainerColor,
                    animated = tunnelUp,
                )
                when {
                    pride != null -> PrideFlagIcon(pride = pride, twemoji = flagStyle == FlagStyle.TWEMOJI)
                    !resolvedFlag.isNullOrBlank() && flagStyle != FlagStyle.GLOBE -> EmojiFlag(
                        emoji = resolvedFlag,
                        twemoji = flagStyle == FlagStyle.TWEMOJI,
                    )
                    profile.members.isNotEmpty() -> Icon(
                        painter = painterResource(R.drawable.chumpy_ic_explore),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = iconContentColor,
                    )
                    else -> Icon(
                        painter = painterResource(R.drawable.chumpy_ic_public),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = iconContentColor,
                    )
                }
                if (stickers.isNotEmpty()) {
                    EmojiStickers(emojis = stickers, twemoji = flagStyle == FlagStyle.TWEMOJI)
                }
            }

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (pinned) {
                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_keep),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (selected) colors.onPrimaryContainer else colors.primary,
                        )
                    }
                }
                val sub = when {
                    !profile.supported -> profile.reason ?: tr("Не поддерживается", "Unsupported")
                    profile.members.isNotEmpty() -> {
                        val countLabel = dev.yzewe.rynet.plural(profile.members.size, "сервер", "сервера", "серверов", "server")
                        listOfNotNull(countLabel, caption).joinToString(" · ")
                    }
                    !caption.isNullOrBlank() -> caption
                    else -> null
                }
                if (sub != null) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (profile.supported) supportingColor else colors.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when {
                waiting -> {
                    Text(
                        text = "...",
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor,
                    )
                }
                !error.isNullOrBlank() || (ping != null && ping < 0) -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorContainer,
                        contentColor = colors.onErrorContainer,
                    ) {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                ping != null && ping >= 0 -> {
                    val slow = ping >= HOME_HIGH_PING_MS
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            slow -> colors.errorContainer
                            selected -> colors.primary.copy(alpha = 0.16f)
                            else -> colors.secondaryContainer
                        },
                        contentColor = when {
                            slow -> colors.onErrorContainer
                            selected -> colors.onPrimaryContainer
                            else -> colors.onSecondaryContainer
                        },
                    ) {
                        Text(
                            text = tr("$ping мс", "${ping}ms"),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onPrimaryContainer,
                )
            }

            if (profile.members.isNotEmpty()) {
                val poke = rememberHapticPoke()
                ExpandMembersArrow(
                    expanded = expanded,
                    tint = when {
                        selected -> contentColor
                        expanded || hasSelectedMember -> colors.primary
                        else -> supportingColor
                    },
                    container = when {
                        selected -> contentColor.copy(alpha = 0.14f)
                        expanded || hasSelectedMember -> colors.primary.copy(alpha = 0.14f)
                        else -> colors.surfaceContainerHighest.copy(alpha = 0.72f)
                    },
                    contentDescription = if (expanded) tr("Свернуть серверы", "Collapse servers") else tr("Развернуть серверы", "Expand servers"),
                    onClick = {
                        poke()
                        onToggleExpand()
                    },
                    size = 28.dp,
                    modifier = Modifier.testTag("home_expand_balancer_${profile.remarks}"),
                )
            }
        }
    }
}

@Composable
private fun GeoWarnCard(
    busy: Boolean,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_download),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = tr("Нужны базы маршрутизации", "Routing databases needed"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = tr("Для умной маршрутизации по доменам", "Required for smart domain routing"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            InfoChip(
                value = if (busy) tr("Загрузка…", "Downloading…") else tr("Скачать", "Download"),
                onClick = if (busy) null else onDownload,
                container = colors.primaryContainer.withSurfaceOpacity(),
                content = colors.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ExpiryAlertCard(
    alert: ExpiryAlert,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.errorContainer.withSurfaceOpacity(),
        contentColor = colors.onErrorContainer,
        onClick = onDismiss,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_error),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = alert.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_close),
                contentDescription = tr("Скрыть", "Dismiss"),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
