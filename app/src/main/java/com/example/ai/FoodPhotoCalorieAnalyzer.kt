package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import dagger.hilt.android.qualifiers.ApplicationContext
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "FoodPhotoCalorieAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class DetectedFoodComponent(
    val name: String,
    val portion: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double
)

data class FoodPhotoAnalysisResult(
    val dishName: String,
    val portionDescription: String,
    val estimatedCalories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val confidence: String,
    val healthNote: String,
    val detectedItems: List<DetectedFoodComponent>,
    val isFoodDetected: Boolean = true,
    val modelUsed: String = ""
) {
    fun scaledBy(multiplier: Double): FoodPhotoAnalysisResult {
        val factor = multiplier.coerceIn(0.25, 4.0)
        if (abs(factor - 1.0) < 0.001) return this
        val formattedLabel = formatMultiplierLabel(factor)
        return copy(
            portionDescription = "$formattedLabel × $portionDescription",
            estimatedCalories = (estimatedCalories * factor).roundToInt().coerceAtLeast(0),
            proteinGrams = roundToSingleDecimal(proteinGrams * factor),
            carbsGrams = roundToSingleDecimal(carbsGrams * factor),
            fatGrams = roundToSingleDecimal(fatGrams * factor),
            detectedItems = detectedItems.map { item ->
                item.copy(
                    calories = (item.calories * factor).roundToInt().coerceAtLeast(0),
                    proteinGrams = roundToSingleDecimal(item.proteinGrams * factor),
                    carbsGrams = roundToSingleDecimal(item.carbsGrams * factor),
                    fatGrams = roundToSingleDecimal(item.fatGrams * factor)
                )
            }
        )
    }

    companion object {
        fun formatMultiplierLabel(multiplier: Double): String {
            val rounded = roundToSingleDecimal(multiplier)
            return if (rounded % 1.0 == 0.0) {
                "${rounded.roundToInt()}x"
            } else {
                val formatted = String.format(java.util.Locale.US, "%.2f", multiplier)
                    .trimEnd('0')
                    .trimEnd('.')
                "${formatted}x"
            }
        }

        private fun roundToSingleDecimal(value: Double): Double =
            ((value * 10.0).roundToInt() / 10.0).coerceAtLeast(0.0)
    }
}

interface FoodPhotoCalorieAnalyzer {
    suspend fun analyzeFoodPhoto(bitmap: Bitmap): FoodPhotoAnalysisResult
}

object FoodPhotoAnalysisParser {
    fun parseAnalysisJson(rawJson: String, modelUsed: String = ""): FoodPhotoAnalysisResult {
        val json = JSONObject(rawJson)
        val isFoodDetected = json.optBoolean("isFoodDetected", true)
        val dishName = json.optString("dishName", "").trim().ifEmpty {
            if (isFoodDetected) "Scanned Meal" else "No food detected"
        }
        val portionDescription = json.optString("portionDescription", "").trim()
            .ifEmpty { "1 serving" }
        val confidence = json.optString("confidence", "MEDIUM").trim().uppercase()
            .let { if (it in setOf("HIGH", "MEDIUM", "LOW")) it else "MEDIUM" }
        val healthNote = json.optString("healthNote", "").trim().ifEmpty {
            if (isFoodDetected) {
                "Estimated from photo portion size. Adjust portion multiplier below if you ate more or less."
            } else {
                "Could not identify food in this photo. Please take a clearer picture of your meal."
            }
        }

        val itemsArray = json.optJSONArray("detectedItems")
        val detectedItems = buildList {
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    val itemName = obj.optString("name", "").trim()
                    if (itemName.isEmpty()) continue
                    add(
                        DetectedFoodComponent(
                            name = itemName,
                            portion = obj.optString("portion", "1 serving").trim().ifEmpty { "1 serving" },
                            calories = obj.optInt("calories", 0).coerceAtLeast(0),
                            proteinGrams = obj.optDouble("proteinGrams", 0.0).coerceAtLeast(0.0),
                            carbsGrams = obj.optDouble("carbsGrams", 0.0).coerceAtLeast(0.0),
                            fatGrams = obj.optDouble("fatGrams", 0.0).coerceAtLeast(0.0)
                        )
                    )
                }
            }
        }

        val rawCalories = json.optInt("estimatedCalories", 0).coerceAtLeast(0)
        val rawProtein = json.optDouble("proteinGrams", 0.0).coerceAtLeast(0.0)
        val rawCarbs = json.optDouble("carbsGrams", 0.0).coerceAtLeast(0.0)
        val rawFat = json.optDouble("fatGrams", 0.0).coerceAtLeast(0.0)

        val resolvedCalories = if (rawCalories > 0) {
            rawCalories
        } else {
            detectedItems.sumOf { it.calories }
        }
        val resolvedProtein = if (rawProtein > 0.0 || detectedItems.isEmpty()) {
            rawProtein
        } else {
            detectedItems.sumOf { it.proteinGrams }
        }
        val resolvedCarbs = if (rawCarbs > 0.0 || detectedItems.isEmpty()) {
            rawCarbs
        } else {
            detectedItems.sumOf { it.carbsGrams }
        }
        val resolvedFat = if (rawFat > 0.0 || detectedItems.isEmpty()) {
            rawFat
        } else {
            detectedItems.sumOf { it.fatGrams }
        }

        return FoodPhotoAnalysisResult(
            dishName = dishName,
            portionDescription = portionDescription,
            estimatedCalories = resolvedCalories,
            proteinGrams = resolvedProtein,
            carbsGrams = resolvedCarbs,
            fatGrams = resolvedFat,
            confidence = confidence,
            healthNote = healthNote,
            detectedItems = detectedItems,
            isFoodDetected = isFoodDetected && resolvedCalories > 0,
            modelUsed = modelUsed
        )
    }

    fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return isTransientServerMessage(e.message.orEmpty())
        }
        return false
    }

    fun isTransientServerMessage(rawMessage: String): Boolean {
        val message = rawMessage.lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
}

