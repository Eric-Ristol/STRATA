package com.example

import com.example.model.MetabolicEngine
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests for MetabolicEngine domain math.
 */
class ExampleUnitTest {
  @Test
  fun naturalWeekNumber_firstLogIsWeekOne() {
    assertEquals(1, MetabolicEngine.naturalWeekNumber("2026-11-20", null))
    assertEquals(1, MetabolicEngine.naturalWeekNumber("2026-11-20", "2026-11-20"))
  }

  @Test
  fun naturalWeekNumber_usesMondayToSundayNaturalWeeks() {
    // 2026-11-20 is Friday (natural Mon-Sun week: Mon Nov 16 .. Sun Nov 22)
    val firstLog = "2026-11-20"
    assertEquals(1, MetabolicEngine.naturalWeekNumber("2026-11-21", firstLog)) // Saturday -> still Week 1
    assertEquals(1, MetabolicEngine.naturalWeekNumber("2026-11-22", firstLog)) // Sunday -> still Week 1
    assertEquals(2, MetabolicEngine.naturalWeekNumber("2026-11-23", firstLog)) // Monday (3 days later) -> Week 2!
    assertEquals(2, MetabolicEngine.naturalWeekNumber("2026-11-29", firstLog)) // Sunday -> still Week 2
    assertEquals(3, MetabolicEngine.naturalWeekNumber("2026-11-30", firstLog)) // Monday -> Week 3
  }

  @Test
  fun naturalWeekNumber_handlesSundayStartAndDstBoundary() {
    // 2026-11-01 is Sunday (DST fall-back day in US), natural week Mon Oct 26 .. Sun Nov 1
    val firstLog = "2026-11-01"
    assertEquals(1, MetabolicEngine.naturalWeekNumber("2026-11-01", firstLog))
    assertEquals(2, MetabolicEngine.naturalWeekNumber("2026-11-02", firstLog)) // Next day (Monday) -> Week 2
    assertEquals(3, MetabolicEngine.naturalWeekNumber("2026-11-09", firstLog)) // Next Monday -> Week 3
  }

  @Test
  fun previousSameWorkoutReference_matchesSameWorkoutNotOtherWorkoutWithSameExercise() {
    val sessions = listOf(
      com.example.model.WorkoutSession(
        id = "s1",
        dateIso = "2026-11-10",
        templateName = "Upper",
        exercises = listOf(
          com.example.model.PerformedExercise(
            exerciseName = "Bench Press",
            sets = listOf(
              com.example.model.PerformedSet(weightKg = 80.0, reps = 8, actualRpe = 8.0, completed = true),
              com.example.model.PerformedSet(weightKg = 82.5, reps = 7, actualRpe = 8.5, completed = true)
            )
          )
        )
      ),
      com.example.model.WorkoutSession(
        id = "s2",
        dateIso = "2026-11-18",
        templateName = "Push Day",
        exercises = listOf(
          com.example.model.PerformedExercise(
            exerciseName = "Bench Press",
            sets = listOf(
              com.example.model.PerformedSet(weightKg = 95.0, reps = 5, actualRpe = 9.0, completed = true)
            )
          )
        )
      )
    )

    val ref = MetabolicEngine.findPreviousSameWorkoutReference(sessions, "Upper")
    assertNotNull(ref)
    assertEquals("2026-11-10", ref!!.dateIso)
    val benchSets = ref.setsForExercise("Bench Press")
    assertEquals(2, benchSets.size)
    assertEquals(80.0, benchSets[0].weightKg, 0.001)
    assertEquals(8, benchSets[0].reps)
    assertEquals(82.5, benchSets[1].weightKg, 0.001)
    assertEquals(7, benchSets[1].reps)

    // Different workout name that has never been logged returns null (never leaks Push Day or Upper)
    assertNull(MetabolicEngine.findPreviousSameWorkoutReference(sessions, "Full Body"))
  }

