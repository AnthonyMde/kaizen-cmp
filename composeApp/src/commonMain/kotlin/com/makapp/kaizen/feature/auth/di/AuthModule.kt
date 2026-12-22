package com.makapp.kaizen.feature.auth.di

import com.makapp.kaizen.feature.auth.data.InMemorySessionRepository
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val authModule = module {
    singleOf(::InMemorySessionRepository) bind SessionRepository::class
}
