package com.makapp.kaizen.app.di

import com.makapp.kaizen.core.fakebackend.di.fakeBackendModule
import com.makapp.kaizen.feature.account.di.accountModule
import com.makapp.kaizen.feature.auth.di.authModule
import com.makapp.kaizen.feature.challenge.di.challengeModule
import com.makapp.kaizen.feature.createchallenge.di.createChallengeModule
import com.makapp.kaizen.feature.friends.di.friendsModule
import com.makapp.kaizen.feature.home.di.homeModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(config: KoinAppDeclaration = {}) {
    startKoin {
        config()
        modules(
            appModule,
            fakeBackendModule,
            authModule,
            homeModule,
            challengeModule,
            createChallengeModule,
            friendsModule,
            accountModule,
        )
    }
}
