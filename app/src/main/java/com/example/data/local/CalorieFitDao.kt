package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import androidx.room.Update
import com.example.domain.model.ActivityLevel
import com.example.domain.model.BmrFormula
import com.example.domain.model.GoalPace
import com.example.domain.model.MealType
import com.example.domain.model.Sex
import com.example.domain.model.ThemeMode
import com.example.domain.model.UnitSystem
import com.example.domain.model.WalkingPace
import com.example.domain.model.WeightGoal
import kotlinx.coroutines.flow.Flow

class CalorieFitConverters {
    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType =
        runCatching { MealType.valueOf(value) }.getOrDefault(MealType.SNACKS)

    @TypeConverter
    fun fromThemeMode(value: ThemeMode): String = value.name

    @TypeConverter
    fun toThemeMode(value: String): ThemeMode =
        runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.SYSTEM)

    @TypeConverter
    fun fromUnitSystem(value: UnitSystem): String = value.name

    @TypeConverter
    fun toUnitSystem(value: String): UnitSystem =
        runCatching { UnitSystem.valueOf(value) }.getOrDefault(UnitSystem.METRIC)

    @TypeConverter
    fun fromSex(value: Sex): String = value.name

    @TypeConverter
    fun toSex(value: String): Sex =
        runCatching { Sex.valueOf(value) }.getOrDefault(Sex.MALE)

    @TypeConverter
    fun fromActivityLevel(value: ActivityLevel): String = value.name

    @TypeConverter
    fun toActivityLevel(value: String): ActivityLevel =
        runCatching { ActivityLevel.valueOf(value) }.getOrDefault(ActivityLevel.MODERATELY_ACTIVE)

    @TypeConverter
    fun fromWeightGoal(value: WeightGoal): String = value.name

    @TypeConverter
    fun toWeightGoal(value: String): WeightGoal =
        runCatching { WeightGoal.valueOf(value) }.getOrDefault(WeightGoal.MAINTAIN)

    @TypeConverter
    fun fromGoalPace(value: GoalPace): String = value.name

    @TypeConverter
    fun toGoalPace(value: String): GoalPace =
        runCatching { GoalPace.valueOf(value) }.getOrDefault(GoalPace.MODERATE)

    @TypeConverter
    fun fromBmrFormula(value: BmrFormula): String = value.name

    @TypeConverter
    fun toBmrFormula(value: String): BmrFormula =
        runCatching { BmrFormula.valueOf(value) }.getOrDefault(BmrFormula.MIFFLIN_ST_JEOR)

    @TypeConverter
    fun fromWalkingPace(value: WalkingPace): String = value.name

    @TypeConverter
    fun toWalkingPace(value: String): WalkingPace =
        runCatching { WalkingPace.valueOf(value) }.getOrDefault(WalkingPace.MODERATE)
}

data class DailyCalorieSummary(
    val dateIso: String,
    val totalCalories: Int
)

data class DailyNutritionExportRow(
    val dateIso: String,
    val totalCalories: Int,
    val totalProteinGrams: Double,
    val totalCarbsGrams: Double,
    val totalFatGrams: Double
)

@Dao
interface FoodEntryDao {
    @Query("SELECT * FROM food_entries ORDER BY dateIso DESC, createdAt DESC")
    fun observeAllEntries(): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE dateIso = :dateIso ORDER BY createdAt ASC")
    fun observeEntriesForDate(dateIso: String): Flow<List<FoodEntryEntity>>

    @Query(
        "SELECT * FROM food_entries WHERE id IN (" +
            "SELECT MAX(id) FROM food_entries GROUP BY LOWER(TRIM(name)), LOWER(TRIM(serving))" +
            ") ORDER BY createdAt DESC LIMIT 12"
    )
    fun observeRecentFoods(): Flow<List<FoodEntryEntity>>

