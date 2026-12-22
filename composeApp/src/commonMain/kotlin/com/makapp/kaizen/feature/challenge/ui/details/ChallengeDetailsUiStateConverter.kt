package com.makapp.kaizen.feature.challenge.ui.details

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.component.ConfirmationModalType
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_challenge_details_cancel_pause_button
import kaizen.composeapp.generated.resources.feature_challenge_details_cancel_pause_message
import kaizen.composeapp.generated.resources.feature_challenge_details_cancel_pause_title
import kaizen.composeapp.generated.resources.feature_challenge_details_commitment_invitation
import kaizen.composeapp.generated.resources.feature_challenge_details_completed_message
import kaizen.composeapp.generated.resources.feature_challenge_details_day_closed_error
import kaizen.composeapp.generated.resources.feature_challenge_details_day_unit
import kaizen.composeapp.generated.resources.feature_challenge_details_delete_button
import kaizen.composeapp.generated.resources.feature_challenge_details_delete_message
import kaizen.composeapp.generated.resources.feature_challenge_details_delete_title
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_already_used_error
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_completed
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_done
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_expired_error
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_failure_message
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_life_message
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_paused
import kaizen.composeapp.generated.resources.feature_challenge_details_forget_revived
import kaizen.composeapp.generated.resources.feature_challenge_details_give_up_button
import kaizen.composeapp.generated.resources.feature_challenge_details_give_up_message
import kaizen.composeapp.generated.resources.feature_challenge_details_give_up_title
import kaizen.composeapp.generated.resources.feature_challenge_details_last_day_button
import kaizen.composeapp.generated.resources.feature_challenge_details_last_day_message
import kaizen.composeapp.generated.resources.feature_challenge_details_last_day_title
import kaizen.composeapp.generated.resources.feature_challenge_details_motivation_invitation
import kaizen.composeapp.generated.resources.feature_challenge_details_not_found
import kaizen.composeapp.generated.resources.feature_challenge_details_nothing_to_forget_error
import kaizen.composeapp.generated.resources.feature_challenge_details_pause_button
import kaizen.composeapp.generated.resources.feature_challenge_details_pause_day_closed_error
import kaizen.composeapp.generated.resources.feature_challenge_details_pause_message
import kaizen.composeapp.generated.resources.feature_challenge_details_pause_planned
import kaizen.composeapp.generated.resources.feature_challenge_details_pause_title
import kaizen.composeapp.generated.resources.feature_challenge_details_resume_button
import kaizen.composeapp.generated.resources.feature_challenge_details_resume_message
import kaizen.composeapp.generated.resources.feature_challenge_details_resume_title
import kaizen.composeapp.generated.resources.feature_challenge_details_sheet_cancel_pause_button
import kaizen.composeapp.generated.resources.feature_challenge_details_sheet_pause_button
import kaizen.composeapp.generated.resources.feature_challenge_details_sheet_resume_button
import kaizen.composeapp.generated.resources.feature_challenge_details_status_completed
import kaizen.composeapp.generated.resources.feature_challenge_details_status_failed
import kaizen.composeapp.generated.resources.feature_challenge_details_status_given_up
import kaizen.composeapp.generated.resources.feature_challenge_details_status_ongoing
import kaizen.composeapp.generated.resources.feature_challenge_details_status_paused
import kaizen.composeapp.generated.resources.feature_challenge_details_today_time_left
import kaizen.composeapp.generated.resources.feature_challenge_details_undo_failure_button
import kaizen.composeapp.generated.resources.feature_challenge_details_undo_failure_last_day_message
import kaizen.composeapp.generated.resources.feature_challenge_details_undo_failure_message
import kaizen.composeapp.generated.resources.feature_challenge_details_undo_failure_title
import kaizen.composeapp.generated.resources.feature_challenge_details_wrong_status_error
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.StringResource

/** The deadline of today shows from the evening: 20:00 for a day that ends at 04:00. */
private val DeadlineShownWithin = 8.hours

private val StartDateFormat = LocalDate.Format {
    day()
    char('/')
    monthNumber()
    char('/')
    year()
}

internal class ChallengeDetailsUiStateConverter(private val clock: Clock) {

