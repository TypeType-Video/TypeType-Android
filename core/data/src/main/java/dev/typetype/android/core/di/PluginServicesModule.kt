package dev.typetype.android.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.typetype.android.data.services.RemotePluginServicesRepository
import dev.typetype.android.domain.services.PluginServicesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PluginServicesModule {
    @Binds
    @Singleton
    abstract fun bindPluginServicesRepository(impl: RemotePluginServicesRepository): PluginServicesRepository
}
