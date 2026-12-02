package dev.yzewe.rynet.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr

enum class AppIcon(
    private val ruTitle: String,
    private val enTitle: String,
    private val alias: String,
    val res: Int,
    val notif: Int
) {
    Classic("Светлая", "Light", "MainActivity", R.mipmap.ic_launcher_chumpy, R.drawable.chumpy_ic_tile_on),
    ChumpyBlue("Синяя", "Blue", "IconChumpyInverted", R.mipmap.ic_launcher_chumpy_inverted, R.drawable.chumpy_ic_tile_inverted),
    ChumpyDark("Тёмная", "Dark", "IconChumpyDark", R.mipmap.ic_launcher_chumpy_dark, R.drawable.chumpy_ic_tile_inverted),
    ChumpyThemed("Тематическая", "Themed", "IconChumpyThemed", R.mipmap.ic_launcher_chumpy_themed, R.drawable.chumpy_ic_tile_inverted),
    Cat("Котик", "Kitty", "IconCat", R.mipmap.ic_launcher_cat, R.drawable.chumpy_ic_tile_on),
    Vector("Вектор", "Vector", "IconLayout", R.mipmap.ic_launcher_vector, R.drawable.chumpy_ic_tile_on),
    G26("Google ’26", "Google ’26", "IconG26", R.mipmap.ic_launcher_g26, R.drawable.chumpy_ic_tile_on),
    Dots("Растр", "Dots", "IconDots", R.mipmap.ic_launcher_dots, R.drawable.chumpy_ic_tile_on);

    val title: String get() = tr(ruTitle, enTitle)

    private fun component(ctx: Context) = ComponentName(ctx.packageName, "dev.yzewe.rvpn.ui.$alias")

    private fun enabled(ctx: Context): Boolean = when (ctx.packageManager.getComponentEnabledSetting(component(ctx))) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> this == Classic
        else -> false
    }

    companion object {
        private val retired = listOf("IconBsod", "IconOffline", "IconAurora", "IconCat", "IconLayout", "IconG26", "IconDots")

        val chumpyVariants: List<AppIcon> = listOf(Classic, ChumpyBlue, ChumpyDark, ChumpyThemed)

        fun retire(ctx: Context) {
            val pm = ctx.packageManager
            val stale = retired.map { ComponentName(ctx.packageName, "dev.yzewe.rvpn.ui.$it") }
                .filter { runCatching { pm.getComponentEnabledSetting(it) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }.getOrDefault(false) }
            if (stale.isEmpty()) return
            val flags = PackageManager.DONT_KILL_APP
            pm.setComponentEnabledSetting(Classic.component(ctx), PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, flags)
            stale.forEach { pm.setComponentEnabledSetting(it, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, flags) }
        }

        fun current(ctx: Context): AppIcon = entries.firstOrNull { it.enabled(ctx) } ?: Classic

        fun notif(ctx: Context): Int = runCatching { current(ctx).notif }.getOrDefault(R.drawable.chumpy_ic_tile_on)

        fun notifOff(): Int = R.drawable.chumpy_ic_tile_off

        fun apply(ctx: Context, icon: AppIcon) {
            val launcherChanged = current(ctx) != icon
            if (launcherChanged) {
                val pm = ctx.packageManager
                val flags = PackageManager.DONT_KILL_APP
                pm.setComponentEnabledSetting(
                    icon.component(ctx),
                    if (icon == Classic) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    flags
                )
                for (other in entries) {
                    if (other == icon) continue
                    pm.setComponentEnabledSetting(
                        other.component(ctx),
                        if (other == Classic) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                        flags
                    )
                }
            }
            runCatching { dev.yzewe.rynet.vpn.RynetService.iconChanged(ctx) }
            runCatching { dev.yzewe.rynet.widget.ToggleWidget.refresh(ctx) }
            if (launcherChanged) {
                runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(icon.component(ctx))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                }
            }
        }
    }
}
