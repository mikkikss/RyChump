package dev.yzewe.rynet.ui.chumpy.components

import androidx.annotation.DrawableRes
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr

interface PillDestination {
    @get:DrawableRes val icon: Int

    @get:DrawableRes val filledIcon: Int get() = icon
    fun label(): String
}

enum class MainTab(
    override val icon: Int,
    override val filledIcon: Int = icon,
    private val ru: String,
    private val en: String,
) : PillDestination {
    HOME(R.drawable.chumpy_ic_home, R.drawable.chumpy_ic_home_fill, "Главная", "Home"),
    SERVERS(R.drawable.chumpy_ic_servers, R.drawable.chumpy_ic_servers, "Серверы", "Servers"),
    STATS(R.drawable.chumpy_ic_stats, R.drawable.chumpy_ic_stats, "Статистика", "Stats");

    override fun label(): String = tr(ru, en)
}

enum class SettingsCategory(
    override val icon: Int,
    override val filledIcon: Int = icon,
    private val ru: String,
    private val en: String,
) : PillDestination {
    INTERFACE(R.drawable.chumpy_ic_appearance, R.drawable.chumpy_ic_appearance_fill, "Интерфейс", "Interface"),
    CONNECTION(R.drawable.chumpy_ic_tune, R.drawable.chumpy_ic_tune, "Подключение", "Connection"),
    ABOUT(R.drawable.chumpy_ic_info, R.drawable.chumpy_ic_info_fill, "О приложении", "About");

    override fun label(): String = tr(ru, en)
}
