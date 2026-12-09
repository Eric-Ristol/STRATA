package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.example.model.DayComplianceSnapshot
import com.example.model.FitnessGoal
import com.example.model.MetabolicEngine
import com.example.viewmodel.IronMetricUiState

data class WidgetTelemetrySnapshot(
    val goalLabel: String,
    val consumedKcal: Int,
    val targetKcal: Int,
    val proteinG: Int,
    val proteinTargetG: Int,
    val carbsG: Int,
    val carbsTargetG: Int,
    val fatG: Int,
    val fatTargetG: Int,
    val latestWeightKg: Double?,
    val weeklyAvgWeightKg: Double?,
    val overallCompliancePct: Int,
    val dietConsistencyPct: Int,
    val weighInConsistencyPct: Int,
    val workoutsThisWeek: Int,
    val averageFatigue: Double?,
    val activeStreakDays: Int,
    val recentDays: List<DayComplianceSnapshot>
)

/**
 * Lightweight SharedPreferences cache bridging live Firestore-backed [IronMetricUiState.Ready]
 * telemetry to Android Home Screen App Widgets with instant updates.
 */
object WidgetSnapshotStore {
    private const val PREFS_NAME = "ironmetric_widget_telemetry"

    private const val KEY_GOAL_LABEL = "goal_label"
    private const val KEY_CONSUMED_KCAL = "consumed_kcal"
    private const val KEY_TARGET_KCAL = "target_kcal"
    private const val KEY_PROTEIN_G = "protein_g"
    private const val KEY_PROTEIN_TARGET_G = "protein_target_g"
    private const val KEY_CARBS_G = "carbs_g"
    private const val KEY_CARBS_TARGET_G = "carbs_target_g"
    private const val KEY_FAT_G = "fat_g"
    private const val KEY_FAT_TARGET_G = "fat_target_g"
    private const val KEY_LATEST_WEIGHT = "latest_weight"
    private const val KEY_WEEKLY_AVG_WEIGHT = "weekly_avg_weight"
    private const val KEY_OVERALL_PCT = "overall_pct"
    private const val KEY_DIET_PCT = "diet_pct"
    private const val KEY_WEIGHIN_PCT = "weighin_pct"
    private const val KEY_WORKOUTS_WK = "workouts_wk"
    private const val KEY_AVG_FATIGUE = "avg_fatigue"
    private const val KEY_STREAK_DAYS = "streak_days"
    private const val KEY_RECENT_DAYS = "recent_days"

    fun saveAndRefreshWidgets(context: Context, state: IronMetricUiState.Ready) {
        val appContext = context.applicationContext
        val todayIso = MetabolicEngine.todayIso()
        val todayLog = state.dailyLogs.firstOrNull { it.dateIso == todayIso }
        val todayNutrition = MetabolicEngine.calculateDayNutrition(
            dateIso = todayIso,
            dailyMealEntries = state.mealEntriesAll,
            dailyLog = todayLog
        )
        val todayCompliance = MetabolicEngine.calculateComplianceStats(
            profile = state.profile,
            metabolic = state.metabolic,
            logs = state.dailyLogs,
            mealEntries = state.mealEntriesAll,
            sessions = state.workoutSessions,
            anchorDateIso = todayIso
        )
        val loggedWeight = state.dailyLogs.lastOrNull { it.weightKg != null }?.weightKg

        val snapshot = WidgetTelemetrySnapshot(
            goalLabel = FitnessGoal.fromRaw(state.profile.goal).label,
            consumedKcal = todayNutrition.effectiveCalories,
            targetKcal = state.metabolic.targetKcal,
            proteinG = todayNutrition.consumedProteinG.toInt(),
            proteinTargetG = state.metabolic.proteinTargetG,
            carbsG = todayNutrition.consumedCarbsG.toInt(),
            carbsTargetG = state.metabolic.carbsTargetG,
            fatG = todayNutrition.consumedFatG.toInt(),
            fatTargetG = state.metabolic.fatTargetG,
            latestWeightKg = loggedWeight,
            weeklyAvgWeightKg = state.weeklyAvgWeightKg,
            overallCompliancePct = todayCompliance.overallRatePct,
            dietConsistencyPct = todayCompliance.dietConsistencyPct,
            weighInConsistencyPct = todayCompliance.weighInConsistencyPct,
            workoutsThisWeek = todayCompliance.workoutsThisWeek,
            averageFatigue = todayCompliance.averageFatigue,
            activeStreakDays = todayCompliance.activeStreakDays,
            recentDays = todayCompliance.recentDays
        )

        saveSnapshot(appContext, snapshot)
        refreshAllWidgets(appContext)
    }

    fun clearAndRefreshWidgets(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        refreshAllWidgets(appContext)
    }

