package dev.yzewe.rynet.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import dev.yzewe.rynet.R
import dev.yzewe.rynet.data.AppIcon
import dev.yzewe.rynet.data.Status
import dev.yzewe.rynet.data.Subs
import dev.yzewe.rynet.data.VpnState
import dev.yzewe.rynet.data.WhitelistBypass
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.HomeActivity
import dev.yzewe.rynet.vpn.RynetService

open class ToggleWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        mgr.updateAppWidget(ids, views(ctx))
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) toggle(ctx) else super.onReceive(ctx, intent)
    }

    private fun toggle(ctx: Context) {
        val s = VpnState.load(ctx)
        if (s.status == Status.On || s.status == Status.Connecting) {
            RynetService.disconnect(ctx, "widget")
            return
        }
        val sel = Subs.active(ctx) ?: Subs.selection(ctx)
        if (sel == null || RynetService.consent(ctx) != null) {
            ctx.startActivity(Intent(ctx, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        RynetService.connect(ctx, sel)
    }

    companion object {
        private const val ACTION_TOGGLE = "dev.yzewe.rynet.WIDGET_TOGGLE"

        internal fun views(ctx: Context): RemoteViews {
            val s = VpnState.load(ctx)
            val wl = WhitelistBypass.load(ctx)
            val on = s.status == Status.On
            val busy = s.status == Status.Connecting
            val pausedSsid = s.wifiPausedSsid.takeIf { !on && !busy }
            val v = RemoteViews(ctx.packageName, R.layout.widget_toggle)
            v.setInt(R.id.widget_root, "setBackgroundResource", if (on) R.drawable.widget_bg_on else R.drawable.widget_bg_off)
            v.setInt(R.id.widget_badge, "setBackgroundResource", if (on) R.drawable.widget_badge_on else R.drawable.widget_badge_off)
            v.setTextViewText(
                R.id.widget_title,
                when {
                    on && wl.active && wl.chainActive -> tr("БС → РФ", "WL → RU")
                    on && wl.active -> tr("Обход БС", "WL bypass")
                    on -> ctx.getString(R.string.status_on)
                    busy -> ctx.getString(R.string.status_connecting)
                    pausedSsid != null -> tr("Пауза · Wi-Fi", "Paused · Wi-Fi")
                    else -> ctx.getString(R.string.status_off)
                }
            )
            val activeSelection = Subs.active(ctx) ?: Subs.selection(ctx)
            val server = (s.profile ?: activeSelection?.profile).orEmpty()
            val subtitle = when {
                pausedSsid != null && pausedSsid != "*" -> pausedSsid
                on && s.ping > 0 && server.isNotEmpty() -> "$server · ${tr("${s.ping} мс", "${s.ping}ms")}"
                else -> server
            }
            v.setTextViewText(R.id.widget_subtitle, subtitle)
            v.setTextColor(R.id.widget_title, ctx.getColor(if (on) R.color.widget_on_fg else R.color.widget_off_fg))
            v.setTextColor(R.id.widget_subtitle, ctx.getColor(if (on) R.color.widget_on_fg2 else R.color.widget_off_fg2))
            val customBmp = if (dev.yzewe.rynet.ui.chumpy.data.CustomIconStore.isTrayIconActive(ctx)) {
                dev.yzewe.rynet.ui.chumpy.data.CustomIconStore.loadBitmap(ctx)
            } else {
                null
            }
            if (customBmp != null) {
                v.setInt(R.id.widget_icon, "setColorFilter", Color.TRANSPARENT)
                v.setImageViewBitmap(R.id.widget_icon, customBmp)
            } else {
                v.setImageViewResource(R.id.widget_icon, if (on || busy) AppIcon.notif(ctx) else AppIcon.notifOff(ctx))
                v.setInt(R.id.widget_icon, "setColorFilter", ctx.getColor(if (on) R.color.widget_badge_on_fg else R.color.widget_badge_off_fg))
            }
            val needsApp = !on && !busy && (activeSelection == null || RynetService.consent(ctx) != null)
            val click = if (needsApp) {
                PendingIntent.getActivity(ctx, 0, Intent(ctx, HomeActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            } else {
                PendingIntent.getBroadcast(
                    ctx,
                    0,
                    Intent(ctx, dev.yzewe.rvpn.widget.ToggleWidget::class.java).setAction(ACTION_TOGGLE),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            v.setOnClickPendingIntent(R.id.widget_root, click)
            return v
        }

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr?.getAppWidgetIds(ComponentName(ctx, dev.yzewe.rvpn.widget.ToggleWidget::class.java)) ?: IntArray(0)
            if (mgr != null && ids.isNotEmpty()) mgr.updateAppWidget(ids, views(ctx))
            runCatching { ctx.sendBroadcast(Intent(dev.yzewe.rynet.vpn.QuickTile.ACTION_ICON_CHANGED).setPackage(ctx.packageName)) }
            runCatching { TileService.requestListeningState(ctx, ComponentName(ctx, dev.yzewe.rvpn.vpn.QuickTile::class.java)) }
        }
    }
}