    @Query(
        "SELECT dateIso, COALESCE(SUM(calories), 0) AS totalCalories " +
            "FROM food_entries WHERE dateIso >= :startDateIso " +
            "GROUP BY dateIso ORDER BY dateIso ASC"
    )
    fun observeDailyCaloriesSince(startDateIso: String): Flow<List<DailyCalorieSummary>>

    @Query(
        "SELECT dateIso, " +
            "COALESCE(SUM(calories), 0) AS totalCalories, " +
            "COALESCE(SUM(proteinGrams), 0.0) AS totalProteinGrams, " +
            "COALESCE(SUM(carbsGrams), 0.0) AS totalCarbsGrams, " +
            "COALESCE(SUM(fatGrams), 0.0) AS totalFatGrams " +
            "FROM food_entries GROUP BY dateIso ORDER BY dateIso ASC"
    )
    suspend fun getAllDailyNutrition(): List<DailyNutritionExportRow>

    @Query("SELECT COALESCE(SUM(calories), 0) FROM food_entries WHERE dateIso = :dateIso")
    suspend fun getCaloriesForDate(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntryEntity): Long

    @Update
    suspend fun update(entry: FoodEntryEntity)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM food_entries")
    suspend fun deleteAll()
}

@Dao
interface WeightEntryDao {
    @Query("SELECT * FROM weight_entries ORDER BY dateIso ASC, createdAt ASC")
    fun observeAllWeights(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entries ORDER BY dateIso ASC, createdAt ASC")
    suspend fun getAllWeights(): List<WeightEntryEntity>

    @Query("SELECT * FROM weight_entries WHERE dateIso >= :startDateIso ORDER BY dateIso ASC, createdAt ASC")
    fun observeWeightsSince(startDateIso: String): Flow<List<WeightEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WeightEntryEntity): Long

    @Update
    suspend fun update(entry: WeightEntryEntity)

    @Query("DELETE FROM weight_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM weight_entries")
    suspend fun deleteAll()
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: Int = UserProfileEntity.SINGLETON_ID): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: Int = UserProfileEntity.SINGLETON_ID): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface StepsDao {
    @Query("SELECT * FROM daily_steps WHERE dateIso = :dateIso LIMIT 1")
    fun observeStepsForDate(dateIso: String): Flow<DailyStepsEntity?>

    @Query("SELECT * FROM daily_steps WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getStepsForDate(dateIso: String): DailyStepsEntity?

    @Query("SELECT * FROM daily_steps WHERE dateIso < :dateIso ORDER BY dateIso DESC LIMIT 1")
    suspend fun getLatestStepsBefore(dateIso: String): DailyStepsEntity?

    @Query("SELECT * FROM daily_steps WHERE dateIso >= :startDateIso ORDER BY dateIso ASC")
    fun observeStepsSince(startDateIso: String): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY dateIso ASC")
    suspend fun getAllSteps(): List<DailyStepsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyStepsEntity)

    @Query("DELETE FROM daily_steps")
    suspend fun deleteAll()
}

@Dao
interface FoodCatalogDao {
    @Query("SELECT * FROM food_catalog ORDER BY isUserCustom DESC, name ASC")
    fun observeAllCatalogFoods(): Flow<List<FoodCatalogEntity>>

    @Query(
        "SELECT * FROM food_catalog " +
            "WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%' " +
            "OR LOWER(searchTerms) LIKE '%' || LOWER(:query) || '%' " +
            "OR LOWER(category) LIKE '%' || LOWER(:query) || '%' " +
            "ORDER BY isUserCustom DESC, " +
            "CASE WHEN LOWER(name) LIKE LOWER(:query) || '%' THEN 0 ELSE 1 END, " +
            "name ASC LIMIT :limit"
    )
    fun searchCatalogFoods(query: String, limit: Int = 40): Flow<List<FoodCatalogEntity>>

    @Query("SELECT COUNT(*) FROM food_catalog")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FoodCatalogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FoodCatalogEntity)

    @Query("DELETE FROM food_catalog WHERE isUserCustom = 1")
    suspend fun deleteCustomFoods()
}
