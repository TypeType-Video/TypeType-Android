package dev.typetype.android.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.typetype.android.data.twitch.RemoteTwitchAccountRepository
import dev.typetype.android.data.twitch.RemoteTwitchLiveAlertsRepository
import dev.typetype.android.data.twitch.RemoteTwitchRepository
import dev.typetype.android.data.twitch.TwitchChatStore
import dev.typetype.android.data.twitch.TwitchLanguageStore
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchChatPreferences
import dev.typetype.android.domain.twitch.TwitchLanguageSettings
import dev.typetype.android.domain.twitch.TwitchLiveAlertsRepository
import dev.typetype.android.domain.twitch.TwitchRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TwitchModule {
    @Binds
    @Singleton
    abstract fun bindTwitchRepository(impl: RemoteTwitchRepository): TwitchRepository

    @Binds
    @Singleton
    abstract fun bindTwitchAccountRepository(impl: RemoteTwitchAccountRepository): TwitchAccountRepository

    @Binds
    @Singleton
    abstract fun bindTwitchLiveAlertsRepository(impl: RemoteTwitchLiveAlertsRepository): TwitchLiveAlertsRepository

    @Binds
    abstract fun bindTwitchChatPreferences(impl: TwitchChatStore): TwitchChatPreferences

    @Binds
    abstract fun bindTwitchLanguageSettings(impl: TwitchLanguageStore): TwitchLanguageSettings
}
