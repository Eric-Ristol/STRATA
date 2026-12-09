package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure domain calculation engine mirroring the exact Mifflin-St Jeor spreadsheet math
 * (e.g. 75.0 kg, 175 cm, 25y, Man -> BMR 1724, Moderate DEE 2672 kcal),
 * weekly log averages, compliance scores, and strength training milestones.
 */
object MetabolicEngine {

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val dayShortFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val time24hFormat: SimpleDateFormat
        get() = SimpleDateFormat("HH:mm", Locale.US)

    fun calculateMetabolicSummary(profile: UserProfile): MetabolicSummary {
        val gender = Gender.fromRaw(profile.gender)
        val activity = ActivityLevel.fromRaw(profile.activityLevel)
        val goal = FitnessGoal.fromRaw(profile.goal)
        val aggressiveness = GoalAggressiveness.fromRaw(profile.aggressiveness)

        val genderOffset = if (gender == Gender.MAN) 5.0 else -161.0
        val bmrExact = (10.0 * profile.weightKg) + (6.25 * profile.heightCm) - (5.0 * profile.age) + genderOffset
        val deeExact = bmrExact * activity.multiplier

        val deltaExact = when (goal) {
            FitnessGoal.LOSE_FAT -> -deeExact * aggressiveness.fraction
            FitnessGoal.MAINTAIN -> 0.0
            FitnessGoal.GAIN_MUSCLE -> deeExact * aggressiveness.fraction
        }

        val targetExact = (deeExact + deltaExact).coerceAtLeast(1200.0)
        val targetKcal = targetExact.roundToInt()

        val totalPct = (profile.proteinPct + profile.carbsPct + profile.fatPct).coerceAtLeast(1)
        val proteinG = ((targetKcal * (profile.proteinPct.toDouble() / totalPct)) / 4.0).roundToInt()
        val carbsG = ((targetKcal * (profile.carbsPct.toDouble() / totalPct)) / 4.0).roundToInt()
        val fatG = ((targetKcal * (profile.fatPct.toDouble() / totalPct)) / 9.0).roundToInt()

        return MetabolicSummary(
            bmrKcal = bmrExact.roundToInt(),
            deeKcal = deeExact.roundToInt(),
            deltaKcal = deltaExact.roundToInt(),
            targetKcal = targetKcal,
            proteinTargetG = proteinG,
            carbsTargetG = carbsG,
            fatTargetG = fatG
        )
    }

    fun calculateDayNutrition(
        dateIso: String,
        dailyMealEntries: List<MealEntry>,
        dailyLog: DailyLog?
    ): DayNutritionSummary {
        val entriesForDay = dailyMealEntries.filter {
            it.planType == PlanType.DAILY.name && it.dateIso == dateIso
        }
        val plannedCalories = entriesForDay.sumOf { it.calories }
        val completedEntries = entriesForDay.filter { it.completed }
        val consumedCalories = completedEntries.sumOf { it.calories }
        val consumedProtein = completedEntries.sumOf { it.proteinG }
        val consumedCarbs = completedEntries.sumOf { it.carbsG }
        val consumedFat = completedEntries.sumOf { it.fatG }

        return DayNutritionSummary(
            dateIso = dateIso,
            plannedCalories = plannedCalories,
            consumedCalories = consumedCalories,
            consumedProteinG = consumedProtein,
            consumedCarbsG = consumedCarbs,
            consumedFatG = consumedFat,
            manualOverrideKcal = dailyLog?.manualKcal
        )
    }

