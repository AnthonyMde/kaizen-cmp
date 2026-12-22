package com.makapp.kaizen.feature.auth.di

import com.makapp.kaizen.feature.auth.data.InMemoryAccounts
import com.makapp.kaizen.feature.auth.data.InMemoryProfileRepository
import com.makapp.kaizen.feature.auth.data.InMemorySessionRepository
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.auth.ui.AuthDraftStore
import com.makapp.kaizen.feature.auth.ui.createprofile.CreateProfileUiStateConverter
import com.makapp.kaizen.feature.auth.ui.createprofile.CreateProfileViewModel
import com.makapp.kaizen.feature.auth.ui.signin.SignInUiStateConverter
import com.makapp.kaizen.feature.auth.ui.signin.SignInViewModel
import com.makapp.kaizen.feature.auth.ui.signup.SignUpUiStateConverter
import com.makapp.kaizen.feature.auth.ui.signup.SignUpViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val authModule = module {
    singleOf(::InMemoryAccounts)
    singleOf(::InMemorySessionRepository) bind SessionRepository::class
    singleOf(::InMemoryProfileRepository) bind ProfileRepository::class
    singleOf(::AuthDraftStore)

    factoryOf(::SignInUiStateConverter)
    viewModelOf(::SignInViewModel)
    factoryOf(::SignUpUiStateConverter)
    viewModelOf(::SignUpViewModel)
    factoryOf(::CreateProfileUiStateConverter)
    viewModelOf(::CreateProfileViewModel)
}
