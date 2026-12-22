package com.makapp.kaizen.core.fakebackend.di

import com.makapp.kaizen.core.fakebackend.FakeBackend
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val fakeBackendModule = module {
    singleOf(::FakeBackend)
    // For the code outside `data/`, which can't know the fake backend.
    factory<Clock> { get<FakeBackend>().clock }
    factory<TimeZone> { get<FakeBackend>().timeZone }
}
