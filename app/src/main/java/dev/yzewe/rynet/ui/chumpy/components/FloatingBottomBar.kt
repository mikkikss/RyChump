package dev.yzewe.rynet.ui.chumpy.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.theme.backdropScheme
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarCanFade
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarCoverage
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalBarUnderlay
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalHasWallpaper
import dev.yzewe.rynet.ui.chumpy.wallpapers.LocalSurfaceOpacity
import dev.yzewe.rynet.ui.chumpy.wallpapers.scrimColor
import dev.yzewe.rynet.ui.chumpy.wallpapers.wallpaperBareTextDark
import kotlin.math.roundToInt

private val BarHeight = 64.dp
private val BarVerticalPadding = 12.dp
private val ItemHeight = 48.dp
private val NavFrostBlur = 24.dp

private val LocalBarTint = staticCompositionLocalOf<() -> Float> { { 1f } }
private val LocalBarLift = staticCompositionLocalOf<() -> Float> { { 0f } }

private const val BAR_LIFT_MILLIS = 500
private const val INDICATOR_LIFT = 0.2f
private const val BAR_UNDERLAY_SHARE = 0.25f

@Composable
private fun underlayDepth(): Float =
    with(LocalDensity.current) { (BarVerticalPadding + BarHeight * BAR_UNDERLAY_SHARE).toPx() }

@Composable
fun rememberContentUnderBar(scroll: ScrollState): State<Boolean> {
    val depth = underlayDepth()
    return remember(scroll, depth) {
        derivedStateOf { scroll.viewportSize > 0 && scroll.maxValue - scroll.value > depth }
    }
}

@Composable
fun rememberContentUnderBar(list: LazyListState): State<Boolean> {
    val depth = underlayDepth()
    return remember(list, depth) {
        derivedStateOf {
            val info = list.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            when {
                last == null -> false
                last.index < info.totalItemsCount - 1 -> true
                else -> last.offset + last.size - (info.viewportEndOffset - info.afterContentPadding) > depth
            }
        }
    }
}

@Composable
fun FloatingBottomBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    settingsOpen: Boolean,
    onSettingsOpenChange: (Boolean) -> Unit,
    selectedCategory: SettingsCategory,
    onCategorySelected: (SettingsCategory) -> Unit,
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = classicNavigationBar(),
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())).using(null)
        },
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier,
        label = "bar style",
    ) { classic ->
        if (classic) {
            ClassicBar(backdrop = backdrop) {
                val calm = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = settingsOpen,
                    transitionSpec = {
                        val direction = if (targetState) 1 else -1
                        (slideInHorizontally(calm.defaultSpatialSpec()) { it * direction } + fadeIn(calm.defaultEffectsSpec()))
                            .togetherWith(
                                slideOutHorizontally(calm.defaultSpatialSpec()) { -it * direction } + fadeOut(calm.defaultEffectsSpec()),
                            )
                            .using(null)
                    },
                    label = "classic tabs <-> categories",
                ) { open ->
                    ClassicBarRow {
                        if (open) {
                            ClassicBarButton(R.drawable.chumpy_ic_arrow_back, tr("Назад", "Back")) {
                                onSettingsOpenChange(false)
                            }
                            ClassicBarItems(
                                SettingsCategory.entries,
                                selectedCategory,
                                onCategorySelected,
                            )
                        } else {
                            val colors = if (LocalBarCanFade.current) homeBarItemColors() else NavigationBarItemDefaults.colors()
                            ClassicBarItems(
                                MainTab.entries,
                                selectedTab,
                                onTabSelected,
                                colors,
                                bare = { it == MainTab.HOME },
                            )
                            ClassicBarButton(R.drawable.chumpy_ic_settings, tr("Настройки", "Settings"), colors) {
                                onSettingsOpenChange(true)
                            }
                        }
                    }
                }
            }
        } else {
            FloatingMainBar(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                settingsOpen = settingsOpen,
                onSettingsOpenChange = onSettingsOpenChange,
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected,
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun floatingBarMargin() = if (isSmallScreen()) 16.dp else 32.dp

@Composable
private fun FloatingMainBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    settingsOpen: Boolean,
    onSettingsOpenChange: (Boolean) -> Unit,
    selectedCategory: SettingsCategory,
    onCategorySelected: (SettingsCategory) -> Unit,
    backdrop: GraphicsLayer?,
) {
    val motion = MaterialTheme.motionScheme
    BoxWithConstraints {
        val labelBudget = (maxWidth - floatingBarMargin() * 2 - BarHeight - 12.dp -
            (BarHeight - ItemHeight) - ItemHeight * 3 - 8.dp).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = floatingBarMargin(), vertical = BarVerticalPadding)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarSurface(backdrop = backdrop) {
                AnimatedContent(
                    targetState = settingsOpen,
                    transitionSpec = { morph(motion) },
                    contentAlignment = Alignment.CenterStart,
                    label = "tabs <-> back",
                ) { open ->
                    if (open) {
                        RoundBarButton(
                            icon = R.drawable.chumpy_ic_arrow_back,
                            contentDescription = tr("Назад", "Back"),
                            onClick = { onSettingsOpenChange(false) },
                        )
                    } else {
                        PillItems(
                            MainTab.entries,
                            selectedTab,
                            onTabSelected,
                            labelBudget = labelBudget,
                        )
                    }
                }
            }
            BarSurface(backdrop = backdrop) {
                AnimatedContent(
                    targetState = settingsOpen,
                    transitionSpec = { morph(motion) },
                    contentAlignment = Alignment.CenterStart,
                    label = "settings <-> categories",
                ) { open ->
                    if (open) {
                        PillItems(
                            SettingsCategory.entries,
                            selectedCategory,
                            onCategorySelected,
                            labelBudget = labelBudget,
                        )
                    } else {
                        val rotation by transition.animateFloat(label = "gear rotation") { state ->
                            if (state == EnterExitState.Visible) 0f else 120f
                        }
                        RoundBarButton(
                            icon = R.drawable.chumpy_ic_settings,
                            contentDescription = tr("Настройки", "Settings"),
                            onClick = { onSettingsOpenChange(true) },
                            iconModifier = Modifier.graphicsLayer { rotationZ = rotation },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun <T : PillDestination> SubScreenBottomBar(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    onBack: () -> Unit,
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
    bare: (T) -> Boolean = { false },
) {
    if (classicNavigationBar()) {
        val colors = if (LocalBarCanFade.current) homeBarItemColors() else NavigationBarItemDefaults.colors()
        ClassicBar(backdrop = backdrop, modifier = modifier) {
            ClassicBarRow {
                ClassicBarButton(R.drawable.chumpy_ic_arrow_back, tr("Назад", "Back"), colors, onClick = onBack)
                ClassicBarItems(items, selected, onSelect, colors, bare)
            }
        }
        return
    }
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = floatingBarMargin(), vertical = BarVerticalPadding)
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarSurface(backdrop = backdrop) {
            RoundBarButton(
                icon = R.drawable.chumpy_ic_arrow_back,
                contentDescription = tr("Назад", "Back"),
                onClick = onBack,
            )
        }
        BarSurface(backdrop = backdrop) {
            PillItems(items, selected, onSelect)
        }
    }
}

@Composable
private fun ClassicBar(
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.motionScheme
    val calm = remember(base) { NoBounceMotionScheme(base) }
    BarSurface(backdrop = backdrop, floating = false, modifier = modifier.fillMaxWidth()) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = calm,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}

private class NoBounceMotionScheme(private val base: MotionScheme) : MotionScheme by base {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = base.defaultEffectsSpec()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = base.fastEffectsSpec()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = base.slowEffectsSpec()
}

@Composable
private fun ClassicBarRow(content: @Composable RowScope.() -> Unit) {
    NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        modifier = Modifier.padding(horizontal = floatingBarMargin()),
        content = content,
    )
}

@Composable
private fun <T : PillDestination> RowScope.ClassicBarItems(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
    bare: (T) -> Boolean = { false },
) {
    val bareColors = colors.copy(selectedIndicatorColor = Color.Transparent)
    items.forEach { item ->
        val labeled = !bare(item)
        NavigationBarItem(
            selected = item == selected,
            onClick = { onSelect(item) },
            icon = {
                Icon(
                    painterResource(if (item == selected) item.filledIcon else item.icon),
                    contentDescription = if (labeled) null else item.label(),
                )
            },
            label = if (labeled) {
                {
                    Text(
                        item.label(),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            } else null,
            alwaysShowLabel = false,
            colors = if (labeled) colors else bareColors,
        )
    }
}

@Composable
private fun RowScope.ClassicBarButton(
    @DrawableRes icon: Int,
    label: String,
    colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = false,
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = {
            Text(
                label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        },
        alwaysShowLabel = false,
        colors = colors,
    )
}

@Composable
private fun homeBarItemColors(): NavigationBarItemColors {
    val scheme = backdropScheme(darkTheme = wallpaperBareTextDark())
    return NavigationBarItemDefaults.colors(
        selectedIconColor = scheme.primary,
        selectedTextColor = scheme.primary,
        indicatorColor = Color.Transparent,
        unselectedIconColor = scheme.onSurfaceVariant,
        unselectedTextColor = scheme.onSurfaceVariant,
    )
}

fun Modifier.recordBehindBar(layer: GraphicsLayer, on: Boolean): Modifier =
    if (on) {
        drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
    } else {
        this
    }

private fun AnimatedContentTransitionScope<Boolean>.morph(motion: MotionScheme): ContentTransform =
    (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.6f))
        .togetherWith(fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f))
        .using(SizeTransform(clip = true) { _, _ -> motion.defaultSpatialSpec() })

@Composable
private fun BarSurface(
    backdrop: GraphicsLayer?,
    modifier: Modifier = Modifier,
    floating: Boolean = true,
    content: @Composable () -> Unit,
) {
    val barShape = if (floating) CircleShape else RectangleShape
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val settings = LocalUiSettings.current
    val view = LocalView.current
    val home = LocalBarCanFade.current
    val covered = LocalBarCoverage.current.value
    val lift = animateFloatAsState(
        targetValue = if (LocalBarUnderlay.current.value) 1f else 0f,
        animationSpec = tween(BAR_LIFT_MILLIS, easing = FastOutSlowInEasing),
        label = "bar lift",
    )
    val containerLow = colors.surfaceContainer
    val containerHigh = colors.surfaceContainerHigh
    val opacity = animateFloatAsState(
        targetValue = if (home) {
            if (covered) 1f else LocalSurfaceOpacity.current
        } else {
            1f
        },
        animationSpec = motion.defaultEffectsSpec(),
        label = "bar surface opacity",
    )
    val gradient = animateFloatAsState(
        targetValue = if (home && !floating) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "bar gradient",
    )
    val gradientColor = if (LocalHasWallpaper.current) scrimColor(settings.wallpaperDimTone) else null
    val frostOn = settings.navigationBarBlur && backdrop != null
    val intensity = settings.navigationBarBlurIntensity
    val frostAlpha = animateFloatAsState(
        targetValue = if (home || !frostOn) 0f else 1f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "bar frost",
    )
    val frostBlur = animateDpAsState(
        targetValue = if (home || !frostOn) 0.dp else NavFrostBlur * intensity,
        animationSpec = motion.defaultSpatialSpec(),
        label = "bar frost blur",
    )
    var window by remember { mutableStateOf(IntOffset.Zero) }
    var gradientLeft by remember { mutableFloatStateOf(0f) }
    var gradientRight by remember { mutableFloatStateOf(0f) }
    val tint = remember(intensity, opacity, frostAlpha) {
        {
            val surface = opacity.value
            surface + (intensity - surface) * frostAlpha.value
        }
    }
    val liftReader = remember(lift) { { lift.value } }
    Surface(
        shape = barShape,
        color = Color.Transparent,
        contentColor = colors.onSurface,
        tonalElevation = 3.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                window = IntOffset(position.x.roundToInt(), position.y.roundToInt())
                val rootWidth = view.width
                gradientLeft = position.x
                gradientRight = (rootWidth - position.x - coordinates.size.width).coerceAtLeast(0f)
            }
            .then(
                if (!floating) Modifier.drawBehind {
                    val fade = gradient.value
                    val left = gradientLeft
                    val right = gradientRight
                    if (fade <= 0.01f || (left <= 0.5f && right <= 0.5f)) return@drawBehind
                    val bottom = opacity.value
                    val container = lerp(containerLow, containerHigh, lift.value)
                    val tone = gradientColor?.let { lerp(container, it, fade) } ?: container
                    val canvas = drawContext.canvas
                    val stretch = Rect(-left, 0f, size.width + right, size.height)
                    canvas.saveLayer(stretch, Paint())
                    try {
                        drawRect(
                            Brush.verticalGradient(
                                0f to tone.copy(alpha = bottom * (1f - fade)),
                                1f to tone.copy(alpha = bottom),
                            ),
                            topLeft = Offset(stretch.left, stretch.top),
                            size = Size(stretch.width, stretch.height),
                        )
                        if (right > 0.5f) {
                            drawRect(
                                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent)),
                                topLeft = Offset(size.width, 0f),
                                size = Size(right, size.height),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    } finally {
                        canvas.restore()
                    }
                } else Modifier,
            )
            .graphicsLayer {
                val surface = opacity.value
                shadowElevation = if (floating) 3.dp.toPx() else 0f
                shape = barShape
                clip = true
                ambientShadowColor = Color.Black.copy(alpha = 0.06f * surface)
                spotShadowColor = Color.Black.copy(alpha = 0.12f * surface)
            }
            .drawBehind {
                val container = lerp(containerLow, containerHigh, lift.value)
                val bottom = opacity.value
                val fade = gradient.value
                if (fade > 0f) {
                    val tone = gradientColor?.let { lerp(container, it, fade) } ?: container
                    drawRect(
                        Brush.verticalGradient(
                            0f to tone.copy(alpha = bottom * (1f - fade)),
                            1f to tone.copy(alpha = bottom),
                        ),
                    )
                } else {
                    drawRect(container.copy(alpha = bottom))
                }
            },
    ) {
        CompositionLocalProvider(LocalBarTint provides tint, LocalBarLift provides liftReader) {
            Box {
                if (backdrop != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = frostAlpha.value
                                val radius = frostBlur.value.toPx()
                                renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Clamp) else null
                                clip = true
                            }
                            .drawBehind {
                                translate(-window.x.toFloat(), -window.y.toFloat()) {
                                    drawLayer(backdrop)
                                }
                            },
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .drawBehind {
                                val alpha = intensity * frostAlpha.value
                                if (alpha > 0f) {
                                    drawRect(lerp(containerLow, containerHigh, lift.value).copy(alpha = alpha))
                                }
                            },
                    )
                }
                content()
            }
        }
    }
}

private class GreedyTap(var onClick: () -> Unit) {
    var handled = false
}

@Composable
private fun greedyTap(onClick: () -> Unit): GreedyTap {
    val tap = remember { GreedyTap(onClick) }
    tap.onClick = onClick
    return tap
}

@Composable
private fun Modifier.pressProofTap(tap: GreedyTap): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
            }
            if (!tap.handled) tap.onClick()
            tap.handled = false
        }
    }

@Composable
private fun RoundBarButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tap = greedyTap(onClick)
    Box(
        modifier = modifier
            .size(BarHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    tap.handled = true
                    onClick()
                },
            )
            .pressProofTap(tap),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = iconModifier,
        )
    }
}

@Composable
private fun <T : PillDestination> PillItems(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    labelBudget: Dp = Dp.Infinity,
) {
    val motion = MaterialTheme.motionScheme
    val reveals = items.map { item ->
        animateFloatAsState(
            targetValue = if (item == selected) 1f else 0f,
            animationSpec = motion.defaultSpatialSpec(),
            label = "tab label reveal",
        ).value.coerceIn(0f, 1f)
    }
    val labelMaxWidth = labelBudget / reveals.sum().coerceAtLeast(1f)
    Row(
        modifier = Modifier
            .padding((BarHeight - ItemHeight) / 2)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            PillItem(
                icon = item.icon,
                filledIcon = item.filledIcon,
                label = item.label(),
                selected = item == selected,
                labelReveal = reveals[index],
                labelMaxWidth = labelMaxWidth,
                onClick = { onSelect(item) },
            )
        }
    }
}

