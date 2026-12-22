package com.makapp.kaizen.app.di

import com.makapp.kaizen.app.AppUiStateConverter
import com.makapp.kaizen.app.AppViewModel
import com.makapp.kaizen.app.debug.DebugMenuUiStateConverter
import com.makapp.kaizen.app.debug.DebugMenuViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val appModule = module {
    factoryOf(::AppUiStateConverter)
    viewModelOf(::AppViewModel)
    factoryOf(::DebugMenuUiStateConverter)
    viewModelOf(::DebugMenuViewModel)
}
