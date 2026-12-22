package com.makapp.kaizen.feature.account.ui.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.ConfirmationModalType
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.FriendRequestsBadge
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.PasswordTextField
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_privacy_policy_url
import kaizen.composeapp.generated.resources.core_designsystem_terms_url
import kaizen.composeapp.generated.resources.feature_account_archives_row
import kaizen.composeapp.generated.resources.feature_account_contact_row
import kaizen.composeapp.generated.resources.feature_account_create_challenge_row
import kaizen.composeapp.generated.resources.feature_account_delete_button
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_button
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_password_label
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_password_placeholder
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_subtitle
import kaizen.composeapp.generated.resources.feature_account_delete_dialog_title
import kaizen.composeapp.generated.resources.feature_account_edit_profile_description
import kaizen.composeapp.generated.resources.feature_account_friends_row
import kaizen.composeapp.generated.resources.feature_account_privacy_policy_row
import kaizen.composeapp.generated.resources.feature_account_sign_out_description
import kaizen.composeapp.generated.resources.feature_account_sign_out_dialog_button
import kaizen.composeapp.generated.resources.feature_account_sign_out_dialog_subtitle
import kaizen.composeapp.generated.resources.feature_account_sign_out_dialog_title
import kaizen.composeapp.generated.resources.feature_account_terms_row
import kaizen.composeapp.generated.resources.feature_account_title
import kaizen.composeapp.generated.resources.ic_info_outlined
import kaizen.composeapp.generated.resources.ic_package_outlined
import kaizen.composeapp.generated.resources.ic_pen_outlined
import kaizen.composeapp.generated.resources.landscape_icon
import kaizen.composeapp.generated.resources.logout_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AccountScreen(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenArchives: () -> Unit,
    onCreateChallenge: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current
    val uriHandler = LocalUriHandler.current
    val termsUrl = stringResource(Res.string.core_designsystem_terms_url)
    val privacyPolicyUrl = stringResource(Res.string.core_designsystem_privacy_policy_url)
    val openLink = { url: String ->
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            // Android has no app to open it with.
            viewModel.onAction(AccountAction.OpenLinkFailed)
        }
    }

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is AccountEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
            AccountEvent.OpenEmail -> openEmail(uriHandler, CONTACT_EMAIL) {
                viewModel.onAction(AccountAction.OpenEmailFailed)
            }
        }
    }

    AccountContent(
        state = state,
        deletePasswordField = viewModel.deletePasswordField,
        onAction = { action ->
            when (action) {
                AccountAction.BackClicked -> onBack()
                AccountAction.ProfileClicked -> onOpenProfile()
                AccountAction.FriendsClicked -> onOpenFriends()
                AccountAction.ArchivesClicked -> onOpenArchives()
                AccountAction.CreateChallengeClicked -> onCreateChallenge()
                AccountAction.TermsClicked -> openLink(termsUrl)
                AccountAction.PrivacyPolicyClicked -> openLink(privacyPolicyUrl)
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun AccountContent(
    state: AccountUiState,
    deletePasswordField: TextFieldState,
    onAction: (AccountAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val dialog = state.dialog) {
        is AccountDialogState.SignOut -> SignOutDialog(state = dialog, onAction = onAction)
        is AccountDialogState.DeleteAccount -> DeleteAccountDialog(
            state = dialog,
            passwordField = deletePasswordField,
            onAction = onAction,
        )
        null -> Unit
    }
    Scaffold(
        modifier = modifier,
        topBar = { AccountTopBar(onAction = onAction) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isOffline) OfflineBanner()
            // The size before the scroll gives the column a minimum height: the spacer can push
            // the end of the screen to the bottom.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileHeader(profile = state.profile, onAction = onAction)
                if (state.profileError != null) {
                    FormErrorText(
                        message = state.profileError.asString(),
                        modifier = Modifier.padding(top = 8.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                HorizontalDivider(Modifier.padding(24.dp))
                AccountRows(
                    friendRequestCount = state.friendRequestCount,
                    mailAppMissingMessage = state.mailAppMissingMessage,
                    onAction = onAction,
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(24.dp))
                AccountFooter(appVersion = state.appVersion, onAction = onAction)
            }
        }
    }
}

@Composable
private fun AccountTopBar(onAction: (AccountAction) -> Unit) {
    BackTopBar(
        title = stringResource(Res.string.feature_account_title),
        onBackClick = { onAction(AccountAction.BackClicked) },
        actions = {
            IconButton(onClick = { onAction(AccountAction.SignOutClicked) }) {
                Icon(
                    painter = painterResource(Res.drawable.logout_icon),
                    contentDescription = stringResource(
                        Res.string.feature_account_sign_out_description,
                    ),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
        },
    )
}

@Composable
private fun ProfileHeader(
    profile: AccountProfile?,
    onAction: (AccountAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profile == null) {
        ProfileHeaderPlaceholder(modifier = modifier)
        return
    }
    val avatar = avatars[profile.avatarIndex]

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                onClickLabel = stringResource(
                    Res.string.feature_account_edit_profile_description,
                ),
                role = Role.Button,
                onClick = { onAction(AccountAction.ProfileClicked) },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(avatar.image),
            contentDescription = stringResource(avatar.description),
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = profile.name.asString(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = profile.username.asString(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Icon(
            painter = painterResource(Res.drawable.ic_pen_outlined),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun ProfileHeaderPlaceholder(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .background(color, CircleShape),
        )
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .width(160.dp)
                    .height(20.dp)
                    .background(color, RoundedCornerShape(4.dp)),
            )
            Box(
                Modifier
                    .width(96.dp)
                    .height(16.dp)
                    .background(color, RoundedCornerShape(4.dp)),
            )
        }
    }
}

@Composable
private fun AccountRows(
    friendRequestCount: Int?,
    mailAppMissingMessage: UiText?,
    onAction: (AccountAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AccountRow(
            title = stringResource(Res.string.feature_account_create_challenge_row),
            icon = painterResource(Res.drawable.landscape_icon),
            onClick = { onAction(AccountAction.CreateChallengeClicked) },
        )
        AccountRow(
            title = stringResource(Res.string.feature_account_friends_row),
            icon = rememberVectorPainter(Icons.Default.Face),
            onClick = { onAction(AccountAction.FriendsClicked) },
            friendRequestCount = friendRequestCount,
        )
        AccountRow(
            title = stringResource(Res.string.feature_account_archives_row),
            icon = painterResource(Res.drawable.ic_package_outlined),
            onClick = { onAction(AccountAction.ArchivesClicked) },
        )
        Spacer(Modifier.height(16.dp))
        AccountRow(
            title = stringResource(Res.string.feature_account_terms_row),
            icon = painterResource(Res.drawable.ic_info_outlined),
            onClick = { onAction(AccountAction.TermsClicked) },
        )
        AccountRow(
            title = stringResource(Res.string.feature_account_privacy_policy_row),
            icon = rememberVectorPainter(Icons.Default.Lock),
            onClick = { onAction(AccountAction.PrivacyPolicyClicked) },
        )
        AccountRow(
            title = stringResource(Res.string.feature_account_contact_row),
            icon = rememberVectorPainter(Icons.Default.Email),
            onClick = { onAction(AccountAction.ContactClicked) },
        )
        if (mailAppMissingMessage != null) {
            MailAppMissingMessage(text = mailAppMissingMessage.asString())
        }
    }
}

@Composable
private fun MailAppMissingMessage(text: String, modifier: Modifier = Modifier) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    // Below the row just tapped, the message can land out of sight.
    LaunchedEffect(Unit) {
        // Not placed before the next frame: there is nothing to scroll to yet.
        withFrameNanos {}
        bringIntoViewRequester.bringIntoView()
    }
    // Selectable: the address is to be copied elsewhere.
    SelectionContainer(modifier = modifier.bringIntoViewRequester(bringIntoViewRequester)) {
        // No `maxLines`: a cut address could not be written to.
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AccountRow(
    title: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    friendRequestCount: Int? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        if (friendRequestCount != null) FriendRequestsBadge(count = friendRequestCount)
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun AccountFooter(
    appVersion: UiText,
    onAction: (AccountAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextButton(onClick = { onAction(AccountAction.DeleteAccountClicked) }) {
            Text(
                text = stringResource(Res.string.feature_account_delete_button),
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = appVersion.asString(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SignOutDialog(
    state: AccountDialogState.SignOut,
    onAction: (AccountAction) -> Unit,
) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_account_sign_out_dialog_title),
        subtitle = stringResource(Res.string.feature_account_sign_out_dialog_subtitle),
        confirmLabel = stringResource(Res.string.feature_account_sign_out_dialog_button),
        onConfirmClick = { onAction(AccountAction.SignOutConfirmed) },
        onDismiss = { onAction(AccountAction.DialogDismissed) },
        isLoading = state.isSigningOut,
    )
}

@Composable
private fun DeleteAccountDialog(
    state: AccountDialogState.DeleteAccount,
    passwordField: TextFieldState,
    onAction: (AccountAction) -> Unit,
) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_account_delete_dialog_title),
        subtitle = stringResource(Res.string.feature_account_delete_dialog_subtitle),
        confirmLabel = stringResource(Res.string.feature_account_delete_dialog_button),
        onConfirmClick = { onAction(AccountAction.DeleteAccountConfirmed) },
        onDismiss = { onAction(AccountAction.DialogDismissed) },
        isLoading = state.isDeleting,
        error = state.error?.asString(),
        type = ConfirmationModalType.Danger,
    ) {
        // Read here: the dialog's window has its own keyboard controller.
        val keyboard = LocalSoftwareKeyboardController.current

        PasswordTextField(
            state = passwordField,
            label = stringResource(Res.string.feature_account_delete_dialog_password_label),
            placeholder = stringResource(
                Res.string.feature_account_delete_dialog_password_placeholder,
            ),
            error = state.passwordError?.asString(),
            onDone = {
                keyboard?.hide()
                onAction(AccountAction.DeleteAccountConfirmed)
            },
            isEnabled = !state.isDeleting,
        )
    }
}

private val PreviewState = AccountUiState(
    profile = AccountProfile(
        avatarIndex = 0,
        name = UiText.Raw("Anna Martin"),
        username = UiText.Raw("@anna"),
    ),
    isOffline = false,
    profileError = null,
    friendRequestCount = 2,
    mailAppMissingMessage = null,
    dialog = null,
    appVersion = UiText.Raw("v1.4.3 - 10(d)"),
)

@Preview
@Composable
private fun AccountContentPreview() {
    PreviewTheme {
        AccountContent(state = PreviewState, deletePasswordField = TextFieldState(), onAction = {})
    }
}

@Preview
@Composable
private fun AccountContentNoProfilePreview() {
    PreviewTheme {
        AccountContent(
            state = PreviewState.copy(
                profile = null,
                profileError = UiText.Raw("Oops, a technical issue occurred."),
                mailAppMissingMessage = UiText.Raw("Write to us at contact@makapp.io."),
            ),
            deletePasswordField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun DeleteAccountDialogPreview() {
    PreviewTheme {
        DeleteAccountDialog(
            state = AccountDialogState.DeleteAccount(
                passwordError = UiText.Raw("Wrong password."),
                error = null,
                isDeleting = false,
            ),
            passwordField = TextFieldState("kaizen"),
            onAction = {},
        )
    }
}
