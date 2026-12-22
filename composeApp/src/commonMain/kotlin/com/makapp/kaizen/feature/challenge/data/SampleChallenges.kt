package com.makapp.kaizen.feature.challenge.data

import com.makapp.kaizen.core.fakebackend.SampleAccounts
import com.makapp.kaizen.feature.challenge.domain.Challenge
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus

private val anna = SampleAccounts.main.id
private val leo = SampleAccounts.friends[0].id
private val ines = SampleAccounts.friends[1].id
private val tom = SampleAccounts.friends[2].id

/** Friends live elsewhere, so that their days end at another time than the ones of the device. */
internal fun getOwnerTimeZone(ownerId: String): TimeZone = when (ownerId) {
    leo -> TimeZone.of("America/New_York")
    ines -> TimeZone.of("Europe/Lisbon")
    tom -> TimeZone.of("Asia/Tokyo")
    else -> TimeZone.currentSystemDefault()
}

/** The fourth friend, Sofía, never had a challenge. */
internal fun getSampleChallenges(getToday: (ownerId: String) -> LocalDate): List<StoredChallenge> {
    val today = getToday(anna)
    val yesterday = today.daysBefore(1)

    return listOf(
        getSampleChallenge("true-kaizen", anna, "Read 10 pages", today, dayNumber = 128).copy(
            motivation = "Read all the books that wait on my shelf.",
            commitment = "10 pages, even on a bad day.",
        ),
        getSampleChallenge("life-lost", anna, "Run 3 km", today, dayNumber = 45, maxLives = 3)
            .copy(usedLives = 1, lastMissedDay = yesterday),
        getSampleChallenge("last-day", anna, "Meditate", today, dayNumber = Challenge.LAST_DAY)
            .copy(isDoneToday = true, motivation = "Stay calm."),
        getSampleChallenge("pause-planned", anna, "Practice piano", today, dayNumber = 60, maxLives = 5)
            .copy(isPausePlanned = true),
        getSampleChallenge(
            "paused", anna, "Learn Spanish", today, dayNumber = 90, maxLives = 2,
            status = StoredStatus.Paused, lastDay = today.daysBefore(6),
        ).copy(usedLives = 1, lastMissedDay = today.daysBefore(30)),
        getSampleChallenge(
            "failed-yesterday", anna, "No sugar", today, dayNumber = 200,
            status = StoredStatus.Failed, lastDay = yesterday,
        ),
        getSampleChallenge(
            "completed", anna, "Write a journal", today, dayNumber = Challenge.LAST_DAY, maxLives = 4,
            status = StoredStatus.Completed, lastDay = yesterday,
        ).copy(usedLives = 2, lastMissedDay = today.daysBefore(80)),
        getSampleChallenge(
            "completed-archived", anna, "Cold shower", today, dayNumber = Challenge.LAST_DAY,
            status = StoredStatus.Completed, lastDay = today.daysBefore(100),
        ).copy(isCompletionDismissed = true),
        getSampleChallenge(
            "given-up", anna, "Draw every day", today, dayNumber = 34, maxLives = 12,
            status = StoredStatus.GivenUp, lastDay = today.daysBefore(20),
        ),
        getSampleChallenge(
            "failed-long-ago", anna, "Wake up at 6", today, dayNumber = 12,
            status = StoredStatus.Failed, lastDay = today.daysBefore(300),
        ),

        getSampleChallenge("leo-done", leo, "50 push-ups", getToday(leo), dayNumber = 210)
            .copy(isDoneToday = true, motivation = "Be stronger at 40 than at 20."),
        getSampleChallenge("leo-not-done", leo, "Cook at home", getToday(leo), dayNumber = 15, maxLives = 6),
        getSampleChallenge(
            "ines-completed", ines, "Walk 5 km", getToday(ines), dayNumber = Challenge.LAST_DAY,
            status = StoredStatus.Completed, lastDay = getToday(ines).daysBefore(1),
        ),
        getSampleChallenge(
            "ines-paused", ines, "Learn guitar", getToday(ines), dayNumber = 77, maxLives = 3,
            status = StoredStatus.Paused, lastDay = getToday(ines).daysBefore(3),
        ),
        getSampleChallenge(
            "tom-failed", tom, "No phone in bed", getToday(tom), dayNumber = 200,
            status = StoredStatus.Failed, lastDay = getToday(tom).daysBefore(1),
        ),
        getSampleChallenge(
            "tom-given-up", tom, "Read the news", getToday(tom), dayNumber = 8,
            status = StoredStatus.GivenUp, lastDay = getToday(tom).daysBefore(40),
        ),
    ).sortedBy { it.startDate }
}

/** Not paused before [lastDay], the last day counted. */
private fun getSampleChallenge(
    id: String,
    ownerId: String,
    name: String,
    today: LocalDate,
    dayNumber: Int,
    maxLives: Int = 0,
    status: StoredStatus = StoredStatus.Ongoing,
    lastDay: LocalDate = today,
) = StoredChallenge(
    id = id,
    ownerId = ownerId,
    name = name,
    motivation = null,
    commitment = null,
    startDate = lastDay.daysBefore(dayNumber - 1),
    maxLives = maxLives,
    today = today,
    dayNumber = dayNumber,
    status = status,
    lastDay = lastDay.takeIf { status == StoredStatus.Failed || status == StoredStatus.Completed },
    lastMissedDay = lastDay.takeIf { status == StoredStatus.Failed },
)

private fun LocalDate.daysBefore(count: Int): LocalDate = minus(count, DateTimeUnit.DAY)
