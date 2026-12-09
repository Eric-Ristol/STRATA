package com.example.data

import com.example.model.CustomFood
import com.example.model.DailyLog
import com.example.model.MealEntry
import com.example.model.MetabolicEngine
import com.example.model.SplitDayOfWeek
import com.example.model.UserProfile
import com.example.model.WorkoutSession
import com.example.model.WorkoutSplitWeek
import com.example.model.WorkoutTemplate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class UserDataExportBundle(
    val userId: String,
    val userEmail: String?,
    val exportedAtIso: String,
    val profile: UserProfile?,
    val dailyLogs: List<DailyLog>,
    val mealEntries: List<MealEntry>,
    val customFoods: List<CustomFood>,
    val workoutTemplates: List<WorkoutTemplate>,
    val workoutSessions: List<WorkoutSession>,
    val workoutSplitWeeks: List<WorkoutSplitWeek> = emptyList()
)

object DataExportFormatter {

    enum class ExportFormat(
        val label: String,
        val subtitle: String,
        val extension: String,
        val mimeType: String
    ) {
        JSON(
            label = "JSON (Complete Archive)",
            subtitle = "Structured machine-readable file with all profile targets, logs, meals, routines, and sets.",
            extension = "json",
            mimeType = "application/json"
        ),
        CSV(
            label = "CSV (Spreadsheet)",
            subtitle = "Tabular format ready for Excel, Google Sheets, or Numbers.",
            extension = "csv",
            mimeType = "text/csv"
        )
    }

