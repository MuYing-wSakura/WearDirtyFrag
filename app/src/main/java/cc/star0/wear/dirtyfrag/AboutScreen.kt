package cc.star0.wear.dirtyfrag

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ConfirmationDialog
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ProjectUrl = "https://github.com/Star-ZER0/WearDirtyFrag"
private const val AuthorUrl = "https://star0.cc"
private const val ContributorUrl = "https://github.com/Hanhanawa"

@Composable
fun AboutScreen(
    onOpenUrl: (String) -> Boolean,
    onShowQrCode: (String) -> Unit,
    onShowTipCode: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLinkError by rememberSaveable { mutableStateOf(false) }
    val listState = rememberTransformingLazyColumnState()
    val showQrCodeLabel = stringResource(R.string.show_qr_code)
    val context = LocalContext.current
    val avatarSizePx = with(LocalDensity.current) { ButtonDefaults.IconSize.roundToPx().coerceAtLeast(1) }
    val authorAvatar by rememberAsyncAvatarBitmap(context, R.drawable.star_zer0, avatarSizePx)
    val contributorAvatar by rememberAsyncAvatarBitmap(context, R.drawable.hanhanawa, avatarSizePx)

    WearScreenList(
        title = stringResource(R.string.about),
        modifier = modifier,
        onBack = onBack,
        listState = listState,
    ) { spec ->
        item(key = "app_icon", contentType = "app-icon") {
            Box(listTextItem(spec), contentAlignment = Alignment.Center) {
                Box(Modifier.size(80.dp).clip(CircleShape)) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_background),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                    )
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        }
        item(key = "app_identity", contentType = "app-identity") {
            Column(
                modifier = listTextItem(spec).padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WearLayout.compactSpacing),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.about_app_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item(key = "github", contentType = "action-button") {
            FilledTonalButton(
                onClick = { showLinkError = !onOpenUrl(ProjectUrl) },
                onLongClick = { onShowQrCode(ProjectUrl) },
                onLongClickLabel = showQrCodeLabel,
                label = {
                    Text(
                        text = stringResource(R.string.github_project),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.github_project_subtitle),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = { Icon(Icons.Rounded.Code, null, Modifier.size(ButtonDefaults.IconSize)) },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            )
        }
        item(key = "wechat_tip", contentType = "action-button") {
            FilledTonalButton(
                onClick = onShowTipCode,
                label = {
                    Text(
                        text = stringResource(R.string.wechat_tip),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.wechat_tip_subtitle),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = { Icon(Icons.Rounded.Favorite, null, Modifier.size(ButtonDefaults.IconSize)) },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            )
        }
        item(key = "author_header", contentType = "section-header") {
            HomeSectionHeader(
                title = stringResource(R.string.author),
                spec = spec,
            )
        }
        item(key = "author_chip", contentType = "avatar-button") {
            FilledTonalButton(
                onClick = { showLinkError = !onOpenUrl(AuthorUrl) },
                onLongClick = { onShowQrCode(AuthorUrl) },
                onLongClickLabel = showQrCodeLabel,
                label = {
                    Text(
                        text = stringResource(R.string.author_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.author_homepage_subtitle),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = {
                    AvatarIcon(
                        bitmap = authorAvatar,
                        contentDescription = stringResource(R.string.author_avatar_description),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            )
        }
        item(key = "contributors_header", contentType = "section-header") {
            HomeSectionHeader(
                title = stringResource(R.string.contributors),
                spec = spec,
            )
        }
        item(key = "contributor_hanhanawa", contentType = "avatar-button") {
            FilledTonalButton(
                onClick = { showLinkError = !onOpenUrl(ContributorUrl) },
                onLongClick = { onShowQrCode(ContributorUrl) },
                onLongClickLabel = showQrCodeLabel,
                label = {
                    Text(
                        text = stringResource(R.string.contributor_hanhanawa_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                secondaryLabel = {
                    Text(
                        text = stringResource(R.string.contributor_hanhanawa_username),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = {
                    AvatarIcon(
                        bitmap = contributorAvatar,
                        contentDescription = stringResource(R.string.contributor_avatar_description),
                    )
                },
                modifier = buttonListItem(spec),
                transformation = SurfaceTransformation(spec),
            )
        }
        item(key = "link_hint", contentType = "hint-text") {
            Text(
                text = stringResource(R.string.about_link_hint),
                modifier = listTextItem(spec).padding(horizontal = WearLayout.sectionPadding),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    ConfirmationDialog(
        visible = showLinkError,
        onDismissRequest = { showLinkError = false },
        colors = ConfirmationDialogDefaults.failureColors(),
        text = { Text(stringResource(R.string.link_open_error_message)) },
    ) {
        ConfirmationDialogDefaults.GenericFailureIcon(
            modifier = Modifier.size(ConfirmationDialogDefaults.SmallIconSize),
        )
    }
}

@Composable
private fun rememberAsyncAvatarBitmap(
    context: Context,
    @DrawableRes resId: Int,
    targetSizePx: Int,
) = produceState<ImageBitmap?>(initialValue = null, context, resId, targetSizePx) {
    value = withContext(Dispatchers.IO) {
        val resources = context.resources
        try {
            val source = ImageDecoder.createSource(resources, resId)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSize(targetSizePx, targetSizePx)
            }.asImageBitmap()
        } catch (_: Throwable) {
            BitmapFactory.decodeResource(resources, resId)?.asImageBitmap()
        }
    }
}

@Composable
private fun AvatarIcon(
    bitmap: ImageBitmap?,
    contentDescription: String,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(ButtonDefaults.IconSize).clip(CircleShape),
        )
    } else {
        Spacer(modifier = Modifier.size(ButtonDefaults.IconSize))
    }
}
