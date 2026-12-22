package com.makapp.kaizen.feature.challenge.data

import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/**
 * The traps where a mistake costs a user their year without anything showing on screen. The next
 * backend must pass them too.
 */
class ChallengeRulesTest {

    @Test
    fun theDayChangesAtFourNotAtMidnight() {
        assertEquals(LocalDate(2026, 3, 9), getChallengeDay(instant(2026, 3, 10, 3, 59), Paris))
        assertEquals(LocalDate(2026, 3, 10), getChallengeDay(instant(2026, 3, 10, 4, 0), Paris))
    }

    @Test
    fun aDayLasts23Or25HoursWhenTheClocksChange() {
        assertEquals(23.hours, getDayLength(LocalDate(2026, 3, 28)))
        assertEquals(25.hours, getDayLength(LocalDate(2026, 10, 24)))
    }

    @Test
    fun eachMissedDayCostsItsOwnLife() {
        val challenge = challenge(maxLives = 3).moveTo(Today.plusDays(3))

        assertEquals(StoredStatus.Ongoing, challenge.status)
        assertEquals(3, challenge.usedLives)
        assertEquals(13, challenge.dayNumber)
    }

    @Test
    fun theChallengeStopsAtTheDayThatFailedItNotAtTheReturn() {
        val challenge = challenge(maxLives = 1).moveTo(Today.plusDays(4))

        assertEquals(StoredStatus.Failed, challenge.status)
        assertEquals(11, challenge.dayNumber)
        assertEquals(Today.plusDays(1), challenge.lastDay)
        assertEquals(ChallengeError.ForgetExpired, challenge.forgetMissedDay().error())
    }

    @Test
    fun theCreationDayAloneIsFree() {
        val created = challenge(startDate = Today, dayNumber = 1)

        assertEquals(StoredStatus.Ongoing, created.moveTo(Today.plusDays(1)).status)
        assertEquals(StoredStatus.Failed, created.moveTo(Today.plusDays(2)).status)
    }

    @Test
    fun checkingDay365CompletesAtOnceAndCannotBeUndone() {
        val challenge = challenge(dayNumber = Challenge.LAST_DAY)
            .setDone(Today, isDone = true)
            .value()

        assertEquals(StoredStatus.Completed, challenge.status)
        assertEquals(ChallengeError.WrongStatus, challenge.setDone(Today, isDone = false).error())
    }

    @Test
    fun day365MissedWithALifeLeftStillCompletes() {
        val challenge = challenge(maxLives = 1, dayNumber = Challenge.LAST_DAY).moveTo(Today.plusDays(1))

        assertEquals(StoredStatus.Completed, challenge.status)
        assertEquals(1, challenge.usedLives)
    }

    @Test
    fun forgettingDay365CompletesAndNeverReachesDay366() {
        val failed = challenge(dayNumber = Challenge.LAST_DAY).moveTo(Today.plusDays(1))
        val revived = failed.forgetMissedDay().value()

        assertEquals(StoredStatus.Failed, failed.status)
        assertEquals(StoredStatus.Completed, revived.status)
        assertEquals(Challenge.LAST_DAY, revived.dayNumber)
    }

    @Test
    fun aPlannedPauseDoesNotProtectToday() {
        val challenge = challenge()
            .planPause(Today)
            .value()
            .moveTo(Today.plusDays(1))

        assertEquals(StoredStatus.Failed, challenge.status)
    }

    @Test
    fun forgettingThatDayLeadsToThePause() {
        val challenge = challenge()
            .planPause(Today)
            .value()
            .moveTo(Today.plusDays(1))
            .forgetMissedDay()
            .value()

        assertEquals(StoredStatus.Paused, challenge.status)
        assertEquals(10, challenge.dayNumber)
    }

    @Test
    fun aPauseCostsNothingHoweverLongAndResumesOnTheNextDay() {
        val paused = challenge()
            .planPause(Today)
            .value()
            .setDone(Today, isDone = true)
            .value()
            .moveTo(Today.plusDays(60))
        val resumed = paused.resume().value()

        assertEquals(StoredStatus.Paused, paused.status)
        assertEquals(11, resumed.dayNumber)
        assertFalse(resumed.isDoneToday)
    }

    /** On its 10th day, not checked yet, without lives. */
    private fun challenge(
        maxLives: Int = 0,
        dayNumber: Int = 10,
        startDate: LocalDate = LocalDate(2025, 1, 1),
    ) = StoredChallenge(
        id = "id",
        ownerId = "owner",
        name = "Reading",
        motivation = null,
        commitment = null,
        startDate = startDate,
        maxLives = maxLives,
        today = Today,
        dayNumber = dayNumber,
    )

    private fun getDayLength(day: LocalDate) =
        getChallengeDayEnd(day, Paris) - getChallengeDayEnd(day.plusDays(-1), Paris)

    private fun instant(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime(year, month, day, hour, minute).toInstant(Paris)

    private fun LocalDate.plusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() + days)

    private fun KResult<StoredChallenge>.value() = assertIs<KResult.Success<StoredChallenge>>(this).value

    private fun KResult<StoredChallenge>.error() = assertIs<KResult.Failure>(this).error

    private companion object {
        val Paris = TimeZone.of("Europe/Paris")
        val Today = LocalDate(2026, 3, 10)
    }
}
