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
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_save_button
import org.jetbrains.compose.resources.stringResource

internal enum class EditFormStatus { Loading, Ready, Unavailable }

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
    // `challenge` still holds its last value, but there is nothing left to save it to.
    challenge.error == ChallengeError.NotFound -> EditFormStatus.Unavailable
    challenge.value != null && isFormFilled -> EditFormStatus.Ready
    challenge.error != null -> EditFormStatus.Unavailable
    else -> EditFormStatus.Loading
}

internal fun KError.toEditNotice(): EditNotice = when (this) {
    CommonError.NetworkUnreachable -> EditNotice.Offline
    else -> EditNotice.Failed(toEditErrorText())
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
        isButtonEnabled = status == EditFormStatus.Ready,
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
            EditFormStatus.Ready -> form()
            EditFormStatus.Unavailable -> Unit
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
private fun EditLayoutUnavailablePreview() {
    PreviewTheme {
        EditLayout(
            title = "Commitment",
            status = EditFormStatus.Unavailable,
            notice = EditNotice.Failed(UiText.Raw("This kaizen no longer exists.")),
            isSubmitting = false,
            onSaveClick = {},
            onBackClick = {},
            form = {},
        )
    }
}
