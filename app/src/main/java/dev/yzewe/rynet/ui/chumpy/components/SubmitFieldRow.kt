package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr

@Composable
fun SubmitFieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String = tr("Ссылка на подписку", "Subscription URL"),
    autofocus: Boolean = false,
    onClose: (() -> Unit)? = null,
    loading: Boolean = false,
) {
    val clipboard = LocalClipboardManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val closeInteraction = remember { MutableInteractionSource() }
    val closePressed by closeInteraction.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    var closeTaps by remember { mutableIntStateOf(0) }
    val ready = value.isNotBlank()
    var flips by remember { mutableIntStateOf(0) }
    var wasReady by remember { mutableStateOf(ready) }
    LaunchedEffect(ready) {
        if (ready != wasReady) {
            wasReady = ready
            flips++
        }
    }
    val focusRequester = remember { FocusRequester() }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(placeholderText) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier
                .weight(1f)
                .offset(x = (-8).dp)
                .focusRequester(focusRequester),
        )
        val colors = MaterialTheme.colorScheme
        val motion = MaterialTheme.motionScheme
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (ready) colors.primary else colors.secondaryContainer,
                contentColor = if (ready) colors.onPrimary else colors.onSecondaryContainer,
                onClick = {
                    if (!loading) {
                        poke()
                        taps++
                        if (ready) {
                            onSubmit()
                        } else {
                            clipboard.getText()?.text?.trim()?.let { onValueChange(it) }
                        }
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .pressBounce(pressed, taps + flips),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Crossfade(
                        targetState = when {
                            loading -> TileFace.LOADING
                            ready -> TileFace.ARROW
                            else -> TileFace.PASTE
                        },
                        animationSpec = motion.defaultEffectsSpec(),
                        label = "submit tile face",
                    ) { face ->
                        when (face) {
                            TileFace.PASTE -> Icon(
                                painter = painterResource(R.drawable.chumpy_ic_content_paste),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            TileFace.ARROW -> Icon(
                                painter = painterResource(R.drawable.chumpy_ic_arrow_forward),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            TileFace.LOADING -> LoadingIndicator(
                                modifier = Modifier.size(24.dp),
                                color = colors.onPrimary,
                            )
                        }
                    }
                }
            }
            if (onClose != null) {
                val resting = colors.secondaryContainer
                val closeContainer by animateColorAsState(
                    targetValue = if (closePressed) lerp(resting, colors.onSurface, 0.1f) else resting,
                    animationSpec = motion.defaultEffectsSpec(),
                    label = "submit close container",
                )
                Surface(
                    onClick = {
                        poke()
                        closeTaps++
                        onClose()
                    },
                    interactionSource = closeInteraction,
                    shape = CircleShape,
                    color = closeContainer,
                    contentColor = colors.onSecondaryContainer,
                    modifier = Modifier
                        .size(width = 36.dp, height = 48.dp)
                        .pressBounce(closePressed, closeTaps),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.chumpy_ic_close),
                            contentDescription = tr("Отмена", "Cancel"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
    LaunchedEffect(autofocus) {
        if (autofocus) {
            runCatching { focusRequester.requestFocus() }
        }
    }
}

private enum class TileFace { PASTE, ARROW, LOADING }
