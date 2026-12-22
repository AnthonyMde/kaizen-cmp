package com.makapp.kaizen.core.fakebackend

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

data class FakeBackendConditions(
    val isOffline: Boolean = false,
    val hasServerError: Boolean = false,
    val hasEmptyLists: Boolean = false,
    val latency: FakeLatency = FakeLatency.Normal,
    val clockOffset: Duration = Duration.ZERO,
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

    /** The time of the whole app: `Clock.System` ignores the days the debug menu skips. */
    val clock: Clock = object : Clock {
        override fun now() = Clock.System.now() + conditions.value.clockOffset
    }

    fun updateConditions(transform: (FakeBackendConditions) -> FakeBackendConditions) {
        _conditions.update(transform)
    }

    fun moveToNextDay() {
        val now = clock.now()
        val timeZone = TimeZone.currentSystemDefault()
        val localNow = now.toLocalDateTime(timeZone)
        val nextDate = if (localNow.time < DayStart) localNow.date else localNow.date.plus(1, DateTimeUnit.DAY)
        val nextDay = nextDate.atTime(DayStart).toInstant(timeZone)

        updateConditions { it.copy(clockOffset = it.clockOffset + (nextDay - now) + 1.minutes) }
    }

    /** One question or one change. [answer] does not run when the conditions make it fail. */
    suspend fun <T> request(answer: suspend () -> KResult<T>): KResult<T> =
        // Leaving a screen cancels its ViewModel: a day checked just before would be lost.
        withContext(NonCancellable) {
            delay(conditions.value.latency.duration)

            val currentConditions = conditions.value
            val error = getErrorOrNull(currentConditions)

            if (error == null) applyEmptyLists(answer(), currentConditions) else KResult.Failure(error)
        }

    /**
     * Data followed over time. It never ends on a failure: a change of conditions, a skipped day
     * included, collects [answers] again.
     */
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
        conditions.isOffline -> CommonError.NetworkUnreachable
        conditions.hasServerError -> CommonError.Server
        else -> null
    }

    private fun <T> applyEmptyLists(answer: KResult<T>, conditions: FakeBackendConditions): KResult<T> {
        if (!conditions.hasEmptyLists) return answer
        if (answer !is KResult.Success || answer.value !is List<*>) return answer

        // Safe for `List` and `ImmutableList` alike: a persistent list is both.
        @Suppress("UNCHECKED_CAST")
        return KResult.Success(persistentListOf<Nothing>() as T)
    }

    private companion object {
        // A challenge day starts at 04:00 local time, not at midnight.
        val DayStart = LocalTime(hour = 4, minute = 0)
    }
}
