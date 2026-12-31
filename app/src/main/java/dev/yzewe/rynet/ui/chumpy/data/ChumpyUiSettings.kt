package dev.yzewe.rynet.ui.chumpy.data

import android.app.ActivityManager
import android.content.Context
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.ThemeMode
import dev.yzewe.rynet.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class FlagStyle { TWEMOJI, SYSTEM, GLOBE }

enum class HomeStyle { CHUMPY, RYNET }

enum class GreetingMode { TIME_OF_DAY, CUSTOM, HIDDEN }

enum class ConnectButtonStyle {
    PILL_WAVE,
    COOKIE_FLOWER,
    QUANTUM_CORE,
    POWER_RING,
    TEXT_PILL,
    SQUIRCLE_HALO,
    ECLIPSE_DISC,
    ZEN_RIPPLE,
    MINIMAL_SWITCH,
    EQUALIZER_BAR,
    SNOW_GLOBE;

    val isHeroCentered: Boolean
        get() = this == COOKIE_FLOWER ||
            this == QUANTUM_CORE ||
            this == POWER_RING ||
            this == SQUIRCLE_HALO ||
            this == ECLIPSE_DISC ||
            this == ZEN_RIPPLE ||
            this == SNOW_GLOBE

    fun title(): String = when (this) {
        PILL_WAVE -> tr("Волна в пилюле", "Wavy pill")
        COOKIE_FLOWER -> tr("Цветок M3", "M3 Cookie flower")
        QUANTUM_CORE -> tr("Квантовое ядро", "Quantum core")
        POWER_RING -> tr("Орбита питания", "Power orbit ring")
        TEXT_PILL -> tr("Кнопка с текстом", "Labeled pill")
        SQUIRCLE_HALO -> tr("Мягкий квадрат", "Soft squircle")
        ECLIPSE_DISC -> tr("Затмение", "Eclipse disc")
        ZEN_RIPPLE -> tr("Дзен-импульс", "Zen pulse")
        MINIMAL_SWITCH -> tr("Переключатель", "Tactile toggle")
        EQUALIZER_BAR -> tr("Ритм-линия", "Pulse bars")
        SNOW_GLOBE -> tr("Снежный шар", "Snow globe")
    }

    fun summary(): String = when (this) {
        PILL_WAVE -> tr("Классическая нижняя пилюля с живой волной", "Classic bottom pill with live sine wave")
        COOKIE_FLOWER -> tr("Большой многослойный цветок в центре экрана", "Large layered M3 flower in the center")
        QUANTUM_CORE -> tr("Светящаяся сфера с 3D-орбитами и бегущими искрами", "Glowing energy sphere with 3D plasma orbits & sparks")
        POWER_RING -> tr("Круглое ядро с пульсирующими орбитами", "Circular power core with pulsing rings")
        TEXT_PILL -> tr("Нижняя кнопка с иконкой питания и статусом", "Bottom pill with power icon and status label")
        SQUIRCLE_HALO -> tr("Минималистичный сквиркл со световым контуром", "Minimalist squircle with a gliding rim glow")
        ECLIPSE_DISC -> tr("Чистый диск с мягким лунным ореолом по краю", "Clean disc with a quiet lunar corona")
        ZEN_RIPPLE -> tr("Спокойные расходящиеся кольца и лаконичное ядро", "Calm expanding rings around a minimal core")
        MINIMAL_SWITCH -> tr("Минималистичный тумблер во всю ширину", "Full-width minimal toggle switch")
        EQUALIZER_BAR -> tr("Нижняя кнопка с плавными минималистичными штрихами", "Bottom pill with calm minimal rhythmic bars")
        SNOW_GLOBE -> tr("Стеклянный шар со снегопадом и мягким зимним свечением", "Frosted glass snow globe with drifting flakes & warm rim")
    }
}

enum class ConnectAnimationStyle {
    LIQUID_WAVE,
    EXPLOSION,
    RIPPLE_RINGS,
    AURORA_SWEEP,
    STARBURST,
    SILK_VEIL,
    HORIZON_GLOW,
    PRISM_RING,
    FINE_MIST,
    EDGE_FRAME,
    WINTER_FLURRY,
    NEW_YEAR_SALUTE,
    NONE;

