package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.Composable
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Takes the system back of Android and the edge swipe of iOS before `NavDisplay`, which would pop the
 * step. The screen stays still during the gesture, on both platforms.
 */
@Composable
internal fun StepBackHandler(
    isEnabled: Boolean,
    onBack: () -> Unit,
) {
    // Until its transition ends, a leaving step is still composed: it would take the back meant for
    // the screen that replaces it.
    val isLeaving =
        LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.PostExit

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isEnabled && !isLeaving,
        onBackCompleted = onBack,
    )
}
