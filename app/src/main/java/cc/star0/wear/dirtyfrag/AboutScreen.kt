package cc.star0.wear.dirtyfrag

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text

private const val ProjectUrl = "https://github.com/Star-ZER0/WearDirtyFrag"
private const val AuthorUrl = "https://star0.cc"

@Composable
fun AboutScreen(
    onOpenUrl: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WearScreenList(stringResource(R.string.about), modifier, onBack = onBack) { spec ->
        item(key = "app_icon") {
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
        item(key = "app_identity") {
            Column(
                modifier = listTextItem(spec),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(WearLayout.compactSpacing),
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.W700,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.about_app_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item(key = "identity_gap") { Box(Modifier) }
        item(key = "github") {
            Button(
                onClick = { onOpenUrl(ProjectUrl) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text(stringResource(R.string.github_project), maxLines = 1) },
                secondaryLabel = { Text(stringResource(R.string.github_project_subtitle), maxLines = 2) },
                icon = { Icon(Icons.Rounded.Code, null, Modifier.size(ButtonDefaults.IconSize)) },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            )
        }
        item(key = "author_gap") { Box(Modifier) }
        item(key = "author_chip") {
            Button(
                onClick = { onOpenUrl(AuthorUrl) },
                colors = ButtonDefaults.filledTonalButtonColors(),
                label = { Text(stringResource(R.string.author_name), maxLines = 1) },
                secondaryLabel = { Text(stringResource(R.string.author_homepage_subtitle), maxLines = 2) },
                icon = {
                    Image(
                        painter = painterResource(R.drawable.star_zer0),
                        contentDescription = stringResource(R.string.author_avatar_description),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(ButtonDefaults.IconSize).clip(CircleShape),
                    )
                },
                modifier = listItem(spec, minListPadding = true),
                transformation = SurfaceTransformation(spec),
            )
        }
    }
}