    fun title(): String = when (this) {
        LIQUID_WAVE -> tr("Жидкая волна", "Liquid shockwave")
        EXPLOSION -> tr("Взрыв частиц", "Particle explosion")
        RIPPLE_RINGS -> tr("Импульс-кольца", "Pulse rings")
        AURORA_SWEEP -> tr("Сияние", "Aurora wave")
        STARBURST -> tr("Вспышка лучей", "Starburst")
        SILK_VEIL -> tr("Шёлковая вуаль", "Silk veil")
        HORIZON_GLOW -> tr("Рассвет", "Horizon glow")
        PRISM_RING -> tr("Стеклянное кольцо", "Glass halo")
        FINE_MIST -> tr("Тихая пыльца", "Quiet drift")
        EDGE_FRAME -> tr("Контур экрана", "Screen frame")
        WINTER_FLURRY -> tr("Снежный вихрь", "Winter flurry")
        NEW_YEAR_SALUTE -> tr("Новогодний салют", "Midnight fireworks")
        NONE -> tr("Без анимации", "Off")
    }

    fun summary(): String = when (this) {
        LIQUID_WAVE -> tr("Волна преломления по всему экрану", "Full-screen glass refraction shockwave")
        EXPLOSION -> tr("Яркий взрыв частиц и вспышка из кнопки", "Vibrant burst of sparks and shock ring")
        RIPPLE_RINGS -> tr("Тройные расходящиеся неоновые кольца", "Triple expanding concentric neon rings")
        AURORA_SWEEP -> tr("Мягкая волна сияния снизу вверх", "Luminous aurora curtain sweeping upward")
        STARBURST -> tr("Лучи и звёздная вспышка M3", "Radiant rays and starburst flash")
        SILK_VEIL -> tr("Деликатный диагональный блик по стеклу", "Delicate diagonal glass sheen across the screen")
        HORIZON_GLOW -> tr("Мягкое свечение, поднимающееся от нижнего края", "Soft ambient glow lifting from the bottom edge")
        PRISM_RING -> tr("Одно тонкое кольцо с лёгким призматическим переливом", "Single hairline ring with subtle glass dispersion")
        FINE_MIST -> tr("Редкие светящиеся точки, спокойно тающие вверху", "Sparse luminous motes drifting calmly upward")
        EDGE_FRAME -> tr("Тонкий световой импульс по периметру экрана", "Sleek light pulse tracing the screen perimeter")
        WINTER_FLURRY -> tr("Порыв кристальных снежинок и лёгкая морозная дымка", "Graceful burst of crystalline snowflakes & frost mist")
        NEW_YEAR_SALUTE -> tr("Элегантный салют из тонких золотых и ледяных искр", "Refined firework bursts of slender gold & frost sparks")
        NONE -> tr("Отключить эффект при подключении", "Disable connect effect")
    }
}

enum class Accent(val hue: Float) {
    ADAPTIVE(0f),
    WALLPAPER_1(0f),
    WALLPAPER_2(0f),
    WALLPAPER_3(0f),
    RED(4f),
    ORANGE(30f),
    YELLOW(52f),
    GREEN(145f),
    SKY(211f),
    BLUE(217f),
    INDIGO(248f),
    VIOLET(285f),
    MONO(0f),
    RAINBOW(0f),
    CUSTOM(0f);

    val fromWallpaper: Boolean
        get() = this == WALLPAPER_1 || this == WALLPAPER_2 || this == WALLPAPER_3

    val seedIndex: Int
        get() = ordinal - WALLPAPER_1.ordinal

    fun title(): String = when (this) {
        ADAPTIVE -> tr("Адаптивный", "Adaptive")
        WALLPAPER_1 -> tr("Цвет обоев 1", "Wallpaper 1")
        WALLPAPER_2 -> tr("Цвет обоев 2", "Wallpaper 2")
        WALLPAPER_3 -> tr("Цвет обоев 3", "Wallpaper 3")
        RED -> tr("Красный", "Red")
        ORANGE -> tr("Оранжевый", "Orange")
        YELLOW -> tr("Жёлтый", "Yellow")
        GREEN -> tr("Зелёный", "Green")
        SKY -> tr("Голубой", "Sky")
        BLUE -> tr("Синий", "Blue")
        INDIGO -> tr("Индиго", "Indigo")
        VIOLET -> tr("Фиолетовый", "Violet")
        MONO -> tr("Монохром", "Monochrome")
        RAINBOW -> tr("Радуга", "Rainbow")
        CUSTOM -> tr("Свой цвет", "Custom")
    }
}

