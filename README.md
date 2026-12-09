<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" alt="STRATA App Icon" width="112" height="112" />

# STRATA

**Precision strength training, metabolic nutrition, live Health Connect step sync, and AI-guided coaching — built for athletes who track what matters.**

[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Min SDK](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20AI%20Logic-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![Health Connect](https://img.shields.io/badge/Health%20Connect-Steps%20Sync-0F9D58?style=for-the-badge&logo=googlefit&logoColor=white)](https://developer.android.com/health-and-fitness/guides/health-connect)

[Overview](#-what-is-strata) •
[Key Features](#-key-features) •
[Home Screen Widgets](#-android-home-screen-widgets) •
[Languages](#-multi-language-support) •
[Architecture](#-architecture--tech-stack) •
[Privacy & GDPR](#-privacy-security--gdpr) •
[Getting Started](#-getting-started)

</div>

---

## 🎯 What Is STRATA?

**STRATA** is a modern native Android fitness application built with **Kotlin** and **Jetpack Compose** that unifies strength training telemetry, Mifflin-St Jeor metabolic nutrition planning, body-weight trend smoothing, **Android Health Connect** step syncing, and personalized AI coaching into one fast, cloud-synced experience.

Instead of juggling separate spreadsheets for progressive overload, calorie apps for macros, step counters, and calendar notes for weekly splits, STRATA connects your daily weigh-ins, meals, workouts, steps, and fatigue scores into a single closed feedback loop—available in **English**, **Español (España)**, and **Català**.

---

## ✨ Key Features

### 📊 Customizable Command Dashboard, Metabolic Engine & Live Steps
- **Customizable & Reorderable Dashboard**: Reorder Dashboard cards by dragging or tapping arrows, hide cards you don't need, and add optional cards (*Today's Training Split*, *Recent Workouts*, *Weekly Check-In Averages*) with per-account persistence and mask-reveal scrolling.
- **Mifflin-St Jeor BMR & TDEE Calculator**: Automatically calculates daily calorie and macro targets (Protein, Carbs, Fat) tailored to your profile, activity level, and goal aggressiveness (Cut, Maintain, Lean Bulk).
- **Natural-Week Body Weight Averaging & Full Check-In History**: Smooths out daily scale fluctuations using Mon–Sun natural week averages, keeps the last two weeks at first glance, and opens a dedicated full check-in history screen.
- **Dedicated Daily Steps Card & Health Connect Sync**: Sync live daily steps directly from **Android Health Connect** (Samsung Health, Google Fit, Fitbit, and other compatible trackers) with automatic midnight rollover reset and manual entry fallback.
- **4-Pillar Compliance Matrix & Balanced PR Milestones**: Tracks 7-day adherence across **Diet**, **Weigh-Ins**, **Workouts**, and **Daily Steps**, alongside searchable, split-balanced Strength PR Milestones.

### 🏋️ Strength Workouts, Compound Sets & Multi-Week Split Planner
- **Custom Workout Builder & Compound Sets**: Create and edit reusable workout templates with target weight, reps, and RPE per set—supporting **Normal**, **Dropset**, **Rest-Pause**, and **Superset** compound sets that count as one working set while tracking each sub-set's weight and reps.
- **Focused Vertical Snap Workout Logger**: Logs one exercise per vertical snap page with exercise numbering, RPE-driven set completion, a live elapsed-time floating pill, and an overlay pagination/reorder drawer to view or reorder the full session anytime.
- **Same-Workout Progressive Overload Reference**: Displays exact weights and reps recorded in the **previous execution of that same workout**, plus crash/process-death auto-recovery and an expandable workout history with full set-by-set drill-down.
- **Multi-Week Split Calendar**: Distribute workouts across a visual **Mon–Sun** weekly calendar, manage multiple split weeks, and launch scheduled workouts in one tap.

### 🥗 Nutrition & Expanded Food Database
- **Daily Log & Structured Meal Plan Modes**: Organize meals across *Breakfast*, *Lunch*, *Workout*, *Dinner*, and *Snack* slots with real-time calorie and macro telemetry.
- **150+ Built-In Foods + Custom Foods**: Pick from an expanded catalog of everyday staples across all food categories or add your own custom foods with exact gram servings and macro profiles.

### 📈 Interactive Progress Analytics
- **Meaningful Volume & Weight Telemetry Charts**: Visualize body weight trends, weekly averages, calorie adherence, and tonnage progression comparing **same workouts**, **individual exercises**, or **week-to-week total tonnage**.

### 🤖 AI Buddy Coach
- **Grounded in Your Real Data**: Powered by **Firebase AI Logic (Gemini)** and protected by **Firebase App Check**, the AI Buddy analyzes your actual weigh-ins, nutrition compliance, workout logs, steps, and fatigue trends—and replies in your selected app language.
- **Actionable Outputs**:
  - Structured **Trajectory Insights** with severity badges (`STRENGTH`, `WATCH`, `TIP`) and a concrete next action.
  - One-tap **AI Meal Plan** generation matched to your exact calorie and macro targets.
  - One-tap **AI Workout Program** generation tailored to your goals and recovery.
  - Interactive **Coach Chat** for training, nutrition, and recovery questions.

### 🧭 Ergonomic Radial Disk Navigation & Guided Onboarding
- **Thumb-Driven Radial Fan Menu**: A custom bottom-anchored radial disk navigator with a live guidance pill for effortless one-handed switching between Dashboard, Diet, Workouts, Progress, AI Buddy, and Account.
- **Interactive First-Run Walkthrough**: After signing in for the first time, a concise guided walkthrough introduces the radial menu, daily check-ins, Health Connect steps, workouts, and AI Buddy (and can be replayed anytime from Account Settings).

---

## 🌐 Multi-Language Support

STRATA supports instant in-app language switching—covering all screens, dialogs, onboarding, home screen widgets, and AI Buddy coaching responses:
- **English**
- **Español (España)**
- **Català**

Language can be selected right from the Sign-In screen or changed anytime in **Account Settings**.

---

## 📱 Android Home Screen Widgets

STRATA ships with **6 custom home screen widgets** (localized to your selected language) so key metrics and quick actions stay one glance away:

| Widget | Purpose |
| :--- | :--- |
| **Compliance & Consistency** | 7-day compliance ring, active streak, KPI summary, and 4-pillar adherence matrix |
| **Calories & Macros** | Daily calorie progress ring plus Protein, Carbs, and Fat progress bars |
| **Dashboard Overview** | Combined snapshot of today's weight, calories, compliance, and training status |
| **Quick Actions** | One-tap shortcuts directly into Weigh-In, Log Meal, and Start Workout |
| **AI Buddy (Small)** | Compact daily AI coaching badge and quick-launch trigger |
| **AI Buddy (Medium)** | Expanded AI headline insight and recommended next action on your home screen |

---

## 🛡️ Privacy, Security & GDPR

STRATA is built with strict per-user data isolation and EU/GDPR data rights in mind:

- **Google Sign-In via Jetpack Credential Manager**: Secure OAuth authentication with no anonymous or shared accounts.
- **Read-Only Health Connect Permissions**: Requests only `READ_STEPS` (never writes or requests unrelated health metrics), with an in-app privacy rationale screen.
- **Zero-Trust Firestore Security Rules**: Every user collection (`/users/{userId}/...`) is locked to the authenticated owner (`request.auth.uid == userId`) with strict field-level schema validation and immutable timestamps.
- **Full Data Portability (Export My Data)**: Export your entire profile, daily logs, meal entries, custom foods, workout templates, workout sessions, and weekly splits in **JSON** or **CSV** format directly from Account Settings.
- **Right to Erasure (Delete Account & All Data)**: Permanently erase all Firestore subcollections, local drafts, layout preferences, and your Firebase Auth account directly inside the app.
- **No Committed Secrets or Keystores**: Keystores, `.env`, and live Firebase project config files are excluded via `.gitignore`; sanitized templates are provided under `config-templates/`.

---

## 🏗️ Architecture & Tech Stack

STRATA follows a clean **MVVM** architecture with unidirectional state flow (`StateFlow` + `collectAsStateWithLifecycle`) and pure-Kotlin domain engines for high testability.

```mermaid
flowchart TB
    UI["Jetpack Compose UI (Material 3)<br/>Dashboard • Diet • Workouts • Progress • AI Buddy • Profile • Check-In History"]
    Widgets["6 Home Screen Widgets<br/>RemoteViews + Bitmap Chart Renderer"]
    VM["IronMetricViewModel<br/>StateFlow & Coroutines"]
    Domain["Domain & Codecs (Pure Kotlin)<br/>MetabolicEngine • ActiveWorkoutDraftCodec • DataExportFormatter"]
    Local["Local Persistence<br/>Workout Drafts • Dashboard Layout • Language & Walkthrough Prefs"]
    HC["HealthConnectStepsManager<br/>Android Health Connect SDK (Read Steps)"]
    Repo["FitnessRepository<br/>Real-Time Snapshot Listeners & Atomic Upserts"]
    AI["AiBuddyService<br/>Firebase AI Logic (Gemini) + App Check"]
    Cloud[("Cloud Firestore & Firebase Auth<br/>Zero-Trust Per-User Security Rules")]

    UI <--> VM
    VM --> Domain
    VM <--> Local
    VM <--> HC
    VM <--> Repo
    VM <--> AI
    VM --> Widgets
    Repo <--> Cloud
```

### Tech Stack
- **Language & Async**: Kotlin, Kotlin Coroutines & Flow
- **UI**: Jetpack Compose, Material Design 3, Custom Canvas Charts, Edge-to-Edge WindowInsets
- **Health & Sensors**: Android Health Connect Client (`androidx.health.connect:connect-client`)
- **Authentication**: Firebase Auth + Android Jetpack Credential Manager (`GoogleId`)
- **Cloud Database**: Cloud Firestore (real-time listeners + schema-validated security rules)
- **Generative AI**: Firebase AI Logic (`Firebase.ai`) + Firebase App Check
- **Testing**: JUnit 4, Coroutines Test, and Firebase Firestore Emulator Rules Test Suite (`node --test`)

---

## 📂 Project Structure

```text
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                  # App entry point, edge-to-edge scaffold, lifecycle sync & radial nav host
│   ├── ai/                              # Firebase AI Logic coach service, structured schemas & App Check init
│   ├── data/                            # Firestore repository, Credential Manager auth, Health Connect steps sync, layout/draft stores & JSON/CSV exporter
│   ├── model/                           # Domain models, Mifflin-St Jeor MetabolicEngine & 150+ built-in food catalog
│   ├── ui/
│   │   ├── components/                  # Radial disk nav bar, dashboard customizer, telemetry charts, split calendar & workout summary card
│   │   ├── i18n/                        # In-app localization (English, Español (España), Català)
│   │   ├── screens/                     # Auth, Dashboard, Diet, Workouts, Progress, AI Buddy, Profile & Check-In History screens
│   │   └── theme/                       # Sober minimalist Material 3 theme, typography & semantic telemetry colors
│   ├── viewmodel/                       # IronMetricViewModel & AiBuddyViewModel (unidirectional state & real-time sync)
│   └── widget/                          # 6 localized Android home screen AppWidget providers & bitmap chart renderer
├── app/src/test/java/com/example/       # Local JVM unit tests (MetabolicEngine, compound sets, layout store, draft codec, exporter)
├── config-templates/                    # Sanitized example templates for Firebase setup
├── firestore.rules                      # Zero-trust per-user Firestore security rules
├── firestore.test.js                    # Automated Firestore rules verification suite
└── firebase-blueprint.json              # Cloud Firestore schema specification
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer recommended) with **JDK 11+**
- **Android SDK** (`compileSdk 36`, `minSdk 26`)
- A **Firebase project** with **Authentication (Google provider)**, **Cloud Firestore**, **App Check**, and **Firebase AI Logic** enabled
- *(Optional, for live step sync)* **Health Connect** installed/enabled on the Android device (built into Android 14+) with a step source (e.g., Samsung Health or Google Fit) granted **Write Steps** permission in Health Connect

### 1. Configure Firebase & Signing Locally
Live Firebase config files and keystores are gitignored. Set up your own project locally from the provided templates:

```bash
cp config-templates/google-services.json.example app/google-services.json
cp config-templates/firebase_applet_config.xml.example app/src/main/res/values/firebase_applet_config.xml
cp config-templates/firebase.json.example firebase.json
```

1. Register an Android app in the Firebase Console (`com.aistudio.ironmetric.kmpqxz`, or update `applicationId` in `app/build.gradle.kts` to your own).
2. Download your real `google-services.json` from Firebase Console and save it to `app/google-services.json`.
3. Update `app/src/main/res/values/firebase_applet_config.xml` with your Firestore database ID (usually `(default)`) and your Android reCAPTCHA Enterprise App Check site key.
4. Generate a local `debug.keystore` at the project root (or point `debugConfig` to `~/.android/debug.keystore`) and register its SHA-1/SHA-256 fingerprints in Firebase Project Settings so Google Sign-In works.
5. Deploy `firestore.rules` to your Firestore database (`firebase deploy --only firestore:rules`).

### 2. Build & Run
```bash
# Build debug APK
./gradlew :app:assembleDebug
```
*(Or open the project directly in Android Studio and click **Run**.)*

### 3. Run Tests

**JVM Unit Tests** (MetabolicEngine, progression graphs, compound sets, dashboard layout, draft codec, JSON/CSV export):
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
```

**Firestore Security Rules Tests** (requires Firebase Emulator Suite & Node.js):
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, Health Connect, and Firebase.</sub>
</div>
