package dev.yzewe.rynet.ui.chumpy.components

import androidx.collection.mutableIntListOf
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    CardPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        aboveFirst = false,
        settle = true,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardCallout(
    expanded: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    CardPopup(
        expanded = expanded,
        onDismissRequest = {},
        aboveFirst = true,
        settle = false,
        properties = PopupProperties(focusable = false),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    aboveFirst: Boolean,
    settle: Boolean,
    properties: PopupProperties = MenuDefaults.DefaultMenuProperties,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val gap = with(density) { 8.dp.roundToPx() }
    val anchor = remember(gap, aboveFirst) {
        MenuAnchorPosition.Custom(
            xCandidates = { mutableIntListOf(anchorBounds.center.x - menuSize.width / 2) },
            yCandidates = {
                val below = anchorBounds.bottom + gap
                val above = anchorBounds.top - gap - menuSize.height
                mutableIntListOf(if (aboveFirst) above else below, if (aboveFirst) below else above)
            },
        )
    }
    val positionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(anchor)
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded
    val settleIn = updateTransition(expandedState, label = "card popup")
    val alpha by settleIn.animateFloat(
        transitionSpec = { motion.defaultEffectsSpec() },
        label = "card popup alpha",
    ) { if (it) 1f else 0f }
    val scale = if (settle) {
        settleIn.animateFloat(
            transitionSpec = { motion.defaultSpatialSpec() },
            label = "card popup scale",
        ) { if (it) 1f else 0.8f }
    } else {
        null
    }

    if (expandedState.currentState || expandedState.targetState) {
        DropdownMenuPopup(
            expanded = true,
            onDismissRequest = onDismissRequest,
            popupPositionProvider = positionProvider,
            properties = properties,
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MenuDefaults.containerColor,
                tonalElevation = MenuDefaults.TonalElevation,
                shadowElevation = MenuDefaults.ShadowElevation,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale?.value ?: 1f
                    scaleY = scale?.value ?: 1f
                    this.alpha = alpha
                    transformOrigin = positionProvider.transformOrigin
                },
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    content()
                }
            }
        }
    }
}
