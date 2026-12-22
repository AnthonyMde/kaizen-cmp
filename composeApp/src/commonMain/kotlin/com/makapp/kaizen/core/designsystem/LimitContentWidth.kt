package com.makapp.kaizen.core.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp

private val MaxContentWidth = 600.dp

/** Centers the content in a column on large screens, where nothing locks the app in portrait. */
fun Modifier.limitContentWidth(): Modifier =
    fillMaxSize()
        .wrapContentWidth()
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
        // A screen sliding in or out would show beside the column.
        .clipToBounds()