    fun buildWeeklySummaries(
        logs: List<DailyLog>,
        mealEntries: List<MealEntry>
    ): List<WeeklyLogSummary> {
        if (logs.isEmpty()) return emptyList()
        val firstLogDateIso = logs.minOf { it.dateIso }
        val grouped = logs.groupBy { log ->
            naturalWeekNumber(dateIso = log.dateIso, firstLogDateIso = firstLogDateIso)
        }.toSortedMap()
        return grouped.map { (week, weekLogs) ->
            val sorted = weekLogs.sortedBy { it.dateIso }
            val weights = sorted.mapNotNull { it.weightKg }
            val steps = sorted.mapNotNull { it.steps }
            val fatigues = sorted.mapNotNull { it.fatigue }
            val kcals = sorted.mapNotNull { log ->
                val dayNut = calculateDayNutrition(log.dateIso, mealEntries, log)
                dayNut.effectiveCalories.takeIf { it > 0 }
            }
            WeeklyLogSummary(
                weekNumber = week,
                startDateIso = sorted.first().dateIso,
                endDateIso = sorted.last().dateIso,
                days = sorted,
                avgWeightKg = weights.takeIf { it.isNotEmpty() }?.average(),
                avgSteps = steps.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                avgKcal = kcals.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                avgFatigue = fatigues.takeIf { it.isNotEmpty() }?.average()
            )
        }
    }

    fun calculateComplianceStats(
        profile: UserProfile,
        metabolic: MetabolicSummary,
        logs: List<DailyLog>,
        mealEntries: List<MealEntry>,
        sessions: List<WorkoutSession>,
        anchorDateIso: String
    ): ComplianceDashboardStats {
        val logMap = logs.associateBy { it.dateIso }
        val sessionDates = sessions.map { it.dateIso }.toSet()
        val recentDates = lastNDatesEndingAt(anchorDateIso, 7)

        val snapshots = recentDates.map { dateIso ->
            val log = logMap[dateIso]
            val nutrition = calculateDayNutrition(dateIso, mealEntries, log)
            val effectiveKcal = nutrition.effectiveCalories
            val tolerance = (metabolic.targetKcal * 0.12).coerceAtLeast(250.0)
            val caloriesOnTarget = effectiveKcal > 0 && abs(effectiveKcal - metabolic.targetKcal) <= tolerance
            val weightLogged = log?.weightKg != null
            val stepsHit = (log?.steps ?: 0) >= (profile.dailyStepGoal * 0.85).toInt()
            val workoutDone = dateIso in sessionDates

            DayComplianceSnapshot(
                dateIso = dateIso,
                dayShort = shortDayLabel(dateIso),
                weightLogged = weightLogged,
                caloriesOnTarget = caloriesOnTarget,
                stepsHit = stepsHit,
                workoutCompleted = workoutDone
            )
        }

        // Only evaluate compliance over tracked days (or all 7 if none)
        val activeDays = snapshots.filter { it.pillarsHit > 0 }
        val denom = activeDays.size.coerceAtLeast(1)

        val weighInRate = ((snapshots.count { it.weightLogged }.toDouble() / 7.0) * 100.0).roundToInt()
        val dietRate = ((snapshots.count { it.caloriesOnTarget }.toDouble() / denom) * 100.0).roundToInt().coerceAtMost(100)
        val stepsRate = ((snapshots.count { it.stepsHit }.toDouble() / denom) * 100.0).roundToInt().coerceAtMost(100)
        val workoutsCount = snapshots.count { it.workoutCompleted }

        // Weighted overall compliance: Weigh-in (25%), Diet (35%), Steps (20%), Weekly Workouts target >=3 (20%)
        val workoutScore = ((workoutsCount.toDouble() / 3.0).coerceAtMost(1.0) * 100.0)
        val overall = (weighInRate * 0.25 + dietRate * 0.35 + stepsRate * 0.20 + workoutScore * 0.20)
            .roundToInt()
            .coerceIn(0, 100)

        var streak = 0
        for (day in snapshots.reversed()) {
            if (day.pillarsHit >= 1) streak++ else break
        }

        val recentFatigues = recentDates.mapNotNull { logMap[it]?.fatigue }
        val avgFatigue = recentFatigues.takeIf { it.isNotEmpty() }?.average()

        return ComplianceDashboardStats(
            overallRatePct = overall,
            dietConsistencyPct = dietRate,
            weighInConsistencyPct = weighInRate,
            stepsConsistencyPct = stepsRate,
            activeStreakDays = streak,
            workoutsThisWeek = workoutsCount,
            averageFatigue = avgFatigue,
            recentDays = snapshots
        )
    }

