package com.makapp.kaizen.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Collects one-shot events only while the screen is at least STARTED: a plain collect would consume
 * an event the screen can't act on, while a Channel-backed flow keeps it until the screen is back.
 */
@Composable
fun <T> Flow<T>.CollectAsEventWithLifecycle(onEvent: (T) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(this, lifecycleOwner.lifecycle) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // `immediate`: an event taken from the channel but still waiting for its dispatch would
            // be lost if the collector stopped meanwhile.
            withContext(Dispatchers.Main.immediate) {
                collect(onEvent)
            }
        }
    }
}
