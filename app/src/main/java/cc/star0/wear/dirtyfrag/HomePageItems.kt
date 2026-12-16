package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.ListSubHeader
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text

@Composable
internal fun HomeBarLine(
    text: String,
    color: Color,
    secondary: Boolean = false,
    modifier: Modifier = Modifier,
    style: TextStyle = if (secondary) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
) {
    val measurer = rememberTextMeasurer()
    val reduceMotion = LocalReduceMotion.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val overflow = measurer.measure(text, style, softWrap = false).size.width > constraints.maxWidth
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth().then(
                if (overflow && !reduceMotion) Modifier.basicMarquee() else Modifier,
            ),
        )
    }
}

@Composable
internal fun HomeStatusLabel(
    title: String,
    subtitle: String,
    tag: String?,
    color: Color,
    secondaryStyle: TextStyle = MaterialTheme.typography.labelSmall,
) {
    val visibleTag = if (title == stringResource(R.string.status_supported_title) &&
        tag == stringResource(R.string.status_matched)) null else tag
    val reduceMotion = LocalReduceMotion.current
    val measurer = rememberTextMeasurer()
    val badgeStyle = MaterialTheme.typography.bodyExtraSmall
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val badgeWidth = if (visibleTag == null) 0.dp else with(LocalDensity.current) {
                measurer.measure(visibleTag, badgeStyle, softWrap = false).size.width.toDp()
            } + 4.dp
            val titleMaxWidth = if (visibleTag == null) maxWidth else
                maxOf(0.dp, maxWidth - minOf(badgeWidth, maxWidth / 2) - 2.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = titleMaxWidth)
                        .then(if (visibleTag == null && !reduceMotion) Modifier.basicMarquee() else Modifier),
                )
                if (visibleTag != null) {
                    Row(Modifier.weight(1f).then(if (reduceMotion) Modifier else Modifier.basicMarquee())) {
                        Text(
                            text = visibleTag,
                            style = badgeStyle,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.extraSmall)
                                .padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
        if (subtitle.isNotEmpty()) HomeBarLine(subtitle, color, secondary = true, style = secondaryStyle)
    }
}

@Composable
internal fun HomeNoticeBar(title: String, detail: String, additionalDetail: String, transformation: SurfaceTransformation?, modifier: Modifier, dialogTitle: String = title) {
    var open by remember { mutableStateOf(false) }
    val foreground = Color(0xFF231B00)
    Button(
        onClick = { open = true },
        modifier = modifier,
        transformation = transformation,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFD54F),
            contentColor = foreground,
            secondaryContentColor = foreground,
            iconColor = foreground,
        ),
        icon = { Icon(Icons.Rounded.Warning, null, Modifier.size(ButtonDefaults.IconSize)) },
        label = { HomeBarLine(title, foreground) },
        secondaryLabel = { HomeBarLine(stringResource(R.string.notice_view), foreground, secondary = true) },
    )
    val dialogPadding = AlertDialogDefaults.contentWithIconPadding()
    AlertDialog(
        visible = open,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top),
        contentPadding = PaddingValues(
            start = dialogPadding.calculateLeftPadding(LayoutDirection.Ltr),
            end = dialogPadding.calculateRightPadding(LayoutDirection.Ltr),
            top = if (additionalDetail.isEmpty()) dialogPadding.calculateTopPadding()
                else AlertDialogDefaults.contentPadding().calculateTopPadding(),
            bottom = dialogPadding.calculateBottomPadding(),
        ),
        onDismissRequest = { open = false },
        title = { Text(dialogTitle, style = MaterialTheme.typography.labelMedium) },
        icon = { Icon(Icons.Rounded.Warning, null, Modifier.size(ButtonDefaults.LargeIconSize)) },
        text = { Text(detail, style = MaterialTheme.typography.bodySmall) },
        edgeButton = {
            EdgeButton(onClick = { open = false }, buttonSize = EdgeButtonSize.Medium) {
                Text(stringResource(R.string.notice_close))
            }
        },
    ) {
        if (additionalDetail.isNotEmpty()) item {
            Text(
                additionalDetail,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun HomeDeviceRow(label: String, value: String, transformation: SurfaceTransformation?, modifier: Modifier, icon: ImageVector = Icons.Rounded.Watch, multilineValue: Boolean = false) {
    HomeChipSurface(modifier = modifier, transformation = transformation) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing)) {
            Icon(icon, null, Modifier.size(ButtonDefaults.IconSize))
            Column(Modifier.weight(1f)) {
                HomeBarLine(label, MaterialTheme.colorScheme.onSurface)
                if (multilineValue) {
                    Text(
                        text = value,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        softWrap = true,
                        maxLines = Int.MAX_VALUE,
                        overflow = TextOverflow.Clip,
                    )
                }
                if (!multilineValue) HomeBarLine(value, MaterialTheme.colorScheme.onSurfaceVariant, secondary = true)
            }
        }
    }
}

@Composable
internal fun HomeSectionHeader(title: String, modifier: Modifier, transformation: SurfaceTransformation?) {
    ListSubHeader(modifier = modifier, transformation = transformation) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(title, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

// AndroidX-only surface with the read-only WearChip dimensions; listItem owns height transformation.
@Composable
internal fun HomeChipSurface(
    modifier: Modifier,
    transformation: SurfaceTransformation?,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    containerPainter: Painter = ColorPainter(MaterialTheme.colorScheme.surfaceContainer),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = ButtonDefaults.shape
    val painter = remember(transformation, shape, containerPainter) {
        transformation?.createContainerPainter(containerPainter, shape, null) ?: containerPainter
    }
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = Modifier
                .graphicsLayer { transformation?.let { with(it) { applyContainerTransformation() } } }
                .then(modifier)
                .fillMaxWidth()
                .heightIn(min = ButtonDefaults.Height)
                .then(if (transformation == null) Modifier.clip(shape) else Modifier)
                .drawBehind { with(painter) { draw(size) } }
                .graphicsLayer {
                    this.shape = shape
                    clip = true
                    transformation?.let { with(it) { applyContentTransformation() } }
                }
                .semantics(mergeDescendants = true) {}
                .padding(ButtonDefaults.ContentPadding),
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}
