package com.makapp.kaizen.feature.auth.ui.createprofile

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.clearFocusOnTap
import com.makapp.kaizen.core.designsystem.component.AvatarGrid
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_create_profile_button
import kaizen.composeapp.generated.resources.feature_auth_create_profile_display_name_label
import kaizen.composeapp.generated.resources.feature_auth_create_profile_display_name_support
import kaizen.composeapp.generated.resources.feature_auth_create_profile_sign_out_button
import kaizen.composeapp.generated.resources.feature_auth_create_profile_title
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_label
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_support
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CreateProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: CreateProfileViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is CreateProfileEvent.ShowError ->
                messageHostState.show(event.message, MessageType.Error)
            CreateProfileEvent.FormRefused -> scope.launch { scrollState.animateScrollTo(0) }
        }
    }

    CreateProfileContent(
        state = state,
        usernameField = viewModel.usernameField,
        displayNameField = viewModel.displayNameField,
        onAction = viewModel::onAction,
        modifier = modifier,
        scrollState = scrollState,
    )
}

@Composable
internal fun CreateProfileContent(
    state: CreateProfileUiState,
    usernameField: TextFieldState,
    displayNameField: TextFieldState,
    onAction: (CreateProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clearFocusOnTap()
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                // The bottom leaves room for the button over the content.
                .padding(start = 24.dp, end = 24.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TextButton(
                onClick = { onAction(CreateProfileAction.SignOutClicked) },
                modifier = Modifier.align(Alignment.End),
                enabled = !state.isSubmitting,
            ) {
                Text(
                    text = stringResource(Res.string.feature_auth_create_profile_sign_out_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SelectedAvatar(avatarIndex = state.avatarIndex)
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.feature_auth_create_profile_title),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(16.dp))
            ProfileTextField(
                state = usernameField,
                label = stringResource(Res.string.feature_auth_create_profile_username_label),
                support = stringResource(Res.string.feature_auth_create_profile_username_support),
                error = state.usernameError,
                isEnabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
                inputTransformation = LowercaseTransformation,
            )
            Spacer(Modifier.height(16.dp))
            ProfileTextField(
                state = displayNameField,
                label = stringResource(Res.string.feature_auth_create_profile_display_name_label),
                support = stringResource(
                    Res.string.feature_auth_create_profile_display_name_support,
                ),
                error = state.displayNameError,
                isEnabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
            Spacer(Modifier.height(32.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(2.dp))
            AvatarGrid(
                selectedIndex = state.avatarIndex,
                onAvatarClick = { onAction(CreateProfileAction.AvatarClicked(it)) },
                isEnabled = !state.isSubmitting,
            )
        }
        SubmitButton(
            isSubmitting = state.isSubmitting,
            onAction = onAction,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

// The backend stores usernames in lowercase only: the user sees the final one while typing.
private val LowercaseTransformation = InputTransformation {
    for (index in 0 until length) {
        val lowercase = charAt(index).lowercaseChar()

        // One character at a time: replacing the whole text would send the cursor to the end.
        if (charAt(index) != lowercase) replace(index, index + 1, lowercase.toString())
    }
}

@Composable
private fun SelectedAvatar(avatarIndex: Int) {
    val avatar = avatars[avatarIndex]

    Image(
        painter = painterResource(avatar.image),
        contentDescription = stringResource(avatar.description),
        modifier = Modifier
            .size(90.dp)
            .clip(CircleShape),
    )
}

@Composable
private fun ProfileTextField(
    state: TextFieldState,
    label: String,
    support: String,
    error: UiText?,
    isEnabled: Boolean,
    keyboardOptions: KeyboardOptions,
    inputTransformation: InputTransformation? = null,
) {
    TextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = if (error != null) {
            { Icon(imageVector = Icons.Default.Warning, contentDescription = null) }
        } else {
            null
        },
        // No `maxLines`: a cut error would hide what to fix.
        supportingText = { Text(text = error?.asString() ?: support) },
        isError = error != null,
        inputTransformation = inputTransformation,
        keyboardOptions = keyboardOptions,
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = RoundedCornerShape(8.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun SubmitButton(
    isSubmitting: Boolean,
    onAction: (CreateProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.2f),
                    ),
                ),
            )
            .padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 24.dp),
    ) {
        LoadingButton(
            label = stringResource(Res.string.feature_auth_create_profile_button),
            onClick = {
                keyboard?.hide()
                onAction(CreateProfileAction.SubmitClicked)
            },
            isLoading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview
@Composable
private fun CreateProfileContentPreview() {
    PreviewTheme {
        CreateProfileContent(
            state = CreateProfileUiState(
                avatarIndex = 0,
                usernameError = null,
                displayNameError = null,
                isSubmitting = false,
            ),
            usernameField = TextFieldState(),
            displayNameField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun CreateProfileContentErrorPreview() {
    PreviewTheme {
        CreateProfileContent(
            state = CreateProfileUiState(
                avatarIndex = 3,
                usernameError = UiText.Raw("This username is already used."),
                displayNameError = null,
                isSubmitting = false,
            ),
            usernameField = TextFieldState("anna"),
            displayNameField = TextFieldState("Anna"),
            onAction = {},
        )
    }
}