    fun toUiState(
        viewModelState: ChallengeDetailsViewModelState,
        challenge: Observed<Challenge>,
        todayEndsAt: Instant,
        isOwner: Boolean,
    ): ChallengeDetailsUiState {
        // The deletion is observed before the screen leaves: it would flash "not found".
        val error = challenge.error.takeUnless {
            viewModelState.isLeavingAfterDeletion && it == ChallengeError.NotFound
        }
        val value = challenge.value
        val content = when {
            error == ChallengeError.NotFound -> ChallengeDetailsContentState.NotFound
            value != null -> toLoaded(viewModelState, value, todayEndsAt, isOwner)
            error != null -> ChallengeDetailsContentState.Unavailable
            else -> ChallengeDetailsContentState.Placeholder
        }

        return ChallengeDetailsUiState(
            isOffline = error == CommonError.NetworkUnreachable,
            loadError = error
                ?.takeUnless { it == CommonError.NetworkUnreachable }
                ?.toChallengeUiText(),
            content = content,
        )
    }

    fun toErrorEvent(error: KError): ChallengeDetailsEvent =
        ChallengeDetailsEvent.ShowError(error.toChallengeUiText())

    fun toCompletedEvent(): ChallengeDetailsEvent = ChallengeDetailsEvent.ShowSuccess(
        UiText.Resource(Res.string.feature_challenge_details_completed_message),
    )

    fun toForgetSuccessEvent(
        updated: KResult<Challenge>,
        wasFailed: Boolean,
    ): ChallengeDetailsEvent {
        val status = (updated as? KResult.Success)?.value?.status
        val message = when {
            status == null -> Res.string.feature_challenge_details_forget_done
            status == ChallengeStatus.Completed -> Res.string.feature_challenge_details_forget_completed
            status == ChallengeStatus.Paused -> Res.string.feature_challenge_details_forget_paused
            wasFailed -> Res.string.feature_challenge_details_forget_revived
            else -> Res.string.feature_challenge_details_forget_done
        }

        return ChallengeDetailsEvent.ShowSuccess(UiText.Resource(message))
    }

    private fun toLoaded(
        viewModelState: ChallengeDetailsViewModelState,
        challenge: Challenge,
        todayEndsAt: Instant,
        isOwner: Boolean,
    ): ChallengeDetailsContentState.Loaded {
        val status = challenge.status
        val isOngoingOrPaused = status is ChallengeStatus.Ongoing || status == ChallengeStatus.Paused
        val isEditable = isOwner && isOngoingOrPaused
        val isStatusSheetOpen = viewModelState.overlay == ChallengeDetailsOverlay.StatusSheet
        val confirmation = viewModelState.overlay as? ChallengeDetailsOverlay.Confirmation

        return ChallengeDetailsContentState.Loaded(
            name = challenge.name,
            canRename = isEditable,
            canDelete = isOwner,
            dashboard = toDashboard(challenge, isEditable),
            today = (status as? ChallengeStatus.Ongoing)
                ?.takeIf { isOwner }
                ?.let { toToday(challenge, it, viewModelState.isSavingToday) },
            forget = challenge.forgettableUntil?.let {
                toForget(status, it, viewModelState.isForgetting)
            },
            commitment = toTextBox(
                text = challenge.commitment,
                invitation = Res.string.feature_challenge_details_commitment_invitation,
                isEditable = isEditable,
            ),
            motivation = toTextBox(
                text = challenge.motivation,
                invitation = Res.string.feature_challenge_details_motivation_invitation,
                isEditable = isEditable,
            ),
            statusSheet = if (isStatusSheetOpen && isEditable) {
                StatusSheetState(change = toStatusChange(challenge))
            } else {
                null
            },
            dialog = confirmation?.let { toDialog(it, challenge, todayEndsAt) },
        )
    }

    private fun toDashboard(challenge: Challenge, isEditable: Boolean): DashboardState {
        val status = challenge.status
        val isPausePlanned = status is ChallengeStatus.Ongoing && status.isPausePlanned

        return DashboardState(
            startDate = StartDateFormat.format(challenge.startDate),
            dayNumber = challenge.dayNumber,
            dayUnit = UiText.Plural(
                res = Res.plurals.feature_challenge_details_day_unit,
                quantity = challenge.dayNumber,
            ),
            yearProgress = challenge.dayNumber.toFloat() / Challenge.LAST_DAY,
            lives = if (challenge.isTrueKaizen) null else toLives(challenge, isEditable),
            statusLabel = UiText.Resource(getStatusLabel(status)),
            isStatusMuted = when (status) {
                is ChallengeStatus.Ongoing, ChallengeStatus.Completed -> false
                ChallengeStatus.Paused, ChallengeStatus.Failed, ChallengeStatus.GivenUp -> true
            },
            isStatusClickable = isEditable,
            pauseNotice = if (isPausePlanned) {
                UiText.Resource(Res.string.feature_challenge_details_pause_planned)
            } else {
                null
            },
        )
    }