    private fun saveSnapshot(context: Context, s: WidgetTelemetrySnapshot) {
        val serializedDays = s.recentDays.joinToString("|") { d ->
            listOf(
                d.dateIso,
                d.dayShort,
                if (d.weightLogged) "1" else "0",
                if (d.caloriesOnTarget) "1" else "0",
                if (d.stepsHit) "1" else "0",
                if (d.workoutCompleted) "1" else "0"
            ).joinToString(",")
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GOAL_LABEL, s.goalLabel)
            .putInt(KEY_CONSUMED_KCAL, s.consumedKcal)
            .putInt(KEY_TARGET_KCAL, s.targetKcal)
            .putInt(KEY_PROTEIN_G, s.proteinG)
            .putInt(KEY_PROTEIN_TARGET_G, s.proteinTargetG)
            .putInt(KEY_CARBS_G, s.carbsG)
            .putInt(KEY_CARBS_TARGET_G, s.carbsTargetG)
            .putInt(KEY_FAT_G, s.fatG)
            .putInt(KEY_FAT_TARGET_G, s.fatTargetG)
            .putFloat(KEY_LATEST_WEIGHT, s.latestWeightKg?.toFloat() ?: -1f)
            .putFloat(KEY_WEEKLY_AVG_WEIGHT, s.weeklyAvgWeightKg?.toFloat() ?: -1f)
            .putInt(KEY_OVERALL_PCT, s.overallCompliancePct)
            .putInt(KEY_DIET_PCT, s.dietConsistencyPct)
            .putInt(KEY_WEIGHIN_PCT, s.weighInConsistencyPct)
            .putInt(KEY_WORKOUTS_WK, s.workoutsThisWeek)
            .putFloat(KEY_AVG_FATIGUE, s.averageFatigue?.toFloat() ?: -1f)
            .putInt(KEY_STREAK_DAYS, s.activeStreakDays)
            .putString(KEY_RECENT_DAYS, serializedDays)
            .apply()
    }

    fun read(context: Context): WidgetTelemetrySnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawWeight = prefs.getFloat(KEY_LATEST_WEIGHT, -1f)
        val rawAvgWeight = prefs.getFloat(KEY_WEEKLY_AVG_WEIGHT, -1f)
        val rawFatigue = prefs.getFloat(KEY_AVG_FATIGUE, -1f)
        val rawDays = prefs.getString(KEY_RECENT_DAYS, null)

        val parsedDays = rawDays
            ?.takeIf { it.isNotBlank() }
            ?.split("|")
            ?.mapNotNull { entry ->
                val parts = entry.split(",")
                if (parts.size < 6) null
                else DayComplianceSnapshot(
                    dateIso = parts[0],
                    dayShort = parts[1],
                    weightLogged = parts[2] == "1",
                    caloriesOnTarget = parts[3] == "1",
                    stepsHit = parts[4] == "1",
                    workoutCompleted = parts[5] == "1"
                )
            }
            ?.takeIf { it.isNotEmpty() }
            ?: defaultEmptyRecentDays()

        return WidgetTelemetrySnapshot(
            goalLabel = prefs.getString(KEY_GOAL_LABEL, "Maintain") ?: "Maintain",
            consumedKcal = prefs.getInt(KEY_CONSUMED_KCAL, 0),
            targetKcal = prefs.getInt(KEY_TARGET_KCAL, 2672),
            proteinG = prefs.getInt(KEY_PROTEIN_G, 0),
            proteinTargetG = prefs.getInt(KEY_PROTEIN_TARGET_G, 167),
            carbsG = prefs.getInt(KEY_CARBS_G, 0),
            carbsTargetG = prefs.getInt(KEY_CARBS_TARGET_G, 334),
            fatG = prefs.getInt(KEY_FAT_G, 0),
            fatTargetG = prefs.getInt(KEY_FAT_TARGET_G, 74),
            latestWeightKg = rawWeight.takeIf { it > 0f }?.toDouble(),
            weeklyAvgWeightKg = rawAvgWeight.takeIf { it > 0f }?.toDouble(),
            overallCompliancePct = prefs.getInt(KEY_OVERALL_PCT, 0),
            dietConsistencyPct = prefs.getInt(KEY_DIET_PCT, 0),
            weighInConsistencyPct = prefs.getInt(KEY_WEIGHIN_PCT, 0),
            workoutsThisWeek = prefs.getInt(KEY_WORKOUTS_WK, 0),
            averageFatigue = rawFatigue.takeIf { it > 0f }?.toDouble(),
            activeStreakDays = prefs.getInt(KEY_STREAK_DAYS, 0),
            recentDays = parsedDays
        )
    }

    private fun defaultEmptyRecentDays(): List<DayComplianceSnapshot> {
        val dates = MetabolicEngine.lastNDatesEndingAt(MetabolicEngine.todayIso(), 7)
        return dates.map { dateIso ->
            DayComplianceSnapshot(
                dateIso = dateIso,
                dayShort = MetabolicEngine.shortDayLabel(dateIso),
                weightLogged = false,
                caloriesOnTarget = false,
                stepsHit = false,
                workoutCompleted = false
            )
        }
    }

    fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val providers = listOf(
            ComplianceWidgetProvider::class.java,
            MacrosWidgetProvider::class.java,
            DashboardOverviewWidgetProvider::class.java,
            QuickActionsWidgetProvider::class.java,
            AiBuddySmallWidgetProvider::class.java,
            AiBuddyMediumWidgetProvider::class.java
        )
        providers.forEach { providerClass ->
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isNotEmpty()) {
                when (providerClass) {
                    ComplianceWidgetProvider::class.java ->
                        ids.forEach { ComplianceWidgetProvider.updateWidget(context, manager, it) }
                    MacrosWidgetProvider::class.java ->
                        ids.forEach { MacrosWidgetProvider.updateWidget(context, manager, it) }
                    DashboardOverviewWidgetProvider::class.java ->
                        ids.forEach { DashboardOverviewWidgetProvider.updateWidget(context, manager, it) }
                    QuickActionsWidgetProvider::class.java ->
                        ids.forEach { QuickActionsWidgetProvider.updateWidget(context, manager, it) }
                    AiBuddySmallWidgetProvider::class.java ->
                        ids.forEach { AiBuddySmallWidgetProvider.updateWidget(context, manager, it) }
                    AiBuddyMediumWidgetProvider::class.java ->
                        ids.forEach { AiBuddyMediumWidgetProvider.updateWidget(context, manager, it) }
                }
            }
        }
    }
}