data class ChumpyUiSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: Accent = Accent.MONO,
    val slowAnimations: Boolean = false,
    val simpleTransitions: Boolean = false,
    val grayscaleOffline: Boolean = false,
    val hapticFeedback: Boolean = true,
    val hideIp: Boolean = false,
    val maskAddresses: Boolean = false,
    val fontId: String = FontRegistry.SYSTEM_ID,
    val flagStyle: FlagStyle = FlagStyle.TWEMOJI,
    val emojiStickers: Boolean = true,
    val customAccent: Int = 0xFF6FACED.toInt(),
    val wallpaperDim: Float = 0.45f,
    val wallpaperDimScreens: Float = 0.55f,
    val wallpaperBlur: Float = 0.25f,
    val wallpaperDimTone: DimTone = DimTone.AUTO,
    val wallpaperTextDark: Boolean = false,
    val wallpaperPageZoom: Boolean = true,
    val surfaceOpacity: Float = 1f,
    val navigationBarBlur: Boolean = false,
    val navigationBarBlurIntensity: Float = 0.60f,
    val classicNavigationBar: Boolean? = null,
    val smallScreen: Boolean? = null,
    val wallpaperOffsetX: Float = 0f,
    val wallpaperOffsetY: Float = 0f,
    val wallpaperUserScale: Float = 1f,
    val statsIntervalSec: Int = 1,
    val appBrandTitle: String = "RyChump",
    val appSubtitle: String = "",
    val greetingMode: GreetingMode = GreetingMode.TIME_OF_DAY,
    val customGreeting: String = "",
    val greetingMorning: String = "",
    val greetingAfternoon: String = "",
    val greetingEvening: String = "",
    val greetingNight: String = "",
    val statusConnectedText: String = "",
    val statusDisconnectedText: String = "",
    val statusConnectingText: String = "",
    val homeStyle: HomeStyle = HomeStyle.CHUMPY,
    val showHomeBrand: Boolean = true,
    val showHomeUptime: Boolean = true,
    val showHomePing: Boolean = true,
    val showHomeSpeed: Boolean = false,
    val showHomeLoss: Boolean = true,
    val useCustomIcon: Boolean = false,
    val showHomeCustomIcon: Boolean = false,
    val customIconInNotification: Boolean = true,
    val customIconEpoch: Int = 0,
    val connectButtonStyle: ConnectButtonStyle = ConnectButtonStyle.PILL_WAVE,
    val connectAnimationStyle: ConnectAnimationStyle = ConnectAnimationStyle.LIQUID_WAVE,
    val newYearMode: Boolean = true,
)

object ChumpyUiStore {
    private const val PREFS = "chumpy_ui"
    private val state = MutableStateFlow(ChumpyUiSettings())
    private var seeded = false

    @Synchronized
    fun settings(context: Context): StateFlow<ChumpyUiSettings> {
        if (!seeded) {
            state.value = read(context)
            seeded = true
            CustomIconStore.syncFlags(context, state.value.useCustomIcon, state.value.customIconInNotification)
        }
        return state.asStateFlow()
    }

    @Synchronized
    fun current(context: Context): ChumpyUiSettings = settings(context).value

    @Synchronized
    fun update(context: Context, transform: (ChumpyUiSettings) -> ChumpyUiSettings) {
        val old = settings(context).value
        val updated = transform(old)
        if (old == updated) return
        write(context, updated)
        state.value = updated
        if (old.useCustomIcon != updated.useCustomIcon) {
            CustomIconStore.setActive(context, updated.useCustomIcon)
        }
        if (old.customIconInNotification != updated.customIconInNotification) {
            CustomIconStore.setNotificationEnabled(context, updated.customIconInNotification)
        }
        if (old.themeMode != updated.themeMode) {
            val ry = Settings.load(context)
            if (ry.theme != updated.themeMode) {
                Settings.save(context, ry.copy(theme = updated.themeMode))
            }
        }
    }

    @Synchronized
    fun syncThemeFromRynet(context: Context, themeMode: ThemeMode) {
        val cur = settings(context).value
        if (cur.themeMode != themeMode) {
            val updated = cur.copy(themeMode = themeMode)
            write(context, updated)
            state.value = updated
        }
    }

