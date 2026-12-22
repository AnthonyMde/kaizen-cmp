package com.makapp.kaizen.feature.home.di

import com.makapp.kaizen.feature.home.ui.HomeUiStateConverter
import com.makapp.kaizen.feature.home.ui.HomeViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homeModule = module {
    factoryOf(::HomeUiStateConverter)
    viewModelOf(::HomeViewModel)
}
