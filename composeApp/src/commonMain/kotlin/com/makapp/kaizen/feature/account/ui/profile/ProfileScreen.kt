package com.makapp.kaizen.feature.account.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.clearFocusOnTap
import com.makapp.kaizen.core.designsystem.component.AvatarGrid
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.ProfileTextField
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_account_profile_discard_dialog_button
import kaizen.composeapp.generated.resources.feature_account_profile_discard_dialog_subtitle
import kaizen.composeapp.generated.resources.feature_account_profile_discard_dialog_title
import kaizen.composeapp.generated.resources.feature_account_profile_display_name_label
import kaizen.composeapp.generated.resources.feature_account_profile_display_name_support
import kaizen.composeapp.generated.resources.feature_account_profile_save_button
import kaizen.composeapp.generated.resources.feature_account_profile_title
import kaizen.composeapp.generated.resources.feature_account_profile_username_fixed
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is ProfileEvent.ShowSuccess ->
                messageHostState.show(event.message, MessageType.Success)
            is ProfileEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
            ProfileEvent.FormRefused -> scope.launch { scrollState.animateScrollTo(0) }
            ProfileEvent.Closed -> onBack()
        }
    }

    // The system back and the iOS swipe ask as the arrow does. Only with changes to lose: enabled,
    // it takes over the predictive back animation. Off once leaving is confirmed, or a back during
    // the exit transition would be caught by the leaving screen.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.shouldConfirmLeaving,
        onBackCompleted = { viewModel.onAction(ProfileAction.BackClicked) },
    )

    ProfileContent(
        state = state,
        displayNameField = viewModel.displayNameField,
        onAction = viewModel::onAction,
        modifier = modifier,
        scrollState = scrollState,
    )
}

@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    displayNameField: TextFieldState,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    if (state.isDiscardDialogShown) DiscardChangesDialog(onAction = onAction)
    Scaffold(
        modifier = modifier,
        topBar = {
            BackTopBar(
                title = stringResource(Res.string.feature_account_profile_title),
                onBackClick = { onAction(ProfileAction.BackClicked) },
            )
        },
        // The keyboard included: the button stays above it.
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clearFocusOnTap(),
        ) {
            if (state.isOffline) OfflineBanner()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Identity(identity = state.identity)
                if (state.loadError != null) {
                    FormErrorText(
                        message = state.loadError.asString(),
                        modifier = Modifier.padding(top = 8.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(24.dp))
                ProfileTextField(
                    state = displayNameField,
                    label = stringResource(Res.string.feature_account_profile_display_name_label),
                    support = stringResource(
                        Res.string.feature_account_profile_display_name_support,
                    ),
                    error = state.displayNameError,
                    isEnabled = state.isFormEnabled,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                )
                if (state.identity != null) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    AvatarGrid(
                        selectedIndex = state.identity.selectedAvatarIndex,
                        onAvatarClick = { onAction(ProfileAction.AvatarClicked(it)) },
                        isEnabled = state.isFormEnabled,
                    )
                }
            }
            SaveButton(
                isEnabled = state.isSaveEnabled,
                isSaving = state.isSaving,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun Identity(
    identity: ProfileIdentity?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (identity == null) {
            Box(
                Modifier
                    .size(90.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            )
        } else {
            val avatar = avatars[identity.selectedAvatarIndex]

            Image(
                painter = painterResource(avatar.image),
                contentDescription = stringResource(avatar.description),
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = identity.username.asString(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
            )
            // No `maxLines`: a cut explanation would not say that the username stays.
            Text(
                text = stringResource(Res.string.feature_account_profile_username_fixed),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SaveButton(
    isEnabled: Boolean,
    isSaving: Boolean,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    LoadingButton(
        label = stringResource(Res.string.feature_account_profile_save_button),
        onClick = {
            keyboard?.hide()
            onAction(ProfileAction.SaveClicked)
        },
        isLoading = isSaving,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        isEnabled = isEnabled,
    )
}

@Composable
private fun DiscardChangesDialog(onAction: (ProfileAction) -> Unit) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_account_profile_discard_dialog_title),
        subtitle = stringResource(Res.string.feature_account_profile_discard_dialog_subtitle),
        confirmLabel = stringResource(Res.string.feature_account_profile_discard_dialog_button),
        onConfirmClick = { onAction(ProfileAction.DiscardConfirmed) },
        onDismiss = { onAction(ProfileAction.DiscardDismissed) },
    )
}

private val PreviewState = ProfileUiState(
    identity = ProfileIdentity(username = UiText.Raw("@anna"), selectedAvatarIndex = 0),
    isOffline = false,
    loadError = null,
    displayNameError = null,
    isFormEnabled = true,
    isSaveEnabled = true,
    shouldConfirmLeaving = true,
    isSaving = false,
    isDiscardDialogShown = false,
)

@Preview
@Composable
private fun ProfileContentPreview() {
    PreviewTheme {
        ProfileContent(
            state = PreviewState,
            displayNameField = TextFieldState("Anna Martin"),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun ProfileContentNoProfilePreview() {
    PreviewTheme {
        ProfileContent(
            state = PreviewState.copy(
                identity = null,
                loadError = UiText.Raw("Oops, a technical issue occurred."),
                isFormEnabled = false,
                isSaveEnabled = false,
                shouldConfirmLeaving = false,
            ),
            displayNameField = TextFieldState(),
            onAction = {},
        )
    }
}