  @Test
  fun dataExportFormatter_formatsJsonAndCsvWithProperEscaping() {
    val bundle = com.example.data.UserDataExportBundle(
      userId = "uid_123",
      userEmail = "athlete@example.com",
      exportedAtIso = "2026-11-24T17:00:00Z",
      profile = com.example.model.UserProfile(
        userId = "uid_123",
        weightKg = 82.4,
        heightCm = 178.0,
        age = 26
      ),
      dailyLogs = listOf(
        com.example.model.DailyLog(
          dateIso = "2026-11-24",
          weekNumber = 2,
          weightKg = 82.4,
          steps = 11200,
          notes = "Felt \"strong\", slept well\nready"
        )
      ),
      mealEntries = listOf(
        com.example.model.MealEntry(
          id = "m1",
          planType = "DAILY",
          dateIso = "2026-11-24",
          mealSlot = "LUNCH",
          foodId = "f1",
          foodName = "Chicken, Rice & Broccoli",
          servingGrams = 350.0,
          calories = 620,
          proteinG = 52.0,
          carbsG = 68.0,
          fatG = 12.0,
          completed = true
        )
      ),
      customFoods = listOf(
        com.example.model.CustomFood(
          id = "cf1",
          name = "Homemade Oats",
          category = "CARBS",
          servingSizeG = 100.0,
          servingLabel = "1 bowl",
          caloriesPerServing = 380,
          proteinPerServing = 14.0,
          carbsPerServing = 62.0,
          fatPerServing = 7.0
        )
      ),
      workoutTemplates = listOf(
        com.example.model.WorkoutTemplate(
          id = "wt1",
          name = "Upper",
          focusTag = "Hypertrophy",
          exercises = listOf(
            com.example.model.PlannedExercise(
              exerciseName = "Bench Press",
              plannedSets = listOf(
                com.example.model.PlannedSet(targetReps = 8, targetWeightKg = 80.0, targetRpe = 8.0),
                com.example.model.PlannedSet(targetReps = 6, targetWeightKg = 85.0, targetRpe = 9.0)
              )
            )
          )
        )
      ),
      workoutSessions = listOf(
        com.example.model.WorkoutSession(
          id = "ws1",
          dateIso = "2026-11-24",
          templateName = "Upper",
          durationMinutes = 55,
          totalVolumeKg = 1150.0,
          completedSets = 2,
          fatigueRating = 3,
          exercises = listOf(
            com.example.model.PerformedExercise(
              exerciseName = "Bench Press",
              sets = listOf(
                com.example.model.PerformedSet(weightKg = 80.0, reps = 8, targetRpe = 8.0, actualRpe = 8.0, completed = true)
              )
            )
          )
        )
      )
    )

    val json = com.example.data.DataExportFormatter.formatJson(bundle)
    assertTrue(json.contains("\"email\": \"athlete@example.com\""))
    assertTrue(json.contains("\"notes\": \"Felt \\\"strong\\\", slept well\\nready\""))
    assertTrue(json.contains("\"foodName\": \"Chicken, Rice & Broccoli\""))
    assertTrue(json.contains("\"targetRpe\": 9.0"))
    assertTrue(json.contains("\"actualRpe\": 8.0"))

    val csv = com.example.data.DataExportFormatter.formatCsv(bundle)
    assertTrue(csv.contains("# SECTION: PROFILE"))
    assertTrue(csv.contains("# SECTION: DAILY_LOGS"))
    assertTrue(csv.contains("\"Felt \"\"strong\"\", slept well\nready\""))
    assertTrue(csv.contains("\"Chicken, Rice & Broccoli\""))
    assertTrue(csv.contains("# SECTION: WORKOUT_SESSIONS"))
    assertTrue(csv.contains("2026-11-24,Upper,55,1150.0,3,Bench Press,1,80.0,8,8.0,8.0,true"))
  }

