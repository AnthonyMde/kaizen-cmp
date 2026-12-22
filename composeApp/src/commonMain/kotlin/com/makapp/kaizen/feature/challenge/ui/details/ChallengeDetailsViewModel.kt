package com.makapp.kaizen.feature.challenge.ui.details

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.component.ConfirmationModalType
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

internal class ChallengeDetailsViewModel(
    private val challengeId: String,
    isOwner: Boolean,
    private val challengesRepository: ChallengesRepository,
    private val uiStateConverter: ChallengeDetailsUiStateConverter,
) : ViewModel() {

    private val challenge = challengesRepository.observeChallenge(challengeId).toObserved()

    private val viewModelState = MutableStateFlow(ChallengeDetailsViewModelState())

    /** The time left shown on screen moves with the clock, with no change of the data. */
    private val everySecond: Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(1.seconds)
        }
    }

    val uiState: StateFlow<ChallengeDetailsUiState> = combine(
        viewModelState,
        challenge,
        challengesRepository.observeTodayEndsAt(),
        everySecond,
    ) { state, observed, todayEndsAt, _ ->
        uiStateConverter.toUiState(state, observed, todayEndsAt, isOwner)
    }.stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = ChallengeDetailsUiState(
            isOffline = false,
            loadError = null,
            content = ChallengeDetailsContentState.Loading,
        ),
    )

    private val _events = Channel<ChallengeDetailsEvent>(Channel.BUFFERED)
    val events: Flow<ChallengeDetailsEvent> = _events.receiveAsFlow()

    fun onAction(action: ChallengeDetailsAction) {
        when (action) {
            ChallengeDetailsAction.StatusClicked -> showOverlay(ChallengeDetailsOverlay.StatusSheet)
            ChallengeDetailsAction.StatusSheetDismissed -> closeStatusSheet()
            is ChallengeDetailsAction.PauseClicked -> openDialog(ChallengeDialog.Pause(action.day))
            ChallengeDetailsAction.CancelPauseClicked -> openDialog(ChallengeDialog.CancelPause)
            ChallengeDetailsAction.ResumeClicked -> openDialog(ChallengeDialog.Resume)
            ChallengeDetailsAction.GiveUpClicked -> openDialog(ChallengeDialog.GiveUp)
            ChallengeDetailsAction.DeleteClicked -> openDialog(ChallengeDialog.Delete)
            is ChallengeDetailsAction.TodayToggled -> toggleToday(action)
            is ChallengeDetailsAction.ForgetClicked -> forget(action.undoableFailureEndsAt)
            ChallengeDetailsAction.DialogConfirmed -> confirmDialog()
            ChallengeDetailsAction.DialogDismissed -> dismissDialog()
            ChallengeDetailsAction.BackClicked,
            ChallengeDetailsAction.RenameClicked,
            ChallengeDetailsAction.LivesClicked,
            ChallengeDetailsAction.CommitmentClicked,
            ChallengeDetailsAction.MotivationClicked,
            -> Unit
        }
    }

    private fun showOverlay(overlay: ChallengeDetailsOverlay?) {
        viewModelState.update { it.copy(overlay = overlay) }
    }

    private fun openDialog(dialog: ChallengeDialog) {
        showOverlay(ChallengeDetailsOverlay.Confirmation(dialog))
    }

    // The sheet may report its dismissal after one of its buttons already opened a dialog.
    private fun closeStatusSheet() {
        if (viewModelState.value.overlay == ChallengeDetailsOverlay.StatusSheet) showOverlay(null)
    }

    private fun dismissDialog() {
        val confirmation = viewModelState.value.overlay as? ChallengeDetailsOverlay.Confirmation

        if (confirmation?.isSubmitting == false) showOverlay(null)
    }

    private fun toggleToday(action: ChallengeDetailsAction.TodayToggled) {
        if (viewModelState.value.isSavingToday) return

        if (action.isDone && action.isLastDay) {
            openDialog(ChallengeDialog.CheckLastDay(action.day))
            return
        }

        viewModelState.update { it.copy(isSavingToday = true) }
        viewModelScope.launch {
            val result = challengesRepository.setDone(challengeId, action.day, action.isDone)

            viewModelState.update { it.copy(isSavingToday = false) }
            if (result is KResult.Failure) showError(result.error)
        }
    }

    private fun forget(undoableFailureEndsAt: Instant?) {
        if (viewModelState.value.isForgetting) return

        // Undoing a failure leaves only the rest of the day for today's kaizen: it is confirmed.
        if (undoableFailureEndsAt != null) {
            openDialog(ChallengeDialog.UndoFailure(undoableFailureEndsAt))
            return
        }

        viewModelState.update { it.copy(isForgetting = true) }
        viewModelScope.launch {
            when (val result = challengesRepository.forgetMissedDay(challengeId)) {
                is KResult.Success -> showForgetSuccess(wasFailed = false)
                is KResult.Failure -> showError(result.error)
            }
            viewModelState.update { it.copy(isForgetting = false) }
        }
    }

    private fun confirmDialog() {
        val confirmation =
            viewModelState.value.overlay as? ChallengeDetailsOverlay.Confirmation ?: return

        if (confirmation.isSubmitting) return

        val dialog = confirmation.dialog
        viewModelState.update {
            it.copy(
                overlay = ChallengeDetailsOverlay.Confirmation(dialog, isSubmitting = true),
                isLeavingAfterDeletion = dialog == ChallengeDialog.Delete,
            )
        }
        viewModelScope.launch {
            when (val result = submit(dialog)) {
                is KResult.Success -> onDialogSucceeded(dialog)
                is KResult.Failure -> viewModelState.update {
                    it.copy(
                        overlay = ChallengeDetailsOverlay.Confirmation(dialog, error = result.error),
                        isLeavingAfterDeletion = false,
                    )
                }
            }
        }
    }

    private suspend fun submit(dialog: ChallengeDialog): KResult<Unit> = when (dialog) {
        is ChallengeDialog.Pause -> challengesRepository.planPause(challengeId, dialog.day)
        ChallengeDialog.CancelPause -> challengesRepository.cancelPlannedPause(challengeId)
        ChallengeDialog.Resume -> challengesRepository.resumeChallenge(challengeId)
        ChallengeDialog.GiveUp -> challengesRepository.giveUpChallenge(challengeId)
        ChallengeDialog.Delete -> challengesRepository.deleteChallenge(challengeId)
        is ChallengeDialog.CheckLastDay ->
            challengesRepository.setDone(challengeId, dialog.day, isDone = true)
        is ChallengeDialog.UndoFailure -> challengesRepository.forgetMissedDay(challengeId)
    }

    private suspend fun onDialogSucceeded(dialog: ChallengeDialog) {
        when (dialog) {
            ChallengeDialog.Delete -> _events.send(ChallengeDetailsEvent.Deleted)
            is ChallengeDialog.CheckLastDay -> _events.send(uiStateConverter.toCompletedEvent())
            is ChallengeDialog.UndoFailure -> showForgetSuccess(wasFailed = true)
            is ChallengeDialog.Pause,
            ChallengeDialog.CancelPause,
            ChallengeDialog.Resume,
            ChallengeDialog.GiveUp,
            -> Unit
        }
        showOverlay(null)
    }

    // What the challenge became depends on rules only the backend knows: it is asked again.
    private suspend fun showForgetSuccess(wasFailed: Boolean) {
        val updated = challengesRepository.observeChallenge(challengeId).first()

        _events.send(uiStateConverter.toForgetSuccessEvent(updated, wasFailed))
    }

    private suspend fun showError(error: KError) {
        _events.send(uiStateConverter.toErrorEvent(error))
    }
}

