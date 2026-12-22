package com.makapp.kaizen.feature.home.ui

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.getDeadlineText
import com.makapp.kaizen.core.designsystem.getTimeLeftText
import com.makapp.kaizen.core.designsystem.getUndoFailureMessage
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import com.makapp.kaizen.feature.challenge.domain.FriendChallenges
import com.makapp.kaizen.feature.friends.domain.Friend
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_challenge_day_closed_error
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_already_used_error
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_completed
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_done
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_expired_error
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_paused
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_revived
import kaizen.composeapp.generated.resources.core_designsystem_challenge_last_day_button
import kaizen.composeapp.generated.resources.core_designsystem_challenge_last_day_message
import kaizen.composeapp.generated.resources.core_designsystem_challenge_last_day_title
import kaizen.composeapp.generated.resources.core_designsystem_challenge_not_found
import kaizen.composeapp.generated.resources.core_designsystem_challenge_nothing_to_forget_error
import kaizen.composeapp.generated.resources.core_designsystem_challenge_pause_planned
import kaizen.composeapp.generated.resources.core_designsystem_challenge_undo_failure_button
import kaizen.composeapp.generated.resources.core_designsystem_challenge_undo_failure_title
import kaizen.composeapp.generated.resources.core_designsystem_challenge_wrong_status_error
import kaizen.composeapp.generated.resources.feature_home_day
import kaizen.composeapp.generated.resources.feature_home_email_banner_send_button
import kaizen.composeapp.generated.resources.feature_home_email_banner_sent_button
import kaizen.composeapp.generated.resources.feature_home_email_sent_message
import kaizen.composeapp.generated.resources.feature_home_failed
import kaizen.composeapp.generated.resources.feature_home_failed_forgettable
import kaizen.composeapp.generated.resources.feature_home_friend_completed
import kaizen.composeapp.generated.resources.feature_home_friend_done_description
import kaizen.composeapp.generated.resources.feature_home_friend_ended
import kaizen.composeapp.generated.resources.feature_home_friend_failed
import kaizen.composeapp.generated.resources.feature_home_friend_never_started
import kaizen.composeapp.generated.resources.feature_home_friend_not_done_description
import kaizen.composeapp.generated.resources.feature_home_life_lost
import kaizen.composeapp.generated.resources.feature_home_paused
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

internal class HomeUiStateConverter(private val clock: Clock) {

    fun toUiState(
        viewModelState: HomeViewModelState,
        time: HomeTime?,
        account: HomeAccount,
        myChallenges: Observed<List<Challenge>>,
        friends: HomeFriends,
    ): HomeUiState {
        val errors = listOfNotNull(
            account.profile.error,
            account.receivedRequests.error,
            myChallenges.error,
            friends.list.error,
            friends.challenges.error,
        )

        return HomeUiState(
            isOffline = CommonError.NetworkUnreachable in errors,
            header = HomeHeaderState(
                date = time?.today?.toDateState(),
                avatarIndex = account.profile.value?.avatarIndex,
                friendRequestCount = account.receivedRequests.value?.size?.takeIf { it > 0 },
            ),
            emailBanner = if (account.isEmailVerificationPending) {
                toEmailBanner(viewModelState.verificationEmail)
            } else {
                null
            },
            myChallenges = toMyChallenges(viewModelState, myChallenges),
            friends = toFriends(friends),
            dialog = if (viewModelState.confirmation != null && time != null) {
                toDialog(viewModelState.confirmation, time.todayEndsAt)
            } else {
                null
            },
        )
    }

    fun toErrorEvent(error: KError): HomeEvent = HomeEvent.ShowError(error.toChallengeUiText())

    fun toEmailSentEvent(): HomeEvent =
        HomeEvent.ShowSuccess(UiText.Resource(Res.string.feature_home_email_sent_message))