class FirebaseFoodPhotoCalorieAnalyzer : FoodPhotoCalorieAnalyzer {

    private val appContext: Context?

    @Inject
    constructor(@ApplicationContext context: Context) {
        this.appContext = context.applicationContext ?: context
    }

    constructor() {
        this.appContext = null
    }

    private fun ensureFirebaseReady() {
        val context = appContext ?: return
        when (val status = ensureFirebaseAppInitializedWithStatus(context)) {
            is FirebaseInitStatus.Ready -> Unit
            is FirebaseInitStatus.Failed -> {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    throw IllegalStateException(status.reason, status.cause)
                }
            }
        }
    }

    private val detectedItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Specific food or beverage item visible in the photo"),
            "portion" to Schema.string(description = "Estimated portion size with weight/volume, e.g. '150g' or '1 cup'"),
            "calories" to Schema.integer(description = "Estimated kilocalories for this item"),
            "proteinGrams" to Schema.double(description = "Protein in grams"),
            "carbsGrams" to Schema.double(description = "Carbohydrates in grams"),
            "fatGrams" to Schema.double(description = "Fat in grams")
        )
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "isFoodDetected" to Schema.boolean(description = "True if food or caloric beverages are clearly visible in the photo"),
            "dishName" to Schema.string(description = "Concise meal title combining the main foods visible, e.g. 'Grilled Chicken & Rice Bowl'"),
            "portionDescription" to Schema.string(description = "Overall estimated meal size, e.g. '1 plate (~380g)'"),
            "estimatedCalories" to Schema.integer(description = "Total estimated calories (kcal) across all visible items"),
            "proteinGrams" to Schema.double(description = "Total protein in grams"),
            "carbsGrams" to Schema.double(description = "Total carbohydrates in grams"),
            "fatGrams" to Schema.double(description = "Total fat in grams"),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Visual portion estimation confidence"
            ),
            "healthNote" to Schema.string(description = "One concise practical tip aligned with WHO healthy diet guidance to help the user manage calories and nutrition"),
            "detectedItems" to Schema.array(
                items = detectedItemSchema,
                description = "Breakdown of individual food items and visible sauces/sides detected in the photo"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are CalorieFit's visual nutrition analyst. When given a food or meal photo, identify every visible food item, " +
                "side dish, beverage, oil/dressing, or nutrition label, estimate realistic portion weights from visual cues " +
                "(plate size, bowl depth, utensils), and compute total calories (kcal) and protein/carbs/fat in grams. " +
                "Ensure estimatedCalories aligns closely with the sum of detectedItems and macronutrients (4*P + 4*C + 9*F). " +
                "Provide a brief, helpful healthNote grounded in WHO healthy-diet principles (balancing protein, vegetables, " +
                "watching hidden fats <=30% energy and free sugars) so the user can take care of their daily calories. " +
                "If no food or drink is present in the image, set isFoodDetected=false, estimatedCalories=0, and explain in healthNote."
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        ensureFirebaseReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        ensureFirebaseReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    override suspend fun analyzeFoodPhoto(bitmap: Bitmap): FoodPhotoAnalysisResult {
        ensureFirebaseReady()
        val prompt = content {
            image(bitmap)
            text(
                "Analyze this food picture, break down each item and portion, and calculate the total calories, " +
                    "protein, carbs, and fat so I can track my intake accurately."
            )
        }

        val (jsonText, modelUsed) = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamModelJson(primaryModel, prompt) to "gemini-4-hydrogen"
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamModelJson(fallbackModel, prompt) to "gemini-3.5-flash-lite"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!FoodPhotoAnalysisParser.isTransientAiFailure(e)) {
                throw e
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model hit transient failure; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamModelJson(fallbackModel, prompt) to "gemini-3.5-flash-lite"
            }
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty analysis. Please try taking another photo.")
        }

        return FoodPhotoAnalysisParser.parseAnalysisJson(jsonText, modelUsed = modelUsed)
    }

    private suspend fun streamModelJson(
        model: GenerativeModel,
        prompt: com.google.firebase.ai.type.Content
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }
}
