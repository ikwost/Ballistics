package com.eli.testai.di

import android.content.Context
import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.data.repository.OfflineFirstTargetRepository
import com.eli.testai.data.repository.TargetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTargetRepository(
        impl: OfflineFirstTargetRepository
    ): TargetRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTargetDatabase(
        @ApplicationContext context: Context
    ): TargetDatabase {
        return TargetDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideTargetDao(
        database: TargetDatabase
    ): TargetDao {
        return database.targetDao()
    }
}
