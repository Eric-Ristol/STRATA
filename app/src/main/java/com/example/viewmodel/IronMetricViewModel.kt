package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiDietPlan
import com.example.ai.AiWorkoutPlan
import com.example.data.DataExportFormatter
import com.example.data.FitnessRepository
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectStepsManager
import com.example.data.HealthConnectStepsUiState
import com.example.data.WorkoutDraftStorage
import com.example.model.ActivityLevel
import com.example.model.CompletedWorkoutSummary
import com.example.model.ComplianceDashboardStats
import com.example.model.CustomFood
import com.example.model.DailyLog
import com.example.model.DayNutritionSummary
import com.example.model.FitnessGoal
import com.example.model.FoodCatalogItem
import com.example.model.FoodCategory
import com.example.model.FoodDatabaseCatalog
import com.example.model.Gender
import com.example.model.GoalAggressiveness
import com.example.model.MealEntry
import com.example.model.MealSlot
import com.example.model.MetabolicEngine
import com.example.model.MetabolicSummary
import com.example.model.PerformedExercise
import com.example.model.PerformedSet
import com.example.model.PlanType
import com.example.model.PlannedExercise
import com.example.model.PreviousWorkoutReference
import com.example.model.SplitDayOfWeek
import com.example.model.StrengthMilestone
import com.example.model.UserProfile
import com.example.model.WeeklyLogSummary
import com.example.model.WorkoutSession
import com.example.model.WorkoutSplitWeek
import com.example.model.WorkoutTemplate
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProgressTimeframe(val label: String, val days: Int?) {
    SEVEN_DAYS("7D", 7),
    FOUR_WEEKS("4W", 28),
    ALL("All", null)
}

data class ActiveWorkoutDraft(
    val templateName: String,
    val startTimeMillis: Long,
    val exercises: List<PerformedExercise>,
    val reference1RmByExercise: Map<String, Double> = emptyMap(),
    val previousWorkout: PreviousWorkoutReference? = null,
    val fatigueRating: Int = 3
) {
    val liveVolumeKg: Double
        get() = exercises.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { it.totalVolumeKg() }
        }
    val completedSetsCount: Int
        get() = exercises.sumOf { ex -> ex.sets.count { it.completed } }
    val totalSetsCount: Int
        get() = exercises.sumOf { it.sets.size }
    val averageLoggedRpe: Double?
        get() {
            val rpes = exercises.flatMap { it.sets }.mapNotNull { it.actualRpe }
            return rpes.takeIf { it.isNotEmpty() }?.average()
        }
}

sealed interface IronMetricUiState {
    data object Loading : IronMetricUiState
    data class Error(val message: String) : IronMetricUiState
    data class Ready(
        val profile: UserProfile,
        val metabolic: MetabolicSummary,
        val selectedDateIso: String,
        val dailyLogs: List<DailyLog>,
        val weeklySummaries: List<WeeklyLogSummary>,
        val selectedDayLog: DailyLog?,
        val latestWeightKg: Double,
        val weeklyAvgWeightKg: Double?,
        val mealEntriesAll: List<MealEntry>,
        val selectedDayMeals: List<MealEntry>,
        val templateMeals: List<MealEntry>,
        val selectedDayNutrition: DayNutritionSummary,
        val foodCatalog: List<FoodCatalogItem>,
        val workoutTemplates: List<WorkoutTemplate>,
        val workoutSessions: List<WorkoutSession>,
        val workoutSplitWeeks: List<WorkoutSplitWeek> = emptyList(),
        val strengthMilestones: List<StrengthMilestone>,
        val compliance: ComplianceDashboardStats
    ) : IronMetricUiState
}

private data class CoreCloudBundle(
    val profile: UserProfile?,
    val logs: List<DailyLog>,
    val meals: List<MealEntry>,
    val customFoods: List<CustomFood>,
    val templates: List<WorkoutTemplate>
)

private data class WorkoutCloudBundle(
    val sessions: List<WorkoutSession>,
    val splitWeeks: List<WorkoutSplitWeek>
)

