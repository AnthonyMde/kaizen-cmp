package com.makapp.kaizen.feature.home.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.clockTicks
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.challenge.domain.FriendChallenges
import com.makapp.kaizen.feature.friends.domain.Friend
import com.makapp.kaizen.feature.friends.domain.FriendsRepository
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModel(
    private val sessionRepository: SessionRepository,
    profileRepository: ProfileRepository,
    private val challengesRepository: ChallengesRepository,
    friendsRepository: FriendsRepository,
    private val uiStateConverter: HomeUiStateConverter,
) : ViewModel() {

    private val viewModelState = MutableStateFlow(HomeViewModelState())

    private val time: Flow<HomeTime> = combine(
        challengesRepository.observeToday(),
        challengesRepository.observeTodayEndsAt(),
        clockTicks,
    ) { today, todayEndsAt, _ -> HomeTime(today, todayEndsAt) }

    private val account: Flow<HomeAccount> = combine(
        profileRepository.observeProfile().toObserved(),
        friendsRepository.observeReceivedRequests().toObserved(),
        sessionRepository.isEmailVerificationPending,
        ::HomeAccount,
    )

    private val myChallenges: StateFlow<Observed<List<Challenge>>> = challengesRepository
        .observeMyChallenges()
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, Observed())

    private val friendList: StateFlow<Observed<List<Friend>>> = friendsRepository
        .observeFriends()
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, Observed())

    private val friendsChallenges: Flow<Observed<List<FriendChallenges>>> = friendList
        .mapNotNull { friends ->
            friends.value
                ?.filter { it.isFavorite }
                ?.map { it.profile.id }
        }
        .distinctUntilChanged()
        .flatMapLatest { challengesRepository.observeFriendsChallenges(it) }
        .toObserved()

    private val friends: Flow<HomeFriends> = combine(friendList, friendsChallenges, ::HomeFriends)

    val uiState: StateFlow<HomeUiState> = combine(
        viewModelState,
        time,
        account,
        myChallenges,
        friends,
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            time = null,
            account = HomeAccount(
                profile = Observed(),
                receivedRequests = Observed(),
                isEmailVerificationPending = false,
            ),
            myChallenges = Observed(),
            friends = HomeFriends(list = Observed(), challenges = Observed()),
        ),
    )

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.ScreenStarted -> refreshSession()
            HomeAction.SendEmailClicked -> sendVerificationEmail()
            is HomeAction.DoneToggled -> toggleDone(action)
            is HomeAction.ForgetClicked -> forget(action.challengeId)
            is HomeAction.UndoFailureClicked ->
                openDialog(HomeDialog.UndoFailure(action.challengeId, action.isLastDay))
            is HomeAction.ArchiveClicked -> archive(action.challengeId)
            HomeAction.DialogConfirmed -> confirmDialog()
            HomeAction.DialogDismissed -> dismissDialog()
            HomeAction.AccountClicked,
            HomeAction.CreateChallengeClicked,
            HomeAction.AddFriendClicked,
            HomeAction.ChooseFavoritesClicked,
            is HomeAction.MyChallengeClicked,
            is HomeAction.FriendChallengeClicked,
            -> Unit
        }
    }

    private fun refreshSession() {
        // A failure stays silent: nobody asked for it, and the next return to the app tries again.
        viewModelScope.launch { sessionRepository.refreshSession() }
    }

    private fun sendVerificationEmail() {
        if (viewModelState.value.verificationEmail != VerificationEmail.Ready) return

        setVerificationEmail(VerificationEmail.Sending)
        viewModelScope.launch {
            when (val result = sessionRepository.sendVerificationEmail()) {
                is KResult.Success -> {
                    setVerificationEmail(VerificationEmail.JustSent)
                    _events.send(uiStateConverter.toEmailSentEvent())
                    delay(EmailResendDelay)
                }
                is KResult.Failure -> showError(result.error)
            }
            setVerificationEmail(VerificationEmail.Ready)
        }
    }

    private fun setVerificationEmail(verificationEmail: VerificationEmail) {
        viewModelState.update { it.copy(verificationEmail = verificationEmail) }
    }

    private fun toggleDone(action: HomeAction.DoneToggled) {
        if (action.isDone && action.isLastDay) {
            openDialog(HomeDialog.CheckLastDay(action.challengeId, action.day))
            return
        }

        val isAlreadySaving = action.challengeId in viewModelState.value.dayChecks
        val check = DayCheck(action.day, action.isDone)

        viewModelState.update { it.copy(dayChecks = it.dayChecks + (action.challengeId to check)) }
        // The save in progress sends this tap next: two requests at once could arrive in the wrong
        // order, and leave the day as the first tap wanted it.
        if (!isAlreadySaving) viewModelScope.launch { saveDayCheck(action.challengeId) }
    }

    private suspend fun saveDayCheck(challengeId: String) {
        while (true) {
            val check = viewModelState.value.dayChecks[challengeId] ?: return
            val result = challengesRepository.setDone(challengeId, check.day, check.isDone)

            if (result is KResult.Success) awaitObserved(challengeId, check)
            if (viewModelState.value.dayChecks[challengeId] == check) {
                viewModelState.update { it.copy(dayChecks = it.dayChecks - challengeId) }
                if (result is KResult.Failure) showError(result.error)
                return
            }
        }
    }

    /**
     * The request can answer before the list changes: dropped at once, the check would show the box
     * back to its old value for a moment. Another tap ends the wait.
     */
    private suspend fun awaitObserved(challengeId: String, check: DayCheck) {
        combine(viewModelState, myChallenges) { state, challenges ->
            val status = challenges.value
                ?.find { it.id == challengeId }
                ?.status

            when {
                state.dayChecks[challengeId] != check -> true
                status !is ChallengeStatus.Ongoing -> true
                status.today != check.day -> true
                else -> status.isDoneToday == check.isDone
            }
        }.first { it }
    }

    private fun forget(challengeId: String) {
        if (challengeId in viewModelState.value.forgettingIds) return

        viewModelState.update { it.copy(forgettingIds = it.forgettingIds + challengeId) }
        viewModelScope.launch {
            when (val result = challengesRepository.forgetMissedDay(challengeId)) {
                is KResult.Success -> showForgetSuccess(challengeId, wasFailed = false)
                is KResult.Failure -> showError(result.error)
            }
            viewModelState.update { it.copy(forgettingIds = it.forgettingIds - challengeId) }
        }
    }

    private fun archive(challengeId: String) {
        if (challengeId in viewModelState.value.archivingIds) return

        viewModelState.update { it.copy(archivingIds = it.archivingIds + challengeId) }
        viewModelScope.launch {
            val result = challengesRepository.dismissCompletion(challengeId)

            // On a success the button stays locked until the card leaves.
            if (result is KResult.Failure) {
                viewModelState.update { it.copy(archivingIds = it.archivingIds - challengeId) }
                showError(result.error)
            }
        }
    }

    private fun openDialog(dialog: HomeDialog) {
        viewModelState.update { it.copy(confirmation = HomeConfirmation(dialog)) }
    }

    private fun dismissDialog() {
        // The answer to a request in progress would open the dialog again.
        if (viewModelState.value.confirmation?.isSubmitting == true) return

        viewModelState.update { it.copy(confirmation = null) }
    }

    private fun confirmDialog() {
        val confirmation = viewModelState.value.confirmation

        if (confirmation == null || confirmation.isSubmitting) return

        val dialog = confirmation.dialog
        viewModelState.update {
            it.copy(confirmation = HomeConfirmation(dialog, isSubmitting = true))
        }
        viewModelScope.launch {
            val result = when (dialog) {
                is HomeDialog.CheckLastDay ->
                    challengesRepository.setDone(dialog.challengeId, dialog.day, isDone = true)
                is HomeDialog.UndoFailure ->
                    challengesRepository.forgetMissedDay(dialog.challengeId)
            }

            when (result) {
                is KResult.Success -> {
                    viewModelState.update { it.copy(confirmation = null) }
                    // After the last day, the congratulation card says it.
                    if (dialog is HomeDialog.UndoFailure) {
                        showForgetSuccess(dialog.challengeId, wasFailed = true)
                    }
                }
                is KResult.Failure -> viewModelState.update {
                    it.copy(confirmation = HomeConfirmation(dialog, error = result.error))
                }
            }
        }
    }

    // What the challenge became depends on rules only the backend knows: it is asked again.
    private suspend fun showForgetSuccess(challengeId: String, wasFailed: Boolean) {
        val updated = challengesRepository.observeChallenge(challengeId).first()

        _events.send(uiStateConverter.toForgetSuccessEvent(updated, wasFailed))
    }

    private suspend fun showError(error: KError) {
        _events.send(uiStateConverter.toErrorEvent(error))
    }

    private companion object {
        val EmailResendDelay = 1.minutes
    }
}