    private fun toLives(challenge: Challenge, isEditable: Boolean): LivesState {
        val isFailed = challenge.status == ChallengeStatus.Failed
        val canAddLives = isEditable && challenge.maxLives < Challenge.MAX_LIVES

        return LivesState(
            icon = when {
                isFailed -> LivesIcon.BrokenHeart
                canAddLives -> LivesIcon.HeartPlus
                else -> LivesIcon.Heart
            },
            count = if (isFailed) null else "${challenge.remainingLives}/${challenge.maxLives}",
            isClickable = canAddLives,
        )
    }

    private fun getStatusLabel(status: ChallengeStatus): StringResource = when (status) {
        is ChallengeStatus.Ongoing -> Res.string.feature_challenge_details_status_ongoing
        ChallengeStatus.Paused -> Res.string.feature_challenge_details_status_paused
        ChallengeStatus.Completed -> Res.string.feature_challenge_details_status_completed
        ChallengeStatus.Failed -> Res.string.feature_challenge_details_status_failed
        ChallengeStatus.GivenUp -> Res.string.feature_challenge_details_status_given_up
    }

    private fun toToday(
        challenge: Challenge,
        status: ChallengeStatus.Ongoing,
        isSaving: Boolean,
    ): TodayState {
        val isDeadlineUseful =
            !status.isDoneToday && status.todayEndsAt - clock.now() <= DeadlineShownWithin

        return TodayState(
            day = status.today,
            isDone = status.isDoneToday,
            isLastDay = challenge.dayNumber == Challenge.LAST_DAY,
            isSaving = isSaving,
            timeLeft = if (isDeadlineUseful) {
                toText(
                    Res.string.feature_challenge_details_today_time_left,
                    getTimeLeft(status.todayEndsAt),
                )
            } else {
                null
            },
        )
    }

    private fun toForget(
        status: ChallengeStatus,
        forgettableUntil: Instant,
        isSubmitting: Boolean,
    ): ForgetState {
        val isFailed = status == ChallengeStatus.Failed
        val message = if (isFailed) {
            Res.string.feature_challenge_details_forget_failure_message
        } else {
            Res.string.feature_challenge_details_forget_life_message
        }

        return ForgetState(
            message = toText(message, getTimeLeft(forgettableUntil)),
            isUndoingFailure = isFailed,
            isSubmitting = isSubmitting,
        )
    }

    private fun toTextBox(
        text: String?,
        invitation: StringResource,
        isEditable: Boolean,
    ): TextBoxState? = when {
        text != null -> TextBoxState(
            text = UiText.Raw(text),
            isInvitation = false,
            isClickable = isEditable,
        )
        isEditable -> TextBoxState(
            text = UiText.Resource(invitation),
            isInvitation = true,
            isClickable = true,
        )
        else -> null
    }

    private fun toStatusChange(challenge: Challenge): StatusChangeState? {
        val status = challenge.status

        return when {
            status == ChallengeStatus.Paused -> StatusChangeState(
                label = UiText.Resource(Res.string.feature_challenge_details_sheet_resume_button),
                action = ChallengeDetailsAction.ResumeClicked,
            )
            status !is ChallengeStatus.Ongoing -> null
            status.isPausePlanned -> StatusChangeState(
                label = UiText.Resource(Res.string.feature_challenge_details_sheet_cancel_pause_button),
                action = ChallengeDetailsAction.CancelPauseClicked,
            )
            // A pause starts the next day, and there is none after the last one.
            challenge.dayNumber == Challenge.LAST_DAY -> null
            else -> StatusChangeState(
                label = UiText.Resource(Res.string.feature_challenge_details_sheet_pause_button),
                action = ChallengeDetailsAction.PauseClicked(status.today),
            )
        }
    }