class IronMetricViewModel(
    private val repository: FitnessRepository,
    private val currentUserId: String,
    private val draftStorage: WorkoutDraftStorage? = null,
    private val healthConnectManager: HealthConnectStepsManager? = null
) : ViewModel() {

    private var lastKnownTodayIso: String = MetabolicEngine.todayIso()

    private val _selectedDateIso = MutableStateFlow(lastKnownTodayIso)
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutDraft?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutDraft?> = _activeWorkout.asStateFlow()

    private val _restoredDraftOnLaunch = MutableStateFlow(false)
    val restoredDraftOnLaunch: StateFlow<Boolean> = _restoredDraftOnLaunch.asStateFlow()

    private val _lastCompletedSummary = MutableStateFlow<CompletedWorkoutSummary?>(null)
    val lastCompletedSummary: StateFlow<CompletedWorkoutSummary?> = _lastCompletedSummary.asStateFlow()

    private val _healthConnectStepsState = MutableStateFlow(
        HealthConnectStepsUiState(
            availability = healthConnectManager?.checkAvailability() ?: HealthConnectAvailability.UNAVAILABLE
        )
    )
    val healthConnectStepsState: StateFlow<HealthConnectStepsUiState> = _healthConnectStepsState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        val restored = draftStorage?.loadDraft(currentUserId)
        if (restored != null) {
            _activeWorkout.value = restored
            _restoredDraftOnLaunch.value = true
        }
        viewModelScope.launch {
            val result = repository.ensureCleanProfileState(currentUserId)
            result.onFailure { err ->
                Log.w(TAG, "Clean profile check failed: ${err.message}")
            }
        }
        refreshHealthConnectStatus(syncIfPermitted = false)
    }

    /**
     * Detects when local midnight has passed while the app stayed alive in memory.
     * Automatically advances today's date so the daily step count resets cleanly to 0 for the new day.
     */
    fun checkDayRollover(): Boolean {
        val currentToday = MetabolicEngine.todayIso()
        if (currentToday != lastKnownTodayIso) {
            val previousToday = lastKnownTodayIso
            lastKnownTodayIso = currentToday
            if (_selectedDateIso.value == previousToday) {
                _selectedDateIso.value = currentToday
            }
            _healthConnectStepsState.update {
                it.copy(
                    lastSyncedDateIso = null,
                    lastSyncedSteps = null
                )
            }
            return true
        }
        return false
    }

    fun refreshHealthConnectStatus(syncIfPermitted: Boolean = false) {
        val manager = healthConnectManager ?: return
        viewModelScope.launch {
            checkDayRollover()
            val availability = manager.checkAvailability()
            val granted = if (availability == HealthConnectAvailability.AVAILABLE) {
                manager.hasReadStepsPermission()
            } else false
            _healthConnectStepsState.update {
                it.copy(availability = availability, hasPermission = granted)
            }
            if (granted && syncIfPermitted) {
                syncStepsFromHealthConnect(dateIso = _selectedDateIso.value, silent = true)
            }
        }
    }

    fun onHealthConnectPermissionsResult(grantedPermissions: Set<String>) {
        val hasAll = grantedPermissions.containsAll(HealthConnectStepsManager.REQUIRED_PERMISSIONS)
        val availability = healthConnectManager?.checkAvailability() ?: HealthConnectAvailability.UNAVAILABLE
        _healthConnectStepsState.update {
            it.copy(availability = availability, hasPermission = hasAll)
        }
        if (hasAll) {
            _snackbarEvents.tryEmit("Health Connect connected — syncing live steps")
            syncStepsFromHealthConnect(dateIso = _selectedDateIso.value, silent = false)
        } else {
            _snackbarEvents.tryEmit("Health Connect Steps permission not granted")
        }
    }

    fun syncStepsFromHealthConnect(
        dateIso: String = _selectedDateIso.value,
        silent: Boolean = true
    ) {
        val manager = healthConnectManager ?: return
        viewModelScope.launch {
            val rolledOver = checkDayRollover()
            val targetDate = if (rolledOver) _selectedDateIso.value else dateIso
            val availability = manager.checkAvailability()
            if (availability != HealthConnectAvailability.AVAILABLE) {
                _healthConnectStepsState.update {
                    it.copy(availability = availability, hasPermission = false, isSyncing = false)
                }
                if (!silent) {
                    _snackbarEvents.tryEmit("Health Connect is not available on this device")
                }
                return@launch
            }

            val granted = manager.hasReadStepsPermission()
            if (!granted) {
                _healthConnectStepsState.update {
                    it.copy(availability = availability, hasPermission = false, isSyncing = false)
                }
                if (!silent) {
                    _snackbarEvents.tryEmit("Grant Steps access in Health Connect to sync automatically")
                }
                return@launch
            }

            _healthConnectStepsState.update {
                it.copy(availability = availability, hasPermission = true, isSyncing = true)
            }

            val readResult = manager.readStepsForDate(targetDate)
            readResult.fold(
                onSuccess = { res ->
                    val hcSteps = res.steps
                    val syncTime = MetabolicEngine.currentTimeLabel()
                    _healthConnectStepsState.update {
                        it.copy(
                            availability = availability,
                            hasPermission = true,
                            isSyncing = false,
                            lastSyncedTimeLabel = syncTime,
                            lastSyncedDateIso = targetDate,
                            lastSyncedSteps = hcSteps,
                            lastRecordCount = res.recordCount,
                            lastSourceLabels = res.sourceLabels
                        )
                    }

                    val readyState = uiState.value as? IronMetricUiState.Ready
                    val existingLogs = readyState?.dailyLogs.orEmpty()
                    val existing = existingLogs.firstOrNull { it.dateIso == targetDate }
                    val existingSteps = existing?.steps

                    // Only persist to Firestore once dailyLogs have loaded, and write ONLY the steps field
                    // so body weight, time, fatigue, and notes can never be overwritten.
                    val shouldPersist = readyState != null && hcSteps > 0 && hcSteps != existingSteps

                    if (shouldPersist) {
                        val earliestExistingDate = existingLogs.minOfOrNull { it.dateIso }
                        val computedWeek = MetabolicEngine.naturalWeekNumber(
                            dateIso = targetDate,
                            firstLogDateIso = earliestExistingDate
                        )
                        repository.upsertDailySteps(
                            dateIso = targetDate,
                            weekNumber = computedWeek,
                            steps = hcSteps
                        ).onFailure { err ->
                            Log.w(TAG, "Failed to persist synced Health Connect steps: ${err.message}")
                        }
                    }

                    if (!silent) {
                        val sourceTag = res.sourceLabels.joinToString(", ").ifBlank { "Health Connect" }
                        val msg = if (hcSteps == 0 && res.recordCount == 0) {
                            "0 step records found in Health Connect for ${MetabolicEngine.formatShortDate(targetDate)}. Check Samsung Health write permissions in Health Connect."
                        } else {
                            String.format(
                                Locale.US,
                                "Synced %,d steps from %s (%s)",
                                hcSteps,
                                sourceTag,
                                MetabolicEngine.formatShortDate(targetDate)
                            )
                        }
                        _snackbarEvents.tryEmit(msg)
                    }
                },
                onFailure = { err ->
                    _healthConnectStepsState.update { it.copy(isSyncing = false) }
                    if (!silent) {
                        _snackbarEvents.tryEmit(err.message ?: "Failed to sync steps from Health Connect")
                    }
                }
            )
        }
    }

    private fun setActiveWorkout(draft: ActiveWorkoutDraft?) {
        _activeWorkout.value = draft
        if (draft == null) {
            draftStorage?.clearDraft(currentUserId)
            _restoredDraftOnLaunch.value = false
        } else {
            draftStorage?.saveDraft(currentUserId, draft)
        }
    }

    private fun updateActiveWorkout(transform: (ActiveWorkoutDraft) -> ActiveWorkoutDraft?) {
        val current = _activeWorkout.value ?: return
        val next = transform(current)
        setActiveWorkout(next)
    }

    fun consumeRestoredDraftFlag() {
        _restoredDraftOnLaunch.value = false
    }

    fun dismissCompletedSummary() {
        _lastCompletedSummary.value = null
    }

    private val coreBundleFlow = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeDailyLogs(currentUserId),
        repository.observeMealEntries(currentUserId),
        repository.observeCustomFoods(currentUserId),
        repository.observeWorkoutTemplates(currentUserId)
    ) { profile, logs, meals, customFoods, templates ->
        CoreCloudBundle(profile, logs, meals, customFoods, templates)
    }

    private val workoutBundleFlow = combine(
        repository.observeWorkoutSessions(currentUserId),
        repository.observeWorkoutSplitWeeks(currentUserId)
    ) { sessions, splitWeeks ->
        WorkoutCloudBundle(sessions, splitWeeks)
    }

    val uiState: StateFlow<IronMetricUiState> = combine(
        coreBundleFlow,
        workoutBundleFlow,
        _selectedDateIso
    ) { bundle, workoutBundle, selectedDate ->
        val sessions = workoutBundle.sessions
        val splitWeeks = workoutBundle.splitWeeks
        val profile = bundle.profile ?: UserProfile(userId = currentUserId)
        val metabolic = MetabolicEngine.calculateMetabolicSummary(profile)
        val weeklySummaries = MetabolicEngine.buildWeeklySummaries(bundle.logs, bundle.meals)
        val selectedDayLog = bundle.logs.firstOrNull { it.dateIso == selectedDate }
        val latestWeight = bundle.logs.lastOrNull { it.weightKg != null }?.weightKg ?: profile.weightKg
        val latestWeekAvg = weeklySummaries.lastOrNull { it.avgWeightKg != null }?.avgWeightKg

        val selectedDayMeals = bundle.meals
            .filter { it.planType == PlanType.DAILY.name && it.dateIso == selectedDate }
            .sortedBy { MealSlot.fromRaw(it.mealSlot).ordinal }
        val templateMeals = bundle.meals
            .filter { it.planType == PlanType.TEMPLATE.name }
            .sortedBy { MealSlot.fromRaw(it.mealSlot).ordinal }

        val selectedDayNutrition = MetabolicEngine.calculateDayNutrition(
            dateIso = selectedDate,
            dailyMealEntries = bundle.meals,
            dailyLog = selectedDayLog
        )

        val customCatalog = bundle.customFoods.map { cf ->
            FoodCatalogItem(
                id = cf.id,
                name = cf.name,
                category = FoodCategory.fromRaw(cf.category),
                servingSizeG = cf.servingSizeG,
                servingLabel = cf.servingLabel,
                caloriesPerServing = cf.caloriesPerServing,
                proteinPerServing = cf.proteinPerServing,
                carbsPerServing = cf.carbsPerServing,
                fatPerServing = cf.fatPerServing,
                customOwned = true
            )
        }
        val mergedCatalog = (customCatalog + FoodDatabaseCatalog.builtInFoods)
            .sortedWith(compareByDescending<FoodCatalogItem> { it.customOwned }.thenBy { it.name.lowercase() })

        val milestones = MetabolicEngine.calculateStrengthMilestones(sessions)
        val compliance = MetabolicEngine.calculateComplianceStats(
            profile = profile,
            metabolic = metabolic,
            logs = bundle.logs,
            mealEntries = bundle.meals,
            sessions = sessions,
            anchorDateIso = selectedDate
        )

        IronMetricUiState.Ready(
            profile = profile,
            metabolic = metabolic,
            selectedDateIso = selectedDate,
            dailyLogs = bundle.logs,
            weeklySummaries = weeklySummaries,
            selectedDayLog = selectedDayLog,
            latestWeightKg = latestWeight,
            weeklyAvgWeightKg = latestWeekAvg,
            mealEntriesAll = bundle.meals,
            selectedDayMeals = selectedDayMeals,
            templateMeals = templateMeals,
            selectedDayNutrition = selectedDayNutrition,
            foodCatalog = mergedCatalog,
            workoutTemplates = bundle.templates,
            workoutSessions = sessions,
            workoutSplitWeeks = splitWeeks,
            strengthMilestones = milestones,
            compliance = compliance
        ) as IronMetricUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing fitness telemetry", rootError)
            emit(IronMetricUiState.Error(rootError.message ?: "Unable to sync your fitness data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = IronMetricUiState.Loading
        )

    fun selectDate(dateIso: String) {
        _selectedDateIso.value = dateIso
    }

    fun shiftSelectedDate(deltaDays: Int) {
        _selectedDateIso.value = MetabolicEngine.shiftDateIso(_selectedDateIso.value, deltaDays)
    }

    // --- PROFILE ACTIONS ---

    fun updateProfile(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: Gender,
        activityLevel: ActivityLevel,
        goal: FitnessGoal,
        aggressiveness: GoalAggressiveness,
        dailyStepGoal: Int,
        proteinPct: Int,
        carbsPct: Int,
        fatPct: Int
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                weightKg, heightCm, age, gender, activityLevel, goal, aggressiveness,
                dailyStepGoal, proteinPct, carbsPct, fatPct
            ).onSuccess {
                _snackbarEvents.tryEmit("Metabolic profile & targets updated")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to update profile")
            }
        }
    }

    // --- DAILY LOG ACTIONS ---

    fun saveDailyLog(
        dateIso: String,
        weekNumber: Int,
        timeLabel: String?,
        weightKg: Double?,
        steps: Int?,
        manualKcal: Int?,
        fatigue: Int?,
        notes: String?
    ) {
        val existingLogs = (uiState.value as? IronMetricUiState.Ready)?.dailyLogs.orEmpty()
        val earliestExistingDate = existingLogs.minOfOrNull { it.dateIso }
        val computedWeek = MetabolicEngine.naturalWeekNumber(
            dateIso = dateIso,
            firstLogDateIso = earliestExistingDate
        )
        viewModelScope.launch {
            repository.upsertDailyLog(
                dateIso = dateIso,
                weekNumber = computedWeek,
                timeLabel = timeLabel,
                weightKg = weightKg,
                steps = steps,
                manualKcal = manualKcal,
                fatigue = fatigue,
                notes = notes
            ).onSuccess {
                _snackbarEvents.tryEmit("Check-in saved for ${MetabolicEngine.formatShortDate(dateIso)} (Week $computedWeek)")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save daily log")
            }
        }
    }

    fun saveDailySteps(dateIso: String, steps: Int) {
        val safeSteps = steps.coerceIn(0, 150000)
        val existingLogs = (uiState.value as? IronMetricUiState.Ready)?.dailyLogs.orEmpty()
        val earliestExistingDate = existingLogs.minOfOrNull { it.dateIso }
        val computedWeek = MetabolicEngine.naturalWeekNumber(
            dateIso = dateIso,
            firstLogDateIso = earliestExistingDate
        )
        viewModelScope.launch {
            repository.upsertDailySteps(
                dateIso = dateIso,
                weekNumber = computedWeek,
                steps = safeSteps
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    String.format(Locale.US, "Saved %,d steps for %s", safeSteps, MetabolicEngine.formatShortDate(dateIso))
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save steps")
            }
        }
    }

    // --- DIET & FOOD DATABASE ACTIONS ---

    fun logFoodItem(
        food: FoodCatalogItem,
        servingGrams: Double,
        mealSlot: MealSlot,
        planType: PlanType,
        completed: Boolean = true
    ) {
        val dateIso = if (planType == PlanType.TEMPLATE) "" else _selectedDateIso.value
        val kcal = food.scaledCalories(servingGrams)
        val p = food.scaledProtein(servingGrams)
        val c = food.scaledCarbs(servingGrams)
        val f = food.scaledFat(servingGrams)

        viewModelScope.launch {
            repository.addMealEntry(
                dateIso = dateIso,
                planType = planType,
                mealSlot = mealSlot,
                foodId = food.id,
                foodName = food.name,
                servingGrams = servingGrams,
                calories = kcal,
                proteinG = p,
                carbsG = c,
                fatG = f,
                completed = completed
            ).onSuccess {
                val targetLabel = if (planType == PlanType.TEMPLATE) "Meal Plan Template" else mealSlot.shortLabel
                _snackbarEvents.tryEmit("Added ${food.name} to $targetLabel")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to add food")
            }
        }
    }

    fun toggleMealCompleted(entryId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleMealCompleted(entryId, completed)
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to update meal") }
        }
    }

    fun updateMealPortion(entry: MealEntry, newGrams: Double) {
        if (entry.servingGrams <= 0.0) return
        val factor = newGrams / entry.servingGrams
        viewModelScope.launch {
            repository.updateMealEntryPortion(
                entryId = entry.id,
                servingGrams = newGrams,
                calories = (entry.calories * factor).toInt(),
                proteinG = entry.proteinG * factor,
                carbsG = entry.carbsG * factor,
                fatG = entry.fatG * factor
            ).onSuccess {
                _snackbarEvents.tryEmit("Updated portion to ${newGrams.toInt()} g")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to update portion")
            }
        }
    }

    fun deleteMealEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteMealEntry(entryId)
                .onSuccess { _snackbarEvents.tryEmit("Removed item from plan") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to remove item") }
        }
    }

    fun applyMealPlanTemplateToSelectedDay() {
        val current = uiState.value as? IronMetricUiState.Ready ?: return
        if (current.templateMeals.isEmpty()) {
            _snackbarEvents.tryEmit("Add items to your Meal Plan Template first")
            return
        }
        viewModelScope.launch {
            repository.applyTemplateToDate(current.selectedDateIso, current.templateMeals)
                .onSuccess { _snackbarEvents.tryEmit("Applied daily meal plan template") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not apply template") }
        }
    }

    fun saveAiDietPlan(plan: AiDietPlan, applyToToday: Boolean) {
        val targetDate = if (applyToToday) MetabolicEngine.todayIso() else ""
        val planType = if (applyToToday) PlanType.DAILY else PlanType.TEMPLATE
        val entries = plan.meals.map { meal ->
            MealEntry(
                dateIso = targetDate,
                planType = planType.name,
                mealSlot = meal.slot.name,
                foodId = "ai_plan_${meal.slot.name.lowercase()}",
                foodName = meal.foodName,
                servingGrams = meal.servingGrams,
                calories = meal.calories,
                proteinG = meal.proteinG,
                carbsG = meal.carbsG,
                fatG = meal.fatG,
                completed = false
            )
        }
        viewModelScope.launch {
            repository.saveGeneratedMealPlan(
                planType = planType,
                dateIso = targetDate,
                meals = entries,
                replaceExistingTemplate = !applyToToday
            ).onSuccess {
                val msg = if (applyToToday) {
                    "Added \"${plan.planTitle}\" to today's meals"
                } else {
                    "Saved \"${plan.planTitle}\" as your Meal Plan Template"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save AI diet plan")
            }
        }
    }

    fun saveAiWorkoutPlan(plan: AiWorkoutPlan) {
        viewModelScope.launch {
            var savedCount = 0
            var lastError: String? = null
            plan.sessions.forEach { day ->
                repository.saveWorkoutTemplate(
                    templateId = null,
                    name = day.name,
                    focusTag = day.focusTag,
                    exercises = day.exercises
                ).onSuccess {
                    savedCount++
                }.onFailure { err ->
                    lastError = err.message
                }
            }
            if (savedCount > 0) {
                _snackbarEvents.tryEmit("Saved $savedCount AI workout routine${if (savedCount == 1) "" else "s"} to Workouts")
            } else {
                _snackbarEvents.tryEmit(lastError ?: "Failed to save AI workout plan")
            }
        }
    }

    fun createCustomFood(
        name: String,
        category: FoodCategory,
        servingSizeG: Double,
        servingLabel: String,
        calories: Int,
        protein: Double,
        carbs: Double,
        fat: Double
    ) {
        viewModelScope.launch {
            repository.addCustomFood(
                name = name,
                category = category,
                servingSizeG = servingSizeG,
                servingLabel = servingLabel,
                caloriesPerServing = calories,
                proteinPerServing = protein,
                carbsPerServing = carbs,
                fatPerServing = fat
            ).onSuccess {
                _snackbarEvents.tryEmit("Saved \"$name\" to Food Database")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save custom food")
            }
        }
    }

    fun deleteCustomFood(foodId: String) {
        viewModelScope.launch {
            repository.deleteCustomFood(foodId)
                .onSuccess { _snackbarEvents.tryEmit("Custom food deleted") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to delete food") }
        }
    }

    // --- WORKOUT BUILDER & ACTIVE SESSION ACTIONS ---

    fun saveWorkoutTemplate(
        templateId: String?,
        name: String,
        focusTag: String,
        exercises: List<PlannedExercise>
    ) {
        viewModelScope.launch {
            repository.saveWorkoutTemplate(templateId, name, focusTag, exercises)
                .onSuccess { _snackbarEvents.tryEmit("Saved workout \"$name\"") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to save workout") }
        }
    }

    fun createRoutineFromSession(
        name: String,
        focusTag: String,
        performedExercises: List<PerformedExercise>
    ) {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return
        val planned = MetabolicEngine.performedToPlannedExercises(performedExercises)
        if (planned.isEmpty()) {
            _snackbarEvents.tryEmit("This session has no exercises to save")
            return
        }
        val cleanTag = focusTag.trim().take(40).ifBlank { "Strength" }
        viewModelScope.launch {
            repository.saveWorkoutTemplate(
                templateId = null,
                name = cleanName,
                focusTag = cleanTag,
                exercises = planned
            ).onSuccess {
                _snackbarEvents.tryEmit("Created routine \"$cleanName\"")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to create routine")
            }
        }
    }

    fun deleteWorkoutTemplate(templateId: String) {
        viewModelScope.launch {
            repository.deleteWorkoutTemplate(templateId)
                .onSuccess { _snackbarEvents.tryEmit("Workout template deleted") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to delete workout") }
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            setActiveWorkout(null)
            repository.clearAllUserLogs(currentUserId)
                .onSuccess { _snackbarEvents.tryEmit("All logs cleared — fresh start ready") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to clear logs") }
        }
    }

    // --- WEEKLY SPLIT CALENDAR ACTIONS ---

    fun createWorkoutSplitWeek(copyFromWeek: WorkoutSplitWeek? = null) {
        val existingWeeks = (uiState.value as? IronMetricUiState.Ready)?.workoutSplitWeeks.orEmpty()
        val existingNumbers = existingWeeks.map { it.weekNumber }.toSet()
        val nextWeekNumber = (1..52).firstOrNull { it !in existingNumbers } ?: return
        val label = "Week $nextWeekNumber"
        val initialAssignments = copyFromWeek?.dayAssignments ?: emptyMap()

        viewModelScope.launch {
            repository.createWorkoutSplitWeek(
                weekNumber = nextWeekNumber,
                label = label,
                dayAssignments = initialAssignments
            ).onSuccess {
                _snackbarEvents.tryEmit("Added $label to your training split")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to create split week")
            }
        }
    }

    fun assignWorkoutToSplitDay(
        week: WorkoutSplitWeek,
        day: SplitDayOfWeek,
        workoutName: String?
    ) {
        val updated = week.dayAssignments.toMutableMap()
        val clean = workoutName?.trim().orEmpty()
        if (clean.isEmpty()) {
            updated.remove(day.key)
        } else {
            updated[day.key] = clean
        }
        viewModelScope.launch {
            repository.updateWorkoutSplitWeekAssignments(week.id, updated)
                .onSuccess {
                    val msg = if (clean.isEmpty()) {
                        "${week.label} ${day.shortLabel} set as Rest Day"
                    } else {
                        "Scheduled \"$clean\" on ${week.label} ${day.shortLabel}"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Failed to update split day")
                }
        }
    }

    fun deleteWorkoutSplitWeek(weekId: String, label: String) {
        viewModelScope.launch {
            repository.deleteWorkoutSplitWeek(weekId)
                .onSuccess { _snackbarEvents.tryEmit("Deleted $label") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to delete split week") }
        }
    }

    private fun currentReference1RmMap(): Map<String, Double> {
        val ready = uiState.value as? IronMetricUiState.Ready ?: return emptyMap()
        return ready.strengthMilestones.associate { it.exerciseName.lowercase() to it.estimated1RmKg }
    }

    private fun currentPreviousSameWorkout(workoutName: String): PreviousWorkoutReference? {
        val ready = uiState.value as? IronMetricUiState.Ready ?: return null
        return MetabolicEngine.findPreviousSameWorkoutReference(
            sessions = ready.workoutSessions,
            workoutName = workoutName
        )
    }

    fun startWorkoutFromTemplate(template: WorkoutTemplate) {
        val refMap = currentReference1RmMap()
        val prevWorkout = currentPreviousSameWorkout(template.name)
        val performed = template.exercises.map { planned ->
            val plannedSets = planned.resolvedSets()
            val sets = plannedSets.map { ps ->
                val resolvedType = ps.resolvedSetType()
                PerformedSet(
                    weightKg = ps.targetWeightKg,
                    reps = ps.targetReps,
                    targetRpe = ps.targetRpe,
                    actualRpe = null,
                    estimatedRpe = ps.targetRpe,
                    completed = false,
                    setType = resolvedType.name,
                    subSets = if (resolvedType == com.example.model.WorkoutSetType.NORMAL) emptyList() else ps.subSets
                )
            }
            PerformedExercise(
                exerciseName = planned.exerciseName,
                sets = sets
            )
        }
        setActiveWorkout(
            ActiveWorkoutDraft(
                templateName = template.name,
                startTimeMillis = System.currentTimeMillis(),
                exercises = performed,
                reference1RmByExercise = refMap,
                previousWorkout = prevWorkout
            )
        )
    }

    fun startQuickEmptyWorkout(title: String = "Freestyle Strength") {
        val refMap = currentReference1RmMap()
        val prevWorkout = currentPreviousSameWorkout(title)
        val exName = "Barbell Bench Press"
        val baseSets = listOf(7.5, 8.0, 8.5).map { programmedRpe ->
            PerformedSet(
                weightKg = 80.0,
                reps = 8,
                targetRpe = programmedRpe,
                actualRpe = null,
                estimatedRpe = programmedRpe,
                completed = false
            )
        }
        setActiveWorkout(
            ActiveWorkoutDraft(
                templateName = title,
                startTimeMillis = System.currentTimeMillis(),
                exercises = listOf(PerformedExercise(exerciseName = exName, sets = baseSets)),
                reference1RmByExercise = refMap,
                previousWorkout = prevWorkout
            )
        )
    }

    fun updateActiveSet(
        exerciseIndex: Int,
        setIndex: Int,
        weightKg: Double,
        reps: Int,
        actualRpe: Double?,
        completed: Boolean
    ) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    ex.copy(
                        sets = ex.sets.mapIndexed { sIdx, s ->
                            if (sIdx != setIndex) s
                            else s.copy(
                                weightKg = weightKg,
                                reps = reps,
                                actualRpe = actualRpe?.coerceIn(5.0, 10.0),
                                estimatedRpe = s.targetRpe,
                                completed = completed
                            )
                        }
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun updateActiveSetType(
        exerciseIndex: Int,
        setIndex: Int,
        setType: com.example.model.WorkoutSetType
    ) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    ex.copy(
                        sets = ex.sets.mapIndexed { sIdx, s ->
                            if (sIdx != setIndex) s
                            else {
                                val nextSubSets = when {
                                    setType == com.example.model.WorkoutSetType.NORMAL -> emptyList()
                                    s.subSets.isEmpty() -> listOf(
                                        setType.defaultSubEntry(
                                            parentWeightKg = s.weightKg,
                                            parentReps = s.reps
                                        )
                                    )
                                    else -> s.subSets
                                }
                                s.copy(
                                    setType = setType.name,
                                    subSets = nextSubSets
                                )
                            }
                        }
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun addActiveSubSet(exerciseIndex: Int, setIndex: Int) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    ex.copy(
                        sets = ex.sets.mapIndexed { sIdx, s ->
                            if (sIdx != setIndex || s.subSets.size >= 6) s
                            else {
                                val resolvedType = s.resolvedSetType()
                                val effectiveType = if (resolvedType == com.example.model.WorkoutSetType.NORMAL) {
                                    com.example.model.WorkoutSetType.DROPSET
                                } else resolvedType
                                val nextEntry = effectiveType.defaultSubEntry(
                                    parentWeightKg = s.weightKg,
                                    parentReps = s.reps,
                                    lastSubEntry = s.subSets.lastOrNull()
                                )
                                s.copy(
                                    setType = effectiveType.name,
                                    subSets = s.subSets + nextEntry
                                )
                            }
                        }
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun updateActiveSubSet(
        exerciseIndex: Int,
        setIndex: Int,
        subIndex: Int,
        weightKg: Double,
        reps: Int,
        exerciseName: String
    ) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    ex.copy(
                        sets = ex.sets.mapIndexed { sIdx, s ->
                            if (sIdx != setIndex || subIndex !in s.subSets.indices) s
                            else {
                                val nextSubs = s.subSets.toMutableList()
                                nextSubs[subIndex] = nextSubs[subIndex].copy(
                                    weightKg = weightKg.coerceIn(0.0, 1000.0),
                                    reps = reps.coerceIn(0, 200),
                                    exerciseName = exerciseName.take(80)
                                )
                                s.copy(subSets = nextSubs)
                            }
                        }
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun removeActiveSubSet(exerciseIndex: Int, setIndex: Int, subIndex: Int) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    ex.copy(
                        sets = ex.sets.mapIndexed { sIdx, s ->
                            if (sIdx != setIndex || subIndex !in s.subSets.indices) s
                            else {
                                val nextSubs = s.subSets.toMutableList().apply { removeAt(subIndex) }
                                if (nextSubs.isEmpty()) {
                                    s.copy(
                                        setType = com.example.model.WorkoutSetType.NORMAL.name,
                                        subSets = emptyList()
                                    )
                                } else {
                                    s.copy(subSets = nextSubs)
                                }
                            }
                        }
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun addSetToActiveExercise(exerciseIndex: Int) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else {
                    val last = ex.sets.lastOrNull() ?: PerformedSet(60.0, 8, targetRpe = 8.0, estimatedRpe = 8.0)
                    ex.copy(
                        sets = ex.sets + last.copy(
                            actualRpe = null,
                            estimatedRpe = last.targetRpe,
                            completed = false
                        )
                    )
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun removeSetFromActiveExercise(exerciseIndex: Int, setIndex: Int) {
        updateActiveWorkout { draft ->
            val updatedExercises = draft.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exerciseIndex) ex
                else if (ex.sets.size <= 1 || setIndex !in ex.sets.indices) ex
                else {
                    val nextSets = ex.sets.toMutableList().apply { removeAt(setIndex) }
                    ex.copy(sets = nextSets)
                }
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun removeExerciseFromActiveWorkout(exerciseIndex: Int) {
        updateActiveWorkout { draft ->
            if (exerciseIndex !in draft.exercises.indices) return@updateActiveWorkout draft
            val nextExercises = draft.exercises.toMutableList().apply { removeAt(exerciseIndex) }
            draft.copy(exercises = nextExercises)
        }
    }

    fun moveExerciseInActiveWorkout(fromIndex: Int, toIndex: Int) {
        updateActiveWorkout { draft ->
            if (fromIndex !in draft.exercises.indices || toIndex !in draft.exercises.indices || fromIndex == toIndex) {
                return@updateActiveWorkout draft
            }
            val reordered = draft.exercises.toMutableList().apply {
                val moved = removeAt(fromIndex)
                add(toIndex, moved)
            }
            draft.copy(exercises = reordered)
        }
    }

    fun renameExerciseInActiveWorkout(exerciseIndex: Int, newName: String) {
        val clean = newName.trim().take(80)
        if (clean.isEmpty()) return
        updateActiveWorkout { draft ->
            if (exerciseIndex !in draft.exercises.indices) return@updateActiveWorkout draft
            val updatedExercises = draft.exercises.mapIndexed { idx, ex ->
                if (idx == exerciseIndex) ex.copy(exerciseName = clean) else ex
            }
            draft.copy(exercises = updatedExercises)
        }
    }

    fun addExerciseToActiveWorkout(
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        setRpes: List<Double> = listOf(8.0, 8.0, 8.0),
        setType: com.example.model.WorkoutSetType = com.example.model.WorkoutSetType.NORMAL
    ) {
        val clean = exerciseName.trim()
        if (clean.isEmpty()) return
        val rpeList = setRpes.ifEmpty { listOf(8.0, 8.0, 8.0) }.map { it.coerceIn(5.0, 10.0) }
        val initialSubs = if (setType == com.example.model.WorkoutSetType.NORMAL) {
            emptyList()
        } else {
            listOf(setType.defaultSubEntry(parentWeightKg = weightKg, parentReps = reps))
        }
        updateActiveWorkout { draft ->
            val newExercise = PerformedExercise(
                exerciseName = clean,
                sets = rpeList.map { programmedRpe ->
                    PerformedSet(
                        weightKg = weightKg,
                        reps = reps,
                        targetRpe = programmedRpe,
                        actualRpe = null,
                        estimatedRpe = programmedRpe,
                        completed = false,
                        setType = setType.name,
                        subSets = initialSubs
                    )
                }
            )
            draft.copy(exercises = draft.exercises + newExercise)
        }
    }

    fun updateActiveFatigue(fatigue: Int) {
        updateActiveWorkout { it.copy(fatigueRating = fatigue.coerceIn(1, 5)) }
    }

    fun cancelActiveWorkout() {
        setActiveWorkout(null)
    }

    fun finishActiveWorkout() {
        val draft = _activeWorkout.value ?: return
        val elapsedSeconds = ((System.currentTimeMillis() - draft.startTimeMillis) / 1000L).coerceAtLeast(1L)
        val elapsedMinutes = ((elapsedSeconds + 30L) / 60L).toInt().coerceIn(1, 600)
        val dateIso = _selectedDateIso.value

        val ready = uiState.value as? IronMetricUiState.Ready
        val prevMilestones = ready?.strengthMilestones.orEmpty()
            .associateBy { it.exerciseName }

        val prevSameSessionVolume = ready?.workoutSessions
            ?.filter { it.templateName.trim().equals(draft.templateName.trim(), ignoreCase = true) }
            ?.maxWithOrNull(
                compareBy<WorkoutSession> { it.dateIso }
                    .thenBy { it.createdAt?.seconds ?: 0L }
            )
            ?.totalVolumeKg

        // Detect new PRs before saving (RPE-adjusted 1RM)
        val newPrNames = draft.exercises.mapNotNull { ex ->
            val max1Rm = ex.sets
                .filter { it.completed && it.reps > 0 && it.weightKg > 0 }
                .maxOfOrNull { MetabolicEngine.estimate1RmFromSet(it.weightKg, it.reps, it.actualRpe) }
                ?: return@mapNotNull null
            val prev = prevMilestones[ex.exerciseName]?.estimated1RmKg ?: 0.0
            if (max1Rm > prev + 0.5) ex.exerciseName else null
        }

        val isFreestyle = MetabolicEngine.isFreestyleWorkoutName(
            workoutName = draft.templateName,
            existingTemplateNames = ready?.workoutTemplates?.map { it.name }.orEmpty()
        )

        val summary = CompletedWorkoutSummary(
            workoutName = draft.templateName,
            dateIso = dateIso,
            durationMinutes = elapsedMinutes,
            durationSeconds = elapsedSeconds,
            totalVolumeKg = draft.liveVolumeKg,
            completedSets = draft.completedSetsCount,
            totalSets = draft.totalSetsCount,
            exercisesCount = draft.exercises.size,
            averageRpe = draft.averageLoggedRpe,
            fatigueRating = draft.fatigueRating,
            newPrExercises = newPrNames,
            previousVolumeKg = prevSameSessionVolume,
            performedExercises = draft.exercises,
            isFreestyle = isFreestyle
        )

        viewModelScope.launch {
            repository.saveWorkoutSession(
                dateIso = dateIso,
                templateName = draft.templateName,
                durationMinutes = elapsedMinutes,
                fatigueRating = draft.fatigueRating,
                exercises = draft.exercises
            ).onSuccess {
                setActiveWorkout(null)
                _lastCompletedSummary.value = summary
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to save workout")
            }
        }
    }

    fun deleteWorkoutSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteWorkoutSession(sessionId)
                .onSuccess { _snackbarEvents.tryEmit("Session deleted") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Failed to delete session") }
        }
    }

    // --- GDPR DATA EXPORT & PERMANENT ACCOUNT ERASURE ---

    suspend fun buildExportPayload(
        format: DataExportFormatter.ExportFormat,
        userEmail: String?
    ): Result<String> {
        return repository.fetchAllUserDataForExport(currentUserId, userEmail).map { bundle ->
            DataExportFormatter.format(bundle, format)
        }
    }

    suspend fun deleteAllCloudUserData(): Result<Unit> {
        setActiveWorkout(null)
        return repository.deleteAllUserDataAndProfile(currentUserId)
    }

    fun notifyUserMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private companion object {
        const val TAG = "IronMetricVM"
    }
}
