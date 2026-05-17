package com.solarscope.core.database.di

import android.content.Context
import androidx.room.Room
import com.solarscope.core.common.Constants
import com.solarscope.core.database.SolarDatabase
import com.solarscope.core.database.dao.LocationDao
import com.solarscope.core.database.preferences.UserPreferencesRepositoryImpl
import com.solarscope.core.database.repository.SolarRepositoryImpl
import com.solarscope.core.domain.repository.SolarRepository
import com.solarscope.core.domain.repository.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SolarDatabase =
        Room.databaseBuilder(context, SolarDatabase::class.java, Constants.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideLocationDao(database: SolarDatabase): LocationDao = database.locationDao()

    @Provides @Singleton
    fun providePreferencesRepository(
        @ApplicationContext context: Context
    ): UserPreferencesRepository = UserPreferencesRepositoryImpl(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindSolarRepository(impl: SolarRepositoryImpl): SolarRepository
}
