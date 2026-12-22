package com.makapp.kaizen.feature.createchallenge.di

import com.makapp.kaizen.feature.createchallenge.ui.ChallengeDraftStore
import com.makapp.kaizen.feature.createchallenge.ui.commitment.CommitmentUiStateConverter
import com.makapp.kaizen.feature.createchallenge.ui.commitment.CommitmentViewModel
import com.makapp.kaizen.feature.createchallenge.ui.editinfos.EditInfosUiStateConverter
import com.makapp.kaizen.feature.createchallenge.ui.editinfos.EditInfosViewModel
import com.makapp.kaizen.feature.createchallenge.ui.edittext.EditTextUiStateConverter
import com.makapp.kaizen.feature.createchallenge.ui.edittext.EditTextViewModel
import com.makapp.kaizen.feature.createchallenge.ui.infos.InfosUiStateConverter
import com.makapp.kaizen.feature.createchallenge.ui.infos.InfosViewModel
import com.makapp.kaizen.feature.createchallenge.ui.motivation.MotivationViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val createChallengeModule = module {
    singleOf(::ChallengeDraftStore)

    factoryOf(::InfosUiStateConverter)
    viewModelOf(::InfosViewModel)
    viewModelOf(::MotivationViewModel)
    factoryOf(::CommitmentUiStateConverter)
    viewModelOf(::CommitmentViewModel)

    factoryOf(::EditInfosUiStateConverter)
    viewModelOf(::EditInfosViewModel)
    factoryOf(::EditTextUiStateConverter)
    viewModelOf(::EditTextViewModel)
}
