package com.makapp.kaizen.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey

/**
 * `NavDisplay` keeps a leaving screen clickable until its transition ends: a double tap on Back
 * would pop two screens, and a tap on a signed-out Home would push a screen over sign-in. A screen
 * is RESUMED only when settled. A dialog or a sheet has its own window, out of reach from here.
 */
val blockTouchesNavEntryDecorator = NavEntryDecorator<NavKey> { entry ->
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    Box(
        modifier = Modifier.pointerInput(lifecycle) {
            awaitPointerEventScope {
                while (true) {
                    // The initial pass reaches this parent before the screen's own components.
                    val event = awaitPointerEvent(PointerEventPass.Initial)

                    if (lifecycle.currentState != Lifecycle.State.RESUMED) {
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        },
        propagateMinConstraints = true,
    ) {
        entry.Content()
    }
}