  @Test
  fun activeWorkoutDraftCodec_roundTripsFullDraftWithPreviousWorkoutAndEscapes() {
    val original = com.example.viewmodel.ActiveWorkoutDraft(
      templateName = "Upper \"Power\" & Back\nWeek 2",
      startTimeMillis = 1_764_000_123_456L,
      exercises = listOf(
        com.example.model.PerformedExercise(
          exerciseName = "Incline \"Dumbbell\" Press",
          sets = listOf(
            com.example.model.PerformedSet(
              weightKg = 32.5,
              reps = 10,
              targetRpe = 8.0,
              actualRpe = 8.5,
              estimatedRpe = 8.2,
              completed = true
            ),
            com.example.model.PerformedSet(
              weightKg = 35.0,
              reps = 8,
              targetRpe = 9.0,
              actualRpe = null,
              estimatedRpe = null,
              completed = false
            )
          )
        )
      ),
      reference1RmByExercise = mapOf("Incline \"Dumbbell\" Press" to 46.5),
      previousWorkout = com.example.model.PreviousWorkoutReference(
        workoutName = "Upper \"Power\" & Back\nWeek 2",
        dateIso = "2026-11-18",
        setsByExerciseKey = mapOf(
          "incline \"dumbbell\" press" to listOf(
            com.example.model.PreviousSetRecord(weightKg = 30.0, reps = 10, actualRpe = 8.0),
            com.example.model.PreviousSetRecord(weightKg = 32.5, reps = 8, actualRpe = null)
          )
        )
      ),
      fatigueRating = 4
    )

    val encoded = com.example.data.ActiveWorkoutDraftCodec.encode(original)
    val decoded = com.example.data.ActiveWorkoutDraftCodec.decode(encoded)

    assertNotNull(decoded)
    assertEquals(original.templateName, decoded!!.templateName)
    assertEquals(original.startTimeMillis, decoded.startTimeMillis)
    assertEquals(original.fatigueRating, decoded.fatigueRating)
    assertEquals(1, decoded.exercises.size)
    assertEquals("Incline \"Dumbbell\" Press", decoded.exercises[0].exerciseName)
    assertEquals(2, decoded.exercises[0].sets.size)
    assertEquals(32.5, decoded.exercises[0].sets[0].weightKg, 0.001)
    assertEquals(10, decoded.exercises[0].sets[0].reps)
    assertEquals(8.0, decoded.exercises[0].sets[0].targetRpe, 0.001)
    assertEquals(8.5, decoded.exercises[0].sets[0].actualRpe!!, 0.001)
    assertEquals(8.2, decoded.exercises[0].sets[0].estimatedRpe!!, 0.001)
    assertTrue(decoded.exercises[0].sets[0].completed)
    assertNull(decoded.exercises[0].sets[1].actualRpe)
    assertFalse(decoded.exercises[0].sets[1].completed)
    assertEquals(46.5, decoded.reference1RmByExercise["Incline \"Dumbbell\" Press"]!!, 0.001)
    assertNotNull(decoded.previousWorkout)
    assertEquals("2026-11-18", decoded.previousWorkout!!.dateIso)
    val prevSets = decoded.previousWorkout.setsByExerciseKey["incline \"dumbbell\" press"]
    assertNotNull(prevSets)
    assertEquals(2, prevSets!!.size)
    assertEquals(30.0, prevSets[0].weightKg, 0.001)
    assertEquals(8.0, prevSets[0].actualRpe!!, 0.001)
    assertNull(prevSets[1].actualRpe)
  }

  @Test
  fun activeWorkoutDraftCodec_handlesInvalidOrBlankJsonSafely() {
    assertNull(com.example.data.ActiveWorkoutDraftCodec.decode(""))
    assertNull(com.example.data.ActiveWorkoutDraftCodec.decode("{bad json"))
    assertNull(com.example.data.ActiveWorkoutDraftCodec.decode("{\"templateName\":\"\"}"))
  }

  @Test
  fun formatWorkoutDuration_formatsSecondsMinutesAndHours() {
    assertEquals("42s", com.example.ui.components.formatWorkoutDuration(42L, 1))
    assertEquals("14m 05s", com.example.ui.components.formatWorkoutDuration(845L, 14))
    assertEquals("45 min", com.example.ui.components.formatWorkoutDuration(2700L, 45))
    assertEquals("1h 12m", com.example.ui.components.formatWorkoutDuration(4320L, 72))
  }

  @Test
  fun dataExportFormatter_includesWorkoutSplitWeeks() {
    val bundle = com.example.data.UserDataExportBundle(
      userId = "uid_123",
      userEmail = "athlete@example.com",
      exportedAtIso = "2026-11-25T06:00:00Z",
      profile = null,
      dailyLogs = emptyList(),
      mealEntries = emptyList(),
      customFoods = emptyList(),
      workoutTemplates = emptyList(),
      workoutSessions = emptyList(),
      workoutSplitWeeks = listOf(
        com.example.model.WorkoutSplitWeek(
          id = "wk1",
          weekNumber = 1,
          label = "Week 1",
          dayAssignments = mapOf("MON" to "Upper A", "THU" to "Lower A")
        )
      )
    )
    val json = com.example.data.DataExportFormatter.formatJson(bundle)
    assertTrue(json.contains("\"workoutSplitWeeks\""))
    assertTrue(json.contains("\"MON\": \"Upper A\""))

    val csv = com.example.data.DataExportFormatter.formatCsv(bundle)
    assertTrue(csv.contains("# SECTION: WORKOUT_SPLIT_WEEKS"))
    assertTrue(csv.contains("week_number,label,MON,TUE,WED,THU,FRI,SAT,SUN"))
    assertTrue(csv.contains("1,Week 1,Upper A,,,Lower A,,,"))
  }

  @Test
  fun moveListItem_reordersExercisesSafely() {
    val exercises = listOf("Bench Press", "Barbell Row", "Overhead Press", "Pull-Up")
    assertEquals(
      listOf("Barbell Row", "Bench Press", "Overhead Press", "Pull-Up"),
      com.example.ui.components.moveListItem(exercises, 0, 1)
    )
    assertEquals(
      listOf("Pull-Up", "Bench Press", "Barbell Row", "Overhead Press"),
      com.example.ui.components.moveListItem(exercises, 3, 0)
    )
    // Out-of-bounds or no-op moves return unchanged list safely
    assertEquals(exercises, com.example.ui.components.moveListItem(exercises, -1, 2))
    assertEquals(exercises, com.example.ui.components.moveListItem(exercises, 0, 9))
    assertEquals(exercises, com.example.ui.components.moveListItem(exercises, 1, 1))
  }

