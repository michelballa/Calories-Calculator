package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        FoodEntryEntity::class,
        WeightEntryEntity::class,
        DailyStepsEntity::class,
        FoodCatalogEntity::class,
        UserProfileEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(CalorieFitConverters::class)
abstract class CalorieFitDatabase : RoomDatabase() {
    abstract fun foodEntryDao(): FoodEntryDao
    abstract fun weightEntryDao(): WeightEntryDao
    abstract fun stepsDao(): StepsDao
    abstract fun foodCatalogDao(): FoodCatalogDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: CalorieFitDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_steps` (
                        `dateIso` TEXT NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `lastSensorTotal` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `food_catalog` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `searchTerms` TEXT NOT NULL,
                        `caloriesPer100g` REAL NOT NULL,
                        `proteinPer100g` REAL NOT NULL,
                        `carbsPer100g` REAL NOT NULL,
                        `fatPer100g` REAL NOT NULL,
                        `defaultServingLabel` TEXT NOT NULL,
                        `defaultServingGrams` REAL NOT NULL,
                        `isUserCustom` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_profile` (
                        `id` INTEGER NOT NULL,
                        `hasCompletedOnboarding` INTEGER NOT NULL,
                        `hasConfiguredGoal` INTEGER NOT NULL,
                        `themeMode` TEXT NOT NULL,
                        `unitSystem` TEXT NOT NULL,
                        `sex` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `heightCm` REAL NOT NULL,
                        `currentWeightKg` REAL NOT NULL,
                        `targetWeightKg` REAL,
                        `bodyFatPercent` REAL,
                        `activityLevel` TEXT NOT NULL,
                        `weightGoal` TEXT NOT NULL,
                        `goalPace` TEXT NOT NULL,
                        `formula` TEXT NOT NULL,
                        `proteinPercent` INTEGER NOT NULL,
                        `carbsPercent` INTEGER NOT NULL,
                        `fatPercent` INTEGER NOT NULL,
                        `savedBmr` INTEGER NOT NULL,
                        `savedTdee` INTEGER NOT NULL,
                        `savedCalorieTarget` INTEGER NOT NULL,
                        `remindersEnabled` INTEGER NOT NULL,
                        `reminderHour` INTEGER NOT NULL,
                        `reminderMinute` INTEGER NOT NULL,
                        `dailyStepGoal` INTEGER NOT NULL,
                        `walkingPace` TEXT NOT NULL,
                        `backgroundStepTrackingEnabled` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): CalorieFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalorieFitDatabase::class.java,
                    "caloriefit_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                                val dao = INSTANCE?.foodCatalogDao() ?: return@launch
                                if (dao.count() == 0) {
                                    dao.insertAll(FoodCatalogSeed.buildSeedEntities())
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
