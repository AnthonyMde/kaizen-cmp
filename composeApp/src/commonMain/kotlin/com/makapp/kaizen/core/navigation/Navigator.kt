package com.makapp.kaizen.core.navigation

import androidx.navigation3.runtime.NavKey

/** What a feature's entries receive to move between the feature's own screens, back included. */
interface Navigator {
    /** Does nothing when [key] is already on top. */
    fun navigateTo(key: NavKey)

    /** Does nothing on the root. */
    fun popBack()
}

/** Adds the verbs reserved to `App()`: they move across features. */
class BackStackNavigator(private val backStack: MutableList<NavKey>) : Navigator {

    override fun navigateTo(key: NavKey) {
        // Two clicks can come before the leaving screen stops receiving them, and a screen reader's
        // are never blocked: without this check, they open the next screen twice.
        if (backStack.lastOrNull() == key) return

        backStack.add(key)
    }

    override fun popBack() {
        // `NavDisplay` throws on an empty stack.
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun popToRoot() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Only for a change of session, which alone decides the root. */
    fun resetTo(root: NavKey) {
        // Added before the others are removed, by position: the stack is never empty, and an equal
        // key already in it is not taken for the new root.
        backStack.add(root)
        while (backStack.size > 1) backStack.removeAt(0)
    }
}
