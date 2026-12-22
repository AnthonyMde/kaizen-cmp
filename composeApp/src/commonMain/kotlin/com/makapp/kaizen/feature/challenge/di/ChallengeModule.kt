package com.makapp.kaizen.feature.challenge.di

import com.makapp.kaizen.feature.challenge.data.InMemoryChallengesRepository
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.challenge.ui.archives.ArchivesUiStateConverter
import com.makapp.kaizen.feature.challenge.ui.archives.ArchivesViewModel
import com.makapp.kaizen.feature.challenge.ui.details.ChallengeDetailsUiStateConverter
import com.makapp.kaizen.feature.challenge.ui.details.ChallengeDetailsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val challengeModule = module {
    singleOf(::InMemoryChallengesRepository) bind ChallengesRepository::class

    factoryOf(::ChallengeDetailsUiStateConverter)
    viewModel { (challengeId: String, isOwner: Boolean) ->
        ChallengeDetailsViewModel(challengeId, isOwner, get(), get())
    }
    factoryOf(::ArchivesUiStateConverter)
    viewModelOf(::ArchivesViewModel)
}
