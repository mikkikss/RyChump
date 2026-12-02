package dev.yzewe.rynet.ui.chumpy.wallpapers

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.components.AccentRow
import dev.yzewe.rynet.ui.chumpy.components.ErrorCard
import dev.yzewe.rynet.ui.chumpy.components.FloatingBottomBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.InfoChip
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.PillDestination
import dev.yzewe.rynet.ui.chumpy.components.RefreshRateRequest
import dev.yzewe.rynet.ui.chumpy.components.SubScreenBottomBar
import dev.yzewe.rynet.ui.chumpy.components.SystemBarsIconsDark
import dev.yzewe.rynet.ui.chumpy.components.isSmallScreen
import dev.yzewe.rynet.ui.chumpy.components.isWideScreen
import dev.yzewe.rynet.ui.chumpy.components.pressBounce
import dev.yzewe.rynet.ui.chumpy.components.recordBehindBar
import dev.yzewe.rynet.ui.chumpy.components.rememberContentUnderBar
import dev.yzewe.rynet.ui.chumpy.components.rememberHapticPoke
import dev.yzewe.rynet.ui.chumpy.components.screenPadding
import dev.yzewe.rynet.ui.chumpy.data.Accent
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiSettings
import dev.yzewe.rynet.ui.chumpy.data.DimTone
import dev.yzewe.rynet.ui.chumpy.data.WallpaperPalette
import dev.yzewe.rynet.ui.chumpy.data.WallpaperRegistry
import dev.yzewe.rynet.ui.chumpy.theme.LocalDarkTheme
import dev.yzewe.rynet.ui.chumpy.theme.backdropScheme
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private enum class WallpaperPage(
    override val icon: Int,
    override val filledIcon: Int = icon,
    private val ru: String,
    private val en: String,
) : PillDestination {
    PREVIEW(R.drawable.chumpy_ic_visibility, R.drawable.chumpy_ic_visibility_fill, "Превью", "Preview"),
    SETTINGS(R.drawable.chumpy_ic_tune, R.drawable.chumpy_ic_tune, "Настройки", "Settings");

    override fun label(): String = tr(ru, en)
}

private class WallpaperPageTarget(val page: WallpaperPage)