    private enum class MovementBucket {
        UPPER_PUSH,
        UPPER_PULL,
        LOWER_BODY,
        ARMS_SHOULDERS_CORE
    }

    private fun normalizeSearchText(raw: String): String {
        val decomposed = java.text.Normalizer.normalize(raw.trim().lowercase(), java.text.Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    private fun classifyMovementBucket(exerciseName: String): MovementBucket {
        val norm = normalizeSearchText(exerciseName)
        return when {
            listOf(
                "squat", "sentadilla", "leg ", "legs", "pierna", "cama", "prensa", "press de pierna",
                "hack", "deadlift", "peso muerto", "pes mort", "rdl", "lunge", "zancada", "gambada",
                "calf", "gemelo", "besso", "hamstring", "femoral", "isquio", "quad", "cuadriceps",
                "quadriceps", "glute", "hip thrust", "bulgarian", "bulgara", "adductor", "abductor",
                "step up", "sissy"
            ).any { norm.contains(it) } -> MovementBucket.LOWER_BODY

            listOf(
                "bench", "banca", "chest", "pecho", "pit", "pec", "fly", "apertura", "obertura",
                "dip", "fondo", "fons", "push up", "pushup", "flexion", "incline press",
                "press inclinado", "press inclinat", "press plano", "press pla", "crossover", "cruce"
            ).any { norm.contains(it) } -> MovementBucket.UPPER_PUSH

            listOf(
                "row", "remo", "rem ", "pull", "jalon", "jalo", "lat ", "dominada", "chin up",
                "back", "espalda", "esquena", "pulldown", "face pull", "shrug", "encogimiento",
                "trap", "t-bar", "seal", "rack pull"
            ).any { norm.contains(it) } -> MovementBucket.UPPER_PULL

            else -> MovementBucket.ARMS_SHOULDERS_CORE
        }
    }

    fun filterStrengthMilestones(
        milestones: List<StrengthMilestone>,
        query: String
    ): List<StrengthMilestone> {
        val normalizedQuery = normalizeSearchText(query)
        if (normalizedQuery.isEmpty()) return milestones
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        return milestones.filter { pr ->
            val hay = normalizeSearchText(pr.exerciseName)
            tokens.all { token -> hay.contains(token) }
        }
    }

    fun calculateStrengthMilestones(sessions: List<WorkoutSession>): List<StrengthMilestone> {
        if (sessions.isEmpty()) return emptyList()

        data class ExerciseAccumulator(
            var displayName: String,
            var bestWeight: Double = 0.0,
            var bestReps: Int = 0,
            var best1Rm: Double = 0.0,
            var bestSessionVolume: Double = 0.0,
            var lastDateIso: String = "",
            var lastWorkoutName: String = "",
            var count: Int = 0
        )

        val map = linkedMapOf<String, ExerciseAccumulator>()
        sessions.sortedBy { it.dateIso }.forEach { session ->
            session.exercises.forEach { ex ->
                val cleanName = ex.exerciseName.trim()
                if (cleanName.isEmpty()) return@forEach
                val completedSets = ex.sets.filter { it.completed && it.totalVolumeKg() > 0.0 }
                if (completedSets.isEmpty()) return@forEach
                val key = cleanName.lowercase()
                val acc = map.getOrPut(key) { ExerciseAccumulator(displayName = cleanName) }
                acc.displayName = cleanName
                acc.count++
                if (session.dateIso >= acc.lastDateIso) {
                    acc.lastDateIso = session.dateIso
                    acc.lastWorkoutName = session.templateName.trim()
                }
                val sessionExVol = completedSets.sumOf { it.totalVolumeKg() }
                if (sessionExVol > acc.bestSessionVolume) {
                    acc.bestSessionVolume = sessionExVol
                }
                completedSets.forEach { set ->
                    if (set.weightKg > 0.0 && set.reps > 0) {
                        val est1Rm = estimate1RmFromSet(
                            weightKg = set.weightKg,
                            reps = set.reps,
                            rpe = set.actualRpe
                        )
                        if (est1Rm > acc.best1Rm) {
                            acc.best1Rm = est1Rm
                            acc.bestWeight = set.weightKg
                            acc.bestReps = set.reps
                        }
                    }
                    // For dropsets / rest-pause sets, also check sub-entries if one yields a higher e1RM
                    // (skip superset sub-entries with another exercise name so lifts aren't mixed).
                    val type = set.resolvedSetType()
                    if (type == WorkoutSetType.DROPSET || type == WorkoutSetType.REST_PAUSE) {
                        set.subSets.forEach { sub ->
                            if (sub.weightKg > 0.0 && sub.reps > 0) {
                                val sub1Rm = estimate1RmFromSet(
                                    weightKg = sub.weightKg,
                                    reps = sub.reps,
                                    rpe = set.actualRpe
                                )
                                if (sub1Rm > acc.best1Rm) {
                                    acc.best1Rm = sub1Rm
                                    acc.bestWeight = sub.weightKg
                                    acc.bestReps = sub.reps
                                }
                            }
                        }
                    }
                }
            }
        }

        data class MilestoneWithGroup(
            val milestone: StrengthMilestone,
            val workoutGroup: String
        )

        val entries = map.values.map { acc ->
            MilestoneWithGroup(
                milestone = StrengthMilestone(
                    exerciseName = acc.displayName,
                    bestWeightKg = acc.bestWeight,
                    bestReps = acc.bestReps,
                    estimated1RmKg = acc.best1Rm,
                    bestSessionVolumeKg = acc.bestSessionVolume,
                    lastDateIso = acc.lastDateIso,
                    totalSessionsLogged = acc.count
                ),
                workoutGroup = acc.lastWorkoutName.lowercase().ifBlank { "freestyle" }
            )
        }

        // Balance first-glance PRs across distinct workouts (or movement categories if only 1 workout)
        // so heavy leg exercises never crowd out upper-body & accessory lifts.
        val distinctWorkoutGroups = entries.map { it.workoutGroup }.distinct()
        val groupedQueues: List<MutableList<StrengthMilestone>> = if (distinctWorkoutGroups.size >= 2) {
            entries
                .groupBy { it.workoutGroup }
                .values
                .sortedByDescending { group -> group.maxOf { it.milestone.lastDateIso } }
                .map { group ->
                    group.map { it.milestone }
                        .sortedWith(
                            compareByDescending<StrengthMilestone> { it.lastDateIso }
                                .thenByDescending { it.totalSessionsLogged }
                                .thenByDescending { it.estimated1RmKg }
                        )
                        .toMutableList()
                }
        } else {
            val bucketOrder = listOf(
                MovementBucket.UPPER_PUSH,
                MovementBucket.UPPER_PULL,
                MovementBucket.LOWER_BODY,
                MovementBucket.ARMS_SHOULDERS_CORE
            )
            val byBucket = entries.groupBy { classifyMovementBucket(it.milestone.exerciseName) }
            bucketOrder.mapNotNull { bucket ->
                byBucket[bucket]
                    ?.map { it.milestone }
                    ?.sortedWith(
                        compareByDescending<StrengthMilestone> { it.lastDateIso }
                            .thenByDescending { it.totalSessionsLogged }
                            .thenByDescending { it.estimated1RmKg }
                    )
                    ?.toMutableList()
            }
        }

        val balanced = mutableListOf<StrengthMilestone>()
        var remaining = true
        while (remaining) {
            remaining = false
            for (queue in groupedQueues) {
                if (queue.isNotEmpty()) {
                    balanced.add(queue.removeAt(0))
                    remaining = true
                }
            }
        }
        return balanced
    }

    /**
     * Finds the most recent completed session strictly matching the SAME workout name
     * (case-insensitive, trimmed), never mixing exercises from different workouts.
     * Extracts per-set weight, reps, and logged RPE for each exercise in that session.
     */
    fun findPreviousSameWorkoutReference(
        sessions: List<WorkoutSession>,
        workoutName: String
    ): PreviousWorkoutReference? {
        val normalizedTarget = workoutName.trim()
        if (normalizedTarget.isEmpty()) return null

        val matchingSession = sessions
            .filter { it.templateName.trim().equals(normalizedTarget, ignoreCase = true) }
            .sortedWith(
                compareByDescending<WorkoutSession> { it.dateIso }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                    .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
            )
            .firstOrNull()
            ?: return null

        val setsByKey = linkedMapOf<String, List<PreviousSetRecord>>()
        matchingSession.exercises.forEach { ex ->
            val key = ex.exerciseName.trim().lowercase()
            if (key.isEmpty()) return@forEach
            val completedSets = ex.sets.filter { it.completed && (it.weightKg > 0.0 || it.reps > 0) }
            val recordedSets = completedSets.ifEmpty {
                ex.sets.filter { it.weightKg > 0.0 || it.reps > 0 }
            }
            if (recordedSets.isNotEmpty()) {
                setsByKey[key] = recordedSets.map { s ->
                    PreviousSetRecord(
                        weightKg = s.weightKg,
                        reps = s.reps,
                        actualRpe = s.actualRpe
                    )
                }
            }
        }

        return PreviousWorkoutReference(
            workoutName = matchingSession.templateName,
            dateIso = matchingSession.dateIso,
            setsByExerciseKey = setsByKey
        )
    }

    /**
     * Computes RPE-adjusted estimated 1RM using Epley + RIR (Reps in Reserve = 10 - RPE).
     * When RPE is omitted, assumes RPE 10 (0 RIR) for conservative standard Epley 1RM.
     */
    fun estimate1RmFromSet(weightKg: Double, reps: Int, rpe: Double? = null): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        val rir = if (rpe != null) (10.0 - rpe.coerceIn(5.0, 10.0)) else 0.0
        val effectiveReps = reps.toDouble() + rir
        return if (effectiveReps <= 1.0) weightKg else weightKg * (1.0 + effectiveReps / 30.0)
    }

    /**
     * Estimates the expected RPE (rounded to nearest 0.5, range 5.0..10.0) for a given weight & reps
     * against a reference 1RM (from past sessions, earlier completed sets, or programmed target).
     */
    fun estimateSetRpe(
        weightKg: Double,
        reps: Int,
        reference1RmKg: Double?,
        fallbackTargetRpe: Double = 8.0
    ): Double {
        if (weightKg <= 0.0 || reps <= 0) return fallbackTargetRpe.coerceIn(5.0, 10.0)
        val ref = reference1RmKg?.takeIf { it > 0.0 }
            ?: return fallbackTargetRpe.coerceIn(5.0, 10.0)

        // Invert Epley+RIR: ref = weight * (1 + (reps + rir) / 30)
        val maxTotalRepsAtWeight = ((ref / weightKg) - 1.0) * 30.0
        val rir = (maxTotalRepsAtWeight - reps.toDouble()).coerceIn(0.0, 5.0)
        val rawRpe = (10.0 - rir).coerceIn(5.0, 10.0)
        return (rawRpe * 2.0).roundToInt() / 2.0
    }

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun currentTimeLabel(): String = time24hFormat.format(Calendar.getInstance().time)

    fun shiftDateIso(dateIso: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = isoFormat.parse(dateIso) ?: cal.time
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return isoFormat.format(cal.time)
    }

    fun lastNDatesEndingAt(endDateIso: String, count: Int): List<String> {
        return (count - 1 downTo 0).map { offset -> shiftDateIso(endDateIso, -offset) }
    }

    fun shortDayLabel(dateIso: String): String {
        val date = isoFormat.parse(dateIso) ?: return ""
        return dayShortFormat.format(date).take(3)
    }

    fun formatShortDate(dateIso: String): String {
        val date = isoFormat.parse(dateIso) ?: return dateIso
        return displayDateFormat.format(date)
    }

    /**
     * Computes the 1-based natural calendar week number (Monday–Sunday) from the first
     * registered log date to [dateIso].
     *
     * Example: If the first log ever is Friday Nov 20 (Mon–Sun week starting Mon Nov 16),
     * Sunday Nov 22 is still Week 1, while Monday Nov 23 begins Week 2.
     */
    fun naturalWeekNumber(dateIso: String, firstLogDateIso: String?): Int {
        if (firstLogDateIso.isNullOrBlank()) return 1
        val anchorDateIso = minOf(firstLogDateIso, dateIso)
        val anchorMonday = mondayOfNaturalWeek(anchorDateIso) ?: return 1
        val targetMonday = mondayOfNaturalWeek(dateIso) ?: return 1
        val diffDays = ((targetMonday.timeInMillis - anchorMonday.timeInMillis) / 86_400_000.0).roundToInt()
        return if (diffDays <= 0) 1 else (diffDays / 7) + 1
    }

    /**
     * Returns true when a session represents a freestyle / ad-hoc workout rather than
     * one of the user's already-saved templates.
     */
    fun isFreestyleWorkoutName(
        workoutName: String,
        existingTemplateNames: Collection<String>
    ): Boolean {
        val clean = workoutName.trim()
        if (clean.equals("Freestyle Strength", ignoreCase = true) ||
            clean.equals("Custom Session", ignoreCase = true)
        ) {
            return true
        }
        return existingTemplateNames.none { it.trim().equals(clean, ignoreCase = true) }
    }

    /**
     * Converts exercises from a logged workout session into reusable [PlannedExercise] entries
     * suitable for saving as a [WorkoutTemplate]. Prefers completed sets if any were checked off;
     * otherwise preserves all logged sets.
     */
    fun performedToPlannedExercises(exercises: List<PerformedExercise>): List<PlannedExercise> {
        return exercises.take(30).mapNotNull { performed ->
            val cleanName = performed.exerciseName.trim().take(80)
            if (cleanName.isEmpty()) return@mapNotNull null

            val completedOnly = performed.sets.filter { it.completed }
            val sourceSets = completedOnly.ifEmpty { performed.sets }.take(20)
            val plannedSets = if (sourceSets.isEmpty()) {
                listOf(PlannedSet(targetReps = 8, targetWeightKg = 60.0, targetRpe = 8.0))
            } else {
                sourceSets.map { s ->
                    val resolvedType = s.resolvedSetType()
                    val preservedSubs = if (resolvedType == WorkoutSetType.NORMAL) {
                        emptyList()
                    } else {
                        s.subSets.take(8).map { sub ->
                            SetSubEntry(
                                weightKg = sub.weightKg.coerceIn(0.0, 1000.0),
                                reps = sub.reps.coerceIn(1, 100),
                                exerciseName = sub.exerciseName.trim().take(80)
                            )
                        }
                    }
                    PlannedSet(
                        targetReps = s.reps.coerceIn(1, 100),
                        targetWeightKg = s.weightKg.coerceIn(0.0, 1000.0),
                        targetRpe = (s.actualRpe ?: s.targetRpe).coerceIn(5.0, 10.0),
                        setType = resolvedType.name,
                        subSets = preservedSubs
                    )
                }
            }
            val first = plannedSets.first()
            PlannedExercise(
                exerciseName = cleanName,
                targetSets = plannedSets.size,
                targetReps = first.targetReps,
                targetWeightKg = first.targetWeightKg,
                targetRpe = first.targetRpe,
                plannedSets = plannedSets
            )
        }
    }

    /**
     * Returns distinct logged workout names ordered by number of logged sessions (desc),
     * then most recent date (desc), so repeated routines appear first for progression comparison.
     */
    fun distinctLoggedWorkoutNames(sessions: List<WorkoutSession>): List<String> {
        if (sessions.isEmpty()) return emptyList()
        return sessions
            .filter { it.templateName.isNotBlank() }
            .groupBy { it.templateName.trim().lowercase(Locale.US) }
            .values
            .sortedWith(
                compareByDescending<List<WorkoutSession>> { it.size }
                    .thenByDescending { group -> group.maxOf { it.dateIso } }
            )
            .map { group ->
                group.maxByOrNull { it.dateIso }!!.templateName.trim()
            }
    }

    /**
     * Returns distinct logged exercise names with non-zero working sets, ordered by
     * session count (desc) then most recent date (desc).
     */
    fun distinctLoggedExerciseNames(sessions: List<WorkoutSession>): List<String> {
        if (sessions.isEmpty()) return emptyList()
        data class Entry(val displayName: String, val dateIso: String)
        val byKey = linkedMapOf<String, MutableList<Entry>>()
        sessions.forEach { session ->
            val seenInSession = mutableSetOf<String>()
            session.exercises.forEach { ex ->
                val clean = ex.exerciseName.trim()
                if (clean.isEmpty()) return@forEach
                val hasLoad = ex.sets.any { it.weightKg > 0.0 && it.reps > 0 }
                if (!hasLoad) return@forEach
                val key = clean.lowercase(Locale.US)
                if (seenInSession.add(key)) {
                    byKey.getOrPut(key) { mutableListOf() }.add(Entry(clean, session.dateIso))
                }
            }
        }
        return byKey.values
            .sortedWith(
                compareByDescending<List<Entry>> { it.size }
                    .thenByDescending { group -> group.maxOf { it.dateIso } }
            )
            .map { group -> group.maxByOrNull { it.dateIso }!!.displayName }
    }

    /**
     * Builds an apples-to-apples tonnage series comparing chronological sessions of the
     * exact same workout name (case-insensitive, trimmed), with session-over-session deltas.
     */
    fun buildSameWorkoutVolumeSeries(
        sessions: List<WorkoutSession>,
        workoutName: String
    ): List<VolumeProgressionPoint> {
        val target = workoutName.trim()
        if (target.isEmpty()) return emptyList()
        val matching = sessions
            .filter { it.templateName.trim().equals(target, ignoreCase = true) }
            .sortedWith(
                compareBy<WorkoutSession> { it.dateIso }
                    .thenBy { it.createdAt?.seconds ?: 0L }
                    .thenBy { it.createdAt?.nanoseconds ?: 0 }
            )
        return attachSequentialDeltas(
            matching.map { session ->
                VolumeProgressionPoint(
                    dateIso = session.dateIso,
                    endDateIso = session.dateIso,
                    title = session.templateName.trim(),
                    volumeKg = session.totalVolumeKg,
                    sets = session.completedSets,
                    sessionCount = 1
                )
            }
        )
    }

    /**
     * Builds a per-exercise tonnage series across chronological sessions where [exerciseName]
     * was performed (case-insensitive, trimmed), tracking completed-set tonnage and best working set.
     */
    fun buildExerciseVolumeSeries(
        sessions: List<WorkoutSession>,
        exerciseName: String
    ): List<VolumeProgressionPoint> {
        val target = exerciseName.trim()
        if (target.isEmpty()) return emptyList()
        val ordered = sessions.sortedWith(
            compareBy<WorkoutSession> { it.dateIso }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.createdAt?.nanoseconds ?: 0 }
        )
        val rawPoints = ordered.mapNotNull { session ->
            val matchingExercises = session.exercises.filter {
                it.exerciseName.trim().equals(target, ignoreCase = true)
            }
            if (matchingExercises.isEmpty()) return@mapNotNull null

            val allSets = matchingExercises.flatMap { it.sets }
            val completedSets = allSets.filter { it.completed && it.totalVolumeKg() > 0.0 }
            val workingSets = completedSets.ifEmpty {
                allSets.filter { it.totalVolumeKg() > 0.0 }
            }
            if (workingSets.isEmpty()) return@mapNotNull null

            val volumeKg = workingSets.sumOf { it.totalVolumeKg() }
            val bestSet = workingSets.maxByOrNull { estimate1RmFromSet(it.weightKg, it.reps, it.actualRpe) }
            VolumeProgressionPoint(
                dateIso = session.dateIso,
                endDateIso = session.dateIso,
                title = matchingExercises.first().exerciseName.trim(),
                volumeKg = volumeKg,
                sets = workingSets.size,
                sessionCount = 1,
                bestSetWeightKg = bestSet?.weightKg,
                bestSetReps = bestSet?.reps
            )
        }
        return attachSequentialDeltas(rawPoints)
    }

