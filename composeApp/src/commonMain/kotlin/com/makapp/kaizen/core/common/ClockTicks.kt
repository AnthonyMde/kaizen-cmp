package com.makapp.kaizen.core.common

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** To `combine` into a screen that shows a time left: nothing else would make it go down. */
val clockTicks: Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(1.seconds)
    }
}