    private fun toDialog(
        confirmation: ChallengeDetailsOverlay.Confirmation,
        challenge: Challenge,
        todayEndsAt: Instant,
    ): ChallengeDialogState {
        // The dialog keeps the day it opened on: only opening it again can succeed.
        val isPauseTooLate = confirmation.dialog is ChallengeDialog.Pause &&
            confirmation.error == ChallengeError.DayClosed
        val error = if (isPauseTooLate) {
            UiText.Resource(Res.string.feature_challenge_details_pause_day_closed_error)
        } else {
            confirmation.error?.toChallengeUiText()
        }

        fun getState(
            title: StringResource,
            message: UiText,
            confirmLabel: StringResource,
            type: ConfirmationModalType = ConfirmationModalType.Warning,
        ) = ChallengeDialogState(
            title = UiText.Resource(title),
            message = message,
            confirmLabel = UiText.Resource(confirmLabel),
            type = type,
            isSubmitting = confirmation.isSubmitting,
            error = error,
        )

        return when (val dialog = confirmation.dialog) {
            is ChallengeDialog.Pause -> getState(
                title = Res.string.feature_challenge_details_pause_title,
                message = UiText.Resource(Res.string.feature_challenge_details_pause_message),
                confirmLabel = Res.string.feature_challenge_details_pause_button,
            )
            ChallengeDialog.CancelPause -> getState(
                title = Res.string.feature_challenge_details_cancel_pause_title,
                message = UiText.Resource(Res.string.feature_challenge_details_cancel_pause_message),
                confirmLabel = Res.string.feature_challenge_details_cancel_pause_button,
            )
            ChallengeDialog.Resume -> getState(
                title = Res.string.feature_challenge_details_resume_title,
                message = toText(
                    Res.string.feature_challenge_details_resume_message,
                    getTimeLeft(todayEndsAt),
                ),
                confirmLabel = Res.string.feature_challenge_details_resume_button,
            )
            ChallengeDialog.GiveUp -> getState(
                title = Res.string.feature_challenge_details_give_up_title,
                message = UiText.Resource(Res.string.feature_challenge_details_give_up_message),
                confirmLabel = Res.string.feature_challenge_details_give_up_button,
                type = ConfirmationModalType.Danger,
            )
            ChallengeDialog.Delete -> getState(
                title = Res.string.feature_challenge_details_delete_title,
                message = UiText.Resource(Res.string.feature_challenge_details_delete_message),
                confirmLabel = Res.string.feature_challenge_details_delete_button,
                type = ConfirmationModalType.Danger,
            )
            is ChallengeDialog.CheckLastDay -> getState(
                title = Res.string.feature_challenge_details_last_day_title,
                message = UiText.Resource(Res.string.feature_challenge_details_last_day_message),
                confirmLabel = Res.string.feature_challenge_details_last_day_button,
            )
            ChallengeDialog.UndoFailure -> getState(
                title = Res.string.feature_challenge_details_undo_failure_title,
                // Forgetting the last day completes the challenge: no kaizen is left for today.
                message = if (challenge.dayNumber == Challenge.LAST_DAY) {
                    UiText.Resource(Res.string.feature_challenge_details_undo_failure_last_day_message)
                } else {
                    toText(
                        Res.string.feature_challenge_details_undo_failure_message,
                        getTimeLeft(todayEndsAt),
                    )
                },
                confirmLabel = Res.string.feature_challenge_details_undo_failure_button,
            )
        }
    }

    /** "h" and "min" read the same in the three languages of the app. */
    private fun getTimeLeft(until: Instant): String {
        val timeLeft = until - clock.now()

        return if (timeLeft >= 1.hours) {
            "${timeLeft.inWholeHours} h"
        } else {
            "${timeLeft.inWholeMinutes.coerceAtLeast(1)} min"
        }
    }

    private fun toText(res: StringResource, arg: String): UiText =
        UiText.Resource(res, persistentListOf(arg))

    private fun KError.toChallengeUiText(): UiText {
        val res = when (this) {
            ChallengeError.NotFound -> Res.string.feature_challenge_details_not_found
            ChallengeError.DayClosed -> Res.string.feature_challenge_details_day_closed_error
            ChallengeError.WrongStatus -> Res.string.feature_challenge_details_wrong_status_error
            ChallengeError.ForgetExpired -> Res.string.feature_challenge_details_forget_expired_error
            ChallengeError.ForgetAlreadyUsed ->
                Res.string.feature_challenge_details_forget_already_used_error
            ChallengeError.NothingToForget ->
                Res.string.feature_challenge_details_nothing_to_forget_error
            else -> return toUiText()
        }

        return UiText.Resource(res)
    }
}
