package com.makapp.kaizen.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

// Each platform keeps its own idiom: Material's push on Android, Navigation 3's native-looking
// defaults on iOS.

expect val pushTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

expect val popTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform

expect val predictivePopTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform
