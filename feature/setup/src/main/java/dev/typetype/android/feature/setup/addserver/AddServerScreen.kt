package dev.typetype.android.feature.setup.addserver

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.RequestIdRow
import dev.typetype.android.core.ui.components.SwitchRow
import dev.typetype.android.core.ui.components.TypeTypePrimaryButton
import dev.typetype.android.core.ui.components.TypeTypeTextField
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.setup.ServerAddress

/**
 * The one page between a new install and the app: the address of the instance, checked while it is typed, then the way
 * in. Also the page that adds another instance later, where it gains a way back and opens the keyboard at once.
 */
@Composable
fun AddServerScreen(
    state: AddServerState,
    onAction: (AddServerAction) -> Unit,
    onConnect: () -> Unit,
    onOpenAppSettings: () -> Unit,
    firstOpening: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    if (!firstOpening) LaunchedEffect(Unit) { focusRequester.requestFocus() }
    FoundTick(state.found)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).imePadding(),
        ) {
            // Hung from the top, not centred: what appears under the field must not move the title above it.
            val top = maxHeight * 0.16f
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = Space.xl)
                    .widthIn(max = 480.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(top = top, bottom = Space.xl),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_typetype_brand),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(Space.xl))
                Text(
                    text = stringResource(
                        if (firstOpening) R.string.setup_welcome_title else R.string.setup_add_server_title,
                    ),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(Space.sm))
                Text(
                    text = stringResource(R.string.setup_instance_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Space.xl))
                TypeTypeTextField(
                    value = state.url,
                    onValueChange = { onAction(AddServerAction.OnUrlChange(it)) },
                    placeholder = stringResource(R.string.setup_server_placeholder),
                    enabled = !state.isConnecting,
                    isError = state.errorMessage != null || state.localNetworkPermissionDenied,
                    supportingText = if (state.localNetworkPermissionDenied) {
                        stringResource(R.string.setup_local_network_permission_denied)
                    } else {
                        state.errorMessage
                    },
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { onConnect() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
                state.errorRequestId?.let { RequestIdRow(requestId = it) }
                if (state.localNetworkPermissionPermanentlyDenied) {
                    TextButton(onClick = onOpenAppSettings) {
                        Text(stringResource(R.string.setup_open_app_settings))
                    }
                }
                if (ServerAddress.usesCleartextHttp(state.url)) {
                    Spacer(Modifier.height(Space.sm))
                    Text(
                        text = stringResource(R.string.setup_cleartext_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    SwitchRow(
                        title = stringResource(R.string.setup_allow_cleartext_title),
                        subtitle = stringResource(R.string.setup_allow_cleartext_subtitle),
                        checked = state.allowCleartextHttp,
                        onCheckedChange = { onAction(AddServerAction.OnAllowCleartextHttpChange(it)) },
                        enabled = !state.isConnecting,
                    )
                }
                InstanceStatus(state)
                Spacer(Modifier.height(Space.xl))
                TypeTypePrimaryButton(
                    text = stringResource(R.string.setup_continue),
                    onClick = onConnect,
                    enabled = state.url.isNotBlank(),
                    isLoading = state.isConnecting,
                )
                if (state.found?.guestAllowed == true) {
                    TextButton(
                        onClick = { onAction(AddServerAction.OnContinueAsGuestClick) },
                        enabled = !state.isConnecting,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Space.xs),
                    ) {
                        Text(stringResource(R.string.login_continue_guest))
                    }
                }
            }
            if (!firstOpening) {
                IconButton(
                    onClick = { onAction(AddServerAction.OnBackClick) },
                    modifier = Modifier.align(Alignment.TopStart).padding(Space.sm),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoundTick(found: FoundInstance?) {
    val haptics = LocalHapticFeedback.current
    var ticked by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(found) {
        if (found != null && ticked != found.name) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        ticked = found?.name
    }
}
