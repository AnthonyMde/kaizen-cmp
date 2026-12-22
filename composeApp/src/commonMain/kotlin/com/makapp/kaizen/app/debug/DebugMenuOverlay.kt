package com.makapp.kaizen.app.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.core.fakebackend.FakeLatency
import kotlin.time.Duration
import org.koin.compose.viewmodel.koinViewModel

// The texts of this file stay in the code, in English: only developers read them.

@Composable
internal fun DebugMenuOverlay(
    modifier: Modifier = Modifier,
    viewModel: DebugMenuViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DebugMenuContent(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebugMenuContent(
    state: DebugMenuUiState,
    onAction: (DebugMenuAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Halfway up the edge: the corners hold the buttons of the app.
        SmallFloatingActionButton(
            onClick = { onAction(DebugMenuAction.OpenClicked) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .alpha(0.5f),
        ) {
            Icon(imageVector = Icons.Default.Build, contentDescription = "Debug menu")
        }
    }
    if (state.isOpen) {
        ModalBottomSheet(onDismissRequest = { onAction(DebugMenuAction.Dismissed) }) {
            DebugMenuSettings(state = state.settings, onAction = onAction)
        }
    }
}

@Composable
private fun DebugMenuSettings(
    state: DebugMenuSettingsState,
    onAction: (DebugMenuAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DebugMenuChoice(
            title = "Session",
            options = DebugSession.entries,
            selectedOption = state.session,
            onOptionClick = { onAction(DebugMenuAction.SessionClicked(it)) },
        )
        DebugMenuSwitch(
            label = "Email verified (after a refresh)",
            isOn = state.isEmailVerified,
            onToggle = { onAction(DebugMenuAction.EmailVerifiedToggled(it)) },
        )
        DebugMenuChoice(
            title = "Latency",
            options = FakeLatency.entries,
            selectedOption = state.latency,
            onOptionClick = { onAction(DebugMenuAction.LatencyClicked(it)) },
        )
        DebugMenuSwitch(
            label = "Offline",
            isOn = state.isOffline,
            onToggle = { onAction(DebugMenuAction.OfflineToggled(it)) },
        )
        DebugMenuSwitch(
            label = "Server error",
            isOn = state.hasServerError,
            onToggle = { onAction(DebugMenuAction.ServerErrorToggled(it)) },
        )
        DebugMenuSwitch(
            label = "Empty lists",
            isOn = state.hasEmptyLists,
            onToggle = { onAction(DebugMenuAction.EmptyListsToggled(it)) },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Clock moved by ${state.clockOffset}",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Button(onClick = { onAction(DebugMenuAction.NextDayClicked) }) {
                Text(
                    text = "Next day",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> DebugMenuChoice(
    title: String,
    options: List<T>,
    selectedOption: T,
    onOptionClick: (T) -> Unit,
) {
    Text(
        text = title,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleMedium,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selectedOption,
                onClick = { onOptionClick(option) },
                label = {
                    Text(
                        text = option.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun DebugMenuSwitch(
    label: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Switch(checked = isOn, onCheckedChange = onToggle)
    }
}

private val PreviewSettings = DebugMenuSettingsState(
    session = DebugSession.SignedIn,
    isEmailVerified = true,
    isOffline = true,
    hasServerError = false,
    hasEmptyLists = false,
    latency = FakeLatency.Normal,
    clockOffset = Duration.ZERO,
)

@Preview
@Composable
private fun DebugMenuContentPreview() {
    PreviewTheme {
        DebugMenuContent(
            state = DebugMenuUiState(isOpen = false, settings = PreviewSettings),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun DebugMenuSettingsPreview() {
    PreviewTheme {
        DebugMenuSettings(state = PreviewSettings, onAction = {})
    }
}
