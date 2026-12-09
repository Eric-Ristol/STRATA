package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ActivityLevel
import com.example.model.CustomFood
import com.example.model.DailyLog
import com.example.model.FitnessGoal
import com.example.model.FoodCategory
import com.example.model.Gender
import com.example.model.GoalAggressiveness
import com.example.model.MealEntry
import com.example.model.MealSlot
import com.example.model.MetabolicEngine
import com.example.model.PerformedExercise
import com.example.model.PlanType
import com.example.model.PlannedExercise
import com.example.model.SplitDayOfWeek
import com.example.model.UserProfile
import com.example.model.WorkoutSession
import com.example.model.WorkoutSplitWeek
import com.example.model.WorkoutTemplate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FitnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REAL-TIME SNAPSHOT OBSERVERS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> = flow {
        val path = "users/$userId/dailyLogs"
        emitAll(
            userDoc(userId).collection("dailyLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateIso }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMealEntries(userId: String): Flow<List<MealEntry>> = flow {
        val path = "users/$userId/mealEntries"
        emitAll(
            userDoc(userId).collection("mealEntries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MealEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeCustomFoods(userId: String): Flow<List<CustomFood>> = flow {
        val path = "users/$userId/customFoods"
        emitAll(
            userDoc(userId).collection("customFoods")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CustomFood::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWorkoutTemplates(userId: String): Flow<List<WorkoutTemplate>> = flow {
        val path = "users/$userId/workoutTemplates"
        emitAll(
            userDoc(userId).collection("workoutTemplates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkoutTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWorkoutSessions(userId: String): Flow<List<WorkoutSession>> = flow {
        val path = "users/$userId/workoutSessions"
        emitAll(
            userDoc(userId).collection("workoutSessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkoutSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateIso }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWorkoutSplitWeeks(userId: String): Flow<List<WorkoutSplitWeek>> = flow {
        val path = "users/$userId/workoutSplitWeeks"
        emitAll(
            userDoc(userId).collection("workoutSplitWeeks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkoutSplitWeek::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.weekNumber }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }

    // --- CLEAN NEW-USER INITIALIZATION & FULL LOG WIPE ---

    /**
     * Initializes a brand-new user with ONLY a clean metabolic profile (no pre-populated logs,
     * meals, or workouts). If an existing account still has legacy seededInitialData == true,
     * automatically clears all seeded logs once so the app starts completely clean.
     */
    suspend fun ensureCleanProfileState(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val existingProfile = userDoc(uid).get().await()
            if (!existingProfile.exists()) {
                val cleanProfile = mapOf(
                    "userId" to uid,
                    "weightKg" to 75.0,
                    "heightCm" to 175.0,
                    "age" to 25,
                    "gender" to Gender.MAN.name,
                    "activityLevel" to ActivityLevel.MODERATE.name,
                    "goal" to FitnessGoal.MAINTAIN.name,
                    "aggressiveness" to GoalAggressiveness.LIGHT.name,
                    "dailyStepGoal" to 10000,
                    "proteinPct" to 25,
                    "carbsPct" to 50,
                    "fatPct" to 25,
                    "seededInitialData" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(cleanProfile).await()
                return Result.success(Unit)
            }

            val wasSeeded = existingProfile.getBoolean("seededInitialData") == true
            if (wasSeeded) {
                clearAllUserLogs(uid).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes every log, meal entry, custom food, workout template, and workout session
     * for the authenticated user and resets seededInitialData = false.
     */
    suspend fun clearAllUserLogs(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val subcollections = listOf(
                "dailyLogs",
                "mealEntries",
                "customFoods",
                "workoutTemplates",
                "workoutSessions",
                "workoutSplitWeeks"
            )
            subcollections.forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            val profileSnap = userDoc(uid).get().await()
            if (profileSnap.exists()) {
                userDoc(uid).update(
                    mapOf(
                        "seededInitialData" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Fetches a fresh, complete snapshot of every Firestore document owned by the user
     * for portable JSON/CSV export (GDPR Article 20).
     */
    suspend fun fetchAllUserDataForExport(
        userId: String,
        userEmail: String?
    ): Result<UserDataExportBundle> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val profileSnap = userDoc(uid).get().await()
            val profile = if (profileSnap.exists()) {
                profileSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val dailyLogs = userDoc(uid).collection("dailyLogs").get().await()
                .toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.dateIso }

            val mealEntries = userDoc(uid).collection("mealEntries").get().await()
                .toObjects(MealEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val customFoods = userDoc(uid).collection("customFoods").get().await()
                .toObjects(CustomFood::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name.lowercase() }

            val workoutTemplates = userDoc(uid).collection("workoutTemplates").get().await()
                .toObjects(WorkoutTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name.lowercase() }

            val workoutSessions = userDoc(uid).collection("workoutSessions").get().await()
                .toObjects(WorkoutSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.dateIso }

            val workoutSplitWeeks = userDoc(uid).collection("workoutSplitWeeks").get().await()
                .toObjects(WorkoutSplitWeek::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.weekNumber }

            Result.success(
                UserDataExportBundle(
                    userId = uid,
                    userEmail = userEmail,
                    exportedAtIso = DataExportFormatter.currentUtcIsoTimestamp(),
                    profile = profile,
                    dailyLogs = dailyLogs,
                    mealEntries = mealEntries,
                    customFoods = customFoods,
                    workoutTemplates = workoutTemplates,
                    workoutSessions = workoutSessions,
                    workoutSplitWeeks = workoutSplitWeeks
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes every user subcollection document AND the root /users/{uid} profile
     * document prior to deleting the Firebase Authentication account (GDPR Article 17).
     */
    suspend fun deleteAllUserDataAndProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val subcollections = listOf(
                "dailyLogs",
                "mealEntries",
                "customFoods",
                "workoutTemplates",
                "workoutSessions",
                "workoutSplitWeeks"
            )
            subcollections.forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- USER PROFILE MUTATIONS ---

    suspend fun updateUserProfile(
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
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            require(weightKg in 25.0..300.0) { "Weight must be between 25 and 300 kg." }
            require(heightCm in 100.0..250.0) { "Height must be between 100 and 250 cm." }
            require(age in 13..120) { "Age must be between 13 and 120." }
            require(dailyStepGoal in 1000..50000) { "Step goal must be between 1,000 and 50,000." }
            require(proteinPct in 10..60 && carbsPct in 10..70 && fatPct in 10..60) {
                "Macro percentages are out of valid bounds."
            }

            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "weightKg" to weightKg,
                        "heightCm" to heightCm,
                        "age" to age,
                        "gender" to gender.name,
                        "activityLevel" to activityLevel.name,
                        "goal" to goal.name,
                        "aggressiveness" to aggressiveness.name,
                        "dailyStepGoal" to dailyStepGoal,
                        "proteinPct" to proteinPct,
                        "carbsPct" to carbsPct,
                        "fatPct" to fatPct,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "weightKg" to weightKg,
                        "heightCm" to heightCm,
                        "age" to age,
                        "gender" to gender.name,
                        "activityLevel" to activityLevel.name,
                        "goal" to goal.name,
                        "aggressiveness" to aggressiveness.name,
                        "dailyStepGoal" to dailyStepGoal,
                        "proteinPct" to proteinPct,
                        "carbsPct" to carbsPct,
                        "fatPct" to fatPct,
                        "seededInitialData" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DAILY LOG (SPREADSHEET ROW) MUTATIONS ---

    suspend fun upsertDailyLog(
        dateIso: String,
        weekNumber: Int,
        timeLabel: String?,
        weightKg: Double?,
        steps: Int?,
        manualKcal: Int?,
        fatigue: Int?,
        notes: String?
    ): Result<Unit> {
        var path = "users/unauthenticated/dailyLogs/$dateIso"
        return try {
            val uid = requireUserId()
            require(dateIso.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid date format." }
            val safeWeek = weekNumber.coerceIn(1, 520)
            if (weightKg != null) require(weightKg in 25.0..300.0) { "Weight must be 25–300 kg." }
            if (steps != null) require(steps in 0..150000) { "Steps must be 0–150,000." }
            if (manualKcal != null) require(manualKcal in 0..15000) { "Calories must be 0–15,000." }
            if (fatigue != null) require(fatigue in 1..5) { "Fatigue must be 1–5." }

            val docRef = userDoc(uid).collection("dailyLogs").document(dateIso)
            path = docRef.path
            val existingSnap = docRef.get().await()

            val cleanTime = timeLabel?.trim()?.take(16)?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "weekNumber" to safeWeek,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanTime != null) updates["timeLabel"] = cleanTime
                if (weightKg != null) updates["weightKg"] = weightKg
                if (steps != null) updates["steps"] = steps
                if (manualKcal != null) updates["manualKcal"] = manualKcal
                if (fatigue != null) updates["fatigue"] = fatigue
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "dateIso" to dateIso,
                    "weekNumber" to safeWeek,
                    "timeLabel" to cleanTime,
                    "weightKg" to weightKg,
                    "steps" to steps,
                    "manualKcal" to manualKcal,
                    "fatigue" to fatigue,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically updates ONLY `steps` and `updatedAt` when a daily log document already exists,
     * guaranteeing that Health Connect sync or manual step updates can never overwrite body weight,
     * time, fatigue, notes, or week number.
     */
    suspend fun upsertDailySteps(
        dateIso: String,
        weekNumber: Int,
        steps: Int
    ): Result<Unit> {
        var path = "users/unauthenticated/dailyLogs/$dateIso"
        return try {
            val uid = requireUserId()
            require(dateIso.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid date format." }
            val safeWeek = weekNumber.coerceIn(1, 520)
            require(steps in 0..150000) { "Steps must be 0–150,000." }

            val docRef = userDoc(uid).collection("dailyLogs").document(dateIso)
            path = docRef.path
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "steps" to steps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf<String, Any>(
                    "dateIso" to dateIso,
                    "weekNumber" to safeWeek,
                    "steps" to steps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- MEAL PLAN & FOOD LOGGING MUTATIONS ---

    suspend fun addMealEntry(
        dateIso: String,
        planType: PlanType,
        mealSlot: MealSlot,
        foodId: String,
        foodName: String,
        servingGrams: Double,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        completed: Boolean = true
    ): Result<Unit> {
        var path = "users/unauthenticated/mealEntries"
        return try {
            val uid = requireUserId()
            val cleanName = foodName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Food name cannot be empty." }
            val safeDate = if (planType == PlanType.TEMPLATE) "" else dateIso
            val safeGrams = servingGrams.coerceIn(1.0, 5000.0)
            val safeKcal = calories.coerceIn(0, 10000)

            val docRef = userDoc(uid).collection("mealEntries").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "dateIso" to safeDate,
                    "planType" to planType.name,
                    "mealSlot" to mealSlot.name,
                    "foodId" to foodId.take(128).ifBlank { "custom" },
                    "foodName" to cleanName,
                    "servingGrams" to safeGrams,
                    "calories" to safeKcal,
                    "proteinG" to proteinG.coerceIn(0.0, 500.0),
                    "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                    "fatG" to fatG.coerceIn(0.0, 500.0),
                    "completed" to completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMealCompleted(entryId: String, completed: Boolean): Result<Unit> {
        var path = "users/unauthenticated/mealEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Meal entry ID required." }
            val docRef = userDoc(uid).collection("mealEntries").document(entryId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMealEntryPortion(
        entryId: String,
        servingGrams: Double,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double
    ): Result<Unit> {
        var path = "users/unauthenticated/mealEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Meal entry ID required." }
            val docRef = userDoc(uid).collection("mealEntries").document(entryId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "servingGrams" to servingGrams.coerceIn(1.0, 5000.0),
                    "calories" to calories.coerceIn(0, 10000),
                    "proteinG" to proteinG.coerceIn(0.0, 500.0),
                    "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                    "fatG" to fatG.coerceIn(0.0, 500.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMealEntry(entryId: String): Result<Unit> {
        var path = "users/unauthenticated/mealEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Meal entry ID required." }
            val docRef = userDoc(uid).collection("mealEntries").document(entryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun applyTemplateToDate(dateIso: String, templateEntries: List<MealEntry>): Result<Unit> {
        var path = "users/unauthenticated/mealEntries"
        return try {
            val uid = requireUserId()
            path = "users/$uid/mealEntries"
            require(templateEntries.isNotEmpty()) { "Your meal plan template is empty." }
            val batch = db.batch()
            templateEntries.forEach { item ->
                val ref = userDoc(uid).collection("mealEntries").document()
                batch.set(
                    ref,
                    mapOf(
                        "dateIso" to dateIso,
                        "planType" to PlanType.DAILY.name,
                        "mealSlot" to item.mealSlot,
                        "foodId" to item.foodId,
                        "foodName" to item.foodName,
                        "servingGrams" to item.servingGrams,
                        "calories" to item.calories,
                        "proteinG" to item.proteinG,
                        "carbsG" to item.carbsG,
                        "fatG" to item.fatG,
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Saves a batch of AI-generated meal items either as the user's Meal Plan Template
     * (replacing existing template items) or onto a specific day's daily meal log.
     */
    suspend fun saveGeneratedMealPlan(
        planType: PlanType,
        dateIso: String,
        meals: List<MealEntry>,
        replaceExistingTemplate: Boolean = false
    ): Result<Unit> {
        var path = "users/unauthenticated/mealEntries"
        return try {
            val uid = requireUserId()
            path = "users/$uid/mealEntries"
            require(meals.isNotEmpty()) { "Generated meal plan has no meals." }

            val col = userDoc(uid).collection("mealEntries")
            val batch = db.batch()

            if (planType == PlanType.TEMPLATE && replaceExistingTemplate) {
                val existingTemplateDocs = col.whereEqualTo("planType", PlanType.TEMPLATE.name)
                    .get()
                    .await()
                    .documents
                existingTemplateDocs.forEach { doc -> batch.delete(doc.reference) }
            }

            val safeDate = if (planType == PlanType.TEMPLATE) "" else dateIso
            meals.take(30).forEach { item ->
                val ref = col.document()
                batch.set(
                    ref,
                    mapOf(
                        "dateIso" to safeDate,
                        "planType" to planType.name,
                        "mealSlot" to item.mealSlot,
                        "foodId" to item.foodId.ifBlank { "ai_plan" },
                        "foodName" to item.foodName.trim().take(120),
                        "servingGrams" to item.servingGrams.coerceIn(1.0, 5000.0),
                        "calories" to item.calories.coerceIn(0, 10000),
                        "proteinG" to item.proteinG.coerceIn(0.0, 500.0),
                        "carbsG" to item.carbsG.coerceIn(0.0, 1000.0),
                        "fatG" to item.fatG.coerceIn(0.0, 500.0),
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOM FOOD DATABASE MUTATIONS ---

    suspend fun addCustomFood(
        name: String,
        category: FoodCategory,
        servingSizeG: Double,
        servingLabel: String,
        caloriesPerServing: Int,
        proteinPerServing: Double,
        carbsPerServing: Double,
        fatPerServing: Double
    ): Result<Unit> {
        var path = "users/unauthenticated/customFoods"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanLabel = servingLabel.trim().take(60).ifBlank { "${servingSizeG.toInt()} g" }
            require(cleanName.isNotEmpty()) { "Food name is required." }

            val docRef = userDoc(uid).collection("customFoods").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "category" to category.name,
                    "servingSizeG" to servingSizeG.coerceIn(1.0, 2000.0),
                    "servingLabel" to cleanLabel,
                    "caloriesPerServing" to caloriesPerServing.coerceIn(0, 5000),
                    "proteinPerServing" to proteinPerServing.coerceIn(0.0, 300.0),
                    "carbsPerServing" to carbsPerServing.coerceIn(0.0, 500.0),
                    "fatPerServing" to fatPerServing.coerceIn(0.0, 300.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomFood(foodId: String): Result<Unit> {
        var path = "users/unauthenticated/customFoods/$foodId"
        return try {
            val uid = requireUserId()
            require(foodId.isNotBlank()) { "Food ID required." }
            val docRef = userDoc(uid).collection("customFoods").document(foodId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- WORKOUT TEMPLATES & SESSIONS MUTATIONS ---

    suspend fun saveWorkoutTemplate(
        templateId: String?,
        name: String,
        focusTag: String,
        exercises: List<PlannedExercise>
    ): Result<Unit> {
        var path = "users/unauthenticated/workoutTemplates"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanTag = focusTag.trim().take(40).ifBlank { "Strength" }
            require(cleanName.isNotEmpty()) { "Workout name is required." }

            val exerciseMaps = exercises.take(30).map { ex ->
                val resolvedSets = ex.resolvedSets().take(20)
                val firstSet = resolvedSets.firstOrNull()
                val plannedSetMaps = resolvedSets.map { ps ->
                    val resolvedType = ps.resolvedSetType()
                    val subMaps = if (resolvedType == com.example.model.WorkoutSetType.NORMAL) {
                        emptyList()
                    } else {
                        ps.subSets.take(8).map { sub ->
                            mapOf(
                                "weightKg" to sub.weightKg.coerceIn(0.0, 1000.0),
                                "reps" to sub.reps.coerceIn(1, 100),
                                "exerciseName" to sub.exerciseName.trim().take(80)
                            )
                        }
                    }
                    mapOf(
                        "targetReps" to ps.targetReps.coerceIn(1, 100),
                        "targetWeightKg" to ps.targetWeightKg.coerceIn(0.0, 1000.0),
                        "targetRpe" to ps.targetRpe.coerceIn(5.0, 10.0),
                        "setType" to resolvedType.name,
                        "subSets" to subMaps
                    )
                }
                mapOf(
                    "exerciseName" to ex.exerciseName.trim().take(80),
                    "targetSets" to resolvedSets.size.coerceIn(1, 20),
                    "targetReps" to (firstSet?.targetReps ?: ex.targetReps).coerceIn(1, 100),
                    "targetWeightKg" to (firstSet?.targetWeightKg ?: ex.targetWeightKg).coerceIn(0.0, 1000.0),
                    "targetRpe" to (firstSet?.targetRpe ?: ex.targetRpe).coerceIn(5.0, 10.0),
                    "plannedSets" to plannedSetMaps
                )
            }

            if (templateId.isNullOrBlank()) {
                val docRef = userDoc(uid).collection("workoutTemplates").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "focusTag" to cleanTag,
                        "exercises" to exerciseMaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = userDoc(uid).collection("workoutTemplates").document(templateId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "focusTag" to cleanTag,
                        "exercises" to exerciseMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutTemplate(templateId: String): Result<Unit> {
        var path = "users/unauthenticated/workoutTemplates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "Template ID required." }
            val docRef = userDoc(uid).collection("workoutTemplates").document(templateId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkoutSession(
        dateIso: String,
        templateName: String,
        durationMinutes: Int,
        fatigueRating: Int,
        exercises: List<PerformedExercise>
    ): Result<Unit> {
        var path = "users/unauthenticated/workoutSessions"
        return try {
            val uid = requireUserId()
            val cleanName = templateName.trim().take(80).ifBlank { "Custom Session" }
            val safeDuration = durationMinutes.coerceIn(1, 600)
            val safeFatigue = fatigueRating.coerceIn(1, 5)

            var totalVolume = 0.0
            var completedSets = 0
            val exerciseMaps = exercises.take(30).map { ex ->
                val setMaps = ex.sets.map { s ->
                    val resolvedType = s.resolvedSetType()
                    val subMaps = if (resolvedType == com.example.model.WorkoutSetType.NORMAL) {
                        emptyList()
                    } else {
                        s.subSets.take(8).map { sub ->
                            mapOf(
                                "weightKg" to sub.weightKg.coerceIn(0.0, 1000.0),
                                "reps" to sub.reps.coerceIn(0, 200),
                                "exerciseName" to sub.exerciseName.trim().take(80)
                            )
                        }
                    }
                    if (s.completed) {
                        totalVolume += s.totalVolumeKg()
                        completedSets++
                    }
                    mapOf<String, Any?>(
                        "weightKg" to s.weightKg.coerceIn(0.0, 1000.0),
                        "reps" to s.reps.coerceIn(0, 200),
                        "targetRpe" to s.targetRpe.coerceIn(5.0, 10.0),
                        "actualRpe" to s.actualRpe?.coerceIn(5.0, 10.0),
                        "estimatedRpe" to s.estimatedRpe?.coerceIn(5.0, 10.0),
                        "completed" to s.completed,
                        "setType" to resolvedType.name,
                        "subSets" to subMaps
                    ).filterValues { it != null }
                }
                mapOf(
                    "exerciseName" to ex.exerciseName.trim().take(80),
                    "sets" to setMaps
                )
            }

            val docRef = userDoc(uid).collection("workoutSessions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "dateIso" to dateIso,
                    "templateName" to cleanName,
                    "durationMinutes" to safeDuration,
                    "totalVolumeKg" to totalVolume.coerceIn(0.0, 500000.0),
                    "completedSets" to completedSets.coerceIn(0, 200),
                    "fatigueRating" to safeFatigue,
                    "exercises" to exerciseMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutSession(sessionId: String): Result<Unit> {
        var path = "users/unauthenticated/workoutSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID required." }
            val docRef = userDoc(uid).collection("workoutSessions").document(sessionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- WORKOUT SPLIT WEEKS (WEEKLY CALENDAR) ---

    private fun sanitizeDayAssignments(raw: Map<String, String>): Map<String, String> {
        val validKeys = SplitDayOfWeek.entries.map { it.key }.toSet()
        return raw.entries
            .filter { (k, v) -> k in validKeys && v.trim().isNotEmpty() }
            .associate { (k, v) -> k to v.trim().take(80) }
    }

    suspend fun createWorkoutSplitWeek(
        weekNumber: Int,
        label: String,
        dayAssignments: Map<String, String> = emptyMap()
    ): Result<String> {
        var path = "users/unauthenticated/workoutSplitWeeks"
        return try {
            val uid = requireUserId()
            val safeWeek = weekNumber.coerceIn(1, 52)
            val safeLabel = label.trim().take(40).ifBlank { "Week $safeWeek" }
            val safeDays = sanitizeDayAssignments(dayAssignments)

            val docRef = userDoc(uid).collection("workoutSplitWeeks").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "weekNumber" to safeWeek,
                    "label" to safeLabel,
                    "dayAssignments" to safeDays,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutSplitWeekAssignments(
        weekId: String,
        dayAssignments: Map<String, String>
    ): Result<Unit> {
        var path = "users/unauthenticated/workoutSplitWeeks/$weekId"
        return try {
            val uid = requireUserId()
            require(weekId.isNotBlank()) { "Split week ID required." }
            val safeDays = sanitizeDayAssignments(dayAssignments)

            val docRef = userDoc(uid).collection("workoutSplitWeeks").document(weekId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "dayAssignments" to safeDays,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutSplitWeek(weekId: String): Result<Unit> {
        var path = "users/unauthenticated/workoutSplitWeeks/$weekId"
        return try {
            val uid = requireUserId()
            require(weekId.isNotBlank()) { "Split week ID required." }
            val docRef = userDoc(uid).collection("workoutSplitWeeks").document(weekId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
