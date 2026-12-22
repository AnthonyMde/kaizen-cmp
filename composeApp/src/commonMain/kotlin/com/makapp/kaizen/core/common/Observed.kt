package com.makapp.kaizen.core.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The last known [value] of an observed data, next to the [error] in progress: a failure never
 * erases what the screen shows. Both `null` means loading.
 */
data class Observed<out T : Any>(
    val value: T? = null,
    val error: KError? = null,
)

/**
 * Call it once, in a property of the ViewModel: each call starts again from loading.
 *
 * The current value comes first, so a `combine` never waits for its slowest source.
 */
fun <T : Any> Flow<KResult<T>>.toObserved(): Flow<Observed<T>> {
    // Outside the flow: `stateInWhileSubscribed` collects it again after 5 s in the background, and
    // a memory inside, like `scan`'s, would send the screen back to loading.
    var last = Observed<T>()

    return flow {
        emit(last)
        collect { result ->
            last = when (result) {
                is KResult.Success -> Observed(value = result.value)
                is KResult.Failure -> when (result.error) {
                    // `App()` already leads to sign-in: the leaving screen would flash an error.
                    CommonError.SessionMissing -> last
                    else -> last.copy(error = result.error)
                }
            }
            emit(last)
        }
    }
}
