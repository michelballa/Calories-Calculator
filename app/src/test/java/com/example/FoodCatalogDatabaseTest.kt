package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalorieFitDatabase
import com.example.data.local.FoodCatalogSeed
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.CalorieFitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FoodCatalogDatabaseTest {

    private lateinit var database: CalorieFitDatabase
    private lateinit var repository: CalorieFitRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<CalorieFitApplication>()
        database = Room.inMemoryDatabaseBuilder(context, CalorieFitDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CalorieFitRepository(
            foodEntryDao = database.foodEntryDao(),
            weightEntryDao = database.weightEntryDao(),
            stepsDao = database.stepsDao(),
            preferencesRepository = UserPreferencesRepository(context),
            foodCatalogDao = database.foodCatalogDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `ensureFoodCatalogSeeded populates offline Room catalog and supports search`() = runBlocking {
        repository.ensureFoodCatalogSeeded()

        val allItems = repository.allCatalogFoods.first()
        assertEquals(FoodCatalogSeed.buildSeedEntities().size, allItems.size)
        assertTrue(allItems.size >= 50)

        val bananaResults = repository.searchFoodCatalog("banana").first()
        assertTrue(bananaResults.any { it.id == "banana" && it.defaultServingCalories == 105 })

        val chickenResults = repository.searchFoodCatalog("chicken").first()
        assertTrue(chickenResults.any { it.id == "chicken_breast" && it.proteinPer100g > 25.0 })

        val dalResults = repository.searchFoodCatalog("dal").first()
        assertTrue(dalResults.any { it.id == "lentils_dal" })
    }

    @Test
    fun `portion scaling and custom food catalog save work completely offline`() = runBlocking {
        repository.ensureFoodCatalogSeeded()

        val banana = repository.searchFoodCatalog("banana").first().first { it.id == "banana" }
        assertEquals(105, banana.caloriesForGrams(banana.defaultServingGrams))
        assertEquals(210, banana.caloriesForGrams(banana.defaultServingGrams * 2.0))
        assertEquals(2.6, banana.proteinForGrams(banana.defaultServingGrams * 2.0), 0.1)

        repository.saveCustomFoodToCatalog(
            name = "Homemade Protein Oats",
            servingLabel = "1 bowl (250 g)",
            servingGrams = 250.0,
            calories = 375,
            proteinGrams = 25.0,
            carbsGrams = 50.0,
            fatGrams = 8.0
        )

        val customResults = repository.searchFoodCatalog("Homemade Protein Oats").first()
        assertEquals(1, customResults.size)
        val saved = customResults.first()
        assertTrue(saved.isUserCustom)
        assertEquals("Custom", saved.category)
        assertEquals(375, saved.defaultServingCalories)
        assertEquals(150.0, saved.caloriesPer100g, 0.1)

        database.foodCatalogDao().deleteCustomFoods()
        val afterDelete = repository.searchFoodCatalog("Homemade Protein Oats").first()
        assertTrue(afterDelete.isEmpty())
    }
}
