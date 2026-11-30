package com.example.domain.calculator

import com.example.domain.model.UnitSystem
import com.example.domain.model.WeightGoal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Standalone WHO-standard BMI Calculator Module.
 *
 * Analyzes user age, height, and weight to classify weight status (Underweight, Normal,
 * Overweight, Obese — Class I/II/III) per World Health Organization (WHO) adult cutoffs,
 * computes healthy weight ranges for the user's height, and produces structured personalized
 * health, nutrition, and age-aware physical activity recommendations.
 */
object BmiCalculatorModule {

    const val GAUGE_MIN_BMI = 14.0
    const val GAUGE_MAX_BMI = 42.0

    enum class BmiStatusGroup(val label: String) {
        UNDERWEIGHT("Underweight"),
        NORMAL("Normal"),
        OVERWEIGHT("Overweight"),
        OBESE("Obese")
    }

    data class BmiModuleInput(
        val age: Int,
        val heightCm: Double,
        val weightKg: Double,
        val unitSystem: UnitSystem = UnitSystem.METRIC
    )

    data class BmiHealthRecommendation(
        val categoryTag: String,
        val title: String,
        val detail: String
    )

    data class BmiReferenceBand(
        val category: WhoGuidelinesAnalyzer.WhoBmiCategory,
        val statusGroup: BmiStatusGroup,
        val rangeLabel: String,
        val isCurrent: Boolean
    )

    data class BmiModuleResult(
        val bmi: Double,
        val bmiRounded: Double,
        val statusGroup: BmiStatusGroup,
        val whoCategory: WhoGuidelinesAnalyzer.WhoBmiCategory,
        val age: Int,
        val ageGroup: WhoGuidelinesAnalyzer.WhoAgeGroup,
        val heightCm: Double,
        val weightKg: Double,
        val unitSystem: UnitSystem,
        val minHealthyWeightKg: Double,
        val maxHealthyWeightKg: Double,
        val weightDeltaToHealthyKg: Double,
        val bmiPrime: Double,
        val ponderalIndex: Double,
        val gaugePositionFraction: Float,
        val recommendedGoal: WeightGoal,
        val headline: String,
        val summary: String,
        val personalizedRecommendations: List<BmiHealthRecommendation>,
        val whoReferenceBands: List<BmiReferenceBand>
    )

    sealed class BmiOutcome {
        data class Success(val result: BmiModuleResult) : BmiOutcome()
        data class ValidationError(val message: String) : BmiOutcome()
    }

    fun statusGroupFor(category: WhoGuidelinesAnalyzer.WhoBmiCategory): BmiStatusGroup = when (category) {
        WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT -> BmiStatusGroup.UNDERWEIGHT
        WhoGuidelinesAnalyzer.WhoBmiCategory.NORMAL -> BmiStatusGroup.NORMAL
        WhoGuidelinesAnalyzer.WhoBmiCategory.OVERWEIGHT -> BmiStatusGroup.OVERWEIGHT
        WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_1,
        WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2,
        WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3 -> BmiStatusGroup.OBESE
    }

    fun analyzeMetric(
        age: Int,
        heightCm: Double,
        weightKg: Double
    ): BmiOutcome = analyze(
        BmiModuleInput(
            age = age,
            heightCm = heightCm,
            weightKg = weightKg,
            unitSystem = UnitSystem.METRIC
        )
    )

    fun analyzeImperial(
        age: Int,
        heightFeet: Int,
        heightInches: Double,
        weightLb: Double
    ): BmiOutcome {
        if (heightFeet < 0 || heightInches < 0.0 || heightInches >= 12.0) {
            return BmiOutcome.ValidationError("Please enter valid feet and inches (0–11.9 in).")
        }
        return analyze(
            BmiModuleInput(
                age = age,
                heightCm = CalorieCalculator.feetInchesToCm(heightFeet, heightInches),
                weightKg = CalorieCalculator.lbToKg(weightLb),
                unitSystem = UnitSystem.IMPERIAL
            )
        )
    }

