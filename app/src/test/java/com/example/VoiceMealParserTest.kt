package com.example

import com.example.domain.model.MealType
import com.example.domain.voice.VoiceMealParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceMealParserTest {

    @Test
    fun `parses full spoken meal with meal type, serving, calories, and macros`() {
        val parsed = VoiceMealParser.parse(
            "Breakfast 1 bowl oatmeal with berries 350 calories 12g protein 55g carbs 8g fat"
        )
        assertEquals(MealType.BREAKFAST, parsed.mealType)
        assertEquals(350, parsed.calories)
        assertEquals(12.0, parsed.proteinGrams!!, 0.01)
        assertEquals(55.0, parsed.carbsGrams!!, 0.01)
        assertEquals(8.0, parsed.fatGrams!!, 0.01)
        assertEquals("1 bowl", parsed.serving)
        assertEquals("1 bowl oatmeal with berries", parsed.foodName)
    }

    @Test
    fun `parses macro-first phrasing and kcal unit`() {
        val parsed = VoiceMealParser.parse(
            "Lunch grilled chicken salad 480 kcal protein 42 grams carbs 18g fat 16"
        )
        assertEquals(MealType.LUNCH, parsed.mealType)
        assertEquals(480, parsed.calories)
        assertEquals(42.0, parsed.proteinGrams!!, 0.01)
        assertEquals(18.0, parsed.carbsGrams!!, 0.01)
        assertEquals(16.0, parsed.fatGrams!!, 0.01)
        assertEquals("Grilled chicken salad", parsed.foodName)
    }

    @Test
    fun `parses simple food and calories without macros`() {
        val parsed = VoiceMealParser.parse("2 boiled eggs 150 cal for snacks")
        assertEquals(MealType.SNACKS, parsed.mealType)
        assertEquals(150, parsed.calories)
        assertNull(parsed.proteinGrams)
        assertEquals("2 boiled eggs", parsed.foodName)
    }
}