internal data class HomeViewModelState(
    val verificationEmail: VerificationEmail = VerificationEmail.Ready,
    val dayChecks: Map<String, DayCheck> = emptyMap(),
    val forgettingIds: Set<String> = emptySet(),
    val archivingIds: Set<String> = emptySet(),
    val confirmation: HomeConfirmation? = null,
)

internal enum class VerificationEmail { Ready, Sending, JustSent }

internal data class DayCheck(val day: LocalDate, val isDone: Boolean)

internal data class HomeConfirmation(
    val dialog: HomeDialog,
    val isSubmitting: Boolean = false,
    val error: KError? = null,
)

internal sealed interface HomeDialog {
    val challengeId: String

    data class CheckLastDay(override val challengeId: String, val day: LocalDate) : HomeDialog
    data class UndoFailure(override val challengeId: String, val isLastDay: Boolean) : HomeDialog
}

internal data class HomeTime(val today: LocalDate, val todayEndsAt: Instant)

internal data class HomeAccount(
    val profile: Observed<Profile>,
    val receivedRequests: Observed<List<Profile>>,
    val isEmailVerificationPending: Boolean,
)

internal data class HomeFriends(
    val list: Observed<List<Friend>>,
    val challenges: Observed<List<FriendChallenges>>,
)

// region UiState, Action, Event