    fun analyze(input: BmiModuleInput): BmiOutcome {
        if (input.age < CalorieCalculator.MIN_ADULT_AGE) {
            return BmiOutcome.ValidationError(
                "WHO adult BMI standards apply to ages 18+. For children and teens under 18, " +
                    "WHO BMI-for-age growth charts should be evaluated with a pediatrician."
            )
        }
        if (input.age > CalorieCalculator.MAX_ADULT_AGE) {
            return BmiOutcome.ValidationError("Please enter an age between 18 and 120 years.")
        }
        if (input.heightCm !in CalorieCalculator.MIN_HEIGHT_CM..CalorieCalculator.MAX_HEIGHT_CM) {
            val msg = if (input.unitSystem == UnitSystem.METRIC) {
                "Please enter a valid height between 90 and 250 cm."
            } else {
                "Please enter a valid height between 3 ft and 8 ft 2 in."
            }
            return BmiOutcome.ValidationError(msg)
        }
        if (input.weightKg !in CalorieCalculator.MIN_WEIGHT_KG..CalorieCalculator.MAX_WEIGHT_KG) {
            val msg = if (input.unitSystem == UnitSystem.METRIC) {
                "Please enter a valid weight between 30 and 350 kg."
            } else {
                "Please enter a valid weight between 66 and 770 lb."
            }
            return BmiOutcome.ValidationError(msg)
        }

        val profileRec = WhoGuidelinesAnalyzer.recommendForProfile(
            weightKg = input.weightKg,
            heightCm = input.heightCm,
            age = input.age,
            unitSystem = input.unitSystem
        )
        val bmiAssessment = profileRec.bmiAssessment
        val bmi = bmiAssessment.bmi
        val bmiRounded = (bmi * 10.0).roundToInt() / 10.0
        val statusGroup = statusGroupFor(bmiAssessment.category)
        val heightM = (input.heightCm / 100.0).coerceAtLeast(0.5)
        val ponderalIndex = input.weightKg / heightM.pow(3)
        val bmiPrime = bmi / WhoGuidelinesAnalyzer.BMI_NORMAL_MAX

        val weightDeltaToHealthyKg = when {
            input.weightKg < bmiAssessment.minHealthyWeightKg ->
                bmiAssessment.minHealthyWeightKg - input.weightKg
            input.weightKg > bmiAssessment.maxHealthyWeightKg ->
                bmiAssessment.maxHealthyWeightKg - input.weightKg
            else -> 0.0
        }

        val gaugeFraction = ((bmi - GAUGE_MIN_BMI) / (GAUGE_MAX_BMI - GAUGE_MIN_BMI))
            .toFloat()
            .coerceIn(0f, 1f)

        val recommendations = buildPersonalizedRecommendations(
            input = input,
            bmiAssessment = bmiAssessment,
            statusGroup = statusGroup,
            ageGroup = profileRec.ageGroup,
            weightDeltaToHealthyKg = weightDeltaToHealthyKg
        )

        val referenceBands = WhoGuidelinesAnalyzer.WhoBmiCategory.entries.map { cat ->
            BmiReferenceBand(
                category = cat,
                statusGroup = statusGroupFor(cat),
                rangeLabel = "${cat.rangeLabel} kg/m²",
                isCurrent = cat == bmiAssessment.category
            )
        }

        return BmiOutcome.Success(
            BmiModuleResult(
                bmi = bmi,
                bmiRounded = bmiRounded,
                statusGroup = statusGroup,
                whoCategory = bmiAssessment.category,
                age = input.age,
                ageGroup = profileRec.ageGroup,
                heightCm = input.heightCm,
                weightKg = input.weightKg,
                unitSystem = input.unitSystem,
                minHealthyWeightKg = bmiAssessment.minHealthyWeightKg,
                maxHealthyWeightKg = bmiAssessment.maxHealthyWeightKg,
                weightDeltaToHealthyKg = weightDeltaToHealthyKg,
                bmiPrime = bmiPrime,
                ponderalIndex = ponderalIndex,
                gaugePositionFraction = gaugeFraction,
                recommendedGoal = profileRec.recommendedGoal,
                headline = profileRec.headline,
                summary = profileRec.summary,
                personalizedRecommendations = recommendations,
                whoReferenceBands = referenceBands
            )
        )
    }

