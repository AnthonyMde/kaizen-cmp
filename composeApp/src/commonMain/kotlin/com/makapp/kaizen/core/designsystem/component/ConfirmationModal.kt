package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.makapp.kaizen.core.designsystem.fullScreenDialogProperties
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_confirmation_modal_cancel_button
import org.jetbrains.compose.resources.stringResource

enum class ConfirmationModalType { Warning, Danger }

@Composable
fun ConfirmationModal(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onConfirmClick: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false,
    error: String? = null,
    type: ConfirmationModalType = ConfirmationModalType.Warning,
    content: (@Composable () -> Unit)? = null,
) {
    val dismiss by rememberUpdatedState { if (!isLoading) onDismiss() }

    Dialog(
        onDismissRequest = { dismiss() },
        properties = fullScreenDialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // The dialog covers the screen: a tap beside the card is not outside the dialog.
                .pointerInput(Unit) { detectTapGestures { dismiss() } }
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            // No `maxLines` on these texts, a cut one would hide what the user confirms: they scroll.
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    // Without it, a tap on the card itself would reach the one behind and dismiss.
                    .pointerInput(Unit) { detectTapGestures {} }
                    // A raw `Dialog` has no pane title: a screen reader would not announce it.
                    .semantics { paneTitle = title }
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    color = when (type) {
                        ConfirmationModalType.Warning -> MaterialTheme.colorScheme.primary
                        ConfirmationModalType.Danger -> MaterialTheme.colorScheme.error
                    },
                    fontWeight = when (type) {
                        ConfirmationModalType.Warning -> null
                        ConfirmationModalType.Danger -> FontWeight.SemiBold
                    },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(16.dp))
                if (content != null) {
                    content()
                    Spacer(Modifier.height(16.dp))
                }
                LoadingButton(
                    label = confirmLabel,
                    onClick = onConfirmClick,
                    isLoading = isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = when (type) {
                        ConfirmationModalType.Warning -> ButtonDefaults.buttonColors()
                        ConfirmationModalType.Danger -> ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        )
                    },
                )
                if (error != null) {
                    FormErrorText(message = error, textAlign = TextAlign.Center)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                ) {
                    Text(
                        text = stringResource(
                            Res.string.core_designsystem_confirmation_modal_cancel_button,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ConfirmationModalPreview() {
    PreviewTheme {
        ConfirmationModal(
            title = "Log out",
            subtitle = "Are you sure you want to log out?",
            confirmLabel = "Log out",
            onConfirmClick = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
private fun ConfirmationModalDangerPreview() {
    PreviewTheme {
        ConfirmationModal(
            title = "Delete this kaizen",
            subtitle = "This kaizen will be permanently deleted and cannot be resumed.",
            confirmLabel = "Delete permanently",
            onConfirmClick = {},
            onDismiss = {},
            error = "Oops, a technical issue occurred.",
            type = ConfirmationModalType.Danger,
        )
    }
}
