const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- 1. UNAUTHENTICATED DENIAL ---

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      weightKg: 75.0,
      heightCm: 175,
      age: 25,
      gender: "MAN",
      activityLevel: "MODERATE",
      goal: "MAINTAIN",
      aggressiveness: "LIGHT",
      dailyStepGoal: 10000,
      proteinPct: 25,
      carbsPct: 50,
      fatPct: 25,
      seededInitialData: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mealEntries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customFoods").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workoutTemplates").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workoutSessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workoutSplitWeeks").get());
});

// --- 2. USER PROFILE CRUD, IMMUTABILITY & SHADOW UPDATE PROTECTION ---

test("Owner can create and update UserProfile; shadow fields & immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      weightKg: 75.0,
      heightCm: 175.0,
      age: 25,
      gender: "MAN",
      activityLevel: "MODERATE",
      goal: "MAINTAIN",
      aggressiveness: "LIGHT",
      dailyStepGoal: 10000,
      proteinPct: 25,
      carbsPct: 50,
      fatPct: 25,
      seededInitialData: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid metabolic profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightKg: 75.4,
      goal: "GAIN_MUSCLE",
      dailyStepGoal: 12000,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightKg: 76.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user profile creation / reading
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ age: 25, updatedAt: pastDate(1000) }));
});

// --- 3. DAILY LOGS (SPREADSHEET CHECK-INS) ---

