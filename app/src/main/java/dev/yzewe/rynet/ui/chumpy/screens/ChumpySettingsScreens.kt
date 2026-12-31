@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.yzewe.rynet.ui.chumpy.screens

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.yzewe.rynet.BuildConfig
import dev.yzewe.rynet.Lang
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.HomeBg
import dev.yzewe.rynet.data.Profile
import dev.yzewe.rynet.data.RoutingMode
import dev.yzewe.rynet.data.ServerInfo
import dev.yzewe.rynet.data.ServerSort
import dev.yzewe.rynet.data.ServerView
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.ThemeMode
import dev.yzewe.rynet.data.Update
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.WhitelistBypassMode
import dev.yzewe.rynet.data.WhitelistState
import dev.yzewe.rynet.data.WifiPauseMode
import dev.yzewe.rynet.plural
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.SettingsPage
import dev.yzewe.rynet.ui.bytes
import dev.yzewe.rynet.ui.chumpy.components.AccentRow
import dev.yzewe.rynet.ui.chumpy.components.ConnectButtonStylePreview
import dev.yzewe.rynet.ui.chumpy.components.ConnectEffectContainer
import dev.yzewe.rynet.ui.chumpy.components.CountryFlag
import dev.yzewe.rynet.ui.chumpy.components.EditableFieldRow
import dev.yzewe.rynet.ui.chumpy.components.FontPickerRow
import dev.yzewe.rynet.ui.chumpy.components.IconChoice
import dev.yzewe.rynet.ui.chumpy.components.IconChoiceRow
import dev.yzewe.rynet.ui.chumpy.components.LocalBarReservedHeight
import dev.yzewe.rynet.ui.chumpy.components.LocalConnectEffectTrigger
import dev.yzewe.rynet.ui.chumpy.components.OutgoingRow
import dev.yzewe.rynet.ui.chumpy.components.PlainRow
import dev.yzewe.rynet.ui.chumpy.components.RainbowFlag
import dev.yzewe.rynet.ui.chumpy.components.ScreenLinkRow
import dev.yzewe.rynet.ui.chumpy.components.SettingsGroup
import dev.yzewe.rynet.ui.chumpy.components.SquareIconButton
import dev.yzewe.rynet.ui.chumpy.components.ToggleRow
import dev.yzewe.rynet.ui.chumpy.components.classicNavigationBar
import dev.yzewe.rynet.ui.chumpy.components.isSmallScreen
import dev.yzewe.rynet.ui.chumpy.components.pressBounce
import dev.yzewe.rynet.ui.chumpy.components.rememberContentUnderBar
import dev.yzewe.rynet.ui.chumpy.components.rememberHapticPoke
import dev.yzewe.rynet.ui.chumpy.components.screenPadding
import dev.yzewe.rynet.ui.chumpy.components.smallScreenByWidth
import dev.yzewe.rynet.ui.chumpy.data.Accent
import dev.yzewe.rynet.ui.chumpy.data.ChumpyUiSettings
import dev.yzewe.rynet.ui.chumpy.data.ConnectAnimationStyle
import dev.yzewe.rynet.ui.chumpy.data.ConnectButtonStyle
import dev.yzewe.rynet.ui.chumpy.data.CustomIconStore
import dev.yzewe.rynet.ui.chumpy.data.FlagStyle
import dev.yzewe.rynet.ui.chumpy.data.GreetingMode
import dev.yzewe.rynet.ui.chumpy.data.HomeStyle
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import dev.yzewe.rynet.ui.chumpy.wallpapers.ReportBarCoverage
import dev.yzewe.rynet.vpn.RynetService
import dev.yzewe.rynet.widget.ToggleWidget
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FLAG_PREVIEW_COUNTRY = "JP"
private const val ICON_MARK_SCALE = 0.85f
private val ICON_PREVIEW_SIZE = 56.dp