    fun currentUtcIsoTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date())
    }

    fun suggestedFileName(
        format: ExportFormat,
        dateIso: String = MetabolicEngine.todayIso()
    ): String = "strata-data-$dateIso.${format.extension}"

    fun format(bundle: UserDataExportBundle, format: ExportFormat): String = when (format) {
        ExportFormat.JSON -> formatJson(bundle)
        ExportFormat.CSV -> formatCsv(bundle)
    }

    fun formatJson(bundle: UserDataExportBundle): String {
        val sb = StringBuilder(4096)
        sb.append("{\n")

        // exportMetadata
        sb.append("  \"exportMetadata\": {\n")
        sb.append("    \"app\": \"STRATA\",\n")
        sb.append("    \"schemaVersion\": 1,\n")
        sb.append("    \"exportedAtUtc\": ${jsonString(bundle.exportedAtIso)},\n")
        sb.append("    \"userId\": ${jsonString(bundle.userId)},\n")
        sb.append("    \"email\": ${jsonNullableString(bundle.userEmail)},\n")
        sb.append("    \"recordCounts\": {\n")
        sb.append("      \"dailyLogs\": ${bundle.dailyLogs.size},\n")
        sb.append("      \"mealEntries\": ${bundle.mealEntries.size},\n")
        sb.append("      \"customFoods\": ${bundle.customFoods.size},\n")
        sb.append("      \"workoutTemplates\": ${bundle.workoutTemplates.size},\n")
        sb.append("      \"workoutSessions\": ${bundle.workoutSessions.size},\n")
        sb.append("      \"workoutSplitWeeks\": ${bundle.workoutSplitWeeks.size}\n")
        sb.append("    }\n")
        sb.append("  },\n")

        // profile
        val p = bundle.profile
        if (p == null) {
            sb.append("  \"profile\": null,\n")
        } else {
            sb.append("  \"profile\": {\n")
            sb.append("    \"weightKg\": ${p.weightKg},\n")
            sb.append("    \"heightCm\": ${p.heightCm},\n")
            sb.append("    \"age\": ${p.age},\n")
            sb.append("    \"gender\": ${jsonString(p.gender)},\n")
            sb.append("    \"activityLevel\": ${jsonString(p.activityLevel)},\n")
            sb.append("    \"goal\": ${jsonString(p.goal)},\n")
            sb.append("    \"aggressiveness\": ${jsonString(p.aggressiveness)},\n")
            sb.append("    \"dailyStepGoal\": ${p.dailyStepGoal},\n")
            sb.append("    \"proteinPct\": ${p.proteinPct},\n")
            sb.append("    \"carbsPct\": ${p.carbsPct},\n")
            sb.append("    \"fatPct\": ${p.fatPct}\n")
            sb.append("  },\n")
        }

        // dailyLogs
        sb.append("  \"dailyLogs\": [")
        bundle.dailyLogs.sortedBy { it.dateIso }.forEachIndexed { idx, log ->
            if (idx == 0) sb.append("\n") else sb.append(",\n")
            sb.append("    {\n")
            sb.append("      \"dateIso\": ${jsonString(log.dateIso)},\n")
            sb.append("      \"weekNumber\": ${log.weekNumber},\n")
            sb.append("      \"timeLabel\": ${jsonNullableString(log.timeLabel)},\n")
            sb.append("      \"weightKg\": ${log.weightKg ?: "null"},\n")
            sb.append("      \"steps\": ${log.steps ?: "null"},\n")
            sb.append("      \"manualKcal\": ${log.manualKcal ?: "null"},\n")
            sb.append("      \"fatigue\": ${log.fatigue ?: "null"},\n")
            sb.append("      \"notes\": ${jsonNullableString(log.notes)}\n")
            sb.append("    }")
        }
        if (bundle.dailyLogs.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // mealEntries
        sb.append("  \"mealEntries\": [")
        bundle.mealEntries
            .sortedWith(compareBy<MealEntry> { it.planType }.thenBy { it.dateIso }.thenBy { it.mealSlot })
            .forEachIndexed { idx, meal ->
                if (idx == 0) sb.append("\n") else sb.append(",\n")
                sb.append("    {\n")
                sb.append("      \"id\": ${jsonString(meal.id)},\n")
                sb.append("      \"planType\": ${jsonString(meal.planType)},\n")
                sb.append("      \"dateIso\": ${jsonString(meal.dateIso)},\n")
                sb.append("      \"mealSlot\": ${jsonString(meal.mealSlot)},\n")
                sb.append("      \"foodId\": ${jsonString(meal.foodId)},\n")
                sb.append("      \"foodName\": ${jsonString(meal.foodName)},\n")
                sb.append("      \"servingGrams\": ${meal.servingGrams},\n")
                sb.append("      \"calories\": ${meal.calories},\n")
                sb.append("      \"proteinG\": ${meal.proteinG},\n")
                sb.append("      \"carbsG\": ${meal.carbsG},\n")
                sb.append("      \"fatG\": ${meal.fatG},\n")
                sb.append("      \"completed\": ${meal.completed}\n")
                sb.append("    }")
            }
        if (bundle.mealEntries.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // customFoods
        sb.append("  \"customFoods\": [")
        bundle.customFoods.sortedBy { it.name.lowercase(Locale.US) }.forEachIndexed { idx, food ->
            if (idx == 0) sb.append("\n") else sb.append(",\n")
            sb.append("    {\n")
            sb.append("      \"id\": ${jsonString(food.id)},\n")
            sb.append("      \"name\": ${jsonString(food.name)},\n")
            sb.append("      \"category\": ${jsonString(food.category)},\n")
            sb.append("      \"servingSizeG\": ${food.servingSizeG},\n")
            sb.append("      \"servingLabel\": ${jsonString(food.servingLabel)},\n")
            sb.append("      \"caloriesPerServing\": ${food.caloriesPerServing},\n")
            sb.append("      \"proteinPerServing\": ${food.proteinPerServing},\n")
            sb.append("      \"carbsPerServing\": ${food.carbsPerServing},\n")
            sb.append("      \"fatPerServing\": ${food.fatPerServing}\n")
            sb.append("    }")
        }
        if (bundle.customFoods.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // workoutTemplates
        sb.append("  \"workoutTemplates\": [")
        bundle.workoutTemplates.sortedBy { it.name.lowercase(Locale.US) }.forEachIndexed { idx, tpl ->
            if (idx == 0) sb.append("\n") else sb.append(",\n")
            sb.append("    {\n")
            sb.append("      \"id\": ${jsonString(tpl.id)},\n")
            sb.append("      \"name\": ${jsonString(tpl.name)},\n")
            sb.append("      \"focusTag\": ${jsonString(tpl.focusTag)},\n")
            sb.append("      \"exercises\": [")
            tpl.exercises.forEachIndexed { exIdx, ex ->
                if (exIdx == 0) sb.append("\n") else sb.append(",\n")
                val resolvedSets = ex.resolvedSets()
                sb.append("        {\n")
                sb.append("          \"exerciseName\": ${jsonString(ex.exerciseName)},\n")
                sb.append("          \"plannedSets\": [")
                resolvedSets.forEachIndexed { sIdx, set ->
                    if (sIdx == 0) sb.append("\n") else sb.append(",\n")
                    sb.append(
                        "            {\"setNumber\": ${sIdx + 1}, \"targetWeightKg\": ${set.targetWeightKg}, \"targetReps\": ${set.targetReps}, \"targetRpe\": ${set.targetRpe}}"
                    )
                }
                if (resolvedSets.isNotEmpty()) sb.append("\n          ")
                sb.append("]\n")
                sb.append("        }")
            }
            if (tpl.exercises.isNotEmpty()) sb.append("\n      ")
            sb.append("]\n")
            sb.append("    }")
        }
        if (bundle.workoutTemplates.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // workoutSessions
        sb.append("  \"workoutSessions\": [")
        bundle.workoutSessions.sortedBy { it.dateIso }.forEachIndexed { idx, session ->
            if (idx == 0) sb.append("\n") else sb.append(",\n")
            sb.append("    {\n")
            sb.append("      \"id\": ${jsonString(session.id)},\n")
            sb.append("      \"dateIso\": ${jsonString(session.dateIso)},\n")
            sb.append("      \"templateName\": ${jsonString(session.templateName)},\n")
            sb.append("      \"durationMinutes\": ${session.durationMinutes},\n")
            sb.append("      \"totalVolumeKg\": ${session.totalVolumeKg},\n")
            sb.append("      \"completedSets\": ${session.completedSets},\n")
            sb.append("      \"fatigueRating\": ${session.fatigueRating},\n")
            sb.append("      \"exercises\": [")
            session.exercises.forEachIndexed { exIdx, ex ->
                if (exIdx == 0) sb.append("\n") else sb.append(",\n")
                sb.append("        {\n")
                sb.append("          \"exerciseName\": ${jsonString(ex.exerciseName)},\n")
                sb.append("          \"sets\": [")
                ex.sets.forEachIndexed { sIdx, s ->
                    if (sIdx == 0) sb.append("\n") else sb.append(",\n")
                    sb.append(
                        "            {\"setNumber\": ${sIdx + 1}, \"weightKg\": ${s.weightKg}, \"reps\": ${s.reps}, \"targetRpe\": ${s.targetRpe}, \"actualRpe\": ${s.actualRpe ?: "null"}, \"estimatedRpe\": ${s.estimatedRpe ?: "null"}, \"completed\": ${s.completed}}"
                    )
                }
                if (ex.sets.isNotEmpty()) sb.append("\n          ")
                sb.append("]\n")
                sb.append("        }")
            }
            if (session.exercises.isNotEmpty()) sb.append("\n      ")
            sb.append("]\n")
            sb.append("    }")
        }
        if (bundle.workoutSessions.isNotEmpty()) sb.append("\n  ")
        sb.append("],\n")

        // workoutSplitWeeks
        sb.append("  \"workoutSplitWeeks\": [")
        bundle.workoutSplitWeeks.sortedBy { it.weekNumber }.forEachIndexed { idx, week ->
            if (idx == 0) sb.append("\n") else sb.append(",\n")
            sb.append("    {\n")
            sb.append("      \"id\": ${jsonString(week.id)},\n")
            sb.append("      \"weekNumber\": ${week.weekNumber},\n")
            sb.append("      \"label\": ${jsonString(week.label)},\n")
            sb.append("      \"dayAssignments\": {")
            val orderedDays = SplitDayOfWeek.entries.mapNotNull { d ->
                week.workoutForDay(d)?.let { d.key to it }
            }
            orderedDays.forEachIndexed { dIdx, (dayKey, workoutName) ->
                if (dIdx > 0) sb.append(", ")
                sb.append("${jsonString(dayKey)}: ${jsonString(workoutName)}")
            }
            sb.append("}\n")
            sb.append("    }")
        }
        if (bundle.workoutSplitWeeks.isNotEmpty()) sb.append("\n  ")
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun formatCsv(bundle: UserDataExportBundle): String {
        val sb = StringBuilder(4096)

        // Export metadata
        sb.appendLine("# STRATA PERSONAL DATA EXPORT")
        sb.appendLine(csvRow("exported_at_utc", "user_id", "email"))
        sb.appendLine(csvRow(bundle.exportedAtIso, bundle.userId, bundle.userEmail.orEmpty()))
        sb.appendLine()

        // Profile
        sb.appendLine("# SECTION: PROFILE")
        sb.appendLine(
            csvRow(
                "weight_kg", "height_cm", "age", "gender", "activity_level",
                "goal", "aggressiveness", "daily_step_goal", "protein_pct", "carbs_pct", "fat_pct"
            )
        )
        bundle.profile?.let { p ->
            sb.appendLine(
                csvRow(
                    p.weightKg, p.heightCm, p.age, p.gender, p.activityLevel,
                    p.goal, p.aggressiveness, p.dailyStepGoal, p.proteinPct, p.carbsPct, p.fatPct
                )
            )
        }
        sb.appendLine()

        // Daily Logs
        sb.appendLine("# SECTION: DAILY_LOGS")
        sb.appendLine(csvRow("date_iso", "week_number", "time_label", "weight_kg", "steps", "manual_kcal", "fatigue", "notes"))
        bundle.dailyLogs.sortedBy { it.dateIso }.forEach { log ->
            sb.appendLine(
                csvRow(
                    log.dateIso,
                    log.weekNumber,
                    log.timeLabel.orEmpty(),
                    log.weightKg?.toString().orEmpty(),
                    log.steps?.toString().orEmpty(),
                    log.manualKcal?.toString().orEmpty(),
                    log.fatigue?.toString().orEmpty(),
                    log.notes.orEmpty()
                )
            )
        }
        sb.appendLine()

        // Meal Entries
        sb.appendLine("# SECTION: MEAL_ENTRIES")
        sb.appendLine(csvRow("plan_type", "date_iso", "meal_slot", "food_name", "serving_grams", "calories", "protein_g", "carbs_g", "fat_g", "completed"))
        bundle.mealEntries
            .sortedWith(compareBy<MealEntry> { it.planType }.thenBy { it.dateIso }.thenBy { it.mealSlot })
            .forEach { m ->
                sb.appendLine(
                    csvRow(
                        m.planType, m.dateIso, m.mealSlot, m.foodName, m.servingGrams,
                        m.calories, m.proteinG, m.carbsG, m.fatG, m.completed
                    )
                )
            }
        sb.appendLine()

        // Custom Foods
        sb.appendLine("# SECTION: CUSTOM_FOODS")
        sb.appendLine(csvRow("name", "category", "serving_size_g", "serving_label", "calories_per_serving", "protein_g", "carbs_g", "fat_g"))
        bundle.customFoods.sortedBy { it.name.lowercase(Locale.US) }.forEach { f ->
            sb.appendLine(
                csvRow(
                    f.name, f.category, f.servingSizeG, f.servingLabel,
                    f.caloriesPerServing, f.proteinPerServing, f.carbsPerServing, f.fatPerServing
                )
            )
        }
        sb.appendLine()

        // Workout Templates
        sb.appendLine("# SECTION: WORKOUT_TEMPLATES")
        sb.appendLine(csvRow("template_name", "focus_tag", "exercise_name", "set_number", "target_weight_kg", "target_reps", "target_rpe"))
        bundle.workoutTemplates.sortedBy { it.name.lowercase(Locale.US) }.forEach { tpl ->
            tpl.exercises.forEach { ex ->
                ex.resolvedSets().forEachIndexed { sIdx, set ->
                    sb.appendLine(
                        csvRow(
                            tpl.name, tpl.focusTag, ex.exerciseName, sIdx + 1,
                            set.targetWeightKg, set.targetReps, set.targetRpe
                        )
                    )
                }
            }
        }
        sb.appendLine()

        // Workout Sessions
        sb.appendLine("# SECTION: WORKOUT_SESSIONS")
        sb.appendLine(
            csvRow(
                "date_iso", "workout_name", "duration_minutes", "total_volume_kg",
                "fatigue_rating", "exercise_name", "set_number", "weight_kg", "reps",
                "target_rpe", "actual_rpe", "completed"
            )
        )
        bundle.workoutSessions.sortedBy { it.dateIso }.forEach { session ->
            if (session.exercises.isEmpty()) {
                sb.appendLine(
                    csvRow(
                        session.dateIso, session.templateName, session.durationMinutes,
                        session.totalVolumeKg, session.fatigueRating, "", "", "", "", "", "", ""
                    )
                )
            } else {
                session.exercises.forEach { ex ->
                    ex.sets.forEachIndexed { sIdx, set ->
                        sb.appendLine(
                            csvRow(
                                session.dateIso,
                                session.templateName,
                                session.durationMinutes,
                                session.totalVolumeKg,
                                session.fatigueRating,
                                ex.exerciseName,
                                sIdx + 1,
                                set.weightKg,
                                set.reps,
                                set.targetRpe,
                                set.actualRpe?.toString().orEmpty(),
                                set.completed
                            )
                        )
                    }
                }
            }
        }
        sb.appendLine()

        // Workout Split Weeks
        sb.appendLine("# SECTION: WORKOUT_SPLIT_WEEKS")
        sb.appendLine(csvRow("week_number", "label", "MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"))
        bundle.workoutSplitWeeks.sortedBy { it.weekNumber }.forEach { week ->
            sb.appendLine(
                csvRow(
                    week.weekNumber,
                    week.label,
                    week.workoutForDay(SplitDayOfWeek.MON).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.TUE).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.WED).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.THU).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.FRI).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.SAT).orEmpty(),
                    week.workoutForDay(SplitDayOfWeek.SUN).orEmpty()
                )
            )
        }

        return sb.toString()
    }

    private fun jsonNullableString(value: String?): String =
        if (value == null) "null" else jsonString(value)

    private fun jsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun csvRow(vararg values: Any?): String =
        values.joinToString(",") { csvCell(it?.toString().orEmpty()) }

    private fun csvCell(raw: String): String {
        val safe = if (isFormulaInjectionRisk(raw)) "'$raw" else raw
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (!needsQuotes) {
            safe
        } else {
            "\"${safe.replace("\"", "\"\"")}\""
        }
    }

    private fun isFormulaInjectionRisk(raw: String): Boolean {
        if (raw.isEmpty()) return false
        if (raw[0] == '\t' || raw[0] == '\r') return true
        val firstNonSpace = raw.firstOrNull { it != ' ' } ?: return false
        if (firstNonSpace == '=' || firstNonSpace == '+' || firstNonSpace == '-' || firstNonSpace == '@') {
            return raw.trim().toDoubleOrNull() == null
        }
        return false
    }
}
