package com.makapp.kaizen.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/** What a feature's entries receive to move between the feature's own screens, back included. */
interface Navigator {
    /** Does nothing when [key] is already on top. */
    fun navigateTo(key: NavKey)

    /** Does nothing on the root. */
    fun popBack()
}

/** Adds the verb reserved to `App()`: a feature never decides the root of the stack. */
class BackStackNavigator(private val backStack: MutableList<NavKey>) : Navigator {

    override fun navigateTo(key: NavKey) {
        // The screen being left stays clickable during the transition: without this check, a fast
        // double tap opens the next screen twice.
        if (backStack.lastOrNull() == key) return

        backStack.add(key)
    }

    override fun popBack() {
        // `NavDisplay` throws on an empty stack.
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Replaces the whole stack with [root]. */
    fun resetTo(root: NavKey) {
        // Added before the others are removed, by position: the stack is never empty, and an equal
        // key already in it is not taken for the new root.
        backStack.add(root)
        while (backStack.size > 1) backStack.removeAt(0)
    }
}

@Composable
fun rememberNavigator(backStack: NavBackStack<NavKey>): BackStackNavigator =
    remember(backStack) { BackStackNavigator(backStack) }
