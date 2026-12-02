package dev.yzewe.rynet.data

import android.content.Context

/** One-time defaults migration for installs upgrading from earlier RyChump test builds. */
object RyChumpMigrations {
    private const val PREFS = "rychump_migrations"
    private const val KEY_DEFAULTS_V1 = "defaults_v1"

    fun run(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getBoolean(KEY_DEFAULTS_V1, false)) return
        val s = Settings.load(ctx)
        val next = s.copy(
            pingMode = if (s.pingMode == PingMode.Proxy) PingMode.ProxyWarm else s.pingMode,
            view = ServerView.Single,
        )
        if (next != s) Settings.save(ctx, next)
        p.edit().putBoolean(KEY_DEFAULTS_V1, true).apply()
    }
}
