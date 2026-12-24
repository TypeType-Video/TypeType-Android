package dev.typetype.android.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.theme.Space

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenImport: () -> Unit = {},
    importsAvailable: Boolean = false,
    onOpenRssFeeds: () -> Unit = {},
    rssAvailable: Boolean = false,
    onOpenAccounts: () -> Unit = {},
    onOpenLinkedAccounts: () -> Unit = {},
    onOpenAppearance: () -> Unit,
    onOpenContent: () -> Unit = {},
    onOpenRecommendations: () -> Unit = {},
    recommendationsAvailable: Boolean = false,
    onOpenPlayer: () -> Unit = {},
    onOpenPushNotifications: () -> Unit = {},
    onOpenStorage: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenBlocked: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit,
    selectedTitleRes: Int? = null,
) {
    val account = buildList {
        add(SettingsEntry(R.string.accounts_title, R.string.accounts_subtitle, Icons.Outlined.ManageAccounts, onOpenAccounts))
        add(SettingsEntry(R.string.settings_profile_title, R.string.settings_profile_subtitle, Icons.Outlined.Person, onOpenProfile))
        if (importsAvailable) {
            add(SettingsEntry(R.string.linked_accounts_title, R.string.linked_accounts_subtitle, Icons.Outlined.Link, onOpenLinkedAccounts))
            add(SettingsEntry(R.string.settings_import_title, R.string.settings_import_subtitle, Icons.Outlined.UploadFile, onOpenImport))
        }
        if (rssAvailable) {
            add(SettingsEntry(R.string.rss_settings_title, R.string.rss_settings_subtitle, Icons.Outlined.RssFeed, onOpenRssFeeds))
        }
    }
    val watching = buildList {
        add(SettingsEntry(R.string.settings_appearance_title, R.string.settings_appearance_subtitle, Icons.Outlined.Palette, onOpenAppearance))
        add(SettingsEntry(R.string.settings_player_title, R.string.settings_player_subtitle, Icons.Outlined.PlayCircle, onOpenPlayer))
        add(SettingsEntry(R.string.settings_content_title, R.string.settings_content_subtitle, Icons.Outlined.Tune, onOpenContent))
        if (recommendationsAvailable) {
            add(SettingsEntry(R.string.algo_title, R.string.algo_entry_subtitle, Icons.Outlined.AutoAwesome, onOpenRecommendations))
        }
        add(SettingsEntry(R.string.settings_blocked_title, R.string.settings_blocked_subtitle, Icons.Outlined.Block, onOpenBlocked))
    }
    val device = listOf(
        SettingsEntry(R.string.settings_push_title, R.string.settings_push_subtitle, Icons.Outlined.Notifications, onOpenPushNotifications),
        SettingsEntry(R.string.settings_storage_title, R.string.settings_storage_subtitle, Icons.Outlined.Download, onOpenStorage),
        SettingsEntry(R.string.settings_privacy_title, R.string.settings_privacy_subtitle, Icons.Outlined.Lock, onOpenPrivacy),
    )
    val app = listOf(
        SettingsEntry(R.string.updates_title, R.string.updates_entry_subtitle, Icons.Outlined.SystemUpdate, onOpenUpdates),
        SettingsEntry(R.string.diagnostics_title, R.string.diagnostics_subtitle, Icons.Outlined.BugReport, onOpenDiagnostics),
        SettingsEntry(R.string.settings_about_title, R.string.settings_about_subtitle, Icons.Outlined.Info, onOpenAbout),
    )
    val groups = listOf(
        SettingsGroup(R.string.settings_group_account, account),
        SettingsGroup(R.string.settings_group_watching, watching),
        SettingsGroup(R.string.settings_group_device, device),
        SettingsGroup(R.string.settings_group_app, app),
    )
    var query by rememberSaveable { mutableStateOf("") }
    val hits = rememberSettingsHits(query, groups)
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(onNavigateBack = onNavigateBack)
            SettingsSearchField(query = query, onQuery = { query = it })
            LazyColumn(contentPadding = PaddingValues(bottom = Space.xl), modifier = Modifier.weight(1f)) {
                if (query.isBlank()) {
                    groups.forEach { group ->
                        item(key = group.titleRes, contentType = "group") { GroupTitle(stringResource(group.titleRes)) }
                        items(group.entries, key = { it.titleRes }, contentType = { "entry" }) { entry ->
                            SettingsCategoryRow(entry = entry, selected = selectedTitleRes?.let { it == entry.titleRes })
                        }
                    }
                    item(key = "sign-out", contentType = "sign-out") { SignOutRow(onClick = onSignOut) }
                } else if (hits.isEmpty()) {
                    item(key = "nothing") {
                        EmptyState(
                            title = stringResource(R.string.settings_search_empty, query.trim()),
                            modifier = Modifier.fillParentMaxHeight(0.6f),
                        )
                    }
                } else {
                    items(hits, contentType = { "hit" }) { hit -> SettingsHitRow(hit) }
                }
            }
        }
    }
}

@Composable
private fun rememberSettingsHits(query: String, groups: List<SettingsGroup>): List<SettingsHit> {
    if (query.isBlank()) return emptyList()
    val resources = LocalContext.current.resources
    val pages = groups.flatMap { it.entries }.map { entry ->
        SearchablePage(
            title = resources.getString(entry.titleRes),
            words = resources.getString(entry.subtitleRes),
            settings = settingsInsidePages[entry.titleRes].orEmpty().map(resources::getString),
            open = entry.onClick,
        )
    }
    return searchSettings(query, pages)
}

@Composable
private fun SettingsTopBar(onNavigateBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.sm, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.settings_back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = Space.xs),
        )
    }
}
