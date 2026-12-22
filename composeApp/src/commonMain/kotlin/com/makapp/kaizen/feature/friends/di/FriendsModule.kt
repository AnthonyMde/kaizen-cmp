package com.makapp.kaizen.feature.friends.di

import com.makapp.kaizen.feature.friends.data.InMemoryFriendsRepository
import com.makapp.kaizen.feature.friends.domain.FriendsRepository
import com.makapp.kaizen.feature.friends.ui.FriendsUiStateConverter
import com.makapp.kaizen.feature.friends.ui.FriendsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val friendsModule = module {
    singleOf(::InMemoryFriendsRepository) bind FriendsRepository::class

    factoryOf(::FriendsUiStateConverter)
    viewModelOf(::FriendsViewModel)
}