  @Test
  fun currentTimeLabel_returnsValid24HourFormat() {
    val label = MetabolicEngine.currentTimeLabel()
    assertTrue("Expected HH:mm format, got: $label", label.matches(Regex("^[0-2][0-9]:[0-5][0-9]$")))
  }

  @Test
  fun healthConnectDayWindow_usesFullLocalDayAndResetsAtMidnight() {
    val zone = java.time.ZoneId.of("UTC")
    val midday = java.time.Instant.parse("2026-11-25T14:30:00Z")

    // Today uses full local day [00:00, nextDay 00:00) so Samsung Health's 00:00-23:59 records aren't prorated/dropped
    val todayLocal = com.example.data.HealthConnectDayWindow.localBoundsForDate("2026-11-25", midday, zone)
    assertNotNull(todayLocal)
    assertEquals(java.time.LocalDateTime.of(2026, 11, 25, 0, 0), todayLocal!!.first)
    assertEquals(java.time.LocalDateTime.of(2026, 11, 26, 0, 0), todayLocal.second)

    val todayInstant = com.example.data.HealthConnectDayWindow.instantBoundsForDate("2026-11-25", midday, zone)
    assertNotNull(todayInstant)
    assertEquals(java.time.Instant.parse("2026-11-25T00:00:00Z"), todayInstant!!.first)
    assertEquals(java.time.Instant.parse("2026-11-26T00:00:00Z"), todayInstant.second)

    // At midnight rollover to Nov 26, the new day strictly starts at Nov 26 00:00 (excluding Nov 25)
    val midnight = java.time.Instant.parse("2026-11-26T00:00:00Z")
    val newDayLocal = com.example.data.HealthConnectDayWindow.localBoundsForDate("2026-11-26", midnight, zone)
    assertNotNull(newDayLocal)
    assertEquals(java.time.LocalDateTime.of(2026, 11, 26, 0, 0), newDayLocal!!.first)
    assertEquals(java.time.LocalDateTime.of(2026, 11, 27, 0, 0), newDayLocal.second)

    // Future date returns null (0 steps)
    assertNull(com.example.data.HealthConnectDayWindow.localBoundsForDate("2026-11-26", midday, zone))

    // Friendly source names
    assertEquals("Samsung Health", com.example.data.HealthConnectDayWindow.friendlySourceName("com.sec.android.app.shealth"))
    assertEquals("Google Fit", com.example.data.HealthConnectDayWindow.friendlySourceName("com.google.android.apps.fitness"))
    assertEquals("Phone Sensor", com.example.data.HealthConnectDayWindow.friendlySourceName("android"))
  }

  @Test
  fun freestyleToRoutineConversion_preservesCompletedSetsAndRpe() {
    assertTrue(MetabolicEngine.isFreestyleWorkoutName("Freestyle Strength", listOf("Upper A", "Lower A")))
    assertTrue(MetabolicEngine.isFreestyleWorkoutName("Custom Session", listOf("Upper A")))
    assertFalse(MetabolicEngine.isFreestyleWorkoutName("Upper A", listOf("Upper A", "Lower A")))
    assertTrue(MetabolicEngine.isFreestyleWorkoutName("Random Day", listOf("Upper A")))

    val performed = listOf(
      com.example.model.PerformedExercise(
        exerciseName = "  Incline Press ",
        sets = listOf(
          com.example.model.PerformedSet(weightKg = 70.0, reps = 8, targetRpe = 7.5, actualRpe = 8.0, completed = true),
          com.example.model.PerformedSet(weightKg = 72.5, reps = 7, targetRpe = 8.0, actualRpe = null, completed = true),
          com.example.model.PerformedSet(weightKg = 72.5, reps = 6, targetRpe = 8.5, actualRpe = null, completed = false)
        )
      ),
      com.example.model.PerformedExercise(
        exerciseName = "Lateral Raises",
        sets = listOf(
          com.example.model.PerformedSet(weightKg = 12.0, reps = 15, targetRpe = 8.5, actualRpe = null, completed = false)
        )
      )
    )

    val planned = MetabolicEngine.performedToPlannedExercises(performed)
    assertEquals(2, planned.size)

    // First exercise had 2 completed sets -> uses those 2 sets with actualRpe fallback to targetRpe
    assertEquals("Incline Press", planned[0].exerciseName)
    assertEquals(2, planned[0].targetSets)
    assertEquals(2, planned[0].plannedSets.size)
    assertEquals(70.0, planned[0].plannedSets[0].targetWeightKg, 0.001)
    assertEquals(8, planned[0].plannedSets[0].targetReps)
    assertEquals(8.0, planned[0].plannedSets[0].targetRpe, 0.001)
    assertEquals(72.5, planned[0].plannedSets[1].targetWeightKg, 0.001)
    assertEquals(8.0, planned[0].plannedSets[1].targetRpe, 0.001)

    // Second exercise had no completed sets -> falls back to all logged sets
    assertEquals("Lateral Raises", planned[1].exerciseName)
    assertEquals(1, planned[1].targetSets)
    assertEquals(12.0, planned[1].targetWeightKg, 0.001)
    assertEquals(15, planned[1].targetReps)
    assertEquals(8.5, planned[1].targetRpe, 0.001)
  }

