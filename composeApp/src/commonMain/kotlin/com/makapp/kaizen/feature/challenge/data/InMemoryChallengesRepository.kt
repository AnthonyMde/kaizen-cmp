package com.makapp.kaizen.feature.challenge.data

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.fakebackend.FakeBackend
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.challenge.domain.FriendChallenges
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
internal class InMemoryChallengesRepository(
    private val fakeBackend: FakeBackend,
    private val sessionRepository: SessionRepository,
) : ChallengesRepository {

    private val storedChallenges = MutableStateFlow(getSampleChallenges(::getToday))

    /** Every day end falls on a whole minute, whatever the time zone. */
    private val everyMinute: Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            // Never one long delay until 04:00: it stands still while the phone sleeps, and the app
            // would come back on yesterday.
            delay(MinuteMillis - fakeBackend.clock.now().toEpochMilliseconds() % MinuteMillis)
        }
    }

    override fun observeToday(): Flow<LocalDate> =
        fakeBackend.conditions
            .flatMapLatest { everyMinute }
            .map { getChallengeDay(fakeBackend.clock.now(), TimeZone.currentSystemDefault()) }
            .distinctUntilChanged()

    override fun observeTodayEndsAt(): Flow<Instant> =
        fakeBackend.conditions
            .flatMapLatest { everyMinute }
            .map {
                val timeZone = TimeZone.currentSystemDefault()

                getChallengeDayEnd(getChallengeDay(fakeBackend.clock.now(), timeZone), timeZone)
            }
            .distinctUntilChanged()

    override fun observeMyChallenges(): Flow<KResult<List<Challenge>>> = observe { accountId, challenges ->
        KResult.Success(
            challenges
                .filter { it.ownerId == accountId }
                .map { it.toChallenge(accountId) },
        )
    }

    override fun observeChallenge(id: String): Flow<KResult<Challenge>> = observe { accountId, challenges ->
        val challenge = challenges.find { it.id == id }

        when {
            challenge == null -> KResult.Failure(ChallengeError.NotFound)
            challenge.ownerId == accountId -> KResult.Success(challenge.toChallenge(accountId))
            // Whether they are still friends is not checked: only the friends feature knows.
            challenge.isVisibleToFriends -> KResult.Success(challenge.toChallenge(accountId))
            else -> KResult.Failure(ChallengeError.NotFound)
        }
    }

    override fun observeFriendsChallenges(
        friendIds: List<String>,
    ): Flow<KResult<List<FriendChallenges>>> = observe { accountId, challenges ->
        KResult.Success(
            friendIds.map { friendId ->
                val (visible, ended) = challenges
                    .filter { it.ownerId == friendId }
                    .partition { it.isVisibleToFriends }

                FriendChallenges(
                    friendId = friendId,
                    challenges = visible.map { it.toChallenge(accountId) },
                    hasEndedChallenges = ended.isNotEmpty(),
                )
            },
        )
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun createChallenge(
        name: String,
        maxLives: Int,
        motivation: String?,
        commitment: String?,
    ): KResult<Unit> = request { accountId ->
        val error = getNameErrorOrNull(name)
            ?: getLivesErrorOrNull(maxLives)
            ?: getTextErrorOrNull(motivation)
            ?: getTextErrorOrNull(commitment)
        if (error != null) return@request KResult.Failure(error)

        val today = getToday(accountId)
        val challenge = StoredChallenge(
            id = Uuid.random().toString(),
            ownerId = accountId,
            name = name.trim(),
            motivation = motivation.toStoredText(),
            commitment = commitment.toStoredText(),
            startDate = today,
            maxLives = maxLives,
            today = today,
            dayNumber = 1,
        )

        storedChallenges.update { it + challenge }
        KResult.Success(Unit)
    }

    override suspend fun setDone(id: String, day: LocalDate, isDone: Boolean): KResult<Unit> =
        change(id) { it.setDone(day, isDone) }

    override suspend fun updateNameAndLives(id: String, name: String, maxLives: Int): KResult<Unit> =
        change(id) { it.updateNameAndLives(name, maxLives) }

    override suspend fun updateMotivation(id: String, motivation: String?): KResult<Unit> =
        change(id) { it.updateMotivation(motivation) }

    override suspend fun updateCommitment(id: String, commitment: String?): KResult<Unit> =
        change(id) { it.updateCommitment(commitment) }

    override suspend fun planPause(id: String, day: LocalDate): KResult<Unit> =
        change(id) { it.planPause(day) }

    override suspend fun cancelPlannedPause(id: String): KResult<Unit> =
        change(id) { it.cancelPlannedPause() }

    override suspend fun resumeChallenge(id: String): KResult<Unit> = change(id) { it.resume() }

    override suspend fun giveUpChallenge(id: String): KResult<Unit> = change(id) { it.giveUp() }

    override suspend fun deleteChallenge(id: String): KResult<Unit> =
        change(id) { KResult.Success(null) }

    override suspend fun forgetMissedDay(id: String): KResult<Unit> =
        change(id) { it.forgetMissedDay() }

    override suspend fun dismissCompletion(id: String): KResult<Unit> =
        change(id) { it.dismissCompletion() }

    private fun <T> observe(
        getAnswer: (accountId: String, challenges: List<StoredChallenge>) -> KResult<T>,
    ): Flow<KResult<T>> = fakeBackend.observe(
        sessionRepository.session.flatMapLatest { session ->
            val accountId = session.accountId

            if (accountId == null) {
                flowOf(KResult.Failure(CommonError.SessionMissing))
            } else {
                everyMinute
                    .flatMapLatest {
                        closePastDays()
                        storedChallenges
                    }
                    .map { getAnswer(accountId, it) }
                    .distinctUntilChanged()
            }
        },
    )

    private suspend fun request(answer: (accountId: String) -> KResult<Unit>): KResult<Unit> =
        fakeBackend.request {
            val accountId = sessionRepository.session.first().accountId

            if (accountId == null) KResult.Failure(CommonError.SessionMissing) else answer(accountId)
        }

    /** [getChanged] answers `null` to delete the challenge. */
    private suspend fun change(
        id: String,
        getChanged: (StoredChallenge) -> KResult<StoredChallenge?>,
    ): KResult<Unit> = request { accountId ->
        closePastDays()

        val challenge = storedChallenges.value.find { it.id == id }
        when {
            challenge == null -> KResult.Failure(ChallengeError.NotFound)
            challenge.ownerId != accountId -> KResult.Failure(ChallengeError.NotOwner)
            else -> when (val changed = getChanged(challenge)) {
                is KResult.Failure -> changed
                is KResult.Success -> {
                    storedChallenges.update { challenges ->
                        challenges.mapNotNull { if (it.id == id) changed.value else it }
                    }
                    KResult.Success(Unit)
                }
            }
        }
    }

    private fun closePastDays() {
        storedChallenges.update { challenges ->
            challenges.map { it.moveTo(getToday(it.ownerId)) }
        }
    }

    private fun getToday(ownerId: String): LocalDate =
        getChallengeDay(fakeBackend.clock.now(), getOwnerTimeZone(ownerId))

    private fun StoredChallenge.toChallenge(accountId: String): Challenge =
        toChallenge(getOwnerTimeZone(ownerId), isOwner = ownerId == accountId)

    private companion object {
        val MinuteMillis = 1.minutes.inWholeMilliseconds
    }
}
