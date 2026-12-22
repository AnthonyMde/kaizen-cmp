package com.makapp.kaizen.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

// Material 3 motion tokens: DurationMedium2 and the standard easing.
private val PushAnimationSpec = tween<IntOffset>(
    durationMillis = 300,
    easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
)

// The gesture's progress drives a predictive pop: a front-loaded easing would make the screen
// outrun the finger.
private val PredictivePopAnimationSpec = tween<IntOffset>(
    durationMillis = 300,
    easing = LinearEasing,
)

actual val pushTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        slideInHorizontally(PushAnimationSpec) { it } togetherWith
            slideOutHorizontally(PushAnimationSpec) { -it }
    }

actual val popTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        slideInHorizontally(PushAnimationSpec) { -it } togetherWith
            slideOutHorizontally(PushAnimationSpec) { it }
    }

actual val predictivePopTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = {
        slideInHorizontally(PredictivePopAnimationSpec) { -it } togetherWith
            slideOutHorizontally(PredictivePopAnimationSpec) { it }
    }