@Composable
fun ChumpyInterfaceScreen(
    uiSettings: ChumpyUiSettings,
    settings: Settings,
    onUiChange: ((ChumpyUiSettings) -> ChumpyUiSettings) -> Unit,
    onUpdateSettings: (Settings) -> Unit,
    onOpenWallpapers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val contentUnderBar by remember(scroll) {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    val underBar by rememberContentUnderBar(scroll)
    ReportBarCoverage(contentUnderBar, underlaid = underBar)

    var currentIcon by remember { mutableStateOf(AppIcon.current(context)) }
    val customIconBitmap = remember(uiSettings.customIconEpoch) {
        CustomIconStore.loadBitmap(context)?.asImageBitmap()
    }
    val hasCustomIcon = customIconBitmap != null

    val pickCustomIcon = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { CustomIconStore.saveFromUri(context, uri) }
                val msg = if (ok) {
                    tr("Своя иконка сохранена", "Custom icon saved")
                } else {
                    tr("Не удалось прочитать картинку", "Could not decode image")
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    var showCustomTexts by rememberSaveable { mutableStateOf(false) }
    var showHomeElements by rememberSaveable { mutableStateOf(false) }
    var showButtonStyle by rememberSaveable { mutableStateOf(false) }
    var showConnectAnim by rememberSaveable { mutableStateOf(false) }
    var showServerInfo by rememberSaveable { mutableStateOf(false) }
    var showServerSort by rememberSaveable { mutableStateOf(false) }

    if (showButtonStyle) {
        ConnectButtonPickerDialog(
            current = uiSettings.connectButtonStyle,
            onSelect = { style -> onUiChange { it.copy(connectButtonStyle = style) } },
            onDismiss = { showButtonStyle = false },
        )
    }

    if (showConnectAnim) {
        ConnectAnimationPickerDialog(
            current = uiSettings.connectAnimationStyle,
            onSelect = { anim -> onUiChange { it.copy(connectAnimationStyle = anim) } },
            onDismiss = { showConnectAnim = false },
        )
    }

    if (showCustomTexts) {
        CustomTextsDialog(
            uiSettings = uiSettings,
            onSave = { updated ->
                onUiChange { updated }
                runCatching { ToggleWidget.refresh(context) }
                showCustomTexts = false
            },
            onDismiss = { showCustomTexts = false },
        )
    }

    if (showHomeElements) {
        HomeElementsDialog(
            uiSettings = uiSettings,
            onUiChange = onUiChange,
            onDismiss = { showHomeElements = false },
        )
    }

    if (showServerInfo) {
        OptionPickerDialog(
            title = tr("Подпись под серверами", "Caption under servers"),
            options = ServerInfo.entries,
            current = settings.serverInfo,
            label = { it.title },
            onSelect = { info ->
                onUpdateSettings(settings.copy(serverInfo = info))
                showServerInfo = false
            },
            onDismiss = { showServerInfo = false },
        )
    }

    if (showServerSort) {
        OptionPickerDialog(
            title = tr("Порядок серверов", "Server order"),
            options = ServerSort.entries,
            current = settings.sort,
            label = { it.title },
            onSelect = { sort ->
                onUpdateSettings(settings.copy(sort = sort))
                showServerSort = false
            },
            onDismiss = { showServerSort = false },
        )
    }

    Column(
        modifier = modifier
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
        val baseTheme = if (uiSettings.themeMode == ThemeMode.Amoled) ThemeMode.Dark else uiSettings.themeMode
        val shellTrigger = LocalConnectEffectTrigger.current
        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Новогодняя атмосфера 2027", "New Year 2027 atmosphere"),
                    supporting = tr("Снегопад, гирлянда и праздничное приветствие", "Snowfall, fairy lights & holiday greeting"),
                    icon = R.drawable.chumpy_ic_waving_hand,
                    checked = uiSettings.newYearMode,
                    onChange = { on ->
                        onUiChange { it.copy(newYearMode = on) }
                    },
                )
            },
            {
                val colors = MaterialTheme.colorScheme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            onUiChange {
                                it.copy(
                                    newYearMode = true,
                                    connectButtonStyle = ConnectButtonStyle.SNOW_GLOBE,
                                    connectAnimationStyle = ConnectAnimationStyle.NEW_YEAR_SALUTE,
                                )
                            }
                            shellTrigger?.invoke(Offset.Unspecified)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiSettings.connectButtonStyle == ConnectButtonStyle.SNOW_GLOBE &&
                            uiSettings.connectAnimationStyle == ConnectAnimationStyle.NEW_YEAR_SALUTE
                        ) {
                            colors.primaryContainer
                        } else {
                            colors.surfaceContainerHigh
                        },
                        contentColor = if (uiSettings.connectButtonStyle == ConnectButtonStyle.SNOW_GLOBE &&
                            uiSettings.connectAnimationStyle == ConnectAnimationStyle.NEW_YEAR_SALUTE
                        ) {
                            colors.onPrimaryContainer
                        } else {
                            colors.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = tr("❄ Шар + Салют", "❄ Globe + Salute"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                    Surface(
                        onClick = {
                            onUiChange {
                                it.copy(
                                    newYearMode = true,
                                    connectAnimationStyle = ConnectAnimationStyle.WINTER_FLURRY,
                                )
                            }
                            shellTrigger?.invoke(Offset.Unspecified)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiSettings.connectAnimationStyle == ConnectAnimationStyle.WINTER_FLURRY) {
                            colors.primaryContainer
                        } else {
                            colors.surfaceContainerHigh
                        },
                        contentColor = if (uiSettings.connectAnimationStyle == ConnectAnimationStyle.WINTER_FLURRY) {
                            colors.onPrimaryContainer
                        } else {
                            colors.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = tr("Снежный вихрь", "Winter flurry"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            },
            isVisible = { idx -> idx != 1 || uiSettings.homeStyle == HomeStyle.CHUMPY },
        )

        SettingsGroup(
            {
                IconChoiceRow(
                    title = tr("Цвета", "Colors"),
                    options = listOf(
                        IconChoice(R.drawable.chumpy_ic_brightness_auto, tr("Системная", "System"), ThemeMode.System),
                        IconChoice(R.drawable.chumpy_ic_light_mode, tr("Светлая", "Light"), ThemeMode.Light),
                        IconChoice(R.drawable.chumpy_ic_dark_mode, tr("Тёмная", "Dark"), ThemeMode.Dark),
                    ),
                    selected = baseTheme,
                    onSelect = { chosen ->
                        val next = if (chosen == ThemeMode.Dark && uiSettings.themeMode == ThemeMode.Amoled) {
                            ThemeMode.Amoled
                        } else {
                            chosen
                        }
                        onUiChange { it.copy(themeMode = next) }
                    },
                )
            },
            {
                ToggleRow(
                    title = tr("Чисто чёрный (AMOLED)", "Pure black (AMOLED)"),
                    supporting = tr("Чёрный фон в тёмной теме", "True black background in dark theme"),
                    icon = R.drawable.chumpy_ic_contrast,
                    checked = uiSettings.themeMode == ThemeMode.Amoled,
                    onChange = { on ->
                        onUiChange { it.copy(themeMode = if (on) ThemeMode.Amoled else ThemeMode.Dark) }
                    },
                )
            },
            {
                AccentRow(
                    selected = uiSettings.accent,
                    onSelect = { accent -> onUiChange { it.copy(accent = accent) } },
                    customColor = Color(uiSettings.customAccent),
                    onPickCustom = { color ->
                        onUiChange { it.copy(accent = Accent.CUSTOM, customAccent = color.toArgb()) }
                    },
                )
            },
        )

        SettingsGroup(
            {
                ChumpyIconVariantRow(
                    selected = currentIcon,
                    useCustomIcon = uiSettings.useCustomIcon,
                    customBitmap = customIconBitmap,
                    onSelect = { chosen ->
                        currentIcon = chosen
                        CustomIconStore.selectBuiltIn(context)
                        AppIcon.apply(context, chosen)
                    },
                    onSelectCustom = {
                        CustomIconStore.selectCustom(context)
                    },
                    onPickCustom = { pickCustomIcon.launch("image/*") },
                )
            },
            {
                ToggleRow(
                    title = tr("Своя иконка в трее и плитке", "Custom icon in tray & tile"),
                    supporting = tr("Показывать свою картинку в статус-баре, шторке, плитке и виджете", "Show your image in status bar, shade, tile and widget"),
                    icon = R.drawable.chumpy_ic_settings,
                    checked = uiSettings.customIconInNotification,
                    onChange = { checked ->
                        onUiChange { it.copy(customIconInNotification = checked) }
                        runCatching { RynetService.iconChanged(context) }
                        runCatching { ToggleWidget.refresh(context) }
                    },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Обои", "Wallpapers"),
                    supporting = tr("Фон позади приложения", "Background behind the app"),
                    icon = R.drawable.chumpy_ic_wallpaper,
                    onClick = onOpenWallpapers,
                )
            },
            isVisible = { idx -> idx != 1 || hasCustomIcon },
        )

        val brandPreview = uiSettings.appBrandTitle.trim().ifEmpty { "RyChump" }
        SettingsGroup(
            {
                IconChoiceRow(
                    title = tr("Стиль главного экрана", "Home screen style"),
                    showSelectedLabel = true,
                    options = listOf(
                        IconChoice(R.drawable.chumpy_ic_home, "Chumpy", HomeStyle.CHUMPY),
                        IconChoice(R.drawable.chumpy_ic_explore, "ryNet", HomeStyle.RYNET),
                    ),
                    selected = uiSettings.homeStyle,
                    onSelect = { style -> onUiChange { it.copy(homeStyle = style) } },
                )
            },
            {
                IconChoiceRow(
                    title = tr("Фон экрана ryNet", "ryNet Home background"),
                    showSelectedLabel = true,
                    options = listOf(
                        IconChoice(R.drawable.chumpy_ic_blur_on, tr("Зерно", "Grain"), HomeBg.Grain),
                        IconChoice(R.drawable.chumpy_ic_opacity, tr("Гладкий", "Smooth"), HomeBg.Smooth),
                        IconChoice(R.drawable.chumpy_ic_do_not_touch, tr("Без фона", "Plain"), HomeBg.Plain),
                    ),
                    selected = settings.homeBg,
                    onSelect = { bg -> onUpdateSettings(settings.copy(homeBg = bg)) },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Надписи и приветствия", "Labels & greetings"),
                    supporting = tr("$brandPreview · название, «Добрый день/вечер» и статусы", "$brandPreview · app name, greetings & status texts"),
                    icon = R.drawable.chumpy_ic_edit,
                    onClick = { showCustomTexts = true },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Элементы на главной", "Home screen elements"),
                    supporting = tr("Название, таймер, пинг, скорость ↓/↑, потери", "Brand, timer, ping, speed ↓/↑, loss alert"),
                    icon = R.drawable.chumpy_ic_tune,
                    onClick = { showHomeElements = true },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Кнопка включения", "Connect button"),
                    supporting = uiSettings.connectButtonStyle.title(),
                    icon = R.drawable.chumpy_ic_power,
                    onClick = { showButtonStyle = true },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Анимация при включении", "Connect animation"),
                    supporting = uiSettings.connectAnimationStyle.title(),
                    icon = R.drawable.chumpy_ic_waving_hand,
                    onClick = { showConnectAnim = true },
                )
            },
            isVisible = { idx ->
                when (idx) {
                    1 -> uiSettings.homeStyle == HomeStyle.RYNET
                    3, 4 -> uiSettings.homeStyle == HomeStyle.CHUMPY
                    else -> true
                }
            },
        )

        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Не делить на группы", "Don't split into groups"),
                    supporting = tr("Показывать все серверы одним общим списком", "Show all servers in a single list"),
                    icon = R.drawable.chumpy_ic_public,
                    checked = settings.view == ServerView.Single,
                    onChange = { single ->
                        onUpdateSettings(settings.copy(view = if (single) ServerView.Single else ServerView.Groups))
                    },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Порядок серверов", "Server order"),
                    supporting = settings.sort.title,
                    icon = R.drawable.chumpy_ic_sort,
                    onClick = { showServerSort = true },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Подпись под серверами", "Caption under servers"),
                    supporting = settings.serverInfo.title,
                    icon = R.drawable.chumpy_ic_info,
                    onClick = { showServerInfo = true },
                )
            },
        )

        val rainbow = uiSettings.accent == Accent.RAINBOW
        SettingsGroup(
            {
                FontPickerRow(
                    selected = uiSettings.fontId,
                    onSelect = { id -> onUiChange { it.copy(fontId = id) } },
                )
            },
            {
                IconChoiceRow(
                    title = tr("Стиль флагов", "Flag style"),
                    showSelectedLabel = true,
                    options = listOf(
                        IconChoice(tr("Системный", "System"), FlagStyle.SYSTEM) {
                            PreviewFlag(rainbow = rainbow, twemoji = false)
                        },
                        IconChoice("Twemoji", FlagStyle.TWEMOJI) {
                            PreviewFlag(rainbow = rainbow, twemoji = true)
                        },
                        IconChoice(R.drawable.chumpy_ic_public, tr("Глобус", "Globe"), FlagStyle.GLOBE),
                    ),
                    selected = uiSettings.flagStyle,
                    onSelect = { style -> onUiChange { it.copy(flagStyle = style) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Эмодзи как стикеры", "Emoji stickers"),
                    supporting = tr(
                        "Начальные эмодзи имени висят стикерами вокруг значка региона",
                        "Leading emoji stick around the region icon",
                    ),
                    icon = R.drawable.chumpy_ic_sticker,
                    checked = uiSettings.emojiStickers,
                    onChange = { checked -> onUiChange { it.copy(emojiStickers = checked) } },
                )
            },
        )

        val classicBar = classicNavigationBar()
        val smallScreen = isSmallScreen()
        val smallByWidth = smallScreenByWidth()
        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Классическая панель навигации", "Classic navigation bar"),
                    supporting = when (uiSettings.smallScreen) {
                        true -> tr("Включён компактный режим отступов", "Compact margins forced on")
                        false -> tr("Включён широкий режим отступов", "Spacious margins forced on")
                        null -> tr("Полная полоса внизу вместо плавающих пилюль", "Full bottom bar instead of floating pills")
                    },
                    onLongClick = {
                        val flipped = !smallScreen
                        onUiChange { it.copy(smallScreen = flipped.takeIf { f -> f != smallByWidth }) }
                    },
                    icon = if (classicBar) R.drawable.chumpy_ic_bottom_navigation else R.drawable.chumpy_ic_call_to_action,
                    checked = classicBar,
                    onChange = { checked -> onUiChange { it.copy(classicNavigationBar = checked) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Размытие навигационной панели", "Blur navigation bar"),
                    supporting = tr("Делает панель более стеклянной", "Gives the bar a frosted glass look"),
                    icon = if (uiSettings.navigationBarBlur) R.drawable.chumpy_ic_blur_on else R.drawable.chumpy_ic_opacity,
                    checked = uiSettings.navigationBarBlur,
                    onChange = { checked -> onUiChange { it.copy(navigationBarBlur = checked) } },
                )
            },
            {
                ChumpySliderRow(
                    icon = R.drawable.chumpy_ic_blur_on,
                    hint = tr("Сила размытия панели", "Bar blur intensity"),
                    value = uiSettings.navigationBarBlurIntensity,
                    valueRange = 0.35f..0.85f,
                    onChange = { value -> onUiChange { it.copy(navigationBarBlurIntensity = value) } },
                )
            },
            isVisible = { idx -> idx != 2 || uiSettings.navigationBarBlur },
        )

        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Медленные анимации", "Slow animations"),
                    supporting = tr("Движения становятся плавнее, слегка пружинее", "Smoother, slightly springier transitions"),
                    icon = if (uiSettings.slowAnimations) R.drawable.chumpy_ic_speed_2 else R.drawable.chumpy_ic_speed_normal,
                    checked = uiSettings.slowAnimations,
                    onChange = { checked -> onUiChange { it.copy(slowAnimations = checked) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Простые переходы", "Simple transitions"),
                    supporting = tr("Лучше для слабых устройств", "Easier on slower devices"),
                    icon = if (uiSettings.simpleTransitions) R.drawable.chumpy_ic_opacity else R.drawable.chumpy_ic_swap_horizontal,
                    checked = uiSettings.simpleTransitions,
                    onChange = { checked -> onUiChange { it.copy(simpleTransitions = checked) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Ч/б обои без VPN", "Grayscale wallpaper offline"),
                    supporting = tr("Делает обои чёрно-белыми, пока VPN выключен", "Desaturate wallpaper while VPN is disconnected"),
                    icon = R.drawable.chumpy_ic_contrast,
                    checked = uiSettings.grayscaleOffline,
                    onChange = { checked -> onUiChange { it.copy(grayscaleOffline = checked) } },
                )
            },
        )

        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Виброотклик", "Haptic feedback"),
                    supporting = tr("Лёгкий отклик на нажатия", "Gentle tactile pulse on taps"),
                    icon = if (uiSettings.hapticFeedback) R.drawable.chumpy_ic_vibration else R.drawable.chumpy_ic_do_not_touch,
                    checked = uiSettings.hapticFeedback,
                    onChange = { checked -> onUiChange { it.copy(hapticFeedback = checked) } },
                )
            },
        )

        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Скрывать адреса", "Mask addresses"),
                    supporting = tr("IP-адреса и домены не показываются в списках", "Hide IPs and domains in server lists"),
                    icon = if (uiSettings.maskAddresses) R.drawable.chumpy_ic_visibility_off else R.drawable.chumpy_ic_visibility,
                    checked = uiSettings.maskAddresses,
                    onChange = { checked -> onUiChange { it.copy(maskAddresses = checked) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Скрывать IP на главной", "Hide exit IP on Home"),
                    supporting = tr("Не показывать чип внешнего IP", "Hide the exit IP chip on Home"),
                    icon = R.drawable.chumpy_ic_public,
                    checked = uiSettings.hideIp,
                    onChange = { checked -> onUiChange { it.copy(hideIp = checked) } },
                )
            },
            {
                ToggleRow(
                    title = tr("Флаг по IP выхода", "Flag by exit IP"),
                    supporting = tr("Определять страну и флаг по реальному IP выхода сервера", "Detect country and flag from the server's exit IP"),
                    icon = R.drawable.chumpy_ic_explore,
                    checked = settings.exitFlags,
                    onChange = { checked -> onUpdateSettings(settings.copy(exitFlags = checked)) },
                )
            },
        )
    }
}

