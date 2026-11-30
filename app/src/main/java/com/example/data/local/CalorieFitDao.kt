package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import androidx.room.Update
import com.example.domain.model.MealType
import kotlinx.coroutines.flow.Flow

class CalorieFitConverters {
    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType =
        runCatching { MealType.valueOf(value) }.getOrDefault(MealType.SNACKS)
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

    @Query("DELETE FROM weight_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM weight_entries")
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
