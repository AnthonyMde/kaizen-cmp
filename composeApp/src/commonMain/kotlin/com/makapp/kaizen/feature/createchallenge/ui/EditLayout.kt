package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_discard_button
import kaizen.composeapp.generated.resources.feature_createchallenge_discard_subtitle
import kaizen.composeapp.generated.resources.feature_createchallenge_discard_title
import kaizen.composeapp.generated.resources.feature_createchallenge_save_button
import org.jetbrains.compose.resources.stringResource

internal enum class EditFormStatus { Loading, Editable, Ended, Deleted }

internal enum class LeaveStep { Editing, ConfirmationAsked, Leaving }

@Immutable
internal sealed interface EditNotice {
    data object Offline : EditNotice
    data class Failed(val message: UiText) : EditNotice
}

/** @param isFormFilled the fields hold the texts of the challenge, not only their empty start. */
internal fun getEditFormStatus(
    challenge: Observed<Challenge>,
    isFormFilled: Boolean,
): EditFormStatus = when {
    // `challenge.value` is still the last one known, but there is nothing left to save the form to.
    challenge.error == ChallengeError.NotFound -> EditFormStatus.Deleted
    !isFormFilled -> EditFormStatus.Loading
    challenge.value?.status.hasEnded() -> EditFormStatus.Ended
    // Also before the challenge is back after a process death: what was typed shows at once.
    else -> EditFormStatus.Editable
}

// Compared as they would be stored, trimmed. Once nothing can be saved, leaving loses nothing.
internal fun hasUnsavedInfos(
    status: EditFormStatus,
    name: CharSequence,
    initialName: String,
    pickedLives: Int,
    initialLives: Int,
): Boolean {
    if (status != EditFormStatus.Editable) return false

    val isNameChanged = name.trim() != initialName.trim()
    val isLivesChanged = pickedLives != initialLives

    return isNameChanged || isLivesChanged
}

internal fun hasUnsavedText(
    status: EditFormStatus,
    text: CharSequence,
    initialText: String,
): Boolean = status == EditFormStatus.Editable && text.trim() != initialText.trim()

internal fun shouldHandleBack(
    isSubmitting: Boolean,
    leaveStep: LeaveStep,
    hasChanges: Boolean,
): Boolean = when {
    // A failure would be lost with the screen.
    isSubmitting -> true
    // A back during the exit transition would be caught by the leaving screen.
    leaveStep == LeaveStep.Leaving -> false
    else -> hasChanges
}

internal fun getEditNotice(challenge: Observed<Challenge>): EditNotice? = when {
    challenge.error == CommonError.NetworkUnreachable -> EditNotice.Offline
    challenge.error != null -> EditNotice.Failed(challenge.error.toEditErrorText())
    challenge.value?.status.hasEnded() ->
        EditNotice.Failed(ChallengeError.WrongStatus.toEditErrorText())
    else -> null
}

private fun ChallengeStatus?.hasEnded(): Boolean = when (this) {
    null, is ChallengeStatus.Ongoing, ChallengeStatus.Paused -> false
    ChallengeStatus.Failed, ChallengeStatus.Completed, ChallengeStatus.GivenUp -> true
}

@Composable
internal fun DiscardEditDialog(
    onConfirmClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_createchallenge_discard_title),
        subtitle = stringResource(Res.string.feature_createchallenge_discard_subtitle),
        confirmLabel = stringResource(Res.string.feature_createchallenge_discard_button),
        onConfirmClick = onConfirmClick,
        onDismiss = onDismiss,
    )
}

/** One step of the creation, on a challenge that exists: [form] shows once it is loaded. */
@Composable
internal fun EditLayout(
    title: String,
    status: EditFormStatus,
    notice: EditNotice?,
    isSubmitting: Boolean,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    form: @Composable ColumnScope.() -> Unit,
) {
    StepLayout(
        title = title,
        buttonLabel = stringResource(Res.string.feature_createchallenge_save_button),
        onButtonClick = onSaveClick,
        onBackClick = onBackClick,
        modifier = modifier,
        isButtonEnabled = status == EditFormStatus.Editable,
        isSubmitting = isSubmitting,
        scrollState = scrollState,
        banner = {
            when (notice) {
                EditNotice.Offline -> OfflineBanner()
                is EditNotice.Failed -> FormErrorText(
                    message = notice.message.asString(),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                null -> Unit
            }
        },
    ) {
        when (status) {
            EditFormStatus.Loading -> CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(32.dp),
            )
            EditFormStatus.Editable, EditFormStatus.Ended -> form()
            // Nothing to show nor to do any more: the notice says why.
            EditFormStatus.Deleted -> Unit
        }
    }
}

@Preview
@Composable
private fun EditLayoutLoadingPreview() {
    PreviewTheme {
        EditLayout(
            title = "Commitment",
            status = EditFormStatus.Loading,
            notice = null,
            isSubmitting = false,
            onSaveClick = {},
            onBackClick = {},
            form = {},
        )
    }
}

@Preview
@Composable
private fun EditLayoutDeletedPreview() {
    PreviewTheme {
        EditLayout(
            title = "Commitment",
            status = EditFormStatus.Deleted,
            notice = EditNotice.Failed(UiText.Raw("This kaizen no longer exists.")),
            isSubmitting = false,
            onSaveClick = {},
            onBackClick = {},
            form = {},
        )
    }
}