    @Synchronized
    fun toBackupJson(context: Context): JSONObject {
        val s = current(context)
        return JSONObject()
            .put(KEY_THEME, s.themeMode.key)
            .put(KEY_ACCENT, s.accent.name)
            .put(KEY_SLOW, s.slowAnimations)
            .put(KEY_SIMPLE_TRANSITIONS, s.simpleTransitions)
            .put(KEY_GRAYSCALE_OFFLINE, s.grayscaleOffline)
            .put(KEY_HAPTIC, s.hapticFeedback)
            .put(KEY_HIDE_IP, s.hideIp)
            .put(KEY_MASK_ADDRESSES, s.maskAddresses)
            .put(KEY_FONT, s.fontId)
            .put(KEY_FLAG_STYLE, s.flagStyle.name)
            .put(KEY_EMOJI_STICKERS, s.emojiStickers)
            .put(KEY_CUSTOM_ACCENT, s.customAccent)
            .put(KEY_SURFACE_OPACITY, s.surfaceOpacity.toDouble())
            .put(KEY_NAVIGATION_BAR_BLUR, s.navigationBarBlur)
            .put(KEY_NAVIGATION_BAR_BLUR_INTENSITY, s.navigationBarBlurIntensity.toDouble())
            .put(KEY_STATS_INTERVAL, s.statsIntervalSec)
            .put(KEY_BRAND_TITLE, s.appBrandTitle)
            .put(KEY_APP_SUBTITLE, s.appSubtitle)
            .put(KEY_GREETING_MODE, s.greetingMode.name)
            .put(KEY_CUSTOM_GREETING, s.customGreeting)
            .put(KEY_GREETING_MORNING, s.greetingMorning)
            .put(KEY_GREETING_AFTERNOON, s.greetingAfternoon)
            .put(KEY_GREETING_EVENING, s.greetingEvening)
            .put(KEY_GREETING_NIGHT, s.greetingNight)
            .put(KEY_STATUS_CONNECTED, s.statusConnectedText)
            .put(KEY_STATUS_DISCONNECTED, s.statusDisconnectedText)
            .put(KEY_STATUS_CONNECTING, s.statusConnectingText)
            .put(KEY_HOME_STYLE, s.homeStyle.name)
            .put(KEY_SHOW_HOME_BRAND, s.showHomeBrand)
            .put(KEY_SHOW_HOME_UPTIME, s.showHomeUptime)
            .put(KEY_SHOW_HOME_PING, s.showHomePing)
            .put(KEY_SHOW_HOME_SPEED, s.showHomeSpeed)
            .put(KEY_SHOW_HOME_LOSS, s.showHomeLoss)
            .put(KEY_CONNECT_BUTTON_STYLE, s.connectButtonStyle.name)
            .put(KEY_CONNECT_ANIMATION_STYLE, s.connectAnimationStyle.name)
            .put(KEY_NEW_YEAR_MODE, s.newYearMode)
            .apply {
                s.classicNavigationBar?.let { put(KEY_CLASSIC_NAVIGATION_BAR, it) }
                s.smallScreen?.let { put(KEY_SMALL_SCREEN, it) }
            }
    }

