package com.makapp.kaizen.core.fakebackend.di

import com.makapp.kaizen.core.fakebackend.FakeBackend
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val fakeBackendModule = module {
    singleOf(::FakeBackend)
}
