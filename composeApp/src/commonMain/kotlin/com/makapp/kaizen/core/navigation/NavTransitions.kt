package com.makapp.kaizen.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

// Each platform keeps its own idiom: Material's push on Android, Navigation 3's native-looking
// defaults on iOS.

/** The transition `NavDisplay` plays when a screen is pushed. */
expect val pushTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

/** The transition `NavDisplay` plays when a screen is popped. */
expect val popTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

/** The transition `NavDisplay` plays while the user drags a back gesture. */
expect val predictivePopTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform
