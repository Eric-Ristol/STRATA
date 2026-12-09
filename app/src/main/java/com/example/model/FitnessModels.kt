package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Gender(val label: String) {
    MAN("Man"),
    WOMAN("Woman");

    companion object {
        fun fromRaw(raw: String?): Gender = entries.firstOrNull { it.name == raw } ?: MAN
    }
}

enum class ActivityLevel(val label: String, val multiplier: Double, val subtitle: String) {
    SEDENTARY("Sedentary", 1.2, "Desk job, minimal exercise"),
    LIGHT("Light", 1.375, "1–3 light workouts / week"),
    MODERATE("Moderate", 1.55, "3–5 training days / week"),
    VERY_ACTIVE("Very Active", 1.725, "6–7 intense days / week"),
    EXTRA_ACTIVE("Extra Active", 1.9, "Physical labor + heavy training");

    companion object {
        fun fromRaw(raw: String?): ActivityLevel = entries.firstOrNull { it.name == raw } ?: MODERATE
    }
}

enum class FitnessGoal(val label: String) {
    LOSE_FAT("Lose fat"),
    MAINTAIN("Maintain"),
    GAIN_MUSCLE("Gain muscle");

    companion object {
        fun fromRaw(raw: String?): FitnessGoal = entries.firstOrNull { it.name == raw } ?: GAIN_MUSCLE
    }
}

enum class GoalAggressiveness(val label: String, val fraction: Double) {
    LIGHT("Light", 0.10),
    MODERATE("Moderate", 0.15),
    AGGRESSIVE("Aggressive", 0.20);

