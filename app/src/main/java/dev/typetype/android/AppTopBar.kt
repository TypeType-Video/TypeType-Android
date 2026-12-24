package dev.typetype.android

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.typetype.android.core.ui.components.LocalTopBarExtras
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.theme.Space

/** The name of the page and two buttons: search, and the profile that gathers everything else. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTopBar(
    title: String,
    onOpenSearch: () -> Unit,
    onOpenProfileMenu: () -> Unit,
    unreadNotificationsCount: Int,
    avatarUrl: String?,
    avatarFallbackLetter: String?,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    brand: Boolean = false,
) {
    val titleStyle = MaterialTheme.typography.headlineMedium
    // Not in sp: with very large text the longest title must still be able to shrink until it fits whole.
    val smallest = with(LocalDensity.current) { 18.dp.toSp() }
    val extras = LocalTopBarExtras.current
    TopAppBar(
        modifier = modifier,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Home is where the app signs: its tab already says "Home", so the title gives way to the name.
                if (brand) {
                    Icon(
                        painter = painterResource(R.drawable.ic_typetype_brand),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.padding(start = Space.xs).size(30.dp),
                    )
                }
                Text(
                    text = if (brand) stringResource(R.string.app_name) else title,
                    style = titleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = titleStyle.fontSize),
                    modifier = Modifier.weight(1f, fill = false).padding(start = if (brand) Space.sm else Space.xs).semantics { heading() },
                )
                extras?.beside?.invoke()
            }
        },
        actions = {
            extras?.actions?.invoke(this)
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, stringResource(R.string.search_submit))
            }
            ProfileMenuButton(avatarUrl, avatarFallbackLetter, unreadNotificationsCount, onOpenProfileMenu)
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun ProfileMenuButton(
    avatarUrl: String?,
    fallbackLetter: String?,
    unreadNotificationsCount: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(end = Space.sm)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(R.string.profile_menu_open),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BadgedBox(
            badge = {
                if (unreadNotificationsCount > 0) {
                    Badge { Text(if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()) }
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                ProfileAvatar(
                    imageUrl = avatarUrl,
                    fallbackLetter = fallbackLetter,
                    contentDescription = stringResource(R.string.profile_menu_title),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
