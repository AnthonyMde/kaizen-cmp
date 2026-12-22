package com.makapp.kaizen.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import com.makapp.kaizen.app.debug.DebugMenuOverlay
import com.makapp.kaizen.core.designsystem.component.MessageHost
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

        LaunchedEffect(root) {
            if (root == null) return@LaunchedEffect

            // Only when the root changes: a stack restored after a process death, for the same
            // session, keeps its screens.
            if (backStack.firstOrNull() != root) navigator.resetTo(root)
        }

        Surface(modifier = Modifier.fillMaxSize()) {
            MessageHost {
                if (root == null || backStack.isEmpty()) {
                    LaunchSplash()
                } else {
                    AppNavDisplay(
                        backStack = backStack,
                        navigator = navigator,
                        modifier = Modifier.limitContentWidth(),
                    )
                    LaunchedEffect(Unit) { onFirstScreenShown() }
                }
            }
            if (isDebugBuild) DebugMenuOverlay()
        }
    }
}