    companion object {
        fun fromRaw(raw: String?): GoalAggressiveness = entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class MealSlot(val label: String, val shortLabel: String) {
    BREAKFAST("Breakfast", "Breakfast"),
    LUNCH("Lunch", "Lunch"),
    WORKOUT("Pre / Post Workout", "Workout"),
    DINNER("Dinner", "Dinner"),
    SNACK("Snacks", "Snacks");

    companion object {
        fun fromRaw(raw: String?): MealSlot = entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class FoodCategory(val label: String) {
    PROTEIN("Proteins"),
    CARBS("Carbs"),
    FATS("Healthy Fats"),
    DAIRY("Dairy & Eggs"),
    PRODUCE("Fruits & Veg"),
    SUPPLEMENTS("Supplements"),
    MEAL("Meals");

    companion object {
        fun fromRaw(raw: String?): FoodCategory = entries.firstOrNull { it.name == raw } ?: MEAL
    }
}

enum class PlanType {
    DAILY,
    TEMPLATE;

    companion object {
        fun fromRaw(raw: String?): PlanType = entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

// --- FIRESTORE DATA MODELS (ALL WITH @Keep, @IgnoreExtraProperties, DEFAULT VALUES, NO is-PREFIX BOOLS) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 75.0,
    val heightCm: Double = 175.0,
    val age: Int = 25,
    val gender: String = Gender.MAN.name,
    val activityLevel: String = ActivityLevel.MODERATE.name,
    val goal: String = FitnessGoal.MAINTAIN.name,
    val aggressiveness: String = GoalAggressiveness.LIGHT.name,
    val dailyStepGoal: Int = 10000,
    val proteinPct: Int = 25,
    val carbsPct: Int = 50,
    val fatPct: Int = 25,
    val seededInitialData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val dateIso: String = "",
    val weekNumber: Int = 1,
    val timeLabel: String? = null,
    val weightKg: Double? = null,
    val steps: Int? = null,
    val manualKcal: Int? = null,
    val fatigue: Int? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val dateIso: String = "",
    val planType: String = PlanType.DAILY.name,
    val mealSlot: String = MealSlot.BREAKFAST.name,
    val foodId: String = "",
    val foodName: String = "",
    val servingGrams: Double = 100.0,
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomFood(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = FoodCategory.MEAL.name,
    val servingSizeG: Double = 100.0,
    val servingLabel: String = "100 g",
    val caloriesPerServing: Int = 0,
    val proteinPerServing: Double = 0.0,
    val carbsPerServing: Double = 0.0,
    val fatPerServing: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class WorkoutSetType {
    NORMAL,
    DROPSET,
    REST_PAUSE,
    SUPERSET;

    fun defaultSubEntry(
        parentWeightKg: Double,
        parentReps: Int,
        lastSubEntry: SetSubEntry? = null
    ): SetSubEntry {
        val baseWeight = (lastSubEntry?.weightKg ?: parentWeightKg).coerceAtLeast(0.0)
        val baseReps = (lastSubEntry?.reps ?: parentReps).coerceIn(1, 100)
        return when (this) {
            DROPSET -> {
                val dropped = (kotlin.math.round((baseWeight * 0.8) / 2.5) * 2.5).coerceAtLeast(0.0)
                SetSubEntry(weightKg = dropped, reps = baseReps, exerciseName = "")
            }
            REST_PAUSE -> {
                SetSubEntry(
                    weightKg = baseWeight,
                    reps = (baseReps / 2).coerceIn(2, 100),
                    exerciseName = ""
                )
            }
            SUPERSET -> {
                SetSubEntry(weightKg = baseWeight, reps = baseReps, exerciseName = "")
            }
            NORMAL -> SetSubEntry(weightKg = baseWeight, reps = baseReps, exerciseName = "")
        }
    }

    companion object {
        fun fromRaw(raw: String?): WorkoutSetType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SetSubEntry(
    val weightKg: Double = 0.0,
    val reps: Int = 8,
    val exerciseName: String = ""
)

@Keep
@IgnoreExtraProperties
data class PlannedSet(
    val targetReps: Int = 8,
    val targetWeightKg: Double = 60.0,
    val targetRpe: Double = 8.0,
    val setType: String = WorkoutSetType.NORMAL.name,
    val subSets: List<SetSubEntry> = emptyList()
) {
    fun resolvedSetType(): WorkoutSetType = WorkoutSetType.fromRaw(setType)
}

@Keep
@IgnoreExtraProperties
data class PlannedExercise(
    val exerciseName: String = "",
    val targetSets: Int = 3,
    val targetReps: Int = 8,
    val targetWeightKg: Double = 60.0,
    val targetRpe: Double = 8.0,
    val plannedSets: List<PlannedSet> = emptyList()
) {
    fun resolvedSets(): List<PlannedSet> {
        if (plannedSets.isNotEmpty()) return plannedSets
        return List(targetSets.coerceAtLeast(1)) {
            PlannedSet(
                targetReps = targetReps,
                targetWeightKg = targetWeightKg,
                targetRpe = targetRpe
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutTemplate(
    @DocumentId val id: String = "",
    val name: String = "",
    val focusTag: String = "Strength",
    val exercises: List<PlannedExercise> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PerformedSet(
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val targetRpe: Double = 8.0,
    val actualRpe: Double? = null,
    val estimatedRpe: Double? = null,
    val completed: Boolean = false,
    val setType: String = WorkoutSetType.NORMAL.name,
    val subSets: List<SetSubEntry> = emptyList()
) {
    fun resolvedSetType(): WorkoutSetType = WorkoutSetType.fromRaw(setType)

    fun totalVolumeKg(): Double {
        val primary = weightKg.coerceAtLeast(0.0) * reps.coerceAtLeast(0)
        val extra = subSets.sumOf { it.weightKg.coerceAtLeast(0.0) * it.reps.coerceAtLeast(0) }
        return primary + extra
    }
}

@Keep
@IgnoreExtraProperties
data class PerformedExercise(
    val exerciseName: String = "",
    val sets: List<PerformedSet> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val dateIso: String = "",
    val templateName: String = "",
    val durationMinutes: Int = 45,
    val totalVolumeKg: Double = 0.0,
    val completedSets: Int = 0,
    val fatigueRating: Int = 3,
    val exercises: List<PerformedExercise> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun averageActualRpe(): Double? {
        val rpes = exercises.flatMap { it.sets }.mapNotNull { if (it.completed) it.actualRpe else null }
        return rpes.takeIf { it.isNotEmpty() }?.average()
    }
}

enum class SplitDayOfWeek(val key: String, val shortLabel: String, val fullLabel: String) {
    MON("MON", "Mon", "Monday"),
    TUE("TUE", "Tue", "Tuesday"),
    WED("WED", "Wed", "Wednesday"),
    THU("THU", "Thu", "Thursday"),
    FRI("FRI", "Fri", "Friday"),
    SAT("SAT", "Sat", "Saturday"),
    SUN("SUN", "Sun", "Sunday");

    companion object {
        fun fromKey(raw: String?): SplitDayOfWeek? = entries.firstOrNull { it.key == raw }

        fun today(): SplitDayOfWeek {
            val cal = java.util.Calendar.getInstance()
            return when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
                java.util.Calendar.MONDAY -> MON
                java.util.Calendar.TUESDAY -> TUE
                java.util.Calendar.WEDNESDAY -> WED
                java.util.Calendar.THURSDAY -> THU
                java.util.Calendar.FRIDAY -> FRI
                java.util.Calendar.SATURDAY -> SAT
                else -> SUN
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutSplitWeek(
    @DocumentId val id: String = "",
    val weekNumber: Int = 1,
    val label: String = "Week 1",
    val dayAssignments: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun workoutForDay(day: SplitDayOfWeek): String? =
        dayAssignments[day.key]?.trim()?.takeIf { it.isNotEmpty() }

    val trainingDaysCount: Int
        get() = SplitDayOfWeek.entries.count { workoutForDay(it) != null }
}

// --- COMPUTED UI & DOMAIN MODELS ---

data class FoodCatalogItem(
    val id: String,
    val name: String,
    val category: FoodCategory,
    val servingSizeG: Double,
    val servingLabel: String,
    val caloriesPerServing: Int,
    val proteinPerServing: Double,
    val carbsPerServing: Double,
    val fatPerServing: Double,
    val customOwned: Boolean = false
) {
    fun scaledCalories(grams: Double): Int =
        ((caloriesPerServing.toDouble() / servingSizeG.coerceAtLeast(1.0)) * grams).toInt().coerceAtLeast(0)

    fun scaledProtein(grams: Double): Double =
        ((proteinPerServing / servingSizeG.coerceAtLeast(1.0)) * grams).coerceAtLeast(0.0)

    fun scaledCarbs(grams: Double): Double =
        ((carbsPerServing / servingSizeG.coerceAtLeast(1.0)) * grams).coerceAtLeast(0.0)

    fun scaledFat(grams: Double): Double =
        ((fatPerServing / servingSizeG.coerceAtLeast(1.0)) * grams).coerceAtLeast(0.0)
}

data class MetabolicSummary(
    val bmrKcal: Int,
    val deeKcal: Int,
    val deltaKcal: Int,
    val targetKcal: Int,
    val proteinTargetG: Int,
    val carbsTargetG: Int,
    val fatTargetG: Int
)

data class DayNutritionSummary(
    val dateIso: String,
    val plannedCalories: Int,
    val consumedCalories: Int,
    val consumedProteinG: Double,
    val consumedCarbsG: Double,
    val consumedFatG: Double,
    val manualOverrideKcal: Int? = null
) {
    val effectiveCalories: Int
        get() = if (consumedCalories > 0) consumedCalories else (manualOverrideKcal ?: 0)
}

data class DayComplianceSnapshot(
    val dateIso: String,
    val dayShort: String,
    val weightLogged: Boolean,
    val caloriesOnTarget: Boolean,
    val stepsHit: Boolean,
    val workoutCompleted: Boolean
) {
    val pillarsHit: Int
        get() = listOf(weightLogged, caloriesOnTarget, stepsHit, workoutCompleted).count { it }
    val scorePct: Int
        get() = (pillarsHit * 25)
}

data class ComplianceDashboardStats(
    val overallRatePct: Int,
    val dietConsistencyPct: Int,
    val weighInConsistencyPct: Int,
    val stepsConsistencyPct: Int,
    val activeStreakDays: Int,
    val workoutsThisWeek: Int,
    val averageFatigue: Double?,
    val recentDays: List<DayComplianceSnapshot>
)

data class StrengthMilestone(
    val exerciseName: String,
    val bestWeightKg: Double,
    val bestReps: Int,
    val estimated1RmKg: Double,
    val bestSessionVolumeKg: Double,
    val lastDateIso: String,
    val totalSessionsLogged: Int
)

data class WeeklyLogSummary(
    val weekNumber: Int,
    val startDateIso: String,
    val endDateIso: String,
    val days: List<DailyLog>,
    val avgWeightKg: Double?,
    val avgSteps: Int?,
    val avgKcal: Int?,
    val avgFatigue: Double?
)

data class PreviousSetRecord(
    val weightKg: Double,
    val reps: Int,
    val actualRpe: Double? = null
)

data class PreviousWorkoutReference(
    val workoutName: String,
    val dateIso: String,
    val setsByExerciseKey: Map<String, List<PreviousSetRecord>>
) {
    fun setsForExercise(exerciseName: String): List<PreviousSetRecord> {
        return setsByExerciseKey[exerciseName.trim().lowercase()].orEmpty()
    }
}

data class CompletedWorkoutSummary(
    val workoutName: String,
    val dateIso: String,
    val durationMinutes: Int,
    val durationSeconds: Long,
    val totalVolumeKg: Double,
    val completedSets: Int,
    val totalSets: Int,
    val exercisesCount: Int,
    val averageRpe: Double?,
    val fatigueRating: Int,
    val newPrExercises: List<String> = emptyList(),
    val previousVolumeKg: Double? = null,
    val performedExercises: List<PerformedExercise> = emptyList(),
    val isFreestyle: Boolean = false
)
