package com.makapp.kaizen.feature.challenge.data

import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

private val DayStart = LocalTime(hour = 4, minute = 0)

/**
 * A challenge day starts at 04:00 in the owner's time zone and is named after the date it starts
 * on: at 01:00 on Tuesday, it is still Monday.
 */
internal fun getChallengeDay(now: Instant, timeZone: TimeZone): LocalDate {
    val localNow = now.toLocalDateTime(timeZone)

    return if (localNow.time < DayStart) localNow.date.minus(1, DateTimeUnit.DAY) else localNow.date
}

/** Never `start + 24 hours`: a day lasts 23 or 25 hours when the clocks change. */
internal fun getChallengeDayEnd(day: LocalDate, timeZone: TimeZone): Instant =
    day.plus(1, DateTimeUnit.DAY)
        .atTime(DayStart)
        .toInstant(timeZone)