  @Test
  fun volumeProgressionSeries_comparesSameWorkoutExerciseAndWeeklyTonnage() {
    val sessions = listOf(
      com.example.model.WorkoutSession(
        id = "s1",
        dateIso = "2026-11-16", // Mon Week 1
        templateName = "Upper A",
        totalVolumeKg = 4000.0,
        completedSets = 12,
        exercises = listOf(
          com.example.model.PerformedExercise(
            exerciseName = "Bench Press",
            sets = listOf(
              com.example.model.PerformedSet(weightKg = 80.0, reps = 8, completed = true),
              com.example.model.PerformedSet(weightKg = 80.0, reps = 8, completed = true)
            )
          )
        )
      ),
      com.example.model.WorkoutSession(
        id = "s2",
        dateIso = "2026-11-18", // Wed Week 1
        templateName = "Lower A",
        totalVolumeKg = 9000.0,
        completedSets = 15,
        exercises = listOf(
          com.example.model.PerformedExercise(
            exerciseName = "Squat",
            sets = listOf(
              com.example.model.PerformedSet(weightKg = 120.0, reps = 5, completed = true)
            )
          )
        )
      ),
      com.example.model.WorkoutSession(
        id = "s3",
        dateIso = "2026-11-23", // Mon Week 2
        templateName = "Upper A",
        totalVolumeKg = 4400.0,
        completedSets = 13,
        exercises = listOf(
          com.example.model.PerformedExercise(
            exerciseName = "Bench Press",
            sets = listOf(
              com.example.model.PerformedSet(weightKg = 82.5, reps = 8, completed = true),
              com.example.model.PerformedSet(weightKg = 82.5, reps = 8, completed = true)
            )
          )
        )
      )
    )

    // Repeated workouts rank first
    val workoutNames = MetabolicEngine.distinctLoggedWorkoutNames(sessions)
    assertEquals(listOf("Upper A", "Lower A"), workoutNames)

    // Same-workout comparison ignores Lower A and compares Upper A -> Upper A cleanly
    val sameWorkout = MetabolicEngine.buildSameWorkoutVolumeSeries(sessions, "Upper A")
    assertEquals(2, sameWorkout.size)
    assertEquals(4000.0, sameWorkout[0].volumeKg, 0.001)
    assertNull(sameWorkout[0].deltaKg)
    assertEquals(4400.0, sameWorkout[1].volumeKg, 0.001)
    assertEquals(400.0, sameWorkout[1].deltaKg!!, 0.001)
    assertEquals(10.0, sameWorkout[1].deltaPct!!, 0.001)

    // Per-exercise comparison tracks exact Bench Press tonnage + best working set
    val exerciseSeries = MetabolicEngine.buildExerciseVolumeSeries(sessions, "Bench Press")
    assertEquals(2, exerciseSeries.size)
    assertEquals(1280.0, exerciseSeries[0].volumeKg, 0.001)
    assertEquals(1320.0, exerciseSeries[1].volumeKg, 0.001)
    assertEquals(40.0, exerciseSeries[1].deltaKg!!, 0.001)
    assertEquals(82.5, exerciseSeries[1].bestSetWeightKg!!, 0.001)
    assertEquals(8, exerciseSeries[1].bestSetReps!!)

    // Week-to-week total sums Upper A + Lower A in Week 1 vs Week 2
    val weeklySeries = MetabolicEngine.buildWeeklyVolumeSeries(sessions)
    assertEquals(2, weeklySeries.size)
    assertEquals(1, weeklySeries[0].weekNumber)
    assertEquals(13000.0, weeklySeries[0].volumeKg, 0.001)
    assertEquals(2, weeklySeries[0].sessionCount)
    assertEquals(2, weeklySeries[1].weekNumber)
    assertEquals(4400.0, weeklySeries[1].volumeKg, 0.001)
    assertEquals(-8600.0, weeklySeries[1].deltaKg!!, 0.001)
  }

