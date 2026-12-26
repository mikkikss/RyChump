package dev.yzewe.rynet.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import dev.yzewe.rynet.data.Settings
import dev.yzewe.rynet.data.Subs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val s = Settings.load(ctx)
        if (RynetService.consent(ctx) != null) return
        val sel = Subs.selection(ctx) ?: return
        when {
            s.hasWifiRule() && (s.autostart || s.wifiAutoResume) -> runCatching { RynetService.startWifiWatch(ctx) }
            s.autostart -> runCatching { RynetService.connect(ctx, sel) }
        }
    }
}
