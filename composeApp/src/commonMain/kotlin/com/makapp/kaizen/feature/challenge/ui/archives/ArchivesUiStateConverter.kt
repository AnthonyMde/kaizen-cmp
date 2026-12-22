package com.makapp.kaizen.feature.challenge.ui.archives

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_challenge_archives_completed_mark
import kaizen.composeapp.generated.resources.feature_challenge_archives_completed_section_title
import kaizen.composeapp.generated.resources.feature_challenge_archives_day_reached
import kaizen.composeapp.generated.resources.feature_challenge_archives_failed_mark_description
import kaizen.composeapp.generated.resources.feature_challenge_archives_failed_section_title
import kaizen.composeapp.generated.resources.feature_challenge_archives_given_up_mark
import kaizen.composeapp.generated.resources.feature_challenge_archives_given_up_section_title
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource

internal class ArchivesUiStateConverter {

    fun toUiState(challenges: Observed<List<Challenge>>): ArchivesUiState {
        val error = challenges.error
        val sections = challenges.value?.let { toSections(it) }

        return ArchivesUiState(
            isOffline = error == CommonError.NetworkUnreachable,
            loadError = error
                ?.takeUnless { it == CommonError.NetworkUnreachable }
                ?.toUiText(),
            content = when {
                sections == null && error != null -> ArchivesContentState.Unavailable
                sections == null -> ArchivesContentState.Loading
                sections.isEmpty() -> ArchivesContentState.Empty
                else -> ArchivesContentState.Sections(sections.toImmutableList())
            },
        )
    }

    private fun toSections(challenges: List<Challenge>): List<ArchiveSectionState> {
        val archived = challenges.filter { it.isArchived }

        return listOfNotNull(
            toSectionOrNull(
                challenges = archived.filter { it.status == ChallengeStatus.Completed },
                title = Res.string.feature_challenge_archives_completed_section_title,
                end = ArchivedEnd.Completed,
                endLabel = Res.string.feature_challenge_archives_completed_mark,
            ),
            toSectionOrNull(
                challenges = archived.filter { it.status == ChallengeStatus.GivenUp },
                title = Res.string.feature_challenge_archives_given_up_section_title,
                end = ArchivedEnd.GivenUp,
                endLabel = Res.string.feature_challenge_archives_given_up_mark,
            ),
            toSectionOrNull(
                challenges = archived.filter { it.status == ChallengeStatus.Failed },
                title = Res.string.feature_challenge_archives_failed_section_title,
                end = ArchivedEnd.Failed,
                endLabel = Res.string.feature_challenge_archives_failed_mark_description,
            ),
        )
    }

    private fun toSectionOrNull(
        challenges: List<Challenge>,
        title: StringResource,
        end: ArchivedEnd,
        endLabel: StringResource,
    ): ArchiveSectionState? {
        if (challenges.isEmpty()) return null

        return ArchiveSectionState(
            title = UiText.Resource(title),
            rows = challenges
                .map { challenge ->
                    ArchivedChallengeState(
                        id = challenge.id,
                        name = challenge.name,
                        dayReached = UiText.Resource(
                            res = Res.string.feature_challenge_archives_day_reached,
                            args = persistentListOf(challenge.dayNumber),
                        ),
                        isTrueKaizen = challenge.isTrueKaizen,
                        end = end,
                        endLabel = UiText.Resource(endLabel),
                    )
                }
                .toImmutableList(),
        )
    }
}
