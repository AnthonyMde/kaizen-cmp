package com.makapp.kaizen.feature.challenge.ui.archives

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

internal class ArchivesViewModel(
    challengesRepository: ChallengesRepository,
    private val uiStateConverter: ArchivesUiStateConverter,
) : ViewModel() {

    private val challenges = challengesRepository.observeMyChallenges().toObserved()

    val uiState: StateFlow<ArchivesUiState> = challenges
        .map(uiStateConverter::toUiState)
        .stateInWhileSubscribed(
            scope = viewModelScope,
            initialValue = uiStateConverter.toUiState(Observed()),
        )
}

// region UiState, Action

@Immutable
internal data class ArchivesUiState(
    val isOffline: Boolean,
    val loadError: UiText?,
    val content: ArchivesContentState,
)

@Immutable
internal sealed interface ArchivesContentState {
    data object Loading : ArchivesContentState

    /** The first load failed: only the message of the failure shows. */
    data object Unavailable : ArchivesContentState

    data object Empty : ArchivesContentState

    data class Sections(val sections: ImmutableList<ArchiveSectionState>) : ArchivesContentState
}

@Immutable
internal data class ArchiveSectionState(
    val title: UiText,
    val rows: ImmutableList<ArchivedChallengeState>,
)

@Immutable
internal data class ArchivedChallengeState(
    val id: String,
    val name: String,
    val dayReached: UiText,
    val isTrueKaizen: Boolean,
    val end: ArchivedEnd,
    val endLabel: UiText,
)

internal enum class ArchivedEnd { Completed, GivenUp, Failed }

internal sealed interface ArchivesAction {
    data object BackClicked : ArchivesAction
    data class ChallengeClicked(val challengeId: String) : ArchivesAction
}

// endregion
