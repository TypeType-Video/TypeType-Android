package dev.typetype.android.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.typetype.android.data.remote.RemoteControlRepositoryImpl
import dev.typetype.android.domain.remote.RemoteControlRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RemoteControlModule {
    @Binds
    @Singleton
    abstract fun bindRemoteControlRepository(impl: RemoteControlRepositoryImpl): RemoteControlRepository
}
