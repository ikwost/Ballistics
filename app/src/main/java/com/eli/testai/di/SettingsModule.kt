package com.eli.testai.di

import com.eli.testai.data.repository.OfflineFirstUserSettingsRepository
import com.eli.testai.data.repository.UserSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {

    @Binds
    @Singleton
    abstract fun bindUserSettingsRepository(
        impl: OfflineFirstUserSettingsRepository
    ): UserSettingsRepository
}