    /**
     * Aggregates total training tonnage across natural Monday–Sunday calendar weeks,
     * computing week-over-week volume deltas alongside session and set counts.
     */
    fun buildWeeklyVolumeSeries(sessions: List<WorkoutSession>): List<VolumeProgressionPoint> {
        if (sessions.isEmpty()) return emptyList()
        val firstDateIso = sessions.minOf { it.dateIso }
        val groupedByMonday = sessions.groupBy { session ->
            val monday = mondayOfNaturalWeek(session.dateIso)
            if (monday != null) isoFormat.format(monday.time) else session.dateIso
        }.toSortedMap()

        val rawPoints = groupedByMonday.map { (mondayIso, weekSessions) ->
            val sundayIso = shiftDateIso(mondayIso, 6)
            val weekNum = naturalWeekNumber(dateIso = mondayIso, firstLogDateIso = firstDateIso)
            VolumeProgressionPoint(
                dateIso = mondayIso,
                endDateIso = sundayIso,
                title = "Week $weekNum",
                volumeKg = weekSessions.sumOf { it.totalVolumeKg },
                sets = weekSessions.sumOf { it.completedSets },
                sessionCount = weekSessions.size,
                weekNumber = weekNum
            )
        }
        return attachSequentialDeltas(rawPoints)
    }