    fun toForgetSuccessEvent(updated: KResult<Challenge>, wasFailed: Boolean): HomeEvent {
        val status = (updated as? KResult.Success)?.value?.status
        val message = when {
            status == null -> Res.string.core_designsystem_challenge_forget_done
            status == ChallengeStatus.Completed ->
                Res.string.core_designsystem_challenge_forget_completed
            status == ChallengeStatus.Paused ->
                Res.string.core_designsystem_challenge_forget_paused
            wasFailed -> Res.string.core_designsystem_challenge_forget_revived
            else -> Res.string.core_designsystem_challenge_forget_done
        }

        return HomeEvent.ShowSuccess(UiText.Resource(message))
    }

    private fun LocalDate.toDateState() = HomeDateState(
        dayOfWeek = dayOfWeek.toShortText(),
        dayOfMonth = day,
        month = month.toUiText(),
        year = year,
    )

    private fun toEmailBanner(verificationEmail: VerificationEmail) = EmailBannerState(
        buttonLabel = UiText.Resource(
            if (verificationEmail == VerificationEmail.JustSent) {
                Res.string.feature_home_email_banner_sent_button
            } else {
                Res.string.feature_home_email_banner_send_button
            },
        ),
        isSending = verificationEmail == VerificationEmail.Sending,
        isButtonEnabled = verificationEmail == VerificationEmail.Ready,
    )

    private fun toMyChallenges(
        viewModelState: HomeViewModelState,
        challenges: Observed<List<Challenge>>,
    ): MyChallengesState {
        val value = challenges.value
        val error = challenges.error
        val rows = value
            .orEmpty()
            .filter { !it.isArchived }
            .mapNotNull { toMyChallengeOrNull(it, viewModelState) }

        return MyChallengesState(
            loadError = if (value == null) null else error?.toLoadErrorText(),
            content = when {
                rows.isNotEmpty() -> MyChallengesContentState.Loaded(rows.toImmutableList())
                value == null && error == null -> MyChallengesContentState.Loading
                value == null -> MyChallengesContentState.Unavailable
                value.isEmpty() -> MyChallengesContentState.NeverStarted
                else -> MyChallengesContentState.AllEnded
            },
        )
    }

    private fun toMyChallengeOrNull(
        challenge: Challenge,
        viewModelState: HomeViewModelState,
    ): MyChallengeState? {
        val timeLeftToForget = challenge.forgettableUntil?.let { getTimeLeftText(it - clock.now()) }
        val lostLife = timeLeftToForget?.let {
            LostLifeState(
                message = toText(Res.string.feature_home_life_lost, it),
                isForgetting = challenge.id in viewModelState.forgettingIds,
            )
        }

        return when (val status = challenge.status) {
            is ChallengeStatus.Ongoing -> {
                // A check of another day no longer says anything about this one.
                val check = viewModelState.dayChecks[challenge.id]?.takeIf { it.day == status.today }
                val isDone = check?.isDone ?: status.isDoneToday

                MyChallengeState.Ongoing(
                    id = challenge.id,
                    name = challenge.name,
                    isTrueKaizen = challenge.isTrueKaizen,
                    dayLabel = toDayLabel(challenge),
                    today = status.today,
                    isDone = isDone,
                    isLastDay = challenge.dayNumber == Challenge.LAST_DAY,
                    timeLeft = if (isDone) {
                        null
                    } else {
                        getDeadlineText(status.todayEndsAt - clock.now())
                    },
                    pauseNotice = if (status.isPausePlanned) {
                        UiText.Resource(Res.string.core_designsystem_challenge_pause_planned)
                    } else {
                        null
                    },
                    lostLife = lostLife,
                )
            }
            ChallengeStatus.Paused -> MyChallengeState.Paused(
                id = challenge.id,
                name = challenge.name,
                isTrueKaizen = challenge.isTrueKaizen,
                dayLabel = toDayLabel(challenge),
                lostLife = lostLife,
            )
            ChallengeStatus.Completed -> MyChallengeState.Completed(
                id = challenge.id,
                name = challenge.name,
                isTrueKaizen = challenge.isTrueKaizen,
                dayLabel = toDayLabel(challenge),
                isArchiving = challenge.id in viewModelState.archivingIds,
            )
            ChallengeStatus.Failed -> MyChallengeState.Failed(
                id = challenge.id,
                name = challenge.name,
                isTrueKaizen = challenge.isTrueKaizen,
                message = toText(Res.string.feature_home_failed, challenge.dayNumber),
                undoHint = timeLeftToForget?.let {
                    toText(Res.string.feature_home_failed_forgettable, it)
                },
                isLastDay = challenge.dayNumber == Challenge.LAST_DAY,
            )
            // Always archived.
            ChallengeStatus.GivenUp -> null
        }
    }

