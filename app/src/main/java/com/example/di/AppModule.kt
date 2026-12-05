package com.example.di

import android.content.Context
import com.example.ai.FirebaseFoodPhotoCalorieAnalyzer
import com.example.ai.FoodPhotoCalorieAnalyzer
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.FoodCatalogDao
import com.example.data.local.FoodEntryDao
import com.example.data.local.StepsDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserProfileDao
import com.example.data.local.WeightEntryDao
import com.example.data.repository.CalorieFitRepository
import com.example.sensors.StepCounterManager
import com.example.sensors.StepTrackingCoordinator
import com.example.widget.CalorieFitWidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCalorieFitDatabase(
        @ApplicationContext context: Context
    ): CalorieFitDatabase = CalorieFitDatabase.getInstance(context)

    @Provides
    fun provideFoodEntryDao(database: CalorieFitDatabase): FoodEntryDao =
        database.foodEntryDao()

    @Provides
    fun provideWeightEntryDao(database: CalorieFitDatabase): WeightEntryDao =
        database.weightEntryDao()

    @Provides
    fun provideStepsDao(database: CalorieFitDatabase): StepsDao =
        database.stepsDao()

    @Provides
    fun provideFoodCatalogDao(database: CalorieFitDatabase): FoodCatalogDao =
        database.foodCatalogDao()

    @Provides
    fun provideUserProfileDao(database: CalorieFitDatabase): UserProfileDao =
        database.userProfileDao()

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        @ApplicationContext context: Context
    ): UserPreferencesRepository = UserPreferencesRepository(context)

    @Provides
    @Singleton
    fun provideCalorieFitRepository(
        @ApplicationContext context: Context,
        foodEntryDao: FoodEntryDao,
        weightEntryDao: WeightEntryDao,
        stepsDao: StepsDao,
        preferencesRepository: UserPreferencesRepository,
        foodCatalogDao: FoodCatalogDao,
        userProfileDao: UserProfileDao
    ): CalorieFitRepository = CalorieFitRepository(
        foodEntryDao = foodEntryDao,
        weightEntryDao = weightEntryDao,
        stepsDao = stepsDao,
        preferencesRepository = preferencesRepository,
        foodCatalogDao = foodCatalogDao,
        userProfileDao = userProfileDao,
        onWidgetDataChanged = { CalorieFitWidgetUpdater.scheduleAsyncUpdate(context) }
    )

    @Provides
    @Singleton
    fun provideStepCounterManager(
        @ApplicationContext context: Context
    ): StepCounterManager = StepCounterManager(context)

    @Provides
    @Singleton
    fun provideStepTrackingCoordinator(
        repository: CalorieFitRepository,
        stepCounterManager: StepCounterManager
    ): StepTrackingCoordinator = StepTrackingCoordinator(
        repository = repository,
        stepCounterManager = stepCounterManager
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {

    @Binds
    @Singleton
    abstract fun bindFoodPhotoCalorieAnalyzer(
        impl: FirebaseFoodPhotoCalorieAnalyzer
    ): FoodPhotoCalorieAnalyzer
}