    @Synchronized
    fun restoreBackupJson(context: Context, o: JSONObject) {
        update(context) { cur ->
            val rawBtn = o.optString(KEY_CONNECT_BUTTON_STYLE, cur.connectButtonStyle.name)
            val btn = if (rawBtn == "LIQUID_ORB") {
                ConnectButtonStyle.QUANTUM_CORE
            } else {
                enumEntry(rawBtn, cur.connectButtonStyle)
            }
            cur.copy(
                themeMode = ThemeMode.of(o.optString(KEY_THEME, cur.themeMode.key)) ?: cur.themeMode,
                accent = enumEntry(o.optString(KEY_ACCENT, cur.accent.name), cur.accent),
                slowAnimations = o.optBoolean(KEY_SLOW, cur.slowAnimations),
                simpleTransitions = o.optBoolean(KEY_SIMPLE_TRANSITIONS, cur.simpleTransitions),
                grayscaleOffline = o.optBoolean(KEY_GRAYSCALE_OFFLINE, cur.grayscaleOffline),
                hapticFeedback = o.optBoolean(KEY_HAPTIC, cur.hapticFeedback),
                hideIp = o.optBoolean(KEY_HIDE_IP, cur.hideIp),
                maskAddresses = o.optBoolean(KEY_MASK_ADDRESSES, cur.maskAddresses),
                fontId = o.optString(KEY_FONT, cur.fontId).ifBlank { cur.fontId },
                flagStyle = enumEntry(o.optString(KEY_FLAG_STYLE, cur.flagStyle.name), cur.flagStyle),
                emojiStickers = o.optBoolean(KEY_EMOJI_STICKERS, cur.emojiStickers),
                customAccent = o.optInt(KEY_CUSTOM_ACCENT, cur.customAccent),
                surfaceOpacity = o.optDouble(KEY_SURFACE_OPACITY, cur.surfaceOpacity.toDouble()).toFloat().coerceIn(0.2f, 1f),
                navigationBarBlur = o.optBoolean(KEY_NAVIGATION_BAR_BLUR, cur.navigationBarBlur),
                navigationBarBlurIntensity = o.optDouble(KEY_NAVIGATION_BAR_BLUR_INTENSITY, cur.navigationBarBlurIntensity.toDouble()).toFloat().coerceIn(0.35f, 0.85f),
                classicNavigationBar = if (o.has(KEY_CLASSIC_NAVIGATION_BAR)) o.optBoolean(KEY_CLASSIC_NAVIGATION_BAR) else cur.classicNavigationBar,
                smallScreen = if (o.has(KEY_SMALL_SCREEN)) o.optBoolean(KEY_SMALL_SCREEN) else cur.smallScreen,
                statsIntervalSec = o.optInt(KEY_STATS_INTERVAL, cur.statsIntervalSec).coerceIn(1, 5),
                appBrandTitle = o.optString(KEY_BRAND_TITLE, cur.appBrandTitle).ifBlank { "RyChump" },
                appSubtitle = o.optString(KEY_APP_SUBTITLE, cur.appSubtitle),
                greetingMode = enumEntry(o.optString(KEY_GREETING_MODE, cur.greetingMode.name), cur.greetingMode),
                customGreeting = o.optString(KEY_CUSTOM_GREETING, cur.customGreeting),
                greetingMorning = o.optString(KEY_GREETING_MORNING, cur.greetingMorning),
                greetingAfternoon = o.optString(KEY_GREETING_AFTERNOON, cur.greetingAfternoon),
                greetingEvening = o.optString(KEY_GREETING_EVENING, cur.greetingEvening),
                greetingNight = o.optString(KEY_GREETING_NIGHT, cur.greetingNight),
                statusConnectedText = o.optString(KEY_STATUS_CONNECTED, cur.statusConnectedText),
                statusDisconnectedText = o.optString(KEY_STATUS_DISCONNECTED, cur.statusDisconnectedText),
                statusConnectingText = o.optString(KEY_STATUS_CONNECTING, cur.statusConnectingText),
                homeStyle = enumEntry(o.optString(KEY_HOME_STYLE, cur.homeStyle.name), cur.homeStyle),
                showHomeBrand = o.optBoolean(KEY_SHOW_HOME_BRAND, cur.showHomeBrand),
                showHomeUptime = o.optBoolean(KEY_SHOW_HOME_UPTIME, cur.showHomeUptime),
                showHomePing = o.optBoolean(KEY_SHOW_HOME_PING, cur.showHomePing),
                showHomeSpeed = o.optBoolean(KEY_SHOW_HOME_SPEED, cur.showHomeSpeed),
                showHomeLoss = o.optBoolean(KEY_SHOW_HOME_LOSS, cur.showHomeLoss),
                connectButtonStyle = btn,
                connectAnimationStyle = enumEntry(o.optString(KEY_CONNECT_ANIMATION_STYLE, cur.connectAnimationStyle.name), cur.connectAnimationStyle),
                newYearMode = o.optBoolean(KEY_NEW_YEAR_MODE, cur.newYearMode),
            )
        }
    }