  @Test
  fun aiBuddyService_dropsFailedTurnsSoHistoryStrictlyAlternates() {
    val history = listOf(
      com.example.ai.AiChatMessage(id = "1", isUser = true, text = "First question"),
      com.example.ai.AiChatMessage(id = "2", isUser = false, text = "First answer"),
      com.example.ai.AiChatMessage(id = "3", isUser = true, text = "Failed question"),
      com.example.ai.AiChatMessage(id = "4", isUser = false, text = "Error 403", isError = true),
      com.example.ai.AiChatMessage(id = "5", isUser = true, text = "Third question"),
      com.example.ai.AiChatMessage(id = "6", isUser = false, text = "Third answer")
    )
    val pairs = com.example.ai.AiBuddyService.buildAlternatingChatHistory(history)
    assertEquals(2, pairs.size)
    assertEquals("First question" to "First answer", pairs[0])
    assertEquals("Third question" to "Third answer", pairs[1])

    val fenced = "```json\n{\"headline\":\"Good\"}\n```"
    assertEquals("{\"headline\":\"Good\"}", com.example.ai.AiBuddyService.extractJsonObject(fenced))
  }

  @Test
  fun foodDatabaseCatalog_isExpandedValidAndUnique() {
    val foods = com.example.model.FoodDatabaseCatalog.builtInFoods
    assertTrue("Expected at least 150 built-in foods, found ${foods.size}", foods.size >= 150)
    assertEquals("Duplicate food IDs detected", foods.size, foods.map { it.id }.toSet().size)
    com.example.model.FoodCategory.entries.forEach { cat ->
      assertTrue(
        "Expected at least 10 items in category $cat",
        foods.count { it.category == cat } >= 10
      )
    }
    foods.forEach { food ->
      assertTrue("Serving size must be > 0 for ${food.id}", food.servingSizeG > 0.0)
      assertTrue("Calories must be > 0 for ${food.id}", food.caloriesPerServing > 0)
      assertTrue("Macros must be non-negative for ${food.id}",
        food.proteinPerServing >= 0.0 && food.carbsPerServing >= 0.0 && food.fatPerServing >= 0.0)
    }
  }

  @Test
  fun strengthMilestones_balancedAcrossWorkoutsAndSearchable() {
    val legsSession = com.example.model.WorkoutSession(
      id = "s_legs",
      dateIso = "2026-12-07",
      templateName = "Legs",
      exercises = listOf(
        com.example.model.PerformedExercise("Leg Press", listOf(com.example.model.PerformedSet(260.0, 8, actualRpe = 8.5, completed = true))),
        com.example.model.PerformedExercise("Back Squat", listOf(com.example.model.PerformedSet(160.0, 5, actualRpe = 8.5, completed = true))),
        com.example.model.PerformedExercise("Hack Squat", listOf(com.example.model.PerformedSet(150.0, 8, actualRpe = 8.0, completed = true))),
        com.example.model.PerformedExercise("Romanian Deadlift", listOf(com.example.model.PerformedSet(140.0, 8, actualRpe = 8.0, completed = true)))
      )
    )
    val pushSession = com.example.model.WorkoutSession(
      id = "s_push",
      dateIso = "2026-12-06",
      templateName = "Push",
      exercises = listOf(
        com.example.model.PerformedExercise("Bench Press", listOf(com.example.model.PerformedSet(90.0, 6, actualRpe = 8.0, completed = true))),
        com.example.model.PerformedExercise("Overhead Press", listOf(com.example.model.PerformedSet(55.0, 8, actualRpe = 8.0, completed = true)))
      )
    )
    val pullSession = com.example.model.WorkoutSession(
      id = "s_pull",
      dateIso = "2026-12-05",
      templateName = "Pull",
      exercises = listOf(
        com.example.model.PerformedExercise("Jalón al pecho", listOf(com.example.model.PerformedSet(75.0, 10, actualRpe = 8.5, completed = true))),
        com.example.model.PerformedExercise("Barbell Row", listOf(com.example.model.PerformedSet(80.0, 8, actualRpe = 8.0, completed = true)))
      )
    )

    val milestones = MetabolicEngine.calculateStrengthMilestones(listOf(legsSession, pushSession, pullSession))
    assertEquals(8, milestones.size)
    // First 3 PRs must represent all 3 workouts (Legs, Push, Pull) instead of 4 consecutive leg exercises
    val top3Names = milestones.take(3).map { it.exerciseName }
    assertTrue("Expected Bench Press in top 3, got $top3Names", top3Names.contains("Bench Press"))
    assertTrue("Expected a Pull lift in top 3, got $top3Names", top3Names.contains("Jalón al pecho") || top3Names.contains("Barbell Row"))

    // Accent-insensitive search finds "Jalón al pecho" using "jalon"
    val searchHits = MetabolicEngine.filterStrengthMilestones(milestones, "jalon")
    assertEquals(1, searchHits.size)
    assertEquals("Jalón al pecho", searchHits.first().exerciseName)
  }

