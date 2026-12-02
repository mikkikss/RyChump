package dev.yzewe.rynet.ui.chumpy.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yzewe.rynet.ui.chumpy.wallpapers.withSurfaceOpacity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InfoChip(
    value: String,
    icon: Int? = null,
    leading: (@Composable () -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow.withSurfaceOpacity(),
    content: Color = MaterialTheme.colorScheme.onSurface,
    description: String? = null,
    animateValue: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    val hasValue = value.isNotEmpty()
    val chipContent: @Composable () -> Unit = {
        Row(
            modifier = if (compact) {
                Modifier.padding(
                    start = 6.dp,
                    end = if (hasValue) 8.dp else 6.dp,
                    top = 2.dp,
                    bottom = 2.dp,
                )
            } else {
                Modifier.padding(
                    start = 10.dp,
                    end = if (hasValue) 12.dp else 10.dp,
                    top = if (hasValue) 6.dp else 8.dp,
                    bottom = if (hasValue) 6.dp else 8.dp,
                )
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = content,
                )
                if (hasValue) Spacer(Modifier.size(4.dp))
            }
            leading?.invoke()
            if (leading != null && hasValue) Spacer(Modifier.size(5.dp))
            if (hasValue) {
                if (animateValue) {
                    val motion = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = value,
                        transitionSpec = {
                            fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.defaultEffectsSpec())
                        },
                        label = "chip value",
                    ) { v ->
                        Text(
                            text = v,
                            style = if (compact) {
                                MaterialTheme.typography.labelMedium
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            color = content,
                        )
                    }
                } else {
                    Text(
                        text = value,
                        style = if (compact) {
                            MaterialTheme.typography.labelMedium
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = content,
                    )
                }
            }
        }
    }
    val shape = if (compact) CircleShape else RoundedCornerShape(8.dp)
    Surface(
        shape = shape,
        color = container,
        modifier = (
            if (description != null) {
                Modifier.semantics { contentDescription = description }
            } else {
                Modifier
            }
            ).then(
            if (onClick != null) {
                val clickable = if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
                Modifier.clip(shape).then(clickable)
            } else {
                Modifier
            },
        ),
        content = chipContent,
    )
}
