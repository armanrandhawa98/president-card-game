package com.arman.presidentcardgame.di

import com.arman.presidentcardgame.rules.ClassicRuleSet
import com.arman.presidentcardgame.rules.RuleSet
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object GameModule {

    @Provides
    @Singleton
    fun provideRuleSet(): RuleSet = ClassicRuleSet()
}
