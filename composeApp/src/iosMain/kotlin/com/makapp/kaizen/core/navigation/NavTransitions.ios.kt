package com.makapp.kaizen.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultPredictivePopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec

actual val pushTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    defaultTransitionSpec()

actual val popTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    defaultPopTransitionSpec()

actual val predictivePopTransitionSpec:
    AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform =
    defaultPredictivePopTransitionSpec()