test("Owner can create, update, list DailyLogs with optional fields; invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const logsCol = aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs");

  // Minimal spreadsheet weigh-in (optional fields omitted via filterValues)
  await assertSucceeds(
    logsCol.doc("2026-09-21").set({
      dateIso: "2026-09-21",
      weekNumber: 1,
      weightKg: 75.4,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update adding steps, timeLabel, fatigue
  await assertSucceeds(
    logsCol.doc("2026-09-21").update({
      timeLabel: "07:15",
      steps: 10450,
      fatigue: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Owner list query succeeds
  await assertSucceeds(logsCol.get());

  // Out-of-bounds fatigue fails
  await assertFails(
    logsCol.doc("2026-09-21").update({
      fatigue: 9,
      updatedAt: pastDate(500),
    })
  );

  // Mismatched document ID vs dateIso fails
  await assertFails(
    logsCol.doc("2026-09-22").set({
      dateIso: "2026-09-23",
      weekNumber: 1,
      weightKg: 75.6,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user denial
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("2026-09-21").get());
});

// --- 4. MEAL ENTRIES & CUSTOM FOODS ---

test("Owner can CRUD MealEntries (DAILY and TEMPLATE) and CustomFoods", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const mealsCol = aliceDb.collection("users").doc(ALICE_UID).collection("mealEntries");
  const foodsCol = aliceDb.collection("users").doc(ALICE_UID).collection("customFoods");

  // Create daily meal entry (no `id` key!)
  await assertSucceeds(
    mealsCol.doc("meal_1").set({
      dateIso: "2026-09-21",
      planType: "DAILY",
      mealSlot: "BREAKFAST",
      foodId: "oats_rolled",
      foodName: "Rolled Oats",
      servingGrams: 100.0,
      calories: 389,
      proteinG: 16.9,
      carbsG: 66.3,
      fatG: 6.9,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completed checkbox
  await assertSucceeds(
    mealsCol.doc("meal_1").update({
      completed: true,
      updatedAt: pastDate(1000),
    })
  );

  // Create template meal entry
  await assertSucceeds(
    mealsCol.doc("tmpl_1").set({
      dateIso: "",
      planType: "TEMPLATE",
      mealSlot: "LUNCH",
      foodId: "chicken_breast",
      foodName: "Chicken Breast (Grilled)",
      servingGrams: 200.0,
      calories: 330,
      proteinG: 62.0,
      carbsG: 0.0,
      fatG: 7.2,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra @DocumentId `id` key on create
  await assertFails(
    mealsCol.doc("meal_bad").set({
      id: "meal_bad",
      dateIso: "2026-09-21",
      planType: "DAILY",
      mealSlot: "BREAKFAST",
      foodId: "oats_rolled",
      foodName: "Rolled Oats",
      servingGrams: 100.0,
      calories: 389,
      proteinG: 16.9,
      carbsG: 66.3,
      fatG: 6.9,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create custom food
  await assertSucceeds(
    foodsCol.doc("food_custom_1").set({
      name: "Homemade Mass Shake",
      category: "SUPPLEMENTS",
      servingSizeG: 450.0,
      servingLabel: "1 large shake",
      caloriesPerServing: 680,
      proteinPerServing: 48.0,
      carbsPerServing: 82.0,
      fatPerServing: 18.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(mealsCol.get());
  await assertSucceeds(foodsCol.get());
  await assertSucceeds(mealsCol.doc("meal_1").delete());
  await assertSucceeds(foodsCol.doc("food_custom_1").delete());

  // Cross-user denial
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mealEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customFoods").get());
});

// --- 5. WORKOUT TEMPLATES & SESSIONS ---

test("Owner can CRUD WorkoutTemplates and WorkoutSessions; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const tmplCol = aliceDb.collection("users").doc(ALICE_UID).collection("workoutTemplates");
  const sessCol = aliceDb.collection("users").doc(ALICE_UID).collection("workoutSessions");

  await assertSucceeds(
    tmplCol.doc("push_day").set({
      name: "Push Strength A",
      focusTag: "Chest & Shoulders",
      exercises: [
        {
          exerciseName: "Barbell Bench Press",
          targetSets: 2,
          targetReps: 6,
          targetWeightKg: 95.0,
          targetRpe: 8.0,
          plannedSets: [
            { targetReps: 6, targetWeightKg: 95.0, targetRpe: 7.5 },
            { targetReps: 6, targetWeightKg: 97.5, targetRpe: 8.5 },
          ],
        },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    sessCol.doc("sess_1").set({
      dateIso: "2026-09-21",
      templateName: "Push Strength A",
      durationMinutes: 58,
      totalVolumeKg: 6420.0,
      completedSets: 14,
      fatigueRating: 3,
      exercises: [
        {
          exerciseName: "Barbell Bench Press",
          sets: [
            { weightKg: 95.0, reps: 6, targetRpe: 7.5, actualRpe: 8.0, estimatedRpe: 8.0, completed: true },
            { weightKg: 97.5, reps: 6, targetRpe: 8.5, actualRpe: 8.5, estimatedRpe: 8.5, completed: true },
          ],
        },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(tmplCol.get());
  await assertSucceeds(sessCol.get());

  // Cross-user denial
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutTemplates").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutSessions").get());
});

// --- 6. WORKOUT SPLIT WEEKS (WEEKLY CALENDAR) ---

test("Owner can CRUD WorkoutSplitWeeks; invalid weekday keys and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const splitCol = aliceDb.collection("users").doc(ALICE_UID).collection("workoutSplitWeeks");

  // Valid create
  await assertSucceeds(
    splitCol.doc("week_1").set({
      weekNumber: 1,
      label: "Week 1",
      dayAssignments: {
        MON: "Upper Power A",
        TUE: "Lower Strength A",
        THU: "Upper Hypertrophy B",
        FRI: "Lower Hypertrophy B",
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update assigning Saturday and clearing Tuesday
  await assertSucceeds(
    splitCol.doc("week_1").update({
      dayAssignments: {
        MON: "Upper Power A",
        THU: "Upper Hypertrophy B",
        FRI: "Lower Hypertrophy B",
        SAT: "Arms & Conditioning",
      },
      updatedAt: pastDate(1000),
    })
  );

  // List succeeds for owner
  await assertSucceeds(splitCol.get());

  // Invalid weekday key rejected
  await assertFails(
    splitCol.doc("week_bad").set({
      weekNumber: 2,
      label: "Week 2",
      dayAssignments: {
        MONDAY: "Upper Power A",
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    splitCol.doc("week_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Cross-user denial
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutSplitWeeks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutSplitWeeks").doc("week_1").delete());

  // Owner delete succeeds
  await assertSucceeds(splitCol.doc("week_1").delete());
});
