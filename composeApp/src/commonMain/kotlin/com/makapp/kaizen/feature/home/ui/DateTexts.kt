package com.makapp.kaizen.feature.home.ui

import com.makapp.kaizen.core.designsystem.UiText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_home_day_of_week_friday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_monday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_saturday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_sunday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_thursday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_tuesday
import kaizen.composeapp.generated.resources.feature_home_day_of_week_wednesday
import kaizen.composeapp.generated.resources.feature_home_month_april
import kaizen.composeapp.generated.resources.feature_home_month_august
import kaizen.composeapp.generated.resources.feature_home_month_december
import kaizen.composeapp.generated.resources.feature_home_month_february
import kaizen.composeapp.generated.resources.feature_home_month_january
import kaizen.composeapp.generated.resources.feature_home_month_july
import kaizen.composeapp.generated.resources.feature_home_month_june
import kaizen.composeapp.generated.resources.feature_home_month_march
import kaizen.composeapp.generated.resources.feature_home_month_may
import kaizen.composeapp.generated.resources.feature_home_month_november
import kaizen.composeapp.generated.resources.feature_home_month_october
import kaizen.composeapp.generated.resources.feature_home_month_september
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month

/** `kotlinx-datetime` has the names in English only. */
internal fun DayOfWeek.toShortText(): UiText = UiText.Resource(
    when (this) {
        DayOfWeek.MONDAY -> Res.string.feature_home_day_of_week_monday
        DayOfWeek.TUESDAY -> Res.string.feature_home_day_of_week_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.feature_home_day_of_week_wednesday
        DayOfWeek.THURSDAY -> Res.string.feature_home_day_of_week_thursday
        DayOfWeek.FRIDAY -> Res.string.feature_home_day_of_week_friday
        DayOfWeek.SATURDAY -> Res.string.feature_home_day_of_week_saturday
        DayOfWeek.SUNDAY -> Res.string.feature_home_day_of_week_sunday
    },
)

internal fun Month.toUiText(): UiText = UiText.Resource(
    when (this) {
        Month.JANUARY -> Res.string.feature_home_month_january
        Month.FEBRUARY -> Res.string.feature_home_month_february
        Month.MARCH -> Res.string.feature_home_month_march
        Month.APRIL -> Res.string.feature_home_month_april
        Month.MAY -> Res.string.feature_home_month_may
        Month.JUNE -> Res.string.feature_home_month_june
        Month.JULY -> Res.string.feature_home_month_july
        Month.AUGUST -> Res.string.feature_home_month_august
        Month.SEPTEMBER -> Res.string.feature_home_month_september
        Month.OCTOBER -> Res.string.feature_home_month_october
        Month.NOVEMBER -> Res.string.feature_home_month_november
        Month.DECEMBER -> Res.string.feature_home_month_december
    },
)