    private fun toFriends(friends: HomeFriends): HomeFriendsState {
        val list = friends.list.value
        val favorites = list.orEmpty().filter { it.isFavorite }
        val challenges = friends.challenges.value
            ?.associateBy { it.friendId }
            .orEmpty()
        val hasChallengesAnswer = friends.challenges.value != null || friends.challenges.error != null
        val content = when {
            list == null && friends.list.error == null -> HomeFriendsContentState.Loading
            list == null -> HomeFriendsContentState.Unavailable
            list.isEmpty() -> HomeFriendsContentState.NoFriend
            favorites.isEmpty() -> HomeFriendsContentState.NoFavorite
            // Together, not friend by friend: their order depends on the challenges.
            !hasChallengesAnswer -> HomeFriendsContentState.Loading
            else -> HomeFriendsContentState.Loaded(
                friends = favorites
                    .sortedWith(
                        compareBy(
                            { challenges[it.profile.id]?.challenges.isNullOrEmpty() },
                            { getShareOfDone(challenges[it.profile.id]?.challenges.orEmpty()) },
                        ),
                    )
                    .map { toFriend(it, challenges[it.profile.id], friends.challenges.error) }
                    .toImmutableList(),
            )
        }
        val isValueShown = content != HomeFriendsContentState.Unavailable
        val loadError = listOfNotNull(friends.list.error, friends.challenges.error)
            .firstNotNullOfOrNull { it.toLoadErrorText() }

        return HomeFriendsState(
            loadError = if (isValueShown) loadError else null,
            content = content,
        )
    }

    private fun getShareOfDone(challenges: List<Challenge>): Float {
        val nothingLeftCount = challenges.count { challenge ->
            when (val status = challenge.status) {
                is ChallengeStatus.Ongoing -> status.isDoneToday
                else -> true
            }
        }

        return nothingLeftCount.toFloat() / challenges.size
    }

    private fun toFriend(
        friend: Friend,
        friendChallenges: FriendChallenges?,
        challengesError: KError?,
    ): HomeFriendState {
        val name = friend.profile.displayName ?: friend.profile.username

        return HomeFriendState(
            id = friend.profile.id,
            name = name,
            avatarIndex = friend.profile.avatarIndex,
            challenges = when {
                friendChallenges == null && challengesError != null ->
                    FriendChallengesState.Unavailable
                // A friend starred since the last answer.
                friendChallenges == null -> FriendChallengesState.Loading
                friendChallenges.challenges.isNotEmpty() -> FriendChallengesState.Loaded(
                    rows = friendChallenges.challenges
                        .mapNotNull { toFriendChallengeOrNull(it, name) }
                        .sortedBy { it.progress == FriendProgress.Done }
                        .toImmutableList(),
                )
                friendChallenges.hasEndedChallenges -> FriendChallengesState.Empty(
                    toText(Res.string.feature_home_friend_ended, name),
                )
                else -> FriendChallengesState.Empty(
                    toText(Res.string.feature_home_friend_never_started, name),
                )
            },
        )
    }

