package com.makapp.kaizen.core.fakebackend

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

data class FakeBackendConditions(
    val isOffline: Boolean = false,
    val hasServerError: Boolean = false,
    val hasEmptyLists: Boolean = false,
    val latency: FakeLatency = FakeLatency.Normal,
)

enum class FakeLatency(val duration: Duration) {
    None(Duration.ZERO),
    Normal(500.milliseconds),
    Slow(3.seconds),
}

/**
 * Stands for the backend until the next one exists: every `InMemoryXRepository` answers through it,
 * so the conditions the debug menu sets apply the same way everywhere. "Empty lists" empties an
 * answer that is itself a list, never a list held by a model: a repository answers each separately.
 */
class FakeBackend {
    private val _conditions = MutableStateFlow(FakeBackendConditions())
    val conditions: StateFlow<FakeBackendConditions> = _conditions.asStateFlow()

    fun updateConditions(transform: (FakeBackendConditions) -> FakeBackendConditions) {
        _conditions.update(transform)
    }

    /** One question or one change. [answer] does not run when the conditions make it fail. */
    suspend fun <T> request(answer: suspend () -> KResult<T>): KResult<T> {
        delay(conditions.value.latency.duration)

        val currentConditions = conditions.value
        val error = getErrorOrNull(currentConditions)

        return if (error == null) applyEmptyLists(answer(), currentConditions) else KResult.Failure(error)
    }

    /** Data followed over time: a change of conditions is a new emission, a failure included. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> observe(answers: Flow<KResult<T>>): Flow<KResult<T>> =
        conditions.transformLatest { currentConditions ->
            val error = getErrorOrNull(currentConditions)

            delay(currentConditions.latency.duration)
            if (error == null) {
                emitAll(answers.map { applyEmptyLists(it, currentConditions) })
            } else {
                emit(KResult.Failure(error))
            }
        }

    private fun getErrorOrNull(conditions: FakeBackendConditions): KError? = when {
        conditions.isOffline -> KError.NetworkUnreachable
        conditions.hasServerError -> KError.Server
        else -> null
    }

    private fun <T> applyEmptyLists(answer: KResult<T>, conditions: FakeBackendConditions): KResult<T> {
        if (!conditions.hasEmptyLists) return answer
        if (answer !is KResult.Success || answer.value !is List<*>) return answer

        // Safe for `List` and `ImmutableList` alike: a persistent list is both.
        @Suppress("UNCHECKED_CAST")
        return KResult.Success(persistentListOf<Nothing>() as T)
    }
}
