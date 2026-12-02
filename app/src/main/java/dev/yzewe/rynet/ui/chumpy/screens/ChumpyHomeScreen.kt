package dev.yzewe.rynet.ui.chumpy.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.ExitIp
import dev.yzewe.rynet.data.ExpiryAlert
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.SubInfo
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.components.EmojiFlag
import dev.yzewe.rynet.ui.chumpy.components.EmojiStickers
import dev.yzewe.rynet.ui.chumpy.components.ErrorCard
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
import dev.yzewe.rynet.ui.chumpy.wallpapers.ReportBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.wallpaperBareTextDark
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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
    val contentUnderBar by remember {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    ReportBarCoverage(contentUnderBar, underlaid = false)

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = if (isSmallScreen()) 16.dp else 32.dp),
    ) {
        Box(Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .verticalScroll(scroll),
            ) {
                val context = LocalContext.current
                val ui = LocalUiSettings.current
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

                HomeServerCard(
                    state = state,
                    onClick = onOpenServers,
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        ConnectPillButton(
            status = state.vpn.status,
            blocked = state.vpn.blocked,
            onToggle = onToggle,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = LocalBarReservedHeight.current + 8.dp),
        )
    }
}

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
    fun defaultByHour(h: Int): String = when (h) {
        in 5..11 -> tr("Доброе утро", "Good morning")
        in 12..16 -> tr("Добрый день", "Good afternoon")
        in 17..22 -> tr("Добрый вечер", "Good evening")
        else -> tr("Доброй ночи", "Good night")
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

@Composable
private fun HomeServerCard(
    state: ChumpyHomeState,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ui = LocalUiSettings.current
    val flagStyle = ui.flagStyle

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

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.withSurfaceOpacity(),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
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
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onSurfaceVariant,
            )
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

@Composable
private fun ConnectPillButton(
    status: Status,
    blocked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val up = status == Status.On || blocked
    val active = up || status == Status.Connecting
    val container by animateColorAsState(
        targetValue = (if (up) colors.primary else colors.secondaryContainer).withSurfaceOpacity(),
        animationSpec = motion.defaultEffectsSpec(),
        label = "button container",
    )
    val content by animateColorAsState(
        targetValue = if (up) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "button content",
    )
    val poke = rememberHapticPoke()
    Button(
        onClick = {
            poke()
            onToggle()
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
        modifier = modifier
            .height(64.dp)
            .fillMaxWidth(),
    ) {
        WavyConnectBar(
            active = active,
            connecting = status == Status.Connecting,
            color = content,
            trackColor = content.copy(alpha = 0.30f),
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        )
    }
}

@Composable
private fun WavyConnectBar(
    active: Boolean,
    connecting: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val wavelength = 28.dp
    val amplitude = 5.dp
    val stroke = 6.dp
    val gap = 4.dp
    val motion = MaterialTheme.motionScheme
    val fill by animateFloatAsState(
        targetValue = when {
            active && !connecting -> 1f
            connecting -> 0.55f
            else -> 0f
        },
        animationSpec = motion.defaultSpatialSpec(),
        label = "fill",
    )
    val onStage = LocalPageOnStage.current
    val waving by remember(onStage) { derivedStateOf { onStage && fill > 0.001f } }
    val phase = if (waving) {
        rememberInfiniteTransition(label = "wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
            label = "wave phase",
        )
    } else {
        null
    }

    Canvas(modifier) {
        val widthPx = size.width
        val centerY = size.height / 2f
        val strokePx = stroke.toPx()
        val amplitudePx = amplitude.toPx()
        val wavelengthPx = wavelength.toPx()
        val phasePx = (phase?.value ?: 0f) * wavelengthPx

        fun wavePath(x0: Float, x1: Float, amp: Float): Path {
            val path = Path()
            var x = x0
            var y = centerY + amp * sin(2.0 * PI * (x + phasePx) / wavelengthPx).toFloat()
            path.moveTo(x, y)
            val step = wavelengthPx / 16f
            while (x < x1) {
                x = min(x + step, x1)
                y = centerY + amp * sin(2.0 * PI * (x + phasePx) / wavelengthPx).toFloat()
                path.lineTo(x, y)
            }
            return path
        }

        val wavyStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
        val gapPx = gap.toPx()
        val inset = strokePx / 2f

        fun flatTrack(x0: Float, x1: Float) {
            if (x1 - x0 <= inset) return
            drawLine(
                color = trackColor,
                start = Offset(max(x0, inset), centerY),
                end = Offset(min(x1, widthPx - inset), centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        when {
            fill >= 0.999f ->
                drawPath(wavePath(0f, widthPx, amplitudePx), color, style = wavyStroke)
            fill <= 0.001f ->
                flatTrack(0f, widthPx)
            else -> {
                val right = widthPx * fill
                flatTrack(right + gapPx, widthPx)
                drawPath(wavePath(0f, right, amplitudePx), color, style = wavyStroke)
            }
        }
    }
}