    private fun toFriendChallengeOrNull(
        challenge: Challenge,
        friendName: String,
    ): FriendChallengeState? {
        fun getState(
            progress: FriendProgress,
            dayLabel: UiText? = toDayLabel(challenge),
            note: UiText? = null,
            progressDescription: UiText? = null,
        ) = FriendChallengeState(
            id = challenge.id,
            name = challenge.name,
            isTrueKaizen = challenge.isTrueKaizen,
            progress = progress,
            dayLabel = dayLabel,
            note = note,
            progressDescription = progressDescription,
        )

        return when (val status = challenge.status) {
            is ChallengeStatus.Ongoing -> if (status.isDoneToday) {
                getState(
                    progress = FriendProgress.Done,
                    progressDescription =
                        UiText.Resource(Res.string.feature_home_friend_done_description),
                )
            } else {
                getState(
                    progress = FriendProgress.NotDone,
                    progressDescription =
                        UiText.Resource(Res.string.feature_home_friend_not_done_description),
                )
            }
            ChallengeStatus.Paused -> getState(
                progress = FriendProgress.Paused,
                note = UiText.Resource(Res.string.feature_home_paused),
            )
            ChallengeStatus.Completed -> getState(
                progress = FriendProgress.Done,
                note = toText(Res.string.feature_home_friend_completed, friendName),
            )
            ChallengeStatus.Failed -> getState(
                progress = FriendProgress.Failed,
                // The note already says it.
                dayLabel = null,
                note = toText(
                    Res.string.feature_home_friend_failed,
                    friendName,
                    challenge.dayNumber,
                ),
            )
            // Never shown to a friend.
            ChallengeStatus.GivenUp -> null
        }
    }

    private fun toDayLabel(challenge: Challenge): UiText =
        toText(Res.string.feature_home_day, challenge.dayNumber)

    private fun toDialog(confirmation: HomeConfirmation, todayEndsAt: Instant): HomeDialogState {
        fun getState(title: StringResource, message: UiText, confirmLabel: StringResource) =
            HomeDialogState(
                title = UiText.Resource(title),
                message = message,
                confirmLabel = UiText.Resource(confirmLabel),
                isSubmitting = confirmation.isSubmitting,
                error = confirmation.error?.toChallengeUiText(),
            )

        return when (val dialog = confirmation.dialog) {
            is HomeDialog.CheckLastDay -> getState(
                title = Res.string.core_designsystem_challenge_last_day_title,
                message = UiText.Resource(Res.string.core_designsystem_challenge_last_day_message),
                confirmLabel = Res.string.core_designsystem_challenge_last_day_button,
            )
            is HomeDialog.UndoFailure -> getState(
                title = Res.string.core_designsystem_challenge_undo_failure_title,
                message = getUndoFailureMessage(dialog.isLastDay, todayEndsAt - clock.now()),
                confirmLabel = Res.string.core_designsystem_challenge_undo_failure_button,
            )
        }
    }

    private fun toText(res: StringResource, vararg args: Any): UiText =
        UiText.Resource(res, persistentListOf(*args))

    /** `null` offline: the banner says it for every part. */
    private fun KError.toLoadErrorText(): UiText? =
        if (this == CommonError.NetworkUnreachable) null else toUiText()

    private fun KError.toChallengeUiText(): UiText {
        val res = when (this) {
            ChallengeError.NotFound -> Res.string.core_designsystem_challenge_not_found
            ChallengeError.DayClosed -> Res.string.core_designsystem_challenge_day_closed_error
            ChallengeError.WrongStatus -> Res.string.core_designsystem_challenge_wrong_status_error
            ChallengeError.ForgetExpired ->
                Res.string.core_designsystem_challenge_forget_expired_error
            ChallengeError.ForgetAlreadyUsed ->
                Res.string.core_designsystem_challenge_forget_already_used_error
            ChallengeError.NothingToForget ->
                Res.string.core_designsystem_challenge_nothing_to_forget_error
            else -> return toUiText()
        }

        return UiText.Resource(res)
    }
}
