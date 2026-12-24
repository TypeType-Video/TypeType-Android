package dev.typetype.android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.theme.Space

/** What used to be four buttons at the top of every tab, one thumb away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileMenuSheet(
    avatarUrl: String?,
    avatarFallbackLetter: String?,
    signedIn: Boolean,
    unreadNotificationsCount: Int,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRemote: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun go(action: () -> Unit): () -> Unit = {
        onDismiss()
        action()
    }
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = Space.lg)) {
            MenuRow(stringResource(R.string.settings_profile_title), go(onOpenProfile)) {
                ProfileAvatar(
                    imageUrl = avatarUrl,
                    fallbackLetter = avatarFallbackLetter,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape),
                )
            }
            if (signedIn) {
                MenuRow(
                    label = stringResource(R.string.notifications_title),
                    onClick = go(onOpenNotifications),
                    trailing = {
                        if (unreadNotificationsCount > 0) {
                            Badge { Text(if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()) }
                        }
                    },
                ) { MenuIcon(Icons.Outlined.Notifications) }
                MenuRow(stringResource(R.string.remote_title), go(onOpenRemote)) { MenuIcon(Icons.Outlined.Tv) }
            }
            MenuRow(stringResource(R.string.settings_title), go(onOpenSettings)) { MenuIcon(Icons.Outlined.Settings) }
        }
    }
}

@Composable
private fun MenuIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Space.sm).size(24.dp))
}

@Composable
private fun MenuRow(
    label: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = Space.edge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(horizontal = Space.lg),
        )
        trailing()
    }
}