internal data class ChallengeDetailsViewModelState(
    val overlay: ChallengeDetailsOverlay? = null,
    val isSavingToday: Boolean = false,
    val isForgetting: Boolean = false,
    val isLeavingAfterDeletion: Boolean = false,
)

internal sealed interface ChallengeDetailsOverlay {
    data object StatusSheet : ChallengeDetailsOverlay

    data class Confirmation(
        val dialog: ChallengeDialog,
        val isSubmitting: Boolean = false,
        val error: KError? = null,
    ) : ChallengeDetailsOverlay
}

internal sealed interface ChallengeDialog {
    /** [day] is the one on screen when the dialog opened: confirmed after 04:00, it is refused. */
    data class Pause(val day: LocalDate) : ChallengeDialog
    data object CancelPause : ChallengeDialog
    data object Resume : ChallengeDialog
    data object GiveUp : ChallengeDialog
    data object Delete : ChallengeDialog
    data class CheckLastDay(val day: LocalDate) : ChallengeDialog
    data class UndoFailure(val endsAt: Instant) : ChallengeDialog
}

// region UiState, Action, Event

@Immutable
internal data class ChallengeDetailsUiState(
    val isOffline: Boolean,
    val loadError: UiText?,
    val content: ChallengeDetailsContentState,
)

