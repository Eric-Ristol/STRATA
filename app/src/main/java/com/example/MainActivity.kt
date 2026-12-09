package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.ai.hasAppCheckDebugTokenExtra
import com.example.data.ActiveWorkoutDraftStore
import com.example.data.DashboardLayoutStore
import com.example.data.FitnessRepository
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectStepsManager
import com.example.data.authStateFlow
import com.example.data.deleteAccountAndAllData
import com.example.data.signOutUser
import com.example.model.MetabolicEngine
import com.example.ui.components.AppWalkthroughOverlay
import com.example.ui.components.DiskNavDestination
import com.example.ui.components.RadialDiskNavigationOverlay
import com.example.ui.components.WalkthroughPrefsStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppLanguageStore
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.screens.AiBuddyLaunchPreset
import com.example.ui.screens.AiBuddyScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DietScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.IronMetricTheme
import com.example.viewmodel.AiBuddyViewModel
import com.example.viewmodel.IronMetricUiState
import com.example.viewmodel.IronMetricViewModel
import com.example.widget.WidgetIntents
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MainActivity : ComponentActivity() {
    private val widgetActionFlow = MutableStateFlow<Pair<Long, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        dispatchWidgetAction(intent)
        setContent {
            IronMetricTheme {
                IronMetricRoot(
                    widgetActionFlow = widgetActionFlow,
                    onConsumeWidgetAction = { widgetActionFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (hasAppCheckDebugTokenExtra(intent)) {
            configureAppCheck(this, intent)
        }
        dispatchWidgetAction(intent)
    }

    private fun dispatchWidgetAction(intent: Intent?) {
        val action = intent?.getStringExtra(WidgetIntents.EXTRA_WIDGET_ACTION)
        if (!action.isNullOrBlank()) {
            widgetActionFlow.value = System.nanoTime() to action
            intent.removeExtra(WidgetIntents.EXTRA_WIDGET_ACTION)
        }
    }
}

@Composable
private fun IronMetricRoot(
    widgetActionFlow: StateFlow<Pair<Long, String>?>,
    onConsumeWidgetAction: () -> Unit
) {
    val context = LocalContext.current
    var appLanguage by remember { mutableStateOf(AppLanguageStore.getSelectedLanguage(context)) }
    val onSelectLanguage: (AppLanguage) -> Unit = { selected ->
        AppLanguageStore.setSelectedLanguage(context, selected)
        appLanguage = selected
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var authStatusBanner by rememberSaveable { mutableStateOf<String?>(null) }
    val user = currentUser

    CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
        val lang = LocalAppLanguage.current
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { authStatusBanner = null },
                statusBanner = authStatusBanner,
                skipAutoSignIn = authStatusBanner != null,
                onSelectLanguage = onSelectLanguage
            )
        } else {
            key(user.uid) {
                AuthenticatedIronMetricShell(
                    user = user,
                    widgetActionFlow = widgetActionFlow,
                    onConsumeWidgetAction = onConsumeWidgetAction,
                    onSelectLanguage = onSelectLanguage,
                    onAccountDeleted = {
                        authStatusBanner = lang.pick(
                            "Your account and all associated data have been permanently deleted.",
                            "Tu cuenta y todos los datos asociados se han eliminado permanentemente.",
                            "El teu compte i totes les dades associades s'han eliminat permanentment."
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedIronMetricShell(
    user: FirebaseUser,
    widgetActionFlow: StateFlow<Pair<Long, String>?>,
    onConsumeWidgetAction: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAccountDeleted: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val healthConnectManager = remember(context) { HealthConnectStepsManager(context) }

    val viewModel: IronMetricViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                IronMetricViewModel(
                    repository = FitnessRepository(db),
                    currentUserId = user.uid,
                    draftStorage = ActiveWorkoutDraftStore(app),
                    healthConnectManager = HealthConnectStepsManager(app)
                )
            }
        }
    )

    val aiBuddyViewModel: AiBuddyViewModel = viewModel(key = "ai_buddy_${user.uid}")

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDateIso by viewModel.selectedDateIso.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val restoredDraftOnLaunch by viewModel.restoredDraftOnLaunch.collectAsStateWithLifecycle()
    val lastCompletedSummary by viewModel.lastCompletedSummary.collectAsStateWithLifecycle()
    val healthConnectStepsState by viewModel.healthConnectStepsState.collectAsStateWithLifecycle()
    val pendingWidgetAction by widgetActionFlow.collectAsStateWithLifecycle()

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthConnectPermissionsResult(granted)
    }

    val isUiReady = uiState is IronMetricUiState.Ready
    val latestIsUiReady by rememberUpdatedState(isUiReady)

    // Re-check day rollover & pull fresh Health Connect steps every time the user returns to the app
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshHealthConnectStatus(syncIfPermitted = latestIsUiReady)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Frequent live foreground sync: checks midnight rollover & pulls Health Connect steps every 60s
    // once Firestore data is loaded, and whenever the selected date changes.
    LaunchedEffect(lifecycleOwner, viewModel, isUiReady, selectedDateIso, healthConnectStepsState.hasPermission) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.checkDayRollover()
                if (isUiReady && healthConnectStepsState.hasPermission) {
                    viewModel.syncStepsFromHealthConnect(dateIso = selectedDateIso, silent = true)
                }
                delay(60_000L)
            }
        }
    }
    var currentDestination by rememberSaveable { mutableStateOf(DiskNavDestination.DASHBOARD) }
    var showProgressGraphs by rememberSaveable { mutableStateOf(false) }
    var showCheckInHistory by rememberSaveable { mutableStateOf(false) }
    var showWalkthrough by rememberSaveable(user.uid) {
        mutableStateOf(!WalkthroughPrefsStore.isCompleted(context, user.uid))
    }
    var dashboardLayout by remember(user.uid) {
        mutableStateOf(DashboardLayoutStore.load(context, user.uid))
    }
    var pendingOpenCheckIn by rememberSaveable { mutableStateOf(false) }
    var pendingOpenFoodSheet by rememberSaveable { mutableStateOf(false) }
    var pendingAiPreset by rememberSaveable { mutableStateOf<AiBuddyLaunchPreset?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // If the app was closed/killed mid-workout, return straight to the active workout logger on reopen
    LaunchedEffect(restoredDraftOnLaunch) {
        if (restoredDraftOnLaunch && activeWorkout != null) {
            showProgressGraphs = false
            showCheckInHistory = false
            currentDestination = DiskNavDestination.WORKOUT
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Keep all home screen widgets synced with live Firestore telemetry
    LaunchedEffect(uiState) {
        val ready = uiState as? IronMetricUiState.Ready ?: return@LaunchedEffect
        WidgetSnapshotStore.saveAndRefreshWidgets(context, ready)
    }

    // Handle deep-link actions launched from home screen widgets
    val isReady = uiState is IronMetricUiState.Ready
    LaunchedEffect(pendingWidgetAction, isReady) {
        val actionPair = pendingWidgetAction ?: return@LaunchedEffect
        if (!isReady) return@LaunchedEffect
        showCheckInHistory = false
        when (actionPair.second) {
            WidgetIntents.ACTION_OPEN_DASHBOARD -> {
                showProgressGraphs = false
                viewModel.selectDate(MetabolicEngine.todayIso())
                currentDestination = DiskNavDestination.DASHBOARD
            }
            WidgetIntents.ACTION_OPEN_PROGRESS -> {
                showProgressGraphs = true
            }
            WidgetIntents.ACTION_LOG_WEIGHT -> {
                showProgressGraphs = false
                viewModel.selectDate(MetabolicEngine.todayIso())
                currentDestination = DiskNavDestination.BODY_WEIGHT
                pendingOpenCheckIn = true
            }
            WidgetIntents.ACTION_LOG_MEAL -> {
                showProgressGraphs = false
                viewModel.selectDate(MetabolicEngine.todayIso())
                currentDestination = DiskNavDestination.DIET
                pendingOpenFoodSheet = true
            }
            WidgetIntents.ACTION_LOG_WORKOUT -> {
                showProgressGraphs = false
                currentDestination = DiskNavDestination.WORKOUT
            }
            WidgetIntents.ACTION_OPEN_AI_BUDDY -> {
                showProgressGraphs = false
                currentDestination = DiskNavDestination.AI_BUDDY
                pendingAiPreset = AiBuddyLaunchPreset.OPEN_CHAT
            }
            WidgetIntents.ACTION_AI_INSIGHTS -> {
                showProgressGraphs = false
                currentDestination = DiskNavDestination.AI_BUDDY
                pendingAiPreset = AiBuddyLaunchPreset.EXTRACT_INSIGHTS
            }
            WidgetIntents.ACTION_AI_DIET_PLAN -> {
                showProgressGraphs = false
                currentDestination = DiskNavDestination.AI_BUDDY
                pendingAiPreset = AiBuddyLaunchPreset.BUILD_DIET_PLAN
            }
            WidgetIntents.ACTION_AI_WORKOUT_PLAN -> {
                showProgressGraphs = false
                currentDestination = DiskNavDestination.AI_BUDDY
                pendingAiPreset = AiBuddyLaunchPreset.BUILD_WORKOUT_PLAN
            }
        }
        onConsumeWidgetAction()
    }

    // Back navigation returns from non-Dashboard primary destinations to Dashboard cleanly
    BackHandler(enabled = !showProgressGraphs && !showCheckInHistory && currentDestination != DiskNavDestination.DASHBOARD && activeWorkout == null) {
        currentDestination = DiskNavDestination.DASHBOARD
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 96.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                ) {
                    when (val state = uiState) {
                        is IronMetricUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = tr(
                                            "Syncing your STRATA data...",
                                            "Sincronizando tus datos de STRATA...",
                                            "Sincronitzant les teves dades de STRATA..."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is IronMetricUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = tr(
                                            "Unable to sync telemetry",
                                            "No se pudo sincronizar la telemetría",
                                            "No s'ha pogut sincronitzar la telemetria"
                                        ),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is IronMetricUiState.Ready -> {
                            if (showProgressGraphs) {
                                ProgressScreen(
                                    state = state,
                                    onNavigateToWorkouts = {
                                        showProgressGraphs = false
                                        currentDestination = DiskNavDestination.WORKOUT
                                    },
                                    onNavigateToDiet = {
                                        showProgressGraphs = false
                                        currentDestination = DiskNavDestination.DIET
                                    },
                                    onNavigateBack = { showProgressGraphs = false }
                                )
                            } else if (showCheckInHistory) {
                                com.example.ui.screens.CheckInHistoryScreen(
                                    state = state,
                                    onSaveDailyLog = viewModel::saveDailyLog,
                                    onNavigateBack = { showCheckInHistory = false }
                                )
                            } else {
                                when (currentDestination) {
                                    DiskNavDestination.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        healthConnectStepsState = healthConnectStepsState,
                                        dashboardLayout = dashboardLayout,
                                        onUpdateDashboardLayout = { updated ->
                                            dashboardLayout = updated
                                            DashboardLayoutStore.save(context, user.uid, updated)
                                        },
                                        onPreviousDay = { viewModel.shiftSelectedDate(-1) },
                                        onNextDay = { viewModel.shiftSelectedDate(1) },
                                        onJumpToday = { viewModel.selectDate(MetabolicEngine.todayIso()) },
                                        onSaveDailyLog = viewModel::saveDailyLog,
                                        onSaveDailySteps = viewModel::saveDailySteps,
                                        onConnectHealthConnect = {
                                            when (healthConnectManager.checkAvailability()) {
                                                HealthConnectAvailability.AVAILABLE -> {
                                                    healthConnectPermissionLauncher.launch(
                                                        HealthConnectStepsManager.REQUIRED_PERMISSIONS
                                                    )
                                                }
                                                HealthConnectAvailability.UPDATE_REQUIRED -> {
                                                    runCatching {
                                                        context.startActivity(healthConnectManager.buildInstallOrUpdateIntent())
                                                    }.onFailure {
                                                        viewModel.notifyUserMessage(
                                                            lang.pick(
                                                                "Install or update Health Connect from Google Play",
                                                                "Instala o actualiza Health Connect desde Google Play",
                                                                "Instal·la o actualitza Health Connect des de Google Play"
                                                            )
                                                        )
                                                    }
                                                }
                                                HealthConnectAvailability.UNAVAILABLE -> {
                                                    viewModel.notifyUserMessage(
                                                        lang.pick(
                                                            "Health Connect is not supported on this device",
                                                            "Health Connect no es compatible con este dispositivo",
                                                            "Health Connect no és compatible amb aquest dispositiu"
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                        onSyncHealthConnectSteps = {
                                            viewModel.syncStepsFromHealthConnect(
                                                dateIso = state.selectedDateIso,
                                                silent = false
                                            )
                                        },
                                        onOpenHealthConnectSettings = {
                                            runCatching {
                                                context.startActivity(healthConnectManager.buildHealthConnectSettingsIntent())
                                            }.onFailure {
                                                viewModel.notifyUserMessage(
                                                    lang.pick(
                                                        "Open Settings → Health Connect to manage app permissions",
                                                        "Abre Ajustes → Health Connect para gestionar los permisos",
                                                        "Obre Configuració → Health Connect per gestionar els permisos"
                                                    )
                                                )
                                            }
                                        },
                                        onNavigateToDiet = { currentDestination = DiskNavDestination.DIET },
                                        onNavigateToWorkouts = { currentDestination = DiskNavDestination.WORKOUT },
                                        onNavigateToProgress = { showProgressGraphs = true }
                                    )

                                    DiskNavDestination.DIET -> DietScreen(
                                        state = state,
                                        onPreviousDay = { viewModel.shiftSelectedDate(-1) },
                                        onNextDay = { viewModel.shiftSelectedDate(1) },
                                        onJumpToday = { viewModel.selectDate(MetabolicEngine.todayIso()) },
                                        onLogFoodItem = viewModel::logFoodItem,
                                        onToggleMealCompleted = viewModel::toggleMealCompleted,
                                        onUpdateMealPortion = viewModel::updateMealPortion,
                                        onDeleteMealEntry = viewModel::deleteMealEntry,
                                        onApplyTemplateToSelectedDay = viewModel::applyMealPlanTemplateToSelectedDay,
                                        onCreateCustomFood = viewModel::createCustomFood,
                                        onDeleteCustomFood = viewModel::deleteCustomFood,
                                        pendingOpenFoodSheet = pendingOpenFoodSheet,
                                        onConsumeOpenFoodSheet = { pendingOpenFoodSheet = false }
                                    )

                                    DiskNavDestination.AI_BUDDY -> AiBuddyScreen(
                                        state = state,
                                        aiViewModel = aiBuddyViewModel,
                                        onSaveAiDietPlan = viewModel::saveAiDietPlan,
                                        onSaveAiWorkoutPlan = viewModel::saveAiWorkoutPlan,
                                        pendingLaunchPreset = pendingAiPreset,
                                        onConsumeLaunchPreset = { pendingAiPreset = null }
                                    )

                                    DiskNavDestination.WORKOUT -> WorkoutsScreen(
                                        state = state,
                                        activeWorkout = activeWorkout,
                                        restoredSessionBanner = restoredDraftOnLaunch,
                                        lastCompletedSummary = lastCompletedSummary,
                                        onDismissCompletedSummary = viewModel::dismissCompletedSummary,
                                        onSaveTemplate = viewModel::saveWorkoutTemplate,
                                        onDeleteTemplate = viewModel::deleteWorkoutTemplate,
                                        onCreateSplitWeek = viewModel::createWorkoutSplitWeek,
                                        onAssignSplitDay = viewModel::assignWorkoutToSplitDay,
                                        onDeleteSplitWeek = viewModel::deleteWorkoutSplitWeek,
                                        onStartTemplate = viewModel::startWorkoutFromTemplate,
                                        onStartQuickWorkout = viewModel::startQuickEmptyWorkout,
                                        onUpdateActiveSet = viewModel::updateActiveSet,
                                        onUpdateActiveSetType = viewModel::updateActiveSetType,
                                        onAddActiveSubSet = viewModel::addActiveSubSet,
                                        onUpdateActiveSubSet = viewModel::updateActiveSubSet,
                                        onRemoveActiveSubSet = viewModel::removeActiveSubSet,
                                        onAddSetToActive = viewModel::addSetToActiveExercise,
                                        onRemoveSetFromActive = viewModel::removeSetFromActiveExercise,
                                        onAddExerciseToActive = viewModel::addExerciseToActiveWorkout,
                                        onRemoveExerciseFromActive = viewModel::removeExerciseFromActiveWorkout,
                                        onMoveExerciseInActive = viewModel::moveExerciseInActiveWorkout,
                                        onRenameExerciseInActive = viewModel::renameExerciseInActiveWorkout,
                                        onUpdateActiveFatigue = viewModel::updateActiveFatigue,
                                        onCancelActiveWorkout = viewModel::cancelActiveWorkout,
                                        onFinishActiveWorkout = viewModel::finishActiveWorkout,
                                        onSaveSessionAsRoutine = viewModel::createRoutineFromSession,
                                        onDeleteSession = viewModel::deleteWorkoutSession
                                    )

                                    DiskNavDestination.BODY_WEIGHT -> ProfileScreen(
                                        state = state,
                                        userEmail = user.email,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onSaveDailyLog = viewModel::saveDailyLog,
                                        onClearAllLogs = viewModel::clearAllLogs,
                                        onBuildExportPayload = { format ->
                                            viewModel.buildExportPayload(format, user.email)
                                        },
                                        onNotifyMessage = viewModel::notifyUserMessage,
                                        onDeleteAccount = {
                                            val result = deleteAccountAndAllData(
                                                context = context,
                                                credentialManager = credentialManager,
                                                deleteCloudData = { viewModel.deleteAllCloudUserData() },
                                                clearLocalCaches = {
                                                    ActiveWorkoutDraftStore(context).clearDraft(user.uid)
                                                    WalkthroughPrefsStore.clearForUser(context, user.uid)
                                                    DashboardLayoutStore.clearForUser(context, user.uid)
                                                    WidgetSnapshotStore.clearAndRefreshWidgets(context)
                                                }
                                            )
                                            if (result.isSuccess) {
                                                onAccountDeleted()
                                            }
                                            result
                                        },
                                        onSignOut = {
                                            WidgetSnapshotStore.clearAndRefreshWidgets(context)
                                            signOutUser(credentialManager = credentialManager, scope = scope)
                                        },
                                        onReplayWalkthrough = {
                                            showProgressGraphs = false
                                            showCheckInHistory = false
                                            currentDestination = DiskNavDestination.DASHBOARD
                                            showWalkthrough = true
                                        },
                                        onSelectLanguage = onSelectLanguage,
                                        onOpenCheckInHistory = { showCheckInHistory = true },
                                        pendingOpenCheckIn = pendingOpenCheckIn,
                                        onConsumeOpenCheckIn = { pendingOpenCheckIn = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Press-hold-and-slide expanding disk navigation overlay (hidden during active workout logging or detail sub-screens)
        val showDiskNav = uiState is IronMetricUiState.Ready && activeWorkout == null && !showProgressGraphs && !showCheckInHistory
        if (showDiskNav) {
            RadialDiskNavigationOverlay(
                currentDestination = currentDestination,
                onSelectDestination = { dest ->
                    showProgressGraphs = false
                    showCheckInHistory = false
                    currentDestination = dest
                }
            )
        }

        // Guided post-sign-in walkthrough showing Radial Disk navigation and each main section
        if (showWalkthrough && uiState is IronMetricUiState.Ready && activeWorkout == null) {
            AppWalkthroughOverlay(
                onPreviewDestination = { dest ->
                    showProgressGraphs = false
                    showCheckInHistory = false
                    currentDestination = dest
                },
                onFinish = {
                    WalkthroughPrefsStore.markCompleted(context, user.uid)
                    showWalkthrough = false
                    showProgressGraphs = false
                    showCheckInHistory = false
                    currentDestination = DiskNavDestination.DASHBOARD
                }
            )
        }
    }
}
