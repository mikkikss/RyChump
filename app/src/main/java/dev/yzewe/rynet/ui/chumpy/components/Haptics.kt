package dev.yzewe.rynet.ui.chumpy.components

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.yzewe.rynet.ui.chumpy.theme.LocalUiSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun rememberHapticPoke(): () -> Unit {
    val vibrator = LocalContext.current.getSystemService(Vibrator::class.java)
    val enabled = LocalUiSettings.current.hapticFeedback
    val scope = rememberCoroutineScope()
    return remember(vibrator, enabled) {
        {
            if (enabled && vibrator?.hasVibrator() == true) {
                scope.launch(Dispatchers.Default) {
                    runCatching {
                        vibrator.vibrate(
                            VibrationEffect.createOneShot(POKE_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun rememberHapticSoftPoke(): () -> Unit {
    val vibrator = LocalContext.current.getSystemService(Vibrator::class.java)
    val enabled = LocalUiSettings.current.hapticFeedback
    val scope = rememberCoroutineScope()
    return remember(vibrator, enabled) {
        {
            if (enabled && vibrator?.hasVibrator() == true) {
                val amplitude = if (vibrator.hasAmplitudeControl()) SOFT_POKE_AMPLITUDE else VibrationEffect.DEFAULT_AMPLITUDE
                scope.launch(Dispatchers.Default) {
                    runCatching {
                        vibrator.vibrate(VibrationEffect.createOneShot(POKE_MILLIS, amplitude))
                    }
                }
            }
        }
    }
}

@Composable
fun rememberHapticPokes(count: Int): () -> Unit {
    val vibrator = LocalContext.current.getSystemService(Vibrator::class.java)
    val enabled = LocalUiSettings.current.hapticFeedback
    val scope = rememberCoroutineScope()
    return remember(vibrator, enabled, count) {
        {
            if (enabled && vibrator?.hasVibrator() == true) {
                scope.launch {
                    repeat(count) {
                        runCatching {
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(POKE_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE),
                            )
                        }
                        delay(POKE_INTERVAL_MILLIS)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberHapticDeniedKicks(count: Int = DENIED_KICK_COUNT): () -> Unit {
    val view = LocalView.current
    val enabled = LocalUiSettings.current.hapticFeedback
    val scope = rememberCoroutineScope()
    return remember(view, enabled, count) {
        {
            if (enabled) {
                scope.launch {
                    repeat(count) {
                        view.performHapticFeedback(deniedKickConstant())
                        delay(DENIED_KICK_INTERVAL_MILLIS)
                    }
                }
            }
        }
    }
}

private const val POKE_MILLIS = 15L
private const val SOFT_POKE_AMPLITUDE = 64
private const val POKE_INTERVAL_MILLIS = 100L
private const val DENIED_KICK_COUNT = 3
private const val DENIED_KICK_INTERVAL_MILLIS = 120L

private fun deniedKickConstant() =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT
    else HapticFeedbackConstants.CLOCK_TICK