@Immutable
internal sealed interface ChallengeDetailsContentState {
    data object Loading : ChallengeDetailsContentState

    /** The first load failed: only the message of the failure shows. */
    data object Unavailable : ChallengeDetailsContentState

    data object NotFound : ChallengeDetailsContentState

    data class Loaded(
        val name: String,
        val canRename: Boolean,
        val canDelete: Boolean,
        val dashboard: DashboardState,
        val today: TodayState?,
        val forget: ForgetState?,
        val commitment: TextBoxState?,
        val motivation: TextBoxState?,
        val statusSheet: StatusSheetState?,
        val dialog: ChallengeDialogState?,
    ) : ChallengeDetailsContentState
}

@Immutable
internal data class DashboardState(
    val startDate: String,
    val dayNumber: Int,
    val dayUnit: UiText,
    /** Share of the 365 days reached, from 0 to 1. */
    val progress: Float,
    /** `null` for a true kaizen, which shows its mark instead. */
    val lives: LivesState?,
    val statusLabel: UiText,
    val isStatusMuted: Boolean,
    val isStatusClickable: Boolean,
    val pauseNotice: UiText?,
)

@Immutable
internal data class LivesState(
    val icon: LivesIcon,
    val count: String?,
    val isClickable: Boolean,
)

internal enum class LivesIcon { Heart, HeartPlus, BrokenHeart }

@Immutable
internal data class TodayState(
    val day: LocalDate,
    val isDone: Boolean,
    val isLastDay: Boolean,
    val isSaving: Boolean,
    val timeLeft: UiText?,
)

@Immutable
internal data class ForgetState(
    val message: UiText,
    /** Set when forgetting revives a failed challenge. */
    val undoableFailureEndsAt: Instant?,
    val isSubmitting: Boolean,
)

@Immutable
internal data class TextBoxState(
    val text: UiText,
    val isInvitation: Boolean,
    val isClickable: Boolean,
)

@Immutable
internal data class StatusSheetState(val change: StatusChangeState?)

@Immutable
internal data class StatusChangeState(
    val label: UiText,
    val action: ChallengeDetailsAction,
)

@Immutable
internal data class ChallengeDialogState(
    val title: UiText,
    val message: UiText,
    val confirmLabel: UiText,
    val type: ConfirmationModalType,
    val isSubmitting: Boolean,
    val error: UiText?,
)

@Immutable
internal sealed interface ChallengeDetailsAction {
    data object BackClicked : ChallengeDetailsAction
    data object RenameClicked : ChallengeDetailsAction
    data object DeleteClicked : ChallengeDetailsAction
    data object LivesClicked : ChallengeDetailsAction
    data object CommitmentClicked : ChallengeDetailsAction
    data object MotivationClicked : ChallengeDetailsAction
    data object StatusClicked : ChallengeDetailsAction
    data object StatusSheetDismissed : ChallengeDetailsAction
    data class PauseClicked(val day: LocalDate) : ChallengeDetailsAction
    data object CancelPauseClicked : ChallengeDetailsAction
    data object ResumeClicked : ChallengeDetailsAction
    data object GiveUpClicked : ChallengeDetailsAction
    data class TodayToggled(
        val day: LocalDate,
        val isDone: Boolean,
        val isLastDay: Boolean,
    ) : ChallengeDetailsAction
    data class ForgetClicked(val undoableFailureEndsAt: Instant?) : ChallengeDetailsAction
    data object DialogConfirmed : ChallengeDetailsAction
    data object DialogDismissed : ChallengeDetailsAction
}

internal sealed interface ChallengeDetailsEvent {
    data object Deleted : ChallengeDetailsEvent
    data class ShowError(val message: UiText) : ChallengeDetailsEvent
    data class ShowSuccess(val message: UiText) : ChallengeDetailsEvent
}

// endregion
