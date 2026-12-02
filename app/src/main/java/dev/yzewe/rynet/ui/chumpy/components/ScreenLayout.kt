package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings

private const val SMALL_SCREEN_WIDTH_DP = 400
private const val WIDE_SCREEN_WIDTH_DP = 700

val FloatingBottomBarReservedHeight = 64.dp + 12.dp * 2
val LocalBarReservedHeight = staticCompositionLocalOf { FloatingBottomBarReservedHeight }

@Composable
fun smallScreenByWidth(): Boolean =
    LocalWindowInfo.current.containerSize.width / LocalDensity.current.density < SMALL_SCREEN_WIDTH_DP

@Composable
fun isSmallScreen(): Boolean = LocalUiSettings.current.smallScreen ?: smallScreenByWidth()

@Composable
fun isWideScreen(): Boolean =
    LocalWindowInfo.current.containerSize.width / LocalDensity.current.density >= WIDE_SCREEN_WIDTH_DP &&
        LocalUiSettings.current.smallScreen != true

@Composable
fun classicNavigationBar(): Boolean =
    LocalUiSettings.current.classicNavigationBar ?: isSmallScreen()

@Composable
fun screenMargin(): Dp = when {
    isWideScreen() -> 32.dp
    isSmallScreen() -> 16.dp
    else -> 24.dp
}

@Composable
fun Modifier.screenPadding(): Modifier = this
    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
    .padding(horizontal = screenMargin())
