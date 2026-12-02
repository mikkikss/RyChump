package dev.yzewe.rynet.data

import android.content.Context

/** One-time defaults migration for installs upgrading from earlier RyChump test builds. */
object RyChumpMigrations {
    private const val PREFS = "rychump_migrations"
    private const val KEY_DEFAULTS_V1 = "defaults_v1"
    private const val KEY_VIEW_DEFAULT_V2 = "view_default_v2"

    fun run(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = p.edit()
        var s = Settings.load(ctx)
        var changed = false

        if (!p.getBoolean(KEY_DEFAULTS_V1, false)) {
            if (s.pingMode == PingMode.Proxy) {
                s = s.copy(pingMode = PingMode.ProxyWarm)
                changed = true
            }
            editor.putBoolean(KEY_DEFAULTS_V1, true)
        } else if (!p.getBoolean(KEY_VIEW_DEFAULT_V2, false)) {
            if (s.view != ServerView.Groups) {
                s = s.copy(view = ServerView.Groups)
                changed = true
            }
        }
        if (!p.getBoolean(KEY_VIEW_DEFAULT_V2, false)) {
            editor.putBoolean(KEY_VIEW_DEFAULT_V2, true)
        }

        if (changed) Settings.save(ctx, s)
        editor.apply()
    }
}
