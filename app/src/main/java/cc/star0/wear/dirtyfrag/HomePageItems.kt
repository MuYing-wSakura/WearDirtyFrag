package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.lazy.TransformationSpec

@Composable
internal fun HomeDeviceRow(
    label: String,
    value: String,
    transformation: SurfaceTransformation?,
    modifier: Modifier,
    icon: ImageVector = Icons.Rounded.Watch,
    multilineValue: Boolean = false,
) {
    val contentPadding = CardDefaults.ContentPadding
    val minContentHeight = (
        CardDefaults.Height -
            contentPadding.calculateTopPadding() -
            contentPadding.calculateBottomPadding()
        ).coerceAtLeast(0.dp)
    Card(
        modifier = modifier.fillMaxWidth(),
        transformation = transformation,
        contentPadding = contentPadding,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minContentHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(WearLayout.compactSpacing),
            ) {
                WearMarqueeText(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
                if (multilineValue) {
                    Text(
                        text = value,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        softWrap = true,
                        overflow = TextOverflow.Clip,
                    )
                } else {
                    WearMarqueeText(
                        text = value,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.HomeSectionHeader(
    title: String,
    spec: TransformationSpec,
) {
    ListSubHeader(
        modifier = listItem(spec).minimumVerticalContentPadding(
            ListHeaderDefaults.minimumTopListContentPadding,
            ListHeaderDefaults.minimumBottomListContentPadding,
        ),
        transformation = SurfaceTransformation(spec),
    ) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
