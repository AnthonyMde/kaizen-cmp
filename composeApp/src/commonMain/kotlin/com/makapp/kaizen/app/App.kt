package com.makapp.kaizen.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import com.makapp.kaizen.app.debug.DebugMenuOverlay
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageHost
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.limitContentWidth
import com.makapp.kaizen.core.designsystem.theme.KaizenTheme
import com.makapp.kaizen.core.navigation.BackStackNavigator
import org.koin.compose.viewmodel.koinViewModel

/**
 * @param isDebugBuild shows the debug menu. Each entry point reads it from the binary, never from a
 * setting: a release build must have no way to open the menu.
 * @param onFirstScreenShown the session is known, and a screen replaces the splash.
 */
@Composable
fun App(
    isDebugBuild: Boolean,
    onFirstScreenShown: () -> Unit = {},
) {
    KaizenTheme {
        val viewModel = koinViewModel<AppViewModel>()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val backStack = rememberNavBackStack(appNavConfig)
        val navigator = remember(backStack) { BackStackNavigator(backStack) }
        val root = uiState.root
        // Not saved: after a process death, the restored stack may belong to a session that is over,
        // and its screens would start loading before the check.
        var isRootChecked by remember { mutableStateOf(false) }
        // A restored stack dropped by the check was never shown, so `NavDisplay` never clears the
        // saved state of its screens: under the same key, the next session would find it again.
        var navDisplayKey by rememberSaveable { mutableIntStateOf(0) }

        LaunchedEffect(root) {
            if (root == null) return@LaunchedEffect

            // Only when the root changes: a stack restored for the same session keeps its screens.
            if (backStack.firstOrNull() != root) {
                navigator.resetTo(root)
                if (!isRootChecked) navDisplayKey++
            }
            isRootChecked = true
        }

        Surface(modifier = Modifier.fillMaxSize()) {
            MessageHost {
                val messageHostState = LocalMessageHostState.current

                viewModel.events.CollectAsEventWithLifecycle { event ->
                    when (event) {
                        is AppEvent.ShowSuccess -> messageHostState.show(event.message, MessageType.Success)
                    }
                }
                if (isRootChecked) {
                    key(navDisplayKey) {
                        AppNavDisplay(
                            backStack = backStack,
                            navigator = navigator,
                            modifier = Modifier.limitContentWidth(),
                        )
                    }
                    LaunchedEffect(Unit) { onFirstScreenShown() }
                } else {
                    LaunchSplash()
                }
            }
            if (isDebugBuild) DebugMenuOverlay()
        }
    }
}