@Composable
fun ChumpyConnectionScreen(
    settings: Settings,
    chainEntryProfile: Profile?,
    onChange: (Settings) -> Unit,
    onOpenRules: () -> Unit,
    onPickChainEntry: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
    wlState: WhitelistState = WhitelistState(),
    vpnState: VpnState = VpnState(),
) {
    val scroll = rememberScrollState()
    val contentUnderBar by remember(scroll) {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    val underBar by rememberContentUnderBar(scroll)
    ReportBarCoverage(contentUnderBar, underlaid = underBar)

    var portText by rememberSaveable(settings.proxyPort) { mutableStateOf(settings.proxyPort.toString()) }
    val latestSettings by rememberUpdatedState(settings)
    val saveChange by rememberUpdatedState(onChange)
    LaunchedEffect(portText) {
        val parsed = portText.toIntOrNull()
        if (parsed != null && parsed in 1024..65535 && parsed != latestSettings.proxyPort) {
            delay(500)
            saveChange(latestSettings.copy(proxyPort = parsed))
        }
    }

    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(
        modifier = modifier
            .fillMaxSize()
            .screenPadding()
            .verticalScroll(scroll)
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                bottom = WindowInsets.navigationBars.union(WindowInsets.ime)
                    .asPaddingValues().calculateBottomPadding() +
                    if (imeOpen) 16.dp else LocalBarReservedHeight.current,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Group 1: Routing modes + Rules + Apps only
        SettingsGroup(
            {
                RoutingModeStrip(
                    selected = settings.routing,
                    onSelect = { mode -> onChange(settings.copy(routing = mode)) },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Правила маршрутизации", "Routing rules"),
                    supporting = tr(
                        "Наборы правил, приложения, сайты, категории и «Через сервер»",
                        "RuleSets, apps, sites, categories, and Via Server routing",
                    ),
                    icon = R.drawable.chumpy_ic_tune,
                    onClick = onOpenRules,
                )
            },
            {
                ToggleRow(
                    title = tr("Только приложения из правил", "Only apps in rules"),
                    supporting = tr(
                        "Через VPN идут только выбранные в правилах приложения",
                        "Only apps selected in rules use the VPN",
                    ),
                    icon = R.drawable.chumpy_ic_apps,
                    checked = settings.vpnAppsOnly,
                    onChange = { checked -> onChange(settings.copy(vpnAppsOnly = checked)) },
                )
            },
            isVisible = { idx -> idx != 2 || !settings.proxyMode },
        )

        // Group 2: Ping Auto Select & Whitelist Bypass & Chain & Anti-Censorship
        SettingsGroup(
            {
                val autoOn = settings.autoFeature && settings.autoSelect
                ScreenLinkRow(
                    title = tr("Автовыбор по пингу", "Ping auto select"),
                    supporting = when {
                        autoOn && wlState.active -> tr("На паузе • активен обход белых списков", "Paused • whitelist bypass is active")
                        autoOn -> tr("Вкл • пинг, скорость, исключения, закреплённые", "On • ping, speed, exclusions, pins")
                        else -> tr("Выкл • подбор самого быстрого сервера", "Off • fastest server selection")
                    },
                    icon = R.drawable.chumpy_ic_explore,
                    onClick = { onOpenPage(SettingsPage.Auto) },
                )
            },
            {
                val wlCount = settings.wlServerList().size
                val wlSupporting = when {
                    wlState.active && wlState.chainActive -> tr("Активен • цепочка БС → РФ", "Active • WL → RU chain")
                    wlState.active -> tr("Активен • подключён сервер обхода БС", "Active • bypass server connected")
                    settings.wlEnabled && wlCount == 0 -> tr("Вкл • выберите серверы для обхода БС", "On • pick bypass servers")
                    settings.wlEnabled -> {
                        val poolLabel = if (wlCount > 1) " · ${plural(wlCount, "сервер", "сервера", "серверов", "server")}" else ""
                        val chainLabel = if (settings.wlChainServer() != null) tr(" · цепочка РФ", " · RU chain") else ""
                        tr("Вкл • ${settings.wlMode.title}$poolLabel$chainLabel", "On • ${settings.wlMode.title}$poolLabel$chainLabel")
                    }
                    else -> tr("Выкл • независимый обход и цепочка РФ", "Off • independent bypass & RU chain")
                }
                ScreenLinkRow(
                    title = tr("Обход белых списков", "Whitelist bypass"),
                    supporting = wlSupporting,
                    icon = R.drawable.chumpy_ic_directions_alt,
                    onClick = { onOpenPage(SettingsPage.Whitelist) },
                )
            },
            {
                val pausedSsid = vpnState.wifiPausedSsid?.takeIf { it != "*" }
                val wifiSupporting = when {
                    vpnState.wifiPausedSsid != null && pausedSsid != null ->
                        tr("На паузе · Wi-Fi «$pausedSsid»", "Paused · Wi-Fi \"$pausedSsid\"")
                    vpnState.wifiPausedSsid != null ->
                        tr("На паузе · доверенный Wi-Fi", "Paused · trusted Wi-Fi")
                    !settings.wifiPause ->
                        tr("Выкл • автоотключение в выбранных Wi-Fi", "Off • auto-pause on trusted Wi-Fi")
                    settings.wifiMode == WifiPauseMode.AnyWifi ->
                        tr("Вкл • Любой Wi-Fi", "On • Any Wi-Fi")
                    settings.wifiTrustedSsids.isEmpty() ->
                        tr("Вкл • добавьте доверенные Wi-Fi сети", "On • add trusted Wi-Fi networks")
                    settings.wifiTrustedSsids.size == 1 ->
                        tr("Вкл • ${settings.wifiTrustedSsids[0]}", "On • ${settings.wifiTrustedSsids[0]}")
                    else ->
                        tr(
                            "Вкл • ${plural(settings.wifiTrustedSsids.size, "сеть Wi-Fi", "сети Wi-Fi", "сетей Wi-Fi", "Wi-Fi network")}",
                            "On • ${settings.wifiTrustedSsids.size} Wi-Fi networks",
                        )
                }
                ScreenLinkRow(
                    title = tr("Автоматизация по Wi-Fi", "Wi-Fi automation"),
                    supporting = wifiSupporting,
                    icon = R.drawable.chumpy_ic_wifi,
                    onClick = { onOpenPage(SettingsPage.Wifi) },
                )
            },
            {
                ToggleRow(
                    title = tr("Цепочка серверов", "Server chain"),
                    supporting = chainEntryProfile?.let { tr("Вход: ${it.name}", "Entry: ${it.name}") }
                        ?: tr("Трафик идёт через два сервера: вход и выход", "Traffic goes through two servers: entry and exit"),
                    icon = R.drawable.chumpy_ic_directions,
                    checked = settings.chain,
                    onChange = { checked ->
                        if (checked && chainEntryProfile == null) {
                            onPickChainEntry()
                        } else {
                            onChange(settings.copy(chain = checked))
                        }
                    },
                    onLongClick = onPickChainEntry,
                )
            },
            {
                ToggleRow(
                    title = tr("Фрагментация TLS", "TLS fragmentation"),
                    supporting = tr("Помогает обойти блокировки у части провайдеров", "Helps bypass DPI blocks on some networks"),
                    icon = R.drawable.chumpy_ic_swap_horizontal,
                    checked = settings.fragment,
                    onChange = { checked -> onChange(settings.copy(fragment = checked)) },
                )
            },
            {
                ToggleRow(
                    title = "FakeDNS",
                    supporting = tr("Сайты открываются быстрее, без ожидания DNS", "Sites open faster without waiting for DNS"),
                    icon = R.drawable.chumpy_ic_speed_normal,
                    checked = settings.fakeDns,
                    onChange = { checked -> onChange(settings.copy(fakeDns = checked)) },
                )
            },
            {
                ToggleRow(
                    title = tr("Защита от утечки (Kill Switch)", "Kill switch"),
                    supporting = tr("Если VPN оборвётся, интернет не пойдёт напрямую", "Block traffic if VPN drops unexpectedly"),
                    icon = R.drawable.chumpy_ic_block,
                    checked = settings.killSwitch,
                    onChange = { checked -> onChange(settings.copy(killSwitch = checked)) },
                )
            },
            isVisible = { idx -> idx != 6 || !settings.proxyMode },
        )

        // Group 3: Proxy Mode & Port (matches Screenshot 3 SOCKS field)
        SettingsGroup(
            {
                ToggleRow(
                    title = tr("Режим локального прокси", "Local proxy mode"),
                    supporting = tr("Открыть SOCKS5/HTTP без системного VPN", "Expose SOCKS5/HTTP without system VPN"),
                    icon = R.drawable.chumpy_ic_device,
                    checked = settings.proxyMode,
                    onChange = { checked -> onChange(settings.copy(proxyMode = checked)) },
                )
            },
            {
                EditableFieldRow(
                    label = tr("Локальный SOCKS-порт (1024–65535)", "Local SOCKS port (1024–65535)"),
                    value = portText,
                    onChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() }) {
                            portText = input
                        }
                    },
                    keyboardType = KeyboardType.Number,
                )
            },
        )

        // Group 4: Doors to every full ryNet sub-settings screen
        SettingsGroup(
            {
                ScreenLinkRow(
                    title = tr("Сеть, DNS и MTU", "Network, DNS & MTU"),
                    supporting = tr("Свои DNS, DNS для серверов, параметры фрагментации и MTU", "Custom DNS, server DNS, fragment sizing, MTU"),
                    icon = R.drawable.chumpy_ic_public,
                    onClick = { onOpenPage(SettingsPage.Network) },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Пинг и контроль связи", "Ping & connection monitor"),
                    supporting = tr("Способ замера, URL проверки, таймауты, автопереключение", "Measure method, test URLs, timeouts, health monitor"),
                    icon = R.drawable.chumpy_ic_speed_normal,
                    onClick = { onOpenPage(SettingsPage.Ping) },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Подписки и HWID", "Subscriptions & HWID"),
                    supporting = tr("Автообновление, клиент подписки (ryNet/Happ), HWID", "Auto-update, subscription client headers, HWID"),
                    icon = R.drawable.chumpy_ic_database,
                    onClick = { onOpenPage(SettingsPage.Subscription) },
                )
            },
            {
                ScreenLinkRow(
                    title = tr("Система и резервная копия", "System & Backup"),
                    supporting = tr("Автозапуск, Live Updates, фон, экспорт/импорт настроек", "Autostart, Live Updates, background, backup export/import"),
                    icon = R.drawable.chumpy_ic_tune,
                    onClick = { onOpenPage(SettingsPage.App) },
                )
            },
        )
    }
}

@Composable
private fun RoutingModeStrip(
    selected: RoutingMode,
    onSelect: (RoutingMode) -> Unit,
) {
    val options = RoutingMode.selectable
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { mode ->
                val icon = when (mode) {
                    RoutingMode.Smart -> R.drawable.chumpy_ic_explore
                    RoutingMode.Subscription -> R.drawable.chumpy_ic_database
                    RoutingMode.Global -> R.drawable.chumpy_ic_public
                    RoutingMode.Direct, RoutingMode.Custom -> R.drawable.chumpy_ic_directions_alt
                }
                SquareIconButton(
                    label = mode.title,
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = selected.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = selected.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChumpyAboutScreen(
    vpnStatus: Status,
    onOpenDiag: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ui = LocalUiSettings.current
    val customMark = remember(ui.useCustomIcon, ui.customIconEpoch) {
        if (ui.useCustomIcon) CustomIconStore.loadBitmap(context)?.asImageBitmap() else null
    }
    val scroll = rememberScrollState()
    val contentUnderBar by remember(scroll) {
        derivedStateOf { scroll.canScrollForward || scroll.canScrollBackward }
    }
    val underBar by rememberContentUnderBar(scroll)
    ReportBarCoverage(contentUnderBar, underlaid = underBar)

    var showLangDialog by remember { mutableStateOf(false) }
    if (showLangDialog) {
        LanguagePickerDialog(
            currentCode = Lang.overrideCode,
            onSelect = { code ->
                showLangDialog = false
                Lang.set(context, code)
                (context as? Activity)?.recreate()
            },
            onDismiss = { showLangDialog = false },
        )
    }

    val coreStateLabel = when (vpnStatus) {
        Status.On -> tr("работает", "running")
        Status.Connecting -> tr("подключение…", "starting…")
        Status.Error -> tr("ошибка", "error")
        Status.Off -> tr("остановлено", "stopped")
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Signature tilted mark peeking from the top-left corner
        Box(
            modifier = Modifier
                .offset(x = (-18).dp, y = (-18).dp)
                .size(110.dp)
                .graphicsLayer { rotationZ = -18f }
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            if (customMark != null) {
                Image(
                    bitmap = customMark,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val markRes = remember(ui.customIconEpoch) { AppIcon.mark(context) }
                Icon(
                    painter = painterResource(markRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(64.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .screenPadding()
                .verticalScroll(scroll)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 72.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        LocalBarReservedHeight.current,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = ui.appBrandTitle.trim().ifEmpty { "RyChump" },
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = ui.appSubtitle.trim().ifEmpty {
                        tr(
                            "Ядро ryNet, обёрнутое в Material 3 Expressive",
                            "ryNet core wrapped in Material 3 Expressive",
                        )
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroup(
                {
                    PlainRow(
                        title = tr("Версия", "Version"),
                        supporting = BuildConfig.VERSION_NAME,
                        trailing = { AboutBadgePill("RyChump") },
                    )
                },
                {
                    PlainRow(
                        title = tr("Ядро", "Core"),
                        supporting = "ryNet 1.26.0 · Rust (+ xicmp)",
                        trailing = { AboutBadgePill(coreStateLabel) },
                    )
                },
                {
                    PlainRow(
                        title = tr("Создатели", "Creators"),
                        supporting = "mikkikss & Google Antigravity (Gemini)",
                    )
                },
                {
                    PlainRow(
                        title = tr("Дата сборки", "Build date"),
                        supporting = BuildConfig.BUILD_DATE,
                    )
                },
            )

            ChumpyUpdateCard()

            SettingsGroup(
                {
                    val currentLangLabel = when (Lang.overrideCode) {
                        "ru" -> "Русский"
                        "en" -> "English"
                        else -> tr("Системный (${if (Lang.ru) "русский" else "English"})", "System (${if (Lang.ru) "Russian" else "English"})")
                    }
                    OutgoingRow(
                        title = tr("Язык", "Language"),
                        supporting = currentLangLabel,
                        icon = R.drawable.chumpy_ic_language,
                        onClick = { showLangDialog = true },
                    )
                },
                {
                    ScreenLinkRow(
                        title = tr("Диагностика и логи", "Diagnostics & logs"),
                        supporting = tr("Журнал устройства, память и экспорт отчёта", "Device logs, memory, report export"),
                        icon = R.drawable.chumpy_ic_tune,
                        onClick = onOpenDiag,
                    )
                },
                {
                    ScreenLinkRow(
                        title = tr("Резервная копия", "Backup"),
                        supporting = tr("Экспорт и импорт настроек и правил", "Export and import settings & rules"),
                        icon = R.drawable.chumpy_ic_upload_file,
                        onClick = onOpenBackup,
                    )
                },
            )

            SettingsGroup(
                {
                    OutgoingRow(
                        title = "GitHub (RyChump)",
                        supporting = "github.com/mikkikss/RyChump",
                        icon = R.drawable.chumpy_ic_github,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/mikkikss/RyChump".toUri()))
                            }
                        },
                    )
                },
                {
                    OutgoingRow(
                        title = tr("Ядро ryNet", "ryNet Core"),
                        supporting = "github.com/yzewe/ryNet · GPL-3.0",
                        icon = R.drawable.chumpy_ic_github,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/yzewe/ryNet".toUri()))
                            }
                        },
                    )
                },
                {
                    OutgoingRow(
                        title = tr("Дизайн Chumpy", "Chumpy UI"),
                        supporting = "github.com/ChumpyXray/Chumpy · MIT",
                        icon = R.drawable.chumpy_ic_github,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/ChumpyXray/Chumpy".toUri()))
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun AboutBadgePill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ChumpyUpdateCard() {
    val context = LocalContext.current
    if (context.resources.getBoolean(R.bool.play)) return
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val poke = rememberHapticPoke()

    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var release by remember { mutableStateOf<Update.Release?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun checkNow() {
        if (checking || downloading) return
        poke()
        checking = true
        isError = false
        statusText = tr("Проверяем релизы на GitHub…", "Checking GitHub releases…")
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { Update.check(context) } }
                .onSuccess { found ->
                    release = found
                    if (found == null) {
                        statusText = tr(
                            "Установлена последняя версия (${BuildConfig.VERSION_NAME})",
                            "You are on the latest version (${BuildConfig.VERSION_NAME})",
                        )
                    } else {
                        statusText = null
                    }
                }
                .onFailure { e ->
                    isError = true
                    statusText = tr(
                        "Не удалось проверить: ${e.message ?: e.javaClass.simpleName}",
                        "Update check failed: ${e.message ?: e.javaClass.simpleName}",
                    )
                }
            checking = false
        }
    }

    fun downloadAndInstall(found: Update.Release) {
        if (downloading) return
        poke()
        if (!Update.canInstall(context)) {
            isError = false
            statusText = tr(
                "Разрешите установку из RyChump и нажмите ещё раз",
                "Allow installs from RyChump and tap again",
            )
            runCatching { context.startActivity(Update.permissionIntent(context)) }
            return
        }
        downloading = true
        isError = false
        progress = 0f
        statusText = tr("Скачивание RyChump ${found.version}…", "Downloading RyChump ${found.version}…")
        scope.launch {
            runCatching {
                val apk = withContext(Dispatchers.IO) {
                    var lastPct = -1
                    Update.download(context, found) { f ->
                        if (f >= 0f) {
                            val pct = (f * 100f).roundToInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                progress = f.coerceIn(0f, 1f)
                                statusText = tr("Скачивание: $pct%", "Downloading: $pct%")
                            }
                        }
                    }
                }
                progress = 1f
                statusText = tr("Запускаем установщик…", "Launching installer…")
                Update.install(context, apk)
            }.onFailure { e ->
                isError = true
                statusText = tr(
                    "Ошибка загрузки: ${e.message ?: e.javaClass.simpleName}",
                    "Download failed: ${e.message ?: e.javaClass.simpleName}",
                )
            }
            downloading = false
            progress = null
        }
    }

    val found = release
    SettingsGroup(
        {
            ScreenLinkRow(
                title = if (found == null) {
                    tr("Проверить обновления", "Check for updates")
                } else {
                    tr("Доступна версия ${found.version}", "Version ${found.version} available")
                },
                supporting = when {
                    checking -> tr("Подключаемся к github.com/mikkikss/RyChump…", "Contacting github.com/mikkikss/RyChump…")
                    found != null -> {
                        val sizePart = found.bytes.takeIf { it > 0L }?.let { " · ${bytes(it)}" }.orEmpty()
                        tr("GitHub Releases · текущая ${BuildConfig.VERSION_NAME}$sizePart", "GitHub Releases · current ${BuildConfig.VERSION_NAME}$sizePart")
                    }
                    else -> tr("GitHub Releases · mikkikss/RyChump", "GitHub Releases · mikkikss/RyChump")
                },
                icon = R.drawable.chumpy_ic_download,
                onClick = { if (found == null) checkNow() else downloadAndInstall(found) },
            )
        },
        {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val p = progress
                if (downloading && p != null) {
                    LinearWavyProgressIndicator(
                        progress = { p },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                statusText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) colors.error else colors.primary,
                    )
                }
                if (found != null) {
                    val notes = found.news?.text.orEmpty()
                    if (notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = tr("Что нового", "What's new"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primary,
                                )
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { downloadAndInstall(found) },
                            enabled = !downloading,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (downloading) {
                                    tr("Скачивание…", "Downloading…")
                                } else {
                                    tr("Скачать и установить", "Download & install")
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val target = found.news?.link ?: Update.GITHUB_RELEASES_PAGE
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target.toUri())) }
                            },
                        ) {
                            Text("GitHub")
                        }
                    }
                }
            }
        },
        isVisible = { idx -> idx == 0 || found != null || statusText != null || downloading },
    )
}

@Composable
private fun LanguagePickerDialog(
    currentCode: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Язык интерфейса", "App language")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    null to tr("Системный", "System default"),
                    "ru" to "Русский",
                    "en" to "English",
                ).forEach { (code, label) ->
                    val chosen = code == currentCode
                    Surface(
                        onClick = { onSelect(code) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                            if (chosen) {
                                Icon(
                                    painter = painterResource(R.drawable.chumpy_ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Закрыть", "Close")) }
        },
    )
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<T>,
    current: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    val chosen = option == current
                    Surface(
                        onClick = { onSelect(option) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = label(option), style = MaterialTheme.typography.bodyLarge)
                            if (chosen) {
                                Icon(
                                    painter = painterResource(R.drawable.chumpy_ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Закрыть", "Close")) }
        },
    )
}

@Composable
private fun PreviewFlag(rainbow: Boolean, twemoji: Boolean) {
    Crossfade(
        targetState = rainbow,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "flag preview",
    ) { pride ->
        if (pride) {
            RainbowFlag(twemoji)
        } else {
            CountryFlag(code = FLAG_PREVIEW_COUNTRY, twemoji = twemoji)
        }
    }
}

@Composable
private fun ChumpySliderRow(
    icon: Int,
    hint: String,
    value: Float,
    onChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = valueRange,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChumpyIconVariantRow(
    selected: AppIcon,
    useCustomIcon: Boolean,
    customBitmap: ImageBitmap?,
    onSelect: (AppIcon) -> Unit,
    onSelectCustom: () -> Unit,
    onPickCustom: () -> Unit,
) {
    val variants = AppIcon.chumpyVariants
    val chosen = if (selected in variants) selected else AppIcon.RyChump
    val customActive = useCustomIcon && customBitmap != null
    val title = tr("Иконка приложения", "App icon")

    val labels: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (customActive) tr("Своя иконка", "Custom icon") else chosen.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val previews: @Composable () -> Unit = {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            variants.forEach { variant ->
                IconVariantPreviewButton(
                    variant = variant,
                    selected = !customActive && variant == chosen,
                    onClick = { onSelect(variant) },
                )
            }
            if (customBitmap != null) {
                CustomIconPickButton(
                    customBitmap = customBitmap,
                    selected = customActive,
                    onClick = onSelectCustom,
                    onLongClick = onPickCustom,
                )
            }
            AddIconButton(onClick = onPickCustom)
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val titleStyle = MaterialTheme.typography.bodyLarge
        val titleWidth = remember(title, titleStyle, density) {
            with(density) { measurer.measure(title, titleStyle).size.width.toDp() }
        }
        val count = variants.size + (if (customBitmap != null) 1 else 0) + 1
        val runWidth = ICON_PREVIEW_SIZE * count + 4.dp * (count - 1)
        val inlineWidth = 16.dp * 2 + titleWidth + 16.dp + runWidth
        if (inlineWidth <= maxWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                labels(Modifier.weight(1f))
                Row(modifier = Modifier.padding(start = 16.dp)) { previews() }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                labels(Modifier)
                Spacer(Modifier.height(12.dp))
                previews()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomIconPickButton(
    customBitmap: ImageBitmap,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val ringWidth by animateDpAsState(
        targetValue = if (selected) 3.dp else 0.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "custom icon preview ring",
    )
    val mark by animateFloatAsState(
        targetValue = if (selected) ICON_MARK_SCALE else 1f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "custom icon preview mark",
    )
    val desc = tr("Своя иконка", "Custom icon")

    Box(
        modifier = Modifier
            .size(ICON_PREVIEW_SIZE)
            .pressBounce(pressed, taps)
            .clip(CircleShape)
            .drawBehind {
                val stroke = ringWidth.toPx()
                if (stroke > 0.5f) {
                    drawCircle(
                        color = colors.primary,
                        style = Stroke(stroke),
                        radius = 22.dp.toPx() * mark + 3.dp.toPx() + stroke / 2,
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClick = {
                    poke()
                    onLongClick()
                },
            ) {
                poke()
                taps++
                onClick()
            }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = mark
                    scaleY = mark
                }
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddIconButton(
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val desc = tr("Добавить свою картинку", "Add custom image")

    Box(
        modifier = Modifier
            .size(ICON_PREVIEW_SIZE)
            .pressBounce(pressed, taps)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
            ) {
                poke()
                taps++
                onClick()
            }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_add),
                contentDescription = desc,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CustomTextsDialog(
    uiSettings: ChumpyUiSettings,
    onSave: (ChumpyUiSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var brand by remember { mutableStateOf(uiSettings.appBrandTitle) }
    var subtitle by remember { mutableStateOf(uiSettings.appSubtitle) }
    var greetingMode by remember { mutableStateOf(uiSettings.greetingMode) }
    var customGreeting by remember { mutableStateOf(uiSettings.customGreeting) }
    var morning by remember { mutableStateOf(uiSettings.greetingMorning) }
    var afternoon by remember { mutableStateOf(uiSettings.greetingAfternoon) }
    var evening by remember { mutableStateOf(uiSettings.greetingEvening) }
    var night by remember { mutableStateOf(uiSettings.greetingNight) }
    var connectedText by remember { mutableStateOf(uiSettings.statusConnectedText) }
    var disconnectedText by remember { mutableStateOf(uiSettings.statusDisconnectedText) }
    var connectingText by remember { mutableStateOf(uiSettings.statusConnectingText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Надписи и приветствия", "Labels & greetings")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(tr("Название приложения", "App brand name")) },
                    placeholder = { Text("RyChump") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = tr("Заголовок на главной", "Home greeting mode"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        GreetingMode.TIME_OF_DAY to tr("По времени", "By time"),
                        GreetingMode.CUSTOM to tr("Свой", "Custom"),
                        GreetingMode.HIDDEN to tr("Скрыть", "Hide"),
                    ).forEach { (mode, label) ->
                        val active = greetingMode == mode
                        Surface(
                            onClick = { greetingMode = mode },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                when (greetingMode) {
                    GreetingMode.CUSTOM -> {
                        OutlinedTextField(
                            value = customGreeting,
                            onValueChange = { customGreeting = it },
                            label = { Text(tr("Свой заголовок", "Custom headline")) },
                            placeholder = { Text(tr("Добрый вечер", "Good evening")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    GreetingMode.TIME_OF_DAY -> {
                        OutlinedTextField(
                            value = morning,
                            onValueChange = { morning = it },
                            label = { Text(tr("Утро (05–11)", "Morning (05–11)")) },
                            placeholder = { Text(tr("Доброе утро", "Good morning")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = afternoon,
                            onValueChange = { afternoon = it },
                            label = { Text(tr("День (12–16)", "Afternoon (12–16)")) },
                            placeholder = { Text(tr("Добрый день", "Good afternoon")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = evening,
                            onValueChange = { evening = it },
                            label = { Text(tr("Вечер (17–22)", "Evening (17–22)")) },
                            placeholder = { Text(tr("Добрый вечер", "Good evening")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = night,
                            onValueChange = { night = it },
                            label = { Text(tr("Ночь (23–04)", "Night (23–04)")) },
                            placeholder = { Text(tr("Доброй ночи", "Good night")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    GreetingMode.HIDDEN -> {}
                }
                OutlinedTextField(
                    value = connectedText,
                    onValueChange = { connectedText = it },
                    label = { Text(tr("Статус «Подключено»", "Connected label")) },
                    placeholder = { Text(tr("Подключено", "Connected")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = disconnectedText,
                    onValueChange = { disconnectedText = it },
                    label = { Text(tr("Статус «Не подключено»", "Disconnected label")) },
                    placeholder = { Text(tr("Не подключено", "Disconnected")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = connectingText,
                    onValueChange = { connectingText = it },
                    label = { Text(tr("Статус «Подключение…»", "Connecting label")) },
                    placeholder = { Text(tr("Подключение…", "Connecting…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(tr("Подзаголовок в «О приложении»", "About screen subtitle")) },
                    placeholder = { Text(tr("Ядро ryNet, обёрнутое в Material 3 Expressive", "ryNet core wrapped in Material 3 Expressive")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = {
                        brand = "RyChump"
                        subtitle = ""
                        greetingMode = GreetingMode.TIME_OF_DAY
                        customGreeting = ""
                        morning = ""
                        afternoon = ""
                        evening = ""
                        night = ""
                        connectedText = ""
                        disconnectedText = ""
                        connectingText = ""
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(tr("Сбросить по умолчанию", "Reset to defaults"))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        uiSettings.copy(
                            appBrandTitle = brand.ifBlank { "RyChump" },
                            appSubtitle = subtitle,
                            greetingMode = greetingMode,
                            customGreeting = customGreeting,
                            greetingMorning = morning,
                            greetingAfternoon = afternoon,
                            greetingEvening = evening,
                            greetingNight = night,
                            statusConnectedText = connectedText,
                            statusDisconnectedText = disconnectedText,
                            statusConnectingText = connectingText,
                        ),
                    )
                },
            ) {
                Text(tr("Сохранить", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Отмена", "Cancel"))
            }
        },
    )
}

@Composable
private fun HomeElementsDialog(
    uiSettings: ChumpyUiSettings,
    onUiChange: ((ChumpyUiSettings) -> ChumpyUiSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Элементы на главной", "Home screen elements")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                ToggleRow(
                    title = tr("Название бренда", "Brand title"),
                    supporting = null,
                    icon = R.drawable.chumpy_ic_edit,
                    checked = uiSettings.showHomeBrand,
                    onChange = { checked -> onUiChange { it.copy(showHomeBrand = checked) } },
                )
                ToggleRow(
                    title = tr("Таймер сеанса", "Session timer"),
                    supporting = null,
                    icon = R.drawable.chumpy_ic_clock,
                    checked = uiSettings.showHomeUptime,
                    onChange = { checked -> onUiChange { it.copy(showHomeUptime = checked) } },
                )
                ToggleRow(
                    title = tr("Чип пинга", "Ping chip"),
                    supporting = null,
                    icon = R.drawable.chumpy_ic_speed_normal,
                    checked = uiSettings.showHomePing,
                    onChange = { checked -> onUiChange { it.copy(showHomePing = checked) } },
                )
                ToggleRow(
                    title = tr("Скорость ↓ / ↑", "Live speed ↓ / ↑"),
                    supporting = null,
                    icon = R.drawable.chumpy_ic_stats,
                    checked = uiSettings.showHomeSpeed,
                    onChange = { checked -> onUiChange { it.copy(showHomeSpeed = checked) } },
                )
                ToggleRow(
                    title = tr("Индикатор потерь", "Packet loss chip"),
                    supporting = null,
                    icon = R.drawable.chumpy_ic_scan_delete,
                    checked = uiSettings.showHomeLoss,
                    onChange = { checked -> onUiChange { it.copy(showHomeLoss = checked) } },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Готово", "Done"))
            }
        },
    )
}

@Composable
private fun ConnectButtonPickerDialog(
    current: ConnectButtonStyle,
    onSelect: (ConnectButtonStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val poke = rememberHapticPoke()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Стиль кнопки включения", "Connect button style")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ConnectButtonStyle.entries.forEach { option ->
                    val chosen = option == current
                    Surface(
                        onClick = {
                            poke()
                            onSelect(option)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) colors.primaryContainer else colors.surfaceContainerHigh,
                        contentColor = if (chosen) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ConnectButtonStylePreview(style = option, selected = chosen)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = option.title(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = option.summary(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (chosen) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                )
                            }
                            if (chosen) {
                                Icon(
                                    painter = painterResource(R.drawable.chumpy_ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Готово", "Done"))
            }
        },
    )
}

@Composable
private fun ConnectAnimationPickerDialog(
    current: ConnectAnimationStyle,
    onSelect: (ConnectAnimationStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val poke = rememberHapticPoke()
    val shellTrigger = LocalConnectEffectTrigger.current
    var previewTrigger by remember { mutableIntStateOf(0) }
    var previewStyle by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Анимация при включении", "Connect animation")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clickable {
                            poke()
                            if (previewStyle != ConnectAnimationStyle.NONE) {
                                previewTrigger++
                                shellTrigger?.invoke(Offset.Unspecified)
                            }
                        },
                ) {
                    ConnectEffectContainer(
                        style = previewStyle,
                        externalTriggerKey = previewTrigger,
                        externalOriginFraction = Offset(0.5f, 0.72f),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = tr("RyChump · Подключено", "RyChump · Connected"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = colors.primary,
                                    contentColor = colors.onPrimary,
                                ) {
                                    Text(
                                        text = tr("Нажмите для предпросмотра", "Tap to preview"),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ConnectAnimationStyle.entries.forEach { option ->
                        val chosen = option == current
                        Surface(
                            onClick = {
                                poke()
                                previewStyle = option
                                onSelect(option)
                                if (option != ConnectAnimationStyle.NONE) {
                                    previewTrigger++
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (chosen) colors.primaryContainer else colors.surfaceContainerHigh,
                            contentColor = if (chosen) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = option.title(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = option.summary(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (chosen) colors.onPrimaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                    )
                                }
                                if (chosen) {
                                    Icon(
                                        painter = painterResource(R.drawable.chumpy_ic_check),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Готово", "Done"))
            }
        },
    )
}

@Composable
internal fun BuiltInAppIconBadge(
    variant: AppIcon,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    borderWidth: androidx.compose.ui.unit.Dp = 1.dp,
) {
    val colors = MaterialTheme.colorScheme
    val background = when (variant) {
        AppIcon.RyChump -> Color(0xFF0E1520)
        AppIcon.Classic -> Color.White
        AppIcon.ChumpyBlue -> Color(0xFF6FACED)
        AppIcon.ChumpyThemed -> colors.surfaceContainerHigh
        AppIcon.Rynet -> Color(0xFFF6D8CD)
        else -> Color(0xFF191919)
    }
    val fgRes = when (variant) {
        AppIcon.RyChump -> R.drawable.rychump_ic_launcher_foreground
        AppIcon.Classic -> R.drawable.chumpy_ic_launcher_foreground
        AppIcon.ChumpyBlue -> R.drawable.chumpy_ic_launcher_fg_inverted
        AppIcon.ChumpyThemed -> R.drawable.chumpy_ic_launcher_fg_themed
        AppIcon.Rynet -> R.drawable.ic_launcher_fg
        else -> R.drawable.chumpy_ic_launcher_fg_dark
    }
    val borderModifier = if (borderWidth > 0.dp) {
        Modifier.border(borderWidth, colors.outlineVariant, shape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(borderModifier),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(fgRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.4f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IconVariantPreviewButton(
    variant: AppIcon,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val ringWidth by animateDpAsState(
        targetValue = if (selected) 3.dp else 0.dp,
        animationSpec = motion.defaultSpatialSpec(),
        label = "icon preview ring",
    )
    val mark by animateFloatAsState(
        targetValue = if (selected) ICON_MARK_SCALE else 1f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "icon preview mark",
    )
    val desc = variant.title

    Box(
        modifier = Modifier
            .size(ICON_PREVIEW_SIZE)
            .pressBounce(pressed, taps)
            .clip(CircleShape)
            .drawBehind {
                val stroke = ringWidth.toPx()
                if (stroke > 0.5f) {
                    drawCircle(
                        color = colors.primary,
                        style = Stroke(stroke),
                        radius = 22.dp.toPx() * mark + 3.dp.toPx() + stroke / 2,
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
            ) {
                poke()
                taps++
                onClick()
            }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        BuiltInAppIconBadge(
            variant = variant,
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = mark
                    scaleY = mark
                },
        )
    }
}
