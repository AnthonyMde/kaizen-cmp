package com.makapp.kaizen.feature.challenge.di

import com.makapp.kaizen.feature.challenge.data.InMemoryChallengesRepository
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val challengeModule = module {
    singleOf(::InMemoryChallengesRepository) bind ChallengesRepository::class
}
