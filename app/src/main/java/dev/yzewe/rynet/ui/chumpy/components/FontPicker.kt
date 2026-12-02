package dev.yzewe.rynet.ui.chumpy.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yzewe.rynet.R
import dev.yzewe.rynet.tr
import dev.yzewe.rynet.ui.chumpy.data.FontRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun FontPickerRow(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var customFonts by remember { mutableStateOf(FontRegistry.customFonts(context)) }
    var importError by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val error = withContext(Dispatchers.IO) { FontRegistry.import(context, uri) }
                importError = error
                customFonts = withContext(Dispatchers.IO) { FontRegistry.customFonts(context) }
            }
        }
    }

    val active = when {
        selected == FontRegistry.SYSTEM_ID || selected == FontRegistry.INTER_ID -> selected
        customFonts.any { it.name == selected } -> selected
        else -> FontRegistry.SYSTEM_ID
    }
    val activeName = when (active) {
        FontRegistry.SYSTEM_ID -> tr("Системный", "System")
        FontRegistry.INTER_ID -> "Inter"
        else -> active.substringBeforeLast('.')
    }
    val title = tr("Шрифты", "Fonts")

    pendingDelete?.let { file ->
        DeleteFontDialog(
            name = file.nameWithoutExtension,
            onConfirm = {
                pendingDelete = null
                if (active == file.name) onSelect(FontRegistry.SYSTEM_ID)
                importError = null
                scope.launch {
                    customFonts = withContext(Dispatchers.IO) {
                        FontRegistry.delete(context, file.name)
                        FontRegistry.customFonts(context)
                    }
                }
            },
            onDismiss = { pendingDelete = null },
        )
    }

    val tiles: @Composable () -> Unit = {
        FontTile(
            family = null,
            label = tr("Системный", "System"),
            selected = active == FontRegistry.SYSTEM_ID,
            onClick = {
                importError = null
                onSelect(FontRegistry.SYSTEM_ID)
            },
        )
        FontTile(
            family = FontRegistry.inter,
            label = "Inter",
            selected = active == FontRegistry.INTER_ID,
            onClick = {
                importError = null
                onSelect(FontRegistry.INTER_ID)
            },
        )
        if (customFonts.isNotEmpty()) SwatchDivider()
        customFonts.forEach { file ->
            key(file.name) {
                CustomFontTile(
                    file = file,
                    selected = active == file.name,
                    onClick = {
                        importError = null
                        onSelect(file.name)
                    },
                    onLongClick = { pendingDelete = file },
                )
            }
        }
        AddFontButton(onClick = { runCatching { picker.launch(FONT_MIME_TYPES) } })
    }

    val supporting: @Composable (Modifier) -> Unit = { lineModifier ->
        val error = importError
        Text(
            text = if (error != null) tr("Ошибка импорта: $error", "Import failed: $error") else activeName,
            style = MaterialTheme.typography.bodyMedium,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = lineModifier,
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val titleStyle = MaterialTheme.typography.bodyLarge
        val titleWidth = remember(title, titleStyle, density) {
            with(density) { measurer.measure(title, titleStyle).size.width.toDp() }
        }
        val inlineWidth = RowPadding * 2 + titleWidth + TitleGap + tilesWidth(customFonts.size)
        if (inlineWidth <= maxWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(RowPadding),
                horizontalArrangement = Arrangement.spacedBy(TitleGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = titleStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    supporting(Modifier)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(TileGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tiles()
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = RowPadding, end = RowPadding, top = RowPadding, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(TileGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tiles()
                }
                supporting(
                    Modifier.padding(start = RowPadding, end = RowPadding, bottom = RowPadding),
                )
            }
        }
    }
}

@Composable
private fun CustomFontTile(
    file: File,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val version by FontRegistry.version.collectAsStateWithLifecycle()
    val family = remember(file, version) { FontFamily(Font(file)) }
    FontTile(
        family = family,
        label = file.nameWithoutExtension,
        selected = selected,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FontTile(
    family: FontFamily?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val resting = if (selected) colors.primary else colors.secondaryContainer
    val container by animateColorAsState(
        targetValue = if (pressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "font tile container",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSecondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "font tile content",
    )
    Surface(
        shape = TileShape,
        color = container,
        contentColor = content,
        modifier = Modifier
            .size(TileSize)
            .pressBounce(pressed, taps)
            .clip(TileShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    poke()
                    taps++
                    onClick()
                },
                onLongClick = onLongClick?.let { longClick ->
                    {
                        poke()
                        taps++
                        longClick()
                    }
                },
            )
            .semantics { contentDescription = label },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "Aa",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = family,
            )
        }
    }
}

@Composable
private fun DeleteFontDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_delete),
                contentDescription = null,
                tint = colors.error,
            )
        },
        title = { Text(tr("Удалить шрифт?", "Delete font?")) },
        text = { Text(tr("Шрифт «$name» будет удалён.", "Font \"$name\" will be deleted.")) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
            ) {
                Text(tr("Удалить", "Delete"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Отмена", "Cancel"))
            }
        },
    )
}

@Composable
private fun AddFontButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val poke = rememberHapticPoke()
    var taps by remember { mutableIntStateOf(0) }
    val resting = colors.secondaryContainer
    val container by animateColorAsState(
        targetValue = if (pressed) lerp(resting, colors.onSurface, 0.1f) else resting,
        animationSpec = motion.defaultEffectsSpec(),
        label = "add font container",
    )
    Surface(
        onClick = {
            poke()
            taps++
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = container,
        contentColor = colors.onSecondaryContainer,
        modifier = Modifier
            .size(width = AddButtonWidth, height = AddButtonHeight)
            .pressBounce(pressed, taps),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.chumpy_ic_add),
                contentDescription = tr("Добавить шрифт", "Add font"),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private fun tilesWidth(customCount: Int): Dp {
    val fonts = 2 + customCount
    val divider = if (customCount > 0) DividerWidth + TileGap else 0.dp
    return (TileSize + TileGap) * fonts + divider + AddButtonWidth
}

private val RowPadding = 16.dp
private val TitleGap = 16.dp
private val TileSize = 48.dp
private val TileShape = RoundedCornerShape(16.dp)
private val TileGap = 12.dp
private val DividerWidth = 3.dp
private val AddButtonWidth = 36.dp
private val AddButtonHeight = TileSize

private val FONT_MIME_TYPES = arrayOf(
    "font/ttf",
    "font/otf",
    "font/sfnt",
    "application/x-font-ttf",
    "application/x-font-otf",
    "application/vnd.ms-opentype",
    "application/octet-stream",
)