@Composable
fun WallpaperScreen(
    settings: ChumpyUiSettings,
    vpnUp: Boolean,
    onSettings: ((ChumpyUiSettings) -> ChumpyUiSettings) -> Unit,
    onSetWallpaper: (Uri) -> String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf(WallpaperPage.PREVIEW) }
    var wallpaperSelected by remember {
        mutableStateOf(WallpaperRegistry.current(context) != null)
    }
    var wallpaperVersion by remember { mutableIntStateOf(0) }
    var importError by remember { mutableStateOf<String?>(null) }
    var editPosition by remember { mutableStateOf(false) }
    var editOffsetX by remember { mutableFloatStateOf(0f) }
    var editOffsetY by remember { mutableFloatStateOf(0f) }
    var editScale by remember { mutableFloatStateOf(1f) }
    BackHandler(enabled = editPosition) { editPosition = false }
    val importScope = rememberCoroutineScope()

    suspend fun importWallpaper(load: suspend () -> String?): String? {
        importError = withContext(Dispatchers.IO) { load() }
        wallpaperSelected = WallpaperRegistry.current(context) != null
        wallpaperVersion++
        WallpaperPalette.refresh(context)
        if (importError == null) {
            onSettings {
                it.copy(
                    wallpaperDim = 0.10f,
                    wallpaperDimScreens = 0.60f,
                    wallpaperBlur = 0.30f,
                    wallpaperTextDark = false,
                    wallpaperOffsetX = 0f,
                    wallpaperOffsetY = 0f,
                    wallpaperUserScale = 1f,
                    surfaceOpacity = 0.85f,
                )
            }
        }
        return importError
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            importScope.launch { importWallpaper { onSetWallpaper(uri) } }
        }
    }

    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val wallpaperActive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val wallpaper by produceState<DecodedWallpaper?>(null, wallpaperVersion, wallpaperActive) {
        value = if (wallpaperActive) {
            withContext(Dispatchers.IO) {
                WallpaperRegistry.current(context)?.let(::decodeWallpaper) ?: run {
                    releaseWallpaperCache()
                    null
                }
            }
        } else {
            null
        }
    }

    val wide = isWideScreen()
    val poke = rememberHapticPoke()
    val liveSettings by rememberUpdatedState(settings)

    fun savePosition() {
        onSettings {
            it.copy(
                wallpaperOffsetX = editOffsetX,
                wallpaperOffsetY = editOffsetY,
                wallpaperUserScale = editScale,
            )
        }
        editPosition = false
    }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(wallpaperSelected, page) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!editPosition) {
                        if ((!wide && page != WallpaperPage.PREVIEW) || !wallpaperSelected) {
                            return@awaitEachGesture
                        }
                        if (!awaitLongPress(down)) return@awaitEachGesture
                        poke()
                        editOffsetX = liveSettings.wallpaperOffsetX
                        editOffsetY = liveSettings.wallpaperOffsetY
                        editScale = liveSettings.wallpaperUserScale
                        editPosition = true
                    }
                    wallpaper?.let { decoded ->
                        val image = decoded.image
                        val cover = maxOf(
                            size.width.toFloat() / image.width,
                            size.height.toFloat() / image.height,
                        )
                        val contain = minOf(
                            size.width.toFloat() / image.width,
                            size.height.toFloat() / image.height,
                        )
                        val floor = contain / cover
                        var dragging = false
                        var drift = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.none { it.pressed }) break
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            if (!dragging) {
                                if (!pan.x.isNaN() && !pan.y.isNaN()) drift += pan
                                if (drift.getDistance() > viewConfiguration.touchSlop ||
                                    event.changes.count { it.pressed } > 1
                                ) {
                                    dragging = true
                                }
                            }
                            if (dragging && !pan.x.isNaN() && !pan.y.isNaN() && !zoom.isNaN()) {
                                editScale = (editScale * zoom).coerceIn(floor, MAX_WALLPAPER_ZOOM)
                                val slackX = (image.width * cover * editScale - size.width) / 2f
                                val slackY = (image.height * cover * editScale - size.height) / 2f
                                if (slackX > 0f) {
                                    editOffsetX = (editOffsetX + pan.x / slackX).coerceIn(-1f, 1f)
                                }
                                if (slackY > 0f) {
                                    editOffsetY = (editOffsetY + pan.y / slackY).coerceIn(-1f, 1f)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            },
    ) {
        val surfaceOpacity = if (wallpaperSelected) settings.surfaceOpacity else 1f
        val barCoverage = remember { mutableStateOf(false) }
        val barUnderlay = remember { mutableStateOf(false) }
        val frost = settings.navigationBarBlur && !wide
        val behindBar = rememberGraphicsLayer()

        CompositionLocalProvider(
            LocalSurfaceOpacity provides surfaceOpacity,
            LocalBarCoverage provides barCoverage,
            LocalBarUnderlay provides barUnderlay,
            LocalBarCanFade provides (page == WallpaperPage.PREVIEW || wide),
            LocalHasWallpaper provides wallpaperSelected,
        ) {
            val motion = MaterialTheme.motionScheme
            val zoomed = page != WallpaperPage.PREVIEW && settings.wallpaperPageZoom
            val zoomTarget = wallpaperZoomTarget(settings.wallpaperBlur) * settings.wallpaperUserScale
            val scale by animateFloatAsState(
                targetValue = if (zoomed) zoomTarget else settings.wallpaperUserScale,
                animationSpec = motion.defaultSpatialSpec(),
                label = "wallpaper zoom",
            )
            val blur by animateDpAsState(
                targetValue = if (page == WallpaperPage.PREVIEW) 0.dp else MAX_WALLPAPER_BLUR * settings.wallpaperBlur,
                animationSpec = motion.defaultSpatialSpec(),
                label = "wallpaper blur",
            )
            val scrim = scrimColor(settings.wallpaperDimTone)
            val scrimAlpha by animateFloatAsState(
                targetValue = when {
                    editPosition -> 0f
                    page == WallpaperPage.PREVIEW -> settings.wallpaperDim
                    else -> settings.wallpaperDimScreens
                },
                animationSpec = motion.defaultEffectsSpec(),
                label = "wallpaper dim",
            )
            val settingsBackdropDark = wallpaper?.let { decoded ->
                backdropTooDark(decoded.luminance, settings.wallpaperDimScreens, scrim)
            } ?: false
            val barsDark = wallpaper?.let { decoded ->
                val barsDim = when {
                    editPosition -> 0f
                    page == WallpaperPage.PREVIEW -> settings.wallpaperDim
                    else -> settings.wallpaperDimScreens
                }
                backdropTooDark(decoded.luminance, barsDim, scrim)
            } ?: false
            SystemBarsIconsDark(dark = LocalDarkTheme.current || barsDark)

            val chromeAlpha by animateFloatAsState(
                targetValue = if (editPosition) 0f else 1f,
                animationSpec = motion.defaultEffectsSpec(),
                label = "wallpaper chrome",
            )
            val target = remember(page) { WallpaperPageTarget(page) }
            Box(Modifier.fillMaxSize().recordBehindBar(behindBar, frost)) {
                val desaturate = offlineDesaturation(vpnUp)
                wallpaper?.let { decoded ->
                    WallpaperBackdrop(
                        wallpaper = decoded,
                        scale = { if (editPosition) editScale else scale },
                        blur = { blur },
                        scrim = scrim,
                        scrimAlpha = { scrimAlpha },
                        desaturate = { desaturate.value },
                        offsetX = { if (editPosition) editOffsetX else settings.wallpaperOffsetX },
                        offsetY = { if (editPosition) editOffsetY else settings.wallpaperOffsetY },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                val previewPage: @Composable () -> Unit = {
                    CompositionLocalProvider(LocalPageOnStage provides (wide || page == WallpaperPage.PREVIEW)) {
                        WallpaperPreviewPage(
                            wallpaperSelected = wallpaperSelected,
                            importError = importError,
                            dim = settings.wallpaperDim,
                            onToggleText = { onSettings { it.copy(wallpaperTextDark = !it.wallpaperTextDark) } },
                            onDim = { value -> onSettings { it.copy(wallpaperDim = value) } },
                            onPick = {
                                runCatching {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                            onDelete = {
                                WallpaperRegistry.delete(context)
                                wallpaperSelected = false
                                wallpaperVersion++
                                WallpaperPalette.refresh(context)
                                onSettings {
                                    it.copy(
                                        wallpaperTextDark = false,
                                        wallpaperOffsetX = 0f,
                                        wallpaperOffsetY = 0f,
                                        wallpaperUserScale = 1f,
                                        surfaceOpacity = 1f,
                                    )
                                }
                            },
                        )
                    }
                }
                val settingsPage: @Composable () -> Unit = {
                    WallpaperSettingsPage(
                        settings = settings,
                        onChange = onSettings,
                        backdropDark = settingsBackdropDark,
                        wallpaperSelected = wallpaperSelected,
                    )
                }

                if (wide) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = chromeAlpha }
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    ) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            CompositionLocalProvider(LocalBarReservedHeight provides FloatingBottomBarReservedHeight) {
                                previewPage()
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            CompositionLocalProvider(
                                LocalBarReservedHeight provides 0.dp,
                                LocalBarCoverage provides remember { mutableStateOf(false) },
                                LocalBarUnderlay provides remember { mutableStateOf(false) },
                            ) {
                                AnimatedContent(
                                    targetState = target,
                                    transitionSpec = {
                                        (
                                            fadeIn(motion.defaultEffectsSpec()) +
                                                slideInVertically(motion.defaultSpatialSpec()) { it / 3 }
                                            ) togetherWith
                                            fadeOut(motion.defaultEffectsSpec())
                                    },
                                    label = "wallpaper page switch",
                                ) { switch ->
                                    RefreshRateRequest(active = transition.isRunning)
                                    when (switch.page) {
                                        WallpaperPage.PREVIEW -> {}
                                        WallpaperPage.SETTINGS -> settingsPage()
                                    }
                                }
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = target,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = chromeAlpha },
                        transitionSpec = {
                            (
                                fadeIn(motion.defaultEffectsSpec()) +
                                    slideInVertically(motion.defaultSpatialSpec()) { it / 3 }
                                ) togetherWith
                                fadeOut(motion.defaultEffectsSpec())
                        },
                        label = "wallpaper page switch",
                    ) { switch ->
                        RefreshRateRequest(active = transition.isRunning)
                        when (switch.page) {
                            WallpaperPage.PREVIEW -> previewPage()
                            WallpaperPage.SETTINGS -> settingsPage()
                        }
                    }
                }
            }

            if (wallpaper == null) {
                AnimatedVisibility(
                    visible = page == WallpaperPage.SETTINGS,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = chromeAlpha },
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
                SubScreenBottomBar(
                    items = WallpaperPage.entries,
                    selected = page,
                    onSelect = { page = it },
                    onBack = onBack,
                    bare = { it == WallpaperPage.PREVIEW },
                    backdrop = if (frost) behindBar else null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { alpha = chromeAlpha },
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

            AnimatedVisibility(
                visible = editPosition,
                enter = fadeIn(motion.defaultEffectsSpec()),
                exit = fadeOut(motion.fastEffectsSpec()),
            ) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { },
                    )
                    ConfirmPositionButton(
                        onClick = ::savePosition,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitLongPress(down: PointerInputChange): Boolean {
    val slop = viewConfiguration.touchSlop
    val abandoned = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var holding = true
        while (holding) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            val lifted = event.changes.none { it.pressed }
            val drifted = change != null && (
                change.isConsumed || (change.position - down.position).getDistance() > slop
                )
            holding = !lifted && !drifted
        }
        true
    }
    return abandoned == null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperPreviewPage(
    wallpaperSelected: Boolean,
    importError: String?,
    dim: Float,
    onToggleText: () -> Unit,
    onDim: (Float) -> Unit,
    onPick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val textScheme = backdropScheme(darkTheme = wallpaperBareTextDark())
    val motion = MaterialTheme.motionScheme
    val titleColor by animateColorAsState(
        targetValue = textScheme.primary,
        animationSpec = motion.defaultEffectsSpec(),
        label = "preview title color",
    )
    val greetingColor by animateColorAsState(
        targetValue = textScheme.onSurface,
        animationSpec = motion.defaultEffectsSpec(),
        label = "preview greeting color",
    )
    val poke = rememberHapticPoke()
    val textInteraction = remember { MutableInteractionSource() }
    val textModifier = if (wallpaperSelected) {
        Modifier.clickable(
            interactionSource = textInteraction,
            indication = null,
            role = Role.Button,
            onClick = {
                poke()
                onToggleText()
            },
        )
    } else {
        Modifier
    }
    val scroll = rememberScrollState()
    val contentUnderBar by remember {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    ReportBarCoverage(contentUnderBar, underlaid = false)
    Column(
        modifier = Modifier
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
                Text(
                    text = tr("Обои", "Wallpaper"),
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    modifier = Modifier.then(textModifier),
                )
                Text(
                    text = if (wallpaperSelected) {
                        tr("Вот так на главной", "This is Home")
                    } else {
                        tr("Пока пусто", "Empty for now")
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = greetingColor,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .then(textModifier),
                )
                if (wallpaperSelected) {
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        InfoChip(
                            value = tr("Удерживайте, чтобы подвинуть", "Hold to move & zoom"),
                            icon = R.drawable.chumpy_ic_touch_app,
                        )
                        InfoChip(
                            value = tr("Нажмите текст — сменит цвет", "Tap text to flip color"),
                            icon = R.drawable.chumpy_ic_contrast,
                        )
                    }
                }
                importError?.let { message ->
                    ErrorCard(
                        message = message,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PickWallpaperButton(
                        selected = wallpaperSelected,
                        onClick = onPick,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedVisibility(
                        visible = wallpaperSelected,
                        enter = expandHorizontally(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                        exit = shrinkHorizontally(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                    ) {
                        DeleteWallpaperButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        Surface(
            shape = CircleShape,
            color = colors.primary.copy(alpha = LocalSurfaceOpacity.current),
            contentColor = colors.onPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = LocalBarReservedHeight.current + 8.dp)
                .height(64.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.chumpy_ic_light_mode),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Slider(
                    value = dim,
                    onValueChange = onDim,
                    valueRange = 0f..1f,
                    enabled = wallpaperSelected,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.onPrimary,
                        activeTrackColor = colors.onPrimary,
                        inactiveTrackColor = colors.onPrimary.copy(alpha = 0.30f),
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(dim * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PickWallpaperButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val tileContainer by animateColorAsState(
        targetValue = if (pressed) lerp(colors.secondaryContainer, colors.onSurface, 0.1f) else colors.secondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "pick tile container",
    )
    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer.copy(alpha = LocalSurfaceOpacity.current),
        contentColor = colors.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tileContainer,
                contentColor = colors.onSecondaryContainer,
                modifier = Modifier
                    .size(48.dp)
                    .pressBounce(pressed, taps),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.chumpy_ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (selected) {
                        tr("Выбрать другие обои", "Pick another wallpaper")
                    } else {
                        tr("Выбрать обои", "Pick wallpaper")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun DeleteWallpaperButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val resting = colors.errorContainer
    val container by animateColorAsState(
        targetValue = if (pressed) lerp(resting, colors.onErrorContainer, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "delete tile container",
    )
    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        contentColor = colors.onErrorContainer,
        modifier = modifier.pressBounce(pressed, taps),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_delete),
                contentDescription = tr("Удалить обои", "Remove wallpaper"),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun ConfirmPositionButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = colors.primaryContainer.copy(alpha = 0.85f),
        contentColor = colors.onPrimaryContainer,
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
            .size(64.dp)
            .pressBounce(pressed, taps),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_check),
                contentDescription = tr("Готово", "Done"),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun WallpaperSettingsPage(
    settings: ChumpyUiSettings,
    onChange: ((ChumpyUiSettings) -> ChumpyUiSettings) -> Unit,
    backdropDark: Boolean,
    wallpaperSelected: Boolean,
) {
    val headerColor = if (backdropDark) {
        backdropScheme(darkTheme = true).onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val scroll = rememberScrollState()
    val contentUnderBar by remember {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    val groupsReachBar by rememberContentUnderBar(scroll)
    ReportBarCoverage(contentUnderBar, underlaid = groupsReachBar)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .screenPadding()
            .verticalScroll(scroll)
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    LocalBarReservedHeight.current,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WallpaperSection(
            title = tr("Обои", "Wallpaper"),
            icon = R.drawable.chumpy_ic_wallpaper,
            labelColor = headerColor,
        ) {
            WallpaperGroup(
                {
                    DimToneRow(
                        selected = settings.wallpaperDimTone,
                        onSelect = { tone -> onChange { it.copy(wallpaperDimTone = tone) } },
                        enabled = wallpaperSelected,
                    )
                },
                {
                    SliderRow(
                        icon = R.drawable.chumpy_ic_light_mode,
                        hint = null,
                        value = settings.wallpaperDimScreens,
                        onChange = { value -> onChange { it.copy(wallpaperDimScreens = value) } },
                        enabled = wallpaperSelected,
                    )
                },
                {
                    SliderRow(
                        icon = R.drawable.chumpy_ic_blur_on,
                        hint = tr("Размытие фона на других экранах", "Background blur on other screens"),
                        value = settings.wallpaperBlur,
                        onChange = { value -> onChange { it.copy(wallpaperBlur = value) } },
                        enabled = wallpaperSelected,
                    )
                },
            )
            WallpaperGroup(
                {
                    ToggleTileRow(
                        title = tr("Приближение при переходе", "Zoom on navigation"),
                        hint = tr("Обои плавно приближаются вне главной", "Wallpaper subtly zooms away from Home"),
                        icon = R.drawable.chumpy_ic_zoom_in,
                        checked = settings.wallpaperPageZoom,
                        onChange = { checked -> onChange { it.copy(wallpaperPageZoom = checked) } },
                        enabled = wallpaperSelected,
                    )
                },
                {
                    ToggleTileRow(
                        title = tr("Чёрно-белые без VPN", "Grayscale when offline"),
                        hint = tr("Обесцвечивать обои, пока туннель отключён", "Desaturate wallpaper while tunnel is down"),
                        icon = R.drawable.chumpy_ic_contrast,
                        checked = settings.grayscaleOffline,
                        onChange = { checked -> onChange { it.copy(grayscaleOffline = checked) } },
                        enabled = wallpaperSelected,
                    )
                },
            )
        }
        WallpaperSection(
            title = tr("Интерфейс", "Interface"),
            icon = R.drawable.chumpy_ic_appearance,
            labelColor = headerColor,
        ) {
            WallpaperGroup(
                {
                    AccentRow(
                        selected = settings.accent,
                        onSelect = { accent -> onChange { it.copy(accent = accent) } },
                        customColor = Color(settings.customAccent),
                        onPickCustom = { color ->
                            onChange { it.copy(accent = Accent.CUSTOM, customAccent = color.toArgb()) }
                        },
                        monetPlaceholders = true,
                    )
                },
                {
                    SliderRow(
                        icon = R.drawable.chumpy_ic_opacity,
                        hint = tr("Непрозрачность карточек и панелей", "Card and bar opacity"),
                        value = settings.surfaceOpacity,
                        enabled = wallpaperSelected,
                        valueRange = 0.30f..1f,
                        onChange = { value -> onChange { it.copy(surfaceOpacity = value) } },
                    )
                },
            )
        }
    }
}

@Composable
private fun WallpaperSection(
    title: String,
    @DrawableRes icon: Int,
    labelColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = labelColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
            )
        }
        content()
    }
}

@Composable
private fun WallpaperGroup(vararg rows: @Composable () -> Unit) {
    val outer = MaterialTheme.shapes.extraLarge
    val inner = MaterialTheme.shapes.extraSmall
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outer),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEachIndexed { index, row ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalSurfaceOpacity.current),
                shape = RoundedCornerShape(
                    topStart = if (index == 0) outer.topStart else inner.topStart,
                    topEnd = if (index == 0) outer.topEnd else inner.topEnd,
                    bottomStart = if (index == rows.lastIndex) outer.bottomStart else inner.bottomStart,
                    bottomEnd = if (index == rows.lastIndex) outer.bottomEnd else inner.bottomEnd,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row()
            }
        }
    }
}

@Composable
private fun DimToneRow(
    selected: DimTone,
    onSelect: (DimTone) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = tr("Тон затемнения", "Scrim tone"),
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
            Text(
                text = tr("Цвет подложки на других экранах", "Backdrop tint on other screens"),
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToneButton(
                icon = R.drawable.chumpy_ic_brightness_auto,
                label = tr("Системный", "System"),
                selected = selected == DimTone.AUTO,
                onClick = { onSelect(DimTone.AUTO) },
                enabled = enabled,
            )
            ToneButton(
                icon = R.drawable.chumpy_ic_light_mode,
                label = tr("Светлый", "Light"),
                selected = selected == DimTone.LIGHT,
                onClick = { onSelect(DimTone.LIGHT) },
                enabled = enabled,
            )
            ToneButton(
                icon = R.drawable.chumpy_ic_dark_mode,
                label = tr("Тёмный", "Dark"),
                selected = selected == DimTone.DARK,
                onClick = { onSelect(DimTone.DARK) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun ToneButton(
    icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val resting = when {
        !enabled -> colors.onSurface.copy(alpha = 0.12f)
        selected -> colors.primary
        else -> colors.secondaryContainer
    }
    val container by animateColorAsState(
        targetValue = if (pressed && enabled) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "tone button container",
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            selected -> colors.onPrimary
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "tone button content",
    )
    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        modifier = Modifier
            .size(48.dp)
            .pressBounce(pressed, taps),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun SliderRow(
    icon: Int,
    hint: String?,
    value: Float,
    onChange: (Float) -> Unit,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = valueRange,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
        hint?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun ToggleTileRow(
    title: String,
    hint: String,
    @DrawableRes icon: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val resting = when {
        !enabled -> colors.onSurface.copy(alpha = 0.12f)
        checked -> colors.primary
        else -> colors.secondaryContainer
    }
    val container by animateColorAsState(
        targetValue = if (pressed && enabled) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "toggle tile container",
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            checked -> colors.onPrimary
            else -> colors.onSecondaryContainer
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "toggle tile content",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
            ) {
                poke()
                taps++
                onChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.38f),
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = container,
            contentColor = content,
            modifier = Modifier
                .size(48.dp)
                .pressBounce(pressed, taps),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