  @Test
  fun compoundSets_countAsOneSetSumVolumeAndRoundTripThroughDraftAndRoutine() {
    val dropSet = com.example.model.PerformedSet(
      weightKg = 80.0,
      reps = 8,
      targetRpe = 8.5,
      actualRpe = 9.0,
      completed = true,
      setType = com.example.model.WorkoutSetType.DROPSET.name,
      subSets = listOf(
        com.example.model.SetSubEntry(weightKg = 60.0, reps = 10),
        com.example.model.SetSubEntry(weightKg = 40.0, reps = 12)
      )
    )
    val restPauseSet = com.example.model.PerformedSet(
      weightKg = 50.0,
      reps = 10,
      targetRpe = 9.0,
      actualRpe = 9.5,
      completed = true,
      setType = com.example.model.WorkoutSetType.REST_PAUSE.name,
      subSets = listOf(
        com.example.model.SetSubEntry(weightKg = 50.0, reps = 4),
        com.example.model.SetSubEntry(weightKg = 50.0, reps = 3)
      )
    )
    val superSet = com.example.model.PerformedSet(
      weightKg = 40.0,
      reps = 12,
      targetRpe = 8.0,
      actualRpe = 8.5,
      completed = true,
      setType = com.example.model.WorkoutSetType.SUPERSET.name,
      subSets = listOf(
        com.example.model.SetSubEntry(weightKg = 30.0, reps = 15, exerciseName = "Tricep Pushdown")
      )
    )

    // Dropset volume = 80*8 + 60*10 + 40*12 = 640 + 600 + 480 = 1720
    assertEquals(1720.0, dropSet.totalVolumeKg(), 0.001)
    // Rest-pause volume = 50*10 + 50*4 + 50*3 = 850
    assertEquals(850.0, restPauseSet.totalVolumeKg(), 0.001)
    // Superset volume = 40*12 + 30*15 = 480 + 450 = 930
    assertEquals(930.0, superSet.totalVolumeKg(), 0.001)

    val draft = com.example.viewmodel.ActiveWorkoutDraft(
      templateName = "Freestyle Arms",
      startTimeMillis = 1700000000000L,
      exercises = listOf(
        com.example.model.PerformedExercise(
          exerciseName = "Cable Curl",
          sets = listOf(dropSet, restPauseSet, superSet)
        )
      )
    )

    // All 3 compound sets count as 3 sets total (1 each), while summing all sub-set tonnage
    assertEquals(3, draft.totalSetsCount)
    assertEquals(3, draft.completedSetsCount)
    assertEquals(1720.0 + 850.0 + 930.0, draft.liveVolumeKg, 0.001)

    // ActiveWorkoutDraftCodec round-trip preserves setType & subSets (including superset paired name)
    val encoded = com.example.data.ActiveWorkoutDraftCodec.encode(draft)
    val decoded = com.example.data.ActiveWorkoutDraftCodec.decode(encoded)
    assertNotNull(decoded)
    val decodedSets = decoded!!.exercises.first().sets
    assertEquals(3, decodedSets.size)
    assertEquals(com.example.model.WorkoutSetType.DROPSET, decodedSets[0].resolvedSetType())
    assertEquals(2, decodedSets[0].subSets.size)
    assertEquals(60.0, decodedSets[0].subSets[0].weightKg, 0.001)
    assertEquals(com.example.model.WorkoutSetType.REST_PAUSE, decodedSets[1].resolvedSetType())
    assertEquals(com.example.model.WorkoutSetType.SUPERSET, decodedSets[2].resolvedSetType())
    assertEquals("Tricep Pushdown", decodedSets[2].subSets[0].exerciseName)

    // Saving freestyle session as routine preserves setType and subSets
    val planned = MetabolicEngine.performedToPlannedExercises(draft.exercises)
    assertEquals(1, planned.size)
    assertEquals(3, planned.first().plannedSets.size)
    assertEquals(com.example.model.WorkoutSetType.DROPSET, planned.first().plannedSets[0].resolvedSetType())
    assertEquals(2, planned.first().plannedSets[0].subSets.size)
    assertEquals(com.example.model.WorkoutSetType.SUPERSET, planned.first().plannedSets[2].resolvedSetType())
    assertEquals("Tricep Pushdown", planned.first().plannedSets[2].subSets[0].exerciseName)
  }