    private fun buildPersonalizedRecommendations(
        input: BmiModuleInput,
        bmiAssessment: WhoGuidelinesAnalyzer.WhoBmiAssessment,
        statusGroup: BmiStatusGroup,
        ageGroup: WhoGuidelinesAnalyzer.WhoAgeGroup,
        weightDeltaToHealthyKg: Double
    ): List<BmiHealthRecommendation> {
        val unitLabel = if (input.unitSystem == UnitSystem.METRIC) "kg" else "lb"
        fun formatW(kg: Double): String {
            val v = if (input.unitSystem == UnitSystem.METRIC) kg else CalorieCalculator.kgToLb(kg)
            return String.format(Locale.US, "%.1f %s", v, unitLabel)
        }

        val healthyRangeStr = "${formatW(bmiAssessment.minHealthyWeightKg)} – ${formatW(bmiAssessment.maxHealthyWeightKg)}"
        val proteinMinGrams = (input.weightKg.coerceAtLeast(30.0) * WhoGuidelinesAnalyzer.WHO_MIN_PROTEIN_GRAMS_PER_KG).roundToInt()

        val list = mutableListOf<BmiHealthRecommendation>()

        // 1. Healthy Weight Target & Energy Balance
        when (statusGroup) {
            BmiStatusGroup.UNDERWEIGHT -> {
                list += BmiHealthRecommendation(
                    categoryTag = "Healthy Weight",
                    title = "Gradual Weight Gain Toward $healthyRangeStr",
                    detail = "Adding ~${formatW(abs(weightDeltaToHealthyKg))} brings your BMI into the WHO normal zone (18.5–24.9). " +
                        "Aim for a steady +250 kcal/day surplus with nutrient-rich meals."
                )
            }
            BmiStatusGroup.NORMAL -> {
                list += BmiHealthRecommendation(
                    categoryTag = "Healthy Weight",
                    title = "Maintain Inside $healthyRangeStr",
                    detail = "Your weight is well balanced for your height at age ${input.age}. " +
                        "Match daily intake to your TDEE within ±100 kcal for WHO energy equilibrium."
                )
            }
            BmiStatusGroup.OVERWEIGHT -> {
                list += BmiHealthRecommendation(
                    categoryTag = "Energy Balance",
                    title = "Gentle 250–500 kcal/day Deficit",
                    detail = "Moving toward $healthyRangeStr (−${formatW(abs(weightDeltaToHealthyKg))}) at 0.25–0.5 kg/week " +
                        "helps reduce cardiometabolic risk while preserving lean muscle."
                )
            }
            BmiStatusGroup.OBESE -> {
                val fivePctKg = input.weightKg * 0.05
                val tenPctKg = input.weightKg * 0.10
                list += BmiHealthRecommendation(
                    categoryTag = "Energy Balance",
                    title = "Initial 5–10% Weight Reduction (${formatW(fivePctKg)}–${formatW(tenPctKg)})",
                    detail = "WHO highlights that an initial 5–10% gradual weight loss via a sustainable 500 kcal/day deficit " +
                        "meaningfully improves blood pressure, glucose, and lipid markers."
                )
            }
        }

        // 2. WHO Healthy Diet & Protein Adequacy
        list += BmiHealthRecommendation(
            categoryTag = "WHO Nutrition",
            title = "Protein >= $proteinMinGrams g/day · Total Fat <= 30%",
            detail = "Meet the WHO/FAO/UNU safe protein floor of 0.83 g/kg ($proteinMinGrams g/day for ${formatW(input.weightKg)}), " +
                "keep total fat <= 30% of daily energy, limit free sugars (< 10%), and eat >= 400 g of fruits and vegetables daily."
        )

        // 3. Age-Specific WHO Physical Activity
        if (ageGroup == WhoGuidelinesAnalyzer.WhoAgeGroup.OLDER_ADULT) {
            list += BmiHealthRecommendation(
                categoryTag = "Age 65+ Care",
                title = "150–300 min/wk Aerobic + Balance & Strength",
                detail = "At age ${input.age}, WHO recommends 150–300 min/week of moderate aerobic activity plus multicomponent " +
                    "balance and strength exercises >= 3 days/week. Avoid extreme calorie deficits to protect bone and muscle mass."
            )
        } else {
            list += BmiHealthRecommendation(
                categoryTag = "WHO Activity",
                title = "150–300 min/wk Moderate Aerobic + Strength",
                detail = "For adults aged ${input.age} (18–64), WHO recommends 150–300 minutes/week of moderate-intensity activity " +
                    "(>= 3.0 MET, e.g., brisk walking) plus muscle-strengthening activities on >= 2 days/week."
            )
        }

        // 4. Clinical / Sub-classification Context when relevant
        if (bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_2 ||
            bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.OBESITY_CLASS_3
        ) {
            list += BmiHealthRecommendation(
                categoryTag = "Clinical Care",
                title = "Partner With a Healthcare Professional",
                detail = "For ${bmiAssessment.category.label} (${bmiAssessment.category.rangeLabel} kg/m²), WHO advises combining " +
                    "nutrition and movement changes with personalized medical screening and clinical guidance."
            )
        } else if (bmiAssessment.category == WhoGuidelinesAnalyzer.WhoBmiCategory.UNDERWEIGHT) {
            list += BmiHealthRecommendation(
                categoryTag = "Clinical Care",
                title = "Rule Out Underlying Deficiencies",
                detail = "If underweight status (< 18.5 kg/m²) is accompanied by unintended weight loss or fatigue, " +
                    "consult a healthcare provider to check nutrient and metabolic status."
            )
        } else {
            list += BmiHealthRecommendation(
                categoryTag = "BMI Context",
                title = "Pair BMI With Waist & Body Composition",
                detail = "WHO notes BMI estimates body mass relative to height but does not directly separate fat from muscle; " +
                    "athletes or muscular builds may also track waist circumference and body-fat percentage."
            )
        }

        return list
    }
}