    private fun attachSequentialDeltas(points: List<VolumeProgressionPoint>): List<VolumeProgressionPoint> {
        return points.mapIndexed { idx, point ->
            if (idx == 0) {
                point
            } else {
                val prevVol = points[idx - 1].volumeKg
                val deltaKg = point.volumeKg - prevVol
                val deltaPct = if (prevVol > 0.0) (deltaKg / prevVol) * 100.0 else null
                point.copy(deltaKg = deltaKg, deltaPct = deltaPct)
            }
        }
    }

    private fun mondayOfNaturalWeek(dateIso: String): Calendar? {
        val parsed = isoFormat.parse(dateIso) ?: return null
        return Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dayOfWeek = get(Calendar.DAY_OF_WEEK)
            val offsetFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
            add(Calendar.DAY_OF_YEAR, -offsetFromMonday)
        }
    }
}

enum class VolumeComparisonMode {
    SAME_WORKOUT,
    EXERCISE,
    WEEKLY_TOTAL
}

data class VolumeProgressionPoint(
    val dateIso: String,
    val endDateIso: String = dateIso,
    val title: String,
    val volumeKg: Double,
    val sets: Int,
    val sessionCount: Int = 1,
    val weekNumber: Int? = null,
    val bestSetWeightKg: Double? = null,
    val bestSetReps: Int? = null,
    val deltaKg: Double? = null,
    val deltaPct: Double? = null
)
