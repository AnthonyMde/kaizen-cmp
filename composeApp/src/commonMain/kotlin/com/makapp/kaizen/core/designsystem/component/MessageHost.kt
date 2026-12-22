package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.loadString
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class MessageType { Success, Error }

/** The app's single [MessageHost], read by a screen's wrapper to show the message of an event. */
val LocalMessageHostState = staticCompositionLocalOf<MessageHostState> {
    error("No MessageHost above this composable")
}

@Stable
class MessageHostState(private val scope: CoroutineScope) {
    internal val snackbarHostState = SnackbarHostState()
    private var currentMessage: Job? = null

    fun show(message: UiText, type: MessageType) {
        // `SnackbarHostState` queues: without this, an old message delays the latest one.
        currentMessage?.cancel()
        currentMessage = scope.launch {
            snackbarHostState.showSnackbar(MessageVisuals(message.loadString(), type))
        }
    }
}

private class MessageVisuals(
    override val message: String,
    val type: MessageType,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

/** Mounted once, around the whole app: a message outlives the screen that showed it. */
@Composable
fun MessageHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val messageHostState = remember { MessageHostState(scope) }

    CompositionLocalProvider(LocalMessageHostState provides messageHostState) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
            SnackbarHost(
                hostState = messageHostState.snackbarHostState,
                modifier = Modifier
                    // At the bottom, it would cover a form's submit button: no retry until it leaves.
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
            ) { data ->
                val visuals = data.visuals as MessageVisuals

                // It covers the top bar: a tap or a swipe frees the back arrow at once.
                SwipeToDismissBox(
                    state = rememberSwipeToDismissBoxState(),
                    backgroundContent = {},
                    onDismiss = { data.dismiss() },
                ) {
                    MessageSnackbar(
                        message = visuals.message,
                        type = visuals.type,
                        // No ripple: it would draw a rectangle past the rounded corners.
                        modifier = Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = data::dismiss,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageSnackbar(
    message: String,
    type: MessageType,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        modifier = modifier,
        containerColor = when (type) {
            MessageType.Success -> MaterialTheme.colorScheme.tertiaryContainer
            MessageType.Error -> MaterialTheme.colorScheme.errorContainer
        },
        contentColor = when (type) {
            MessageType.Success -> MaterialTheme.colorScheme.onTertiaryContainer
            MessageType.Error -> MaterialTheme.colorScheme.onErrorContainer
        },
    ) {
        Text(
            text = message,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun MessageSnackbarPreview() {
    PreviewTheme {
        Column {
            MessageSnackbar(message = "Friend request sent.", type = MessageType.Success)
            MessageSnackbar(message = "Oops, a technical issue occurred.", type = MessageType.Error)
        }
    }
}
