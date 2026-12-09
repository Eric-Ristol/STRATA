package com.example.ai

import com.example.model.MealSlot
import com.example.model.PlannedExercise

enum class AiInsightCategory(val label: String) {
    WORKOUT("Workout History"),
    DIET("Diet & Nutrition")
}

enum class InsightSeverity(val label: String) {
    STRENGTH("Strength"),
    WATCH("Watch"),
    TIP("Tip");

    companion object {
        fun fromRaw(raw: String?): InsightSeverity = when (raw?.uppercase()) {
            "STRENGTH" -> STRENGTH
            "WATCH" -> WATCH
            else -> TIP
        }
    }
}

data class AiInsightBullet(
    val title: String,
    val detail: String,
    val severity: InsightSeverity
)

data class AiInsightReport(
    val category: AiInsightCategory,
    val headline: String,
    val metricBadge: String,
    val keyInsights: List<AiInsightBullet>,
    val nextAction: String
)

data class AiDietPlanMeal(
    val slot: MealSlot,
    val foodName: String,
    val servingGrams: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val note: String
)

data class AiDietPlan(
    val planTitle: String,
    val summary: String,
    val targetKcal: Int,
    val meals: List<AiDietPlanMeal>
) {
    val totalCalories: Int get() = meals.sumOf { it.calories }
    val totalProteinG: Double get() = meals.sumOf { it.proteinG }
    val totalCarbsG: Double get() = meals.sumOf { it.carbsG }
    val totalFatG: Double get() = meals.sumOf { it.fatG }
}

data class AiWorkoutPlanDay(
    val name: String,
    val focusTag: String,
    val exercises: List<PlannedExercise>
)

data class AiWorkoutPlan(
    val planTitle: String,
    val summary: String,
    val daysPerWeek: Int,
    val sessions: List<AiWorkoutPlanDay>
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

enum class AiBuddyTab(val label: String) {
    CHAT("Coach Chat"),
    INSIGHTS("Insights"),
    PLANS("Simple Plans")
}
