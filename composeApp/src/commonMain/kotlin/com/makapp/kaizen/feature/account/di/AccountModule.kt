package com.makapp.kaizen.feature.account.di

import com.makapp.kaizen.feature.account.ui.account.AccountUiStateConverter
import com.makapp.kaizen.feature.account.ui.account.AccountViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val accountModule = module {
    factoryOf(::AccountUiStateConverter)
    viewModelOf(::AccountViewModel)
}