  @Test
  fun dashboardLayoutConfig_reordersHidesAddsResetsAndSerializes() {
    val initial = com.example.data.DashboardLayoutConfig()
    assertEquals(com.example.data.DashboardCardType.DEFAULT_VISIBLE_CARDS, initial.visibleCards)
    assertEquals(
      listOf(
        com.example.data.DashboardCardType.TODAY_SPLIT,
        com.example.data.DashboardCardType.RECENT_WORKOUTS,
        com.example.data.DashboardCardType.WEEKLY_CHECKIN_PULSE
      ),
      initial.hiddenCards
    )

    // Reorder up/down and moveCard
    val movedUp = initial.moveCardUp(com.example.data.DashboardCardType.QUICK_ACTIONS)
    assertEquals(com.example.data.DashboardCardType.QUICK_ACTIONS, movedUp.visibleCards[0])
    assertEquals(com.example.data.DashboardCardType.DAILY_ENERGY, movedUp.visibleCards[1])
    // Boundary no-op safety
    assertEquals(movedUp, movedUp.moveCardUp(com.example.data.DashboardCardType.QUICK_ACTIONS))

    val movedDown = movedUp.moveCardDown(com.example.data.DashboardCardType.QUICK_ACTIONS)
    assertEquals(initial, movedDown)

    // Hide a default card and add an extra card
    val customized = initial
      .hideCard(com.example.data.DashboardCardType.DAILY_STEPS)
      .addCard(com.example.data.DashboardCardType.TODAY_SPLIT)
    assertFalse(customized.visibleCards.contains(com.example.data.DashboardCardType.DAILY_STEPS))
    assertTrue(customized.hiddenCards.contains(com.example.data.DashboardCardType.DAILY_STEPS))
    assertEquals(com.example.data.DashboardCardType.TODAY_SPLIT, customized.visibleCards.last())
    // Adding duplicate card is a safe no-op
    assertEquals(customized, customized.addCard(com.example.data.DashboardCardType.TODAY_SPLIT))

    // Round-trip serialization
    val serialized = customized.serialize()
    val restored = com.example.data.DashboardLayoutConfig.deserialize(serialized, isCustomized = true)
    assertEquals(customized, restored)

    // Intentionally empty customized layout stays empty, whereas uncustomized defaults to standard cards
    val emptyConfig = com.example.data.DashboardLayoutConfig(emptyList())
    assertTrue(
      com.example.data.DashboardLayoutConfig.deserialize(emptyConfig.serialize(), isCustomized = true).visibleCards.isEmpty()
    )
    assertEquals(
      com.example.data.DashboardCardType.DEFAULT_VISIBLE_CARDS,
      com.example.data.DashboardLayoutConfig.deserialize(null, isCustomized = false).visibleCards
    )

    // Unknown/duplicate tokens are ignored safely
    val sanitized = com.example.data.DashboardLayoutConfig.deserialize(
      "DAILY_ENERGY,UNKNOWN_CARD,DAILY_ENERGY,RECENT_WORKOUTS",
      isCustomized = true
    )
    assertEquals(
      listOf(
        com.example.data.DashboardCardType.DAILY_ENERGY,
        com.example.data.DashboardCardType.RECENT_WORKOUTS
      ),
      sanitized.visibleCards
    )

    // Reset restores default order and visibility
    assertEquals(com.example.data.DashboardCardType.DEFAULT_VISIBLE_CARDS, customized.reset().visibleCards)
  }

  @Test
  fun dataExportFormatter_neutralizesCsvFormulaInjection() {
    val bundle = com.example.data.UserDataExportBundle(
      userId = "uid_123",
      userEmail = "athlete@example.com",
      exportedAtIso = "2026-11-25T06:00:00Z",
      profile = null,
      dailyLogs = listOf(
        com.example.model.DailyLog(
          dateIso = "2026-11-25",
          weekNumber = 1,
          notes = "=CMD|' /C calc'!A0"
        )
      ),
      mealEntries = listOf(
        com.example.model.MealEntry(
          id = "m1",
          planType = "DAILY",
          dateIso = "2026-11-25",
          mealSlot = "SNACK",
          foodId = "f1",
          foodName = "@SUM(A1:A5)",
          servingGrams = 100.0,
          calories = 200
        )
      ),
      customFoods = listOf(
        com.example.model.CustomFood(
          id = "cf1",
          name = "+2+3",
          category = "MEAL",
          servingSizeG = 100.0,
          servingLabel = "-1+1"
        )
      ),
      workoutTemplates = emptyList(),
      workoutSessions = emptyList()
    )
    val csv = com.example.data.DataExportFormatter.formatCsv(bundle)
    assertTrue(csv.contains("'=CMD|' /C calc'!A0"))
    assertTrue(csv.contains("'@SUM(A1:A5)"))
    assertTrue(csv.contains("'+2+3"))
    assertTrue(csv.contains("'-1+1"))
  }
}
