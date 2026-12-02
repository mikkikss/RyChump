package dev.yzewe.rynet.ui.chumpy.components

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import android.view.Display
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun SystemBarsIconsDark(dark: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, dark) {
        val window = view.findWindow()
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
        onDispose { }
    }
}

@Composable
fun RefreshRateRequest(active: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, active) {
        if (!active) return@DisposableEffect onDispose { }
        if (Build.VERSION.SDK_INT >= 35) {
            view.holdHighFrameRate()
            onDispose { view.releaseHighFrameRate() }
        } else {
            val window = view.findWindow()
            window?.boostRefreshRate()
            onDispose { window?.relaxRefreshRate() }
        }
    }
}

private val highRateHolds = java.util.WeakHashMap<View, Int>()

@androidx.annotation.RequiresApi(35)
private fun View.holdHighFrameRate() {
    val holds = highRateHolds[this] ?: 0
    highRateHolds[this] = holds + 1
    if (holds == 0) requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
}

@androidx.annotation.RequiresApi(35)
private fun View.releaseHighFrameRate() {
    val holds = (highRateHolds[this] ?: 1) - 1
    if (holds > 0) {
        highRateHolds[this] = holds
    } else {
        highRateHolds.remove(this)
        requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
    }
}

private fun View.findWindow(): Window? {
    var context = context
    while (context is ContextWrapper) {
        if (context is Activity) return context.window
        context = context.baseContext
    }
    return null
}

private fun Window.boostRefreshRate() {
    val display = currentDisplay() ?: return
    val current = display.mode
    val best = display.supportedModes
        .filter { mode ->
            mode.physicalWidth == current.physicalWidth &&
                mode.physicalHeight == current.physicalHeight
        }
        .maxByOrNull { it.refreshRate }?.refreshRate
        ?: return
    if (best <= display.refreshRate + RATE_EPSILON) return
    attributes = attributes.apply { preferredRefreshRate = best }
}

private fun Window.relaxRefreshRate() {
    if (attributes.preferredRefreshRate == 0f) return
    attributes = attributes.apply { preferredRefreshRate = 0f }
}

private fun Window.currentDisplay(): Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    context.display
} else {
    @Suppress("DEPRECATION")
    windowManager.defaultDisplay
}

private const val RATE_EPSILON = 0.01f