    private fun read(context: Context): ChumpyUiSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ryTheme = Settings.load(context).theme
        val storedTheme = ThemeMode.of(prefs.getString(KEY_THEME, null)) ?: ryTheme
        return ChumpyUiSettings(
            themeMode = storedTheme,
            accent = enumEntry(prefs.getString(KEY_ACCENT, null), Accent.MONO),
            slowAnimations = prefs.getBoolean(KEY_SLOW, false),
            simpleTransitions = prefs.getBoolean(KEY_SIMPLE_TRANSITIONS, isWeakDevice(context)),
            grayscaleOffline = prefs.getBoolean(KEY_GRAYSCALE_OFFLINE, false),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
            hideIp = prefs.getBoolean(KEY_HIDE_IP, false),
            maskAddresses = prefs.getBoolean(KEY_MASK_ADDRESSES, false),
            fontId = prefs.getString(KEY_FONT, null) ?: FontRegistry.SYSTEM_ID,
            flagStyle = enumEntry(prefs.getString(KEY_FLAG_STYLE, null), FlagStyle.TWEMOJI),
            emojiStickers = prefs.getBoolean(KEY_EMOJI_STICKERS, true),
            customAccent = prefs.getInt(KEY_CUSTOM_ACCENT, 0xFF6FACED.toInt()),
            wallpaperDim = prefs.getFloat(KEY_WALLPAPER_DIM, 0.45f),
            wallpaperDimScreens = prefs.getFloat(KEY_WALLPAPER_DIM_SCREENS, 0.55f),
            wallpaperBlur = prefs.getFloat(KEY_WALLPAPER_BLUR, 0.25f),
            wallpaperDimTone = enumEntry(prefs.getString(KEY_WALLPAPER_DIM_TONE, null), DimTone.AUTO),
            wallpaperTextDark = prefs.getBoolean(KEY_WALLPAPER_TEXT_DARK, false),
            wallpaperPageZoom = prefs.getBoolean(KEY_WALLPAPER_PAGE_ZOOM, true),
            surfaceOpacity = prefs.getFloat(KEY_SURFACE_OPACITY, 1f),
            navigationBarBlur = prefs.getBoolean(KEY_NAVIGATION_BAR_BLUR, false),
            navigationBarBlurIntensity = prefs.getFloat(KEY_NAVIGATION_BAR_BLUR_INTENSITY, 0.60f),
            classicNavigationBar = if (prefs.contains(KEY_CLASSIC_NAVIGATION_BAR)) {
                prefs.getBoolean(KEY_CLASSIC_NAVIGATION_BAR, false)
            } else {
                null
            },
            smallScreen = if (prefs.contains(KEY_SMALL_SCREEN)) {
                prefs.getBoolean(KEY_SMALL_SCREEN, false)
            } else {
                null
            },
            wallpaperOffsetX = prefs.getFloat(KEY_WALLPAPER_OFFSET_X, 0f),
            wallpaperOffsetY = prefs.getFloat(KEY_WALLPAPER_OFFSET_Y, 0f),
            wallpaperUserScale = prefs.getFloat(KEY_WALLPAPER_USER_SCALE, 1f),
            statsIntervalSec = prefs.getInt(KEY_STATS_INTERVAL, 1).coerceIn(1, 5),
            appBrandTitle = prefs.getString(KEY_BRAND_TITLE, null) ?: "RyChump",
            appSubtitle = prefs.getString(KEY_APP_SUBTITLE, null) ?: "",
            greetingMode = enumEntry(prefs.getString(KEY_GREETING_MODE, null), GreetingMode.TIME_OF_DAY),
            customGreeting = prefs.getString(KEY_CUSTOM_GREETING, null) ?: "",
            greetingMorning = prefs.getString(KEY_GREETING_MORNING, null) ?: "",
            greetingAfternoon = prefs.getString(KEY_GREETING_AFTERNOON, null) ?: "",
            greetingEvening = prefs.getString(KEY_GREETING_EVENING, null) ?: "",
            greetingNight = prefs.getString(KEY_GREETING_NIGHT, null) ?: "",
            statusConnectedText = prefs.getString(KEY_STATUS_CONNECTED, null) ?: "",
            statusDisconnectedText = prefs.getString(KEY_STATUS_DISCONNECTED, null) ?: "",
            statusConnectingText = prefs.getString(KEY_STATUS_CONNECTING, null) ?: "",
            homeStyle = enumEntry(prefs.getString(KEY_HOME_STYLE, null), HomeStyle.CHUMPY),
            showHomeBrand = prefs.getBoolean(KEY_SHOW_HOME_BRAND, true),
            showHomeUptime = prefs.getBoolean(KEY_SHOW_HOME_UPTIME, true),
            showHomePing = prefs.getBoolean(KEY_SHOW_HOME_PING, true),
            showHomeSpeed = prefs.getBoolean(KEY_SHOW_HOME_SPEED, false),
            showHomeLoss = prefs.getBoolean(KEY_SHOW_HOME_LOSS, true),
            useCustomIcon = if (prefs.contains(KEY_USE_CUSTOM_ICON)) {
                prefs.getBoolean(KEY_USE_CUSTOM_ICON, false)
            } else {
                prefs.getBoolean(KEY_SHOW_HOME_CUSTOM_ICON, false) && CustomIconStore.exists(context)
            },
            showHomeCustomIcon = prefs.getBoolean(KEY_SHOW_HOME_CUSTOM_ICON, false),
            customIconInNotification = prefs.getBoolean(KEY_CUSTOM_ICON_NOTIF, true),
            customIconEpoch = prefs.getInt(KEY_CUSTOM_ICON_EPOCH, 0),
            connectButtonStyle = run {
                val rawBtnStyle = prefs.getString(KEY_CONNECT_BUTTON_STYLE, null)
                if (rawBtnStyle == "LIQUID_ORB") {
                    ConnectButtonStyle.QUANTUM_CORE
                } else {
                    enumEntry(rawBtnStyle, ConnectButtonStyle.PILL_WAVE)
                }
            },
            connectAnimationStyle = enumEntry(prefs.getString(KEY_CONNECT_ANIMATION_STYLE, null), ConnectAnimationStyle.LIQUID_WAVE),
            newYearMode = prefs.getBoolean(KEY_NEW_YEAR_MODE, true),
        )
    }

    private fun write(context: Context, settings: ChumpyUiSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_THEME, settings.themeMode.key)
            putString(KEY_ACCENT, settings.accent.name)
            putBoolean(KEY_SLOW, settings.slowAnimations)
            putBoolean(KEY_SIMPLE_TRANSITIONS, settings.simpleTransitions)
            putBoolean(KEY_GRAYSCALE_OFFLINE, settings.grayscaleOffline)
            putBoolean(KEY_HAPTIC, settings.hapticFeedback)
            putBoolean(KEY_HIDE_IP, settings.hideIp)
            putBoolean(KEY_MASK_ADDRESSES, settings.maskAddresses)
            putString(KEY_FONT, settings.fontId)
            putString(KEY_FLAG_STYLE, settings.flagStyle.name)
            putBoolean(KEY_EMOJI_STICKERS, settings.emojiStickers)
            putInt(KEY_CUSTOM_ACCENT, settings.customAccent)
            putFloat(KEY_WALLPAPER_DIM, settings.wallpaperDim)
            putFloat(KEY_WALLPAPER_DIM_SCREENS, settings.wallpaperDimScreens)
            putFloat(KEY_WALLPAPER_BLUR, settings.wallpaperBlur)
            putString(KEY_WALLPAPER_DIM_TONE, settings.wallpaperDimTone.name)
            putBoolean(KEY_WALLPAPER_TEXT_DARK, settings.wallpaperTextDark)
            putBoolean(KEY_WALLPAPER_PAGE_ZOOM, settings.wallpaperPageZoom)
            putFloat(KEY_SURFACE_OPACITY, settings.surfaceOpacity)
            putBoolean(KEY_NAVIGATION_BAR_BLUR, settings.navigationBarBlur)
            putFloat(KEY_NAVIGATION_BAR_BLUR_INTENSITY, settings.navigationBarBlurIntensity)
            if (settings.classicNavigationBar != null) {
                putBoolean(KEY_CLASSIC_NAVIGATION_BAR, settings.classicNavigationBar)
            } else {
                remove(KEY_CLASSIC_NAVIGATION_BAR)
            }
            if (settings.smallScreen != null) {
                putBoolean(KEY_SMALL_SCREEN, settings.smallScreen)
            } else {
                remove(KEY_SMALL_SCREEN)
            }
            putFloat(KEY_WALLPAPER_OFFSET_X, settings.wallpaperOffsetX)
            putFloat(KEY_WALLPAPER_OFFSET_Y, settings.wallpaperOffsetY)
            putFloat(KEY_WALLPAPER_USER_SCALE, settings.wallpaperUserScale)
            putInt(KEY_STATS_INTERVAL, settings.statsIntervalSec)
            putString(KEY_BRAND_TITLE, settings.appBrandTitle)
            putString(KEY_APP_SUBTITLE, settings.appSubtitle)
            putString(KEY_GREETING_MODE, settings.greetingMode.name)
            putString(KEY_CUSTOM_GREETING, settings.customGreeting)
            putString(KEY_GREETING_MORNING, settings.greetingMorning)
            putString(KEY_GREETING_AFTERNOON, settings.greetingAfternoon)
            putString(KEY_GREETING_EVENING, settings.greetingEvening)
            putString(KEY_GREETING_NIGHT, settings.greetingNight)
            putString(KEY_STATUS_CONNECTED, settings.statusConnectedText)
            putString(KEY_STATUS_DISCONNECTED, settings.statusDisconnectedText)
            putString(KEY_STATUS_CONNECTING, settings.statusConnectingText)
            putString(KEY_HOME_STYLE, settings.homeStyle.name)
            putBoolean(KEY_SHOW_HOME_BRAND, settings.showHomeBrand)
            putBoolean(KEY_SHOW_HOME_UPTIME, settings.showHomeUptime)
            putBoolean(KEY_SHOW_HOME_PING, settings.showHomePing)
            putBoolean(KEY_SHOW_HOME_SPEED, settings.showHomeSpeed)
            putBoolean(KEY_SHOW_HOME_LOSS, settings.showHomeLoss)
            putBoolean(KEY_USE_CUSTOM_ICON, settings.useCustomIcon)
            putBoolean(KEY_SHOW_HOME_CUSTOM_ICON, settings.showHomeCustomIcon)
            putBoolean(KEY_CUSTOM_ICON_NOTIF, settings.customIconInNotification)
            putInt(KEY_CUSTOM_ICON_EPOCH, settings.customIconEpoch)
            putString(KEY_CONNECT_BUTTON_STYLE, settings.connectButtonStyle.name)
            putString(KEY_CONNECT_ANIMATION_STYLE, settings.connectAnimationStyle.name)
            putBoolean(KEY_NEW_YEAR_MODE, settings.newYearMode)
        }.apply()
    }

    private inline fun <reified T : Enum<T>> enumEntry(name: String?, default: T): T = name?.let { stored -> enumValues<T>().firstOrNull { it.name == stored } } ?: default

    private fun isWeakDevice(context: Context): Boolean {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(info) ?: return false
        return info.totalMem < 6L * 1024 * 1024 * 1024
    }

    private const val KEY_THEME = "theme_mode"
    private const val KEY_ACCENT = "accent"
    private const val KEY_SLOW = "slow_animations"
    private const val KEY_SIMPLE_TRANSITIONS = "simple_transitions"
    private const val KEY_GRAYSCALE_OFFLINE = "grayscale_offline"
    private const val KEY_HAPTIC = "haptic_feedback"
    private const val KEY_HIDE_IP = "hide_ip"
    private const val KEY_MASK_ADDRESSES = "mask_addresses"
    private const val KEY_FONT = "font"
    private const val KEY_FLAG_STYLE = "flag_style"
    private const val KEY_EMOJI_STICKERS = "emoji_stickers"
    private const val KEY_CUSTOM_ACCENT = "custom_accent"
    private const val KEY_WALLPAPER_DIM = "wallpaper_dim"
    private const val KEY_WALLPAPER_DIM_SCREENS = "wallpaper_dim_screens"
    private const val KEY_WALLPAPER_BLUR = "wallpaper_blur"
    private const val KEY_WALLPAPER_DIM_TONE = "wallpaper_dim_tone"
    private const val KEY_WALLPAPER_TEXT_DARK = "wallpaper_text_dark"
    private const val KEY_WALLPAPER_PAGE_ZOOM = "wallpaper_page_zoom"
    private const val KEY_SURFACE_OPACITY = "surface_opacity"
    private const val KEY_NAVIGATION_BAR_BLUR = "navigation_bar_blur"
    private const val KEY_NAVIGATION_BAR_BLUR_INTENSITY = "navigation_bar_blur_intensity"
    private const val KEY_CLASSIC_NAVIGATION_BAR = "classic_navigation_bar"
    private const val KEY_SMALL_SCREEN = "small_screen"
    private const val KEY_WALLPAPER_OFFSET_X = "wallpaper_offset_x"
    private const val KEY_WALLPAPER_OFFSET_Y = "wallpaper_offset_y"
    private const val KEY_WALLPAPER_USER_SCALE = "wallpaper_user_scale"
    private const val KEY_STATS_INTERVAL = "stats_interval_sec"
    private const val KEY_BRAND_TITLE = "app_brand_title"
    private const val KEY_APP_SUBTITLE = "app_subtitle"
    private const val KEY_GREETING_MODE = "greeting_mode"
    private const val KEY_CUSTOM_GREETING = "custom_greeting"
    private const val KEY_GREETING_MORNING = "greeting_morning"
    private const val KEY_GREETING_AFTERNOON = "greeting_afternoon"
    private const val KEY_GREETING_EVENING = "greeting_evening"
    private const val KEY_GREETING_NIGHT = "greeting_night"
    private const val KEY_STATUS_CONNECTED = "status_connected_text"
    private const val KEY_STATUS_DISCONNECTED = "status_disconnected_text"
    private const val KEY_STATUS_CONNECTING = "status_connecting_text"
    private const val KEY_HOME_STYLE = "home_style"
    private const val KEY_SHOW_HOME_BRAND = "show_home_brand"
    private const val KEY_SHOW_HOME_UPTIME = "show_home_uptime"
    private const val KEY_SHOW_HOME_PING = "show_home_ping"
    private const val KEY_SHOW_HOME_SPEED = "show_home_speed"
    private const val KEY_SHOW_HOME_LOSS = "show_home_loss"
    private const val KEY_USE_CUSTOM_ICON = "use_custom_icon"
    private const val KEY_SHOW_HOME_CUSTOM_ICON = "show_home_custom_icon"
    private const val KEY_CUSTOM_ICON_NOTIF = "custom_icon_in_notification"
    private const val KEY_CUSTOM_ICON_EPOCH = "custom_icon_epoch"
    private const val KEY_CONNECT_BUTTON_STYLE = "connect_button_style"
    private const val KEY_CONNECT_ANIMATION_STYLE = "connect_animation_style"
    private const val KEY_NEW_YEAR_MODE = "new_year_mode"
}