@Immutable
internal data class HomeUiState(
    val isOffline: Boolean,
    val header: HomeHeaderState,
    val emailBanner: EmailBannerState?,
    val myChallenges: MyChallengesState,
    val friends: HomeFriendsState,
    val dialog: HomeDialogState?,
)

@Immutable
internal data class HomeHeaderState(
    val date: HomeDateState?,
    val avatarIndex: Int?,
    val friendRequestCount: Int?,
)

@Immutable
internal data class HomeDateState(
    val dayOfWeek: UiText,
    val dayOfMonth: Int,
    val month: UiText,
    val year: Int,
)

@Immutable
internal data class EmailBannerState(
    val buttonLabel: UiText,
    val isSending: Boolean,
    val isButtonEnabled: Boolean,
)

@Immutable
internal data class MyChallengesState(
    val loadError: UiText?,
    val content: MyChallengesContentState,
)

@Immutable
internal sealed interface MyChallengesContentState {
    data object Loading : MyChallengesContentState
    data object Unavailable : MyChallengesContentState
    data object NeverStarted : MyChallengesContentState
    data object AllEnded : MyChallengesContentState
    data class Loaded(val rows: ImmutableList<MyChallengeState>) : MyChallengesContentState
}

@Immutable
internal sealed interface MyChallengeState {
    val id: String
    val name: String
    val isTrueKaizen: Boolean

    data class Ongoing(
        override val id: String,
        override val name: String,
        override val isTrueKaizen: Boolean,
        val dayLabel: UiText,
        val today: LocalDate,
        val isDone: Boolean,
        val isLastDay: Boolean,
        val timeLeft: UiText?,
        val pauseNotice: UiText?,
        val lostLife: LostLifeState?,
    ) : MyChallengeState

    data class Paused(
        override val id: String,
        override val name: String,
        override val isTrueKaizen: Boolean,
        val dayLabel: UiText,
        val lostLife: LostLifeState?,
    ) : MyChallengeState

    data class Completed(
        override val id: String,
        override val name: String,
        override val isTrueKaizen: Boolean,
        val dayLabel: UiText,
        val isArchiving: Boolean,
    ) : MyChallengeState

    data class Failed(
        override val id: String,
        override val name: String,
        override val isTrueKaizen: Boolean,
        val message: UiText,
        val undoHint: UiText?,
        val isLastDay: Boolean,
    ) : MyChallengeState
}

@Immutable
internal data class LostLifeState(
    val message: UiText,
    val isForgetting: Boolean,
)

@Immutable
internal data class HomeFriendsState(
    val loadError: UiText?,
    val content: HomeFriendsContentState,
)

@Immutable
internal sealed interface HomeFriendsContentState {
    data object Loading : HomeFriendsContentState
    data object Unavailable : HomeFriendsContentState
    data object NoFriend : HomeFriendsContentState
    data object NoFavorite : HomeFriendsContentState
    data class Loaded(val friends: ImmutableList<HomeFriendState>) : HomeFriendsContentState
}

@Immutable
internal data class HomeFriendState(
    val id: String,
    val name: String,
    val avatarIndex: Int,
    val challenges: FriendChallengesState,
)

@Immutable
internal sealed interface FriendChallengesState {
    data object Loading : FriendChallengesState
    data object Unavailable : FriendChallengesState
    data class Empty(val message: UiText) : FriendChallengesState
    data class Loaded(val rows: ImmutableList<FriendChallengeState>) : FriendChallengesState
}

@Immutable
internal data class FriendChallengeState(
    val id: String,
    val name: String,
    val isTrueKaizen: Boolean,
    val progress: FriendProgress,
    val dayLabel: UiText?,
    val note: UiText?,
    val progressDescription: UiText?,
)

internal enum class FriendProgress { NotDone, Done, Paused, Failed }

@Immutable
internal data class HomeDialogState(
    val title: UiText,
    val message: UiText,
    val confirmLabel: UiText,
    val isSubmitting: Boolean,
    val error: UiText?,
)

internal sealed interface HomeAction {
    data object ScreenStarted : HomeAction
    data object AccountClicked : HomeAction
    data object SendEmailClicked : HomeAction
    data object CreateChallengeClicked : HomeAction
    data class MyChallengeClicked(val challengeId: String) : HomeAction
    data class DoneToggled(
        val challengeId: String,
        val day: LocalDate,
        val isDone: Boolean,
        val isLastDay: Boolean,
    ) : HomeAction
    data class ForgetClicked(val challengeId: String) : HomeAction
    data class UndoFailureClicked(val challengeId: String, val isLastDay: Boolean) : HomeAction
    data class ArchiveClicked(val challengeId: String) : HomeAction
    data object AddFriendClicked : HomeAction
    data object ChooseFavoritesClicked : HomeAction
    data class FriendChallengeClicked(val challengeId: String) : HomeAction
    data object DialogConfirmed : HomeAction
    data object DialogDismissed : HomeAction
}

internal sealed interface HomeEvent {
    data class ShowError(val message: UiText) : HomeEvent
    data class ShowSuccess(val message: UiText) : HomeEvent
}

// endregion