@Composable
private fun PillItem(
    icon: Int,
    filledIcon: Int = icon,
    label: String,
    selected: Boolean,
    labelReveal: Float,
    labelMaxWidth: Dp,
    onClick: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val selection = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "item selection",
    )
    val indicatorLow = colors.secondaryContainer
    val indicatorHigh = colors.secondary
    val lift = LocalBarLift.current
    val tint = LocalBarTint.current
    val content by animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = motion.defaultEffectsSpec(),
        label = "item content",
    )
    val tap = greedyTap(onClick)
    Row(
        modifier = Modifier
            .height(ItemHeight)
            .clip(CircleShape)
            .drawBehind {
                val alpha = selection.value.coerceIn(0f, 1f) * tint()
                if (alpha > 0f) {
                    drawRect(lerp(indicatorLow, indicatorHigh, INDICATOR_LIFT * lift()).copy(alpha = alpha))
                }
            }
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    tap.handled = true
                    onClick()
                },
            )
            .pressProofTap(tap)
            .padding(horizontal = (ItemHeight - 24.dp) / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crossfade(
            targetState = selected,
            animationSpec = motion.fastEffectsSpec(),
            label = "pill icon fill",
        ) { active ->
            Icon(
                painter = painterResource(if (active) filledIcon else icon),
                contentDescription = if (active) null else label,
                tint = content,
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer { alpha = labelReveal.coerceIn(0f, 1f) }
                .clipToBounds()
                .layout { measurable, _ ->
                    val limit = if (labelMaxWidth == Dp.Infinity) Constraints.Infinity else labelMaxWidth.roundToPx()
                    val placeable = measurable.measure(Constraints(maxWidth = limit))
                    val width = (placeable.width * labelReveal).roundToInt().coerceIn(0, placeable.width)
                    layout(width, placeable.height) { placeable.place(0, 0) }
                },
        ) {
            Text(
                text = label,
                color = content,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp),
            )
        }
    }
}
