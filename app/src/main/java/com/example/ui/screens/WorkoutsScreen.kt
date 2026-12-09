package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CompletedWorkoutSummary
import com.example.model.MetabolicEngine
import com.example.model.PerformedExercise
import com.example.model.PlannedExercise
import com.example.model.PlannedSet
import com.example.model.SetSubEntry
import com.example.model.SplitDayOfWeek
import com.example.model.WorkoutSession
import com.example.model.WorkoutSetType
import com.example.model.WorkoutSplitWeek
import com.example.model.WorkoutTemplate
import com.example.ui.components.CollapsedExerciseReorderList
import com.example.ui.components.CompoundSubSetsEditor
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RecordedWorkoutDetailSheet
import com.example.ui.components.ReorderableExerciseItem
import com.example.ui.components.SectionHeader
import com.example.ui.components.SetTypeBadgeChip
import com.example.ui.components.SetTypePickerDialog
import com.example.ui.components.TelemetryCard
import com.example.ui.components.WorkoutSplitCalendarCard
import com.example.ui.components.WorkoutSummaryDialog
import com.example.ui.components.formatWorkoutDuration
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import com.example.viewmodel.ActiveWorkoutDraft
import com.example.viewmodel.IronMetricUiState
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

internal val RPE_STEPS = listOf(6.0, 6.5, 7.0, 7.5, 8.0, 8.5, 9.0, 9.5, 10.0)

internal fun formatRpe(value: Double): String {
    return if (value % 1.0 == 0.0) "${value.toInt()}.0" else String.format(Locale.US, "%.1f", value)
}

internal fun formatWeightKg(value: Double): String {
    return if (value % 1.0 == 0.0) "${value.toInt()}" else String.format(Locale.US, "%.1f", value)
}

internal fun rpeRirDescription(rpe: Double, lang: AppLanguage): String {
    val rir = (10.0 - rpe).coerceAtLeast(0.0)
    return when {
        rir <= 0.0 -> lang.pick("Max effort (0 RIR)", "Esfuerzo máximo (0 RIR)", "Esforç màxim (0 RIR)")
        rir == 0.5 -> lang.pick("Maybe 1 rep left", "Quizá 1 rep en reserva", "Potser 1 rep en reserva")
        rir % 1.0 == 0.0 -> lang.pick(
            "${rir.toInt()} reps in reserve",
            "${rir.toInt()} reps en reserva",
            "${rir.toInt()} reps en reserva"
        )
        else -> lang.pick(
            "${String.format(Locale.US, "%.1f", rir)} reps in reserve",
            "${String.format(Locale.US, "%.1f", rir)} reps en reserva",
            "${String.format(Locale.US, "%.1f", rir)} reps en reserva"
        )
    }
}

@Composable
internal fun rpeToneColor(rpe: Double): Color {
    val telemetry = LocalTelemetryColors.current
    return when {
        rpe >= 9.0 -> telemetry.fatigueHigh
        rpe >= 8.0 -> telemetry.carbs
        else -> telemetry.complianceGood
    }
}

@Composable
fun WorkoutsScreen(
    state: IronMetricUiState.Ready,
    activeWorkout: ActiveWorkoutDraft?,
    restoredSessionBanner: Boolean = false,
    lastCompletedSummary: CompletedWorkoutSummary? = null,
    onDismissCompletedSummary: () -> Unit = {},
    onSaveTemplate: (String?, String, String, List<PlannedExercise>) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onCreateSplitWeek: (WorkoutSplitWeek?) -> Unit,
    onAssignSplitDay: (WorkoutSplitWeek, SplitDayOfWeek, String?) -> Unit,
    onDeleteSplitWeek: (String, String) -> Unit,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onStartQuickWorkout: () -> Unit,
    onUpdateActiveSet: (Int, Int, Double, Int, Double?, Boolean) -> Unit,
    onUpdateActiveSetType: (Int, Int, WorkoutSetType) -> Unit = { _, _, _ -> },
    onAddActiveSubSet: (Int, Int) -> Unit = { _, _ -> },
    onUpdateActiveSubSet: (Int, Int, Int, Double, Int, String) -> Unit = { _, _, _, _, _, _ -> },
    onRemoveActiveSubSet: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onAddSetToActive: (Int) -> Unit,
    onRemoveSetFromActive: (Int, Int) -> Unit,
    onAddExerciseToActive: (String, Double, Int, List<Double>, WorkoutSetType) -> Unit,
    onRemoveExerciseFromActive: (Int) -> Unit,
    onMoveExerciseInActive: (Int, Int) -> Unit,
    onRenameExerciseInActive: (Int, String) -> Unit,
    onUpdateActiveFatigue: (Int) -> Unit,
    onCancelActiveWorkout: () -> Unit,
    onFinishActiveWorkout: () -> Unit,
    onSaveSessionAsRoutine: (String, String, List<PerformedExercise>) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var editingTemplate by remember { mutableStateOf<WorkoutTemplate?>(null) }
    var showCreateTemplate by remember { mutableStateOf(false) }
    var savingRoutineFromExercises by remember { mutableStateOf<List<PerformedExercise>?>(null) }
    var showAllHistory by remember { mutableStateOf(false) }
    var inspectingSession by remember { mutableStateOf<WorkoutSession?>(null) }

    if (activeWorkout != null) {
        ActiveWorkoutLoggerView(
            draft = activeWorkout,
            restoredSessionBanner = restoredSessionBanner,
            onUpdateSet = onUpdateActiveSet,
            onUpdateSetType = onUpdateActiveSetType,
            onAddSubSet = onAddActiveSubSet,
            onUpdateSubSet = onUpdateActiveSubSet,
            onRemoveSubSet = onRemoveActiveSubSet,
            onAddSet = onAddSetToActive,
            onRemoveSet = onRemoveSetFromActive,
            onAddExercise = onAddExerciseToActive,
            onRemoveExercise = onRemoveExerciseFromActive,
            onMoveExercise = onMoveExerciseInActive,
            onRenameExercise = onRenameExerciseInActive,
            onUpdateFatigue = onUpdateActiveFatigue,
            onCancel = onCancelActiveWorkout,
            onFinish = onFinishActiveWorkout
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("TRAINING", "ENTRENAMIENTO", "ENTRENAMENT"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Strength Workouts", "Entrenamientos de fuerza", "Entrenaments de força"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(
                            "Weekly split calendar, per-set RPE & live session recovery",
                            "Calendario semanal, RPE por serie y recuperación de sesión",
                            "Calendari setmanal, RPE per sèrie i recuperació de sessió"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = { showCreateTemplate = true },
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_workout_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("New", "Nueva", "Nova"))
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onStartQuickWorkout,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("quick_freestyle_workout_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Start Quick Freestyle Session", "Iniciar sesión libre rápida", "Iniciar sessió lliure ràpida"))
            }
        }

        // Multi-Week Mon–Sun Training Split Calendar
        item {
            WorkoutSplitCalendarCard(
                splitWeeks = state.workoutSplitWeeks,
                templates = state.workoutTemplates,
                onCreateWeek = onCreateSplitWeek,
                onAssignDay = onAssignSplitDay,
                onDeleteWeek = onDeleteSplitWeek,
                onStartTemplate = onStartTemplate,
                onRequestCreateRoutine = { showCreateTemplate = true }
            )
        }

        item {
            SectionHeader(
                title = tr("My Routines", "Mis rutinas", "Les meves rutines"),
                subtitle = tr(
                    "${state.workoutTemplates.size} templates ready",
                    "${state.workoutTemplates.size} plantillas listas",
                    "${state.workoutTemplates.size} plantilles a punt"
                ),
                icon = Icons.Default.FitnessCenter
            )
        }

        if (state.workoutTemplates.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.FitnessCenter,
                    title = tr("No Routines Created", "Sin rutinas creadas", "Sense rutines creades"),
                    description = tr(
                        "Create a custom routine with per-set target weights, reps, and programmed RPE.",
                        "Crea una rutina personalizada con pesos objetivo, repeticiones y RPE programado por serie.",
                        "Crea una rutina personalitzada amb pesos objectiu, repeticions i RPE programat per sèrie."
                    ),
                    actionLabel = tr("Create Routine", "Crear rutina", "Crear rutina"),
                    onAction = { showCreateTemplate = true }
                )
            }
        } else {
            items(state.workoutTemplates, key = { it.id }) { template ->
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = template.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${template.focusTag} • ${tr("${template.exercises.size} exercises", "${template.exercises.size} ejercicios", "${template.exercises.size} exercicis")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { editingTemplate = template }) {
                                Icon(Icons.Default.Edit, contentDescription = tr("Edit routine", "Editar rutina", "Editar rutina"))
                            }
                            IconButton(onClick = { onDeleteTemplate(template.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = tr("Delete routine", "Eliminar rutina", "Eliminar rutina"))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    template.exercises.take(4).forEach { ex ->
                        val sets = ex.resolvedSets()
                        val minRpe = sets.minOfOrNull { it.targetRpe } ?: ex.targetRpe
                        val maxRpe = sets.maxOfOrNull { it.targetRpe } ?: ex.targetRpe
                        val rpeSummary = if (minRpe == maxRpe) {
                            "RPE ${formatRpe(minRpe)}"
                        } else {
                            "RPE ${formatRpe(minRpe)}–${formatRpe(maxRpe)}"
                        }
                        val compoundTags = sets
                            .map { it.resolvedSetType() }
                            .filter { it != WorkoutSetType.NORMAL }
                            .distinct()
                            .joinToString("/") { it.localizedShortLabel(lang) }
                        val compoundSuffix = if (compoundTags.isNotEmpty()) " · $compoundTags" else ""
                        Text(
                            text = "${ex.exerciseName} — ${sets.size}×${ex.targetReps} @ ${String.format(Locale.US, "%.1f", ex.targetWeightKg)} kg · $rpeSummary$compoundSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onStartTemplate(template) },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("start_template_${template.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Start Workout", "Empezar entreno", "Començar entrenament"))
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = tr("Workout History", "Historial de entrenos", "Historial d'entrenaments"),
                subtitle = if (!showAllHistory && state.workoutSessions.size > 10) {
                    lang.pick(
                        en = "Showing latest 10 of ${state.workoutSessions.size} sessions • Tap any to inspect",
                        es = "Últimas 10 de ${state.workoutSessions.size} sesiones • Toca para ver detalle",
                        ca = "Últimes 10 de ${state.workoutSessions.size} sessions • Toca per veure detall"
                    )
                } else {
                    lang.pick(
                        en = "${state.workoutSessions.size} sessions logged • Tap any to inspect",
                        es = "${state.workoutSessions.size} sesiones registradas • Toca para ver detalle",
                        ca = "${state.workoutSessions.size} sessions registrades • Toca per veure detall"
                    )
                },
                icon = Icons.Default.History
            )
        }

        if (state.workoutSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = tr("No Completed Sessions Yet", "Sin sesiones completadas", "Encara no hi ha sessions"),
                    description = tr(
                        "Launch any routine above, log your per-set RPE, and record volume tonnage to unlock PR milestones.",
                        "Inicia cualquier rutina arriba, registra tu RPE por serie y acumula volumen para desbloquear récords.",
                        "Inicia qualsevol rutina a dalt, registra l'RPE per sèrie i acumula volum per desbloquejar rècords."
                    )
                )
            }
        } else {
            val visibleSessions = if (showAllHistory) {
                state.workoutSessions
            } else {
                state.workoutSessions.take(10)
            }
            items(visibleSessions, key = { it.id }) { session ->
                val avgRpe = session.averageActualRpe()
                val isFreestyle = MetabolicEngine.isFreestyleWorkoutName(
                    workoutName = session.templateName,
                    existingTemplateNames = state.workoutTemplates.map { it.name }
                )
                TelemetryCard(
                    modifier = Modifier
                        .clickable { inspectingSession = session }
                        .testTag("workout_history_card_${session.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.templateName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    val setsWord = lang.pick("sets", "series", "sèries")
                                    append("${localizedShortDate(session.dateIso, lang)} • ${session.durationMinutes} min • ${session.completedSets} $setsWord")
                                    if (avgRpe != null) {
                                        val avgRpeLabel = lang.pick("Avg RPE", "RPE med.", "RPE mitj.")
                                        append(" • $avgRpeLabel ${String.format(Locale.US, "%.1f", avgRpe)}")
                                    }
                                    val fatigueWord = lang.pick("Fatigue", "Fatiga", "Fatiga")
                                    append(" • $fatigueWord ${session.fatigueRating}/5")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%,.0f kg", session.totalVolumeKg),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteSession(session.id) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = tr("Delete session", "Eliminar sesión", "Eliminar sessió"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (session.exercises.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val exercisePreview = session.exercises.joinToString(", ") { it.exerciseName }
                        Text(
                            text = "${tr("${session.exercises.size} exercises", "${session.exercises.size} ejercicios", "${session.exercises.size} exercicis")} • $exercisePreview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { inspectingSession = session },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("view_workout_session_${session.id}")
                        ) {
                            Text(
                                text = tr(
                                    "View full workout",
                                    "Ver entreno completo",
                                    "Veure entrenament complet"
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (isFreestyle && session.exercises.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { savingRoutineFromExercises = session.exercises },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("save_freestyle_as_routine_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(tr("Save Routine", "Guardar rutina", "Desar rutina"))
                            }
                        }
                    }
                }
            }

            if (state.workoutSessions.size > 10) {
                item(key = "workout_history_expand") {
                    OutlinedButton(
                        onClick = { showAllHistory = !showAllHistory },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("workout_history_expand_button")
                    ) {
                        Icon(
                            imageVector = if (showAllHistory) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (showAllHistory) {
                                tr(
                                    "Show latest 10 workouts",
                                    "Mostrar últimos 10 entrenos",
                                    "Mostrar els últims 10 entrenos"
                                )
                            } else {
                                lang.pick(
                                    en = "Show all ${state.workoutSessions.size} workouts",
                                    es = "Ver todos los ${state.workoutSessions.size} entrenos",
                                    ca = "Veure tots els ${state.workoutSessions.size} entrenos"
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateTemplate || editingTemplate != null) {
        WorkoutTemplateBuilderDialog(
            existing = editingTemplate,
            onDismiss = {
                showCreateTemplate = false
                editingTemplate = null
            },
            onSave = { id, name, tag, exercises ->
                onSaveTemplate(id, name, tag, exercises)
                showCreateTemplate = false
                editingTemplate = null
            }
        )
    }

    if (lastCompletedSummary != null) {
        WorkoutSummaryDialog(
            summary = lastCompletedSummary,
            onDismiss = onDismissCompletedSummary,
            onSaveAsRoutine = if (lastCompletedSummary.isFreestyle && lastCompletedSummary.performedExercises.isNotEmpty()) {
                {
                    savingRoutineFromExercises = lastCompletedSummary.performedExercises
                    onDismissCompletedSummary()
                }
            } else null
        )
    }

    val sessionExercisesToSave = savingRoutineFromExercises
    if (sessionExercisesToSave != null) {
        SaveSessionAsRoutineDialog(
            performedExercises = sessionExercisesToSave,
            onDismiss = { savingRoutineFromExercises = null },
            onConfirm = { routineName, focusTag ->
                onSaveSessionAsRoutine(routineName, focusTag, sessionExercisesToSave)
                savingRoutineFromExercises = null
            }
        )
    }

    val selectedSession = inspectingSession
    if (selectedSession != null) {
        val isSelectedFreestyle = MetabolicEngine.isFreestyleWorkoutName(
            workoutName = selectedSession.templateName,
            existingTemplateNames = state.workoutTemplates.map { it.name }
        )
        RecordedWorkoutDetailSheet(
            session = selectedSession,
            canSaveAsRoutine = isSelectedFreestyle,
            onSaveAsRoutine = { savingRoutineFromExercises = selectedSession.exercises },
            onDismiss = { inspectingSession = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RpePickerDialog(
    title: String,
    subtitle: String,
    selectedRpe: Double?,
    allowClear: Boolean,
    onSelect: (Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RPE_STEPS.forEach { value ->
                        val isSelected = selectedRpe == value
                        val tone = rpeToneColor(value)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) tone else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) tone else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onSelect(value) }
                                .testTag("rpe_option_${formatRpe(value)}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = formatRpe(value),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                val rir = (10.0 - value)
                                val rirText = if (rir == 0.0) tr("Max", "Máx", "Màx") else if (rir % 1.0 == 0.0) "${rir.toInt()} RIR" else "${String.format(Locale.US, "%.1f", rir)} RIR"
                                Text(
                                    text = rirText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (selectedRpe != null) {
                    Text(
                        text = "${tr("Selected", "Seleccionado", "Seleccionat")}: RPE ${formatRpe(selectedRpe)} — ${rpeRirDescription(selectedRpe, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            if (allowClear && selectedRpe != null) {
                TextButton(onClick = { onSelect(null) }) {
                    Text(tr("Clear RPE", "Borrar RPE", "Esborrar RPE"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Close", "Cerrar", "Tancar")) }
        }
    )
}

private data class EditableTemplateExercise(
    val exerciseName: String,
    val sets: List<PlannedSet>,
    val id: String = UUID.randomUUID().toString()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutTemplateBuilderDialog(
    existing: WorkoutTemplate?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, List<PlannedExercise>) -> Unit
) {
    val lang = LocalAppLanguage.current
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var focusTag by remember(existing) {
        mutableStateOf(existing?.focusTag ?: lang.pick("Strength", "Fuerza", "Força"))
    }
    val exercises = remember(existing) {
        mutableStateListOf<EditableTemplateExercise>().apply {
            if (existing != null && existing.exercises.isNotEmpty()) {
                existing.exercises.forEach { ex ->
                    add(EditableTemplateExercise(ex.exerciseName, ex.resolvedSets()))
                }
            } else {
                add(
                    EditableTemplateExercise(
                        exerciseName = lang.pick("Barbell Bench Press", "Press de banca con barra", "Press de banca amb barra"),
                        sets = listOf(
                            PlannedSet(targetReps = 6, targetWeightKg = 80.0, targetRpe = 7.5),
                            PlannedSet(targetReps = 6, targetWeightKg = 85.0, targetRpe = 8.0),
                            PlannedSet(targetReps = 6, targetWeightKg = 85.0, targetRpe = 8.5)
                        )
                    )
                )
            }
        }
    }

    var newExName by remember { mutableStateOf("") }
    var newExSets by remember { mutableStateOf("3") }
    var newExReps by remember { mutableStateOf("8") }
    var newExWeight by remember { mutableStateOf("60") }
    val newExSetRpes = remember { mutableStateListOf(7.5, 8.0, 8.5) }
    var newExDefaultSetType by remember { mutableStateOf(WorkoutSetType.NORMAL) }

    // Pair(exerciseIndex, setIndex) when picking target RPE or set type for a specific programmed set
    var pickingSetRpe by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pickingSetType by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // setIndex when picking per-set RPE inside the "Add Exercise" builder
    var pickingDraftSetRpeIdx by remember { mutableStateOf<Int?>(null) }
    var renamingExerciseIndex by remember { mutableStateOf<Int?>(null) }
    var isReordering by remember { mutableStateOf(false) }

    LaunchedEffect(exercises.size) {
        if (exercises.size < 2 && isReordering) {
            isReordering = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (existing == null) {
                    tr("Create Workout Routine", "Crear rutina de entreno", "Crear rutina d'entrenament")
                } else {
                    tr("Edit Routine", "Editar rutina", "Editar rutina")
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Routine Name", "Nombre de la rutina", "Nom de la rutina")) },
                    placeholder = { Text(tr("e.g., Upper Power A", "ej., Torso Fuerza A", "p. ex., Tors Força A")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_name_input")
                )
                OutlinedTextField(
                    value = focusTag,
                    onValueChange = { focusTag = it },
                    label = { Text(tr("Focus Tag", "Enfoque", "Enfocament")) },
                    placeholder = { Text(tr("Chest, Back, Quads...", "Pecho, Espalda, Cuádriceps...", "Pit, Esquena, Quàdriceps...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReordering) {
                                tr("Reorder Exercises (${exercises.size})", "Reordenar ejercicios (${exercises.size})", "Reordenar exercicis (${exercises.size})")
                            } else {
                                tr("Exercises & Per-Set RPE (${exercises.size})", "Ejercicios y RPE por serie (${exercises.size})", "Exercicis i RPE per sèrie (${exercises.size})")
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isReordering) {
                            Text(
                                text = tr(
                                    "Sets collapsed · Drag handles or tap arrows",
                                    "Series contraídas · Arrastra o toca las flechas",
                                    "Sèries plegades · Arrossega o toca les fletxes"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (exercises.size >= 2) {
                        if (isReordering) {
                            Button(
                                onClick = { isReordering = false },
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("template_done_reorder_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Done", "Listo", "Fet"))
                            }
                        } else {
                            OutlinedButton(
                                onClick = { isReordering = true },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("template_toggle_reorder_button")
                            ) {
                                Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Reorder", "Ordenar", "Ordenar"))
                            }
                        }
                    }
                }

                if (isReordering) {
                    CollapsedExerciseReorderList(
                        items = exercises.map { ex ->
                            ReorderableExerciseItem(
                                id = ex.id,
                                title = ex.exerciseName,
                                subtitle = lang.pick(
                                    "${ex.sets.size} set${if (ex.sets.size == 1) "" else "s"}",
                                    "${ex.sets.size} serie${if (ex.sets.size == 1) "" else "s"}",
                                    "${ex.sets.size} sèrie${if (ex.sets.size == 1) "" else "s"}"
                                )
                            )
                        },
                        onMove = { from, to ->
                            if (from in exercises.indices && to in exercises.indices && from != to) {
                                val moved = exercises.removeAt(from)
                                exercises.add(to, moved)
                            }
                        },
                        testTagPrefix = "template_reorder"
                    )
                } else {
                    exercises.forEachIndexed { exIdx, ex ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ex.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { renamingExerciseIndex = exIdx }
                                )
                                IconButton(
                                    onClick = { renamingExerciseIndex = exIdx },
                                    modifier = Modifier.testTag("template_rename_exercise_$exIdx")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = tr("Rename exercise", "Renombrar ejercicio", "Canviar nom de l'exercici"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val last = ex.sets.lastOrNull() ?: PlannedSet(8, 60.0, 8.0)
                                        val nextRpe = (last.targetRpe + 0.5).coerceAtMost(10.0)
                                        exercises[exIdx] = ex.copy(sets = ex.sets + last.copy(targetRpe = nextRpe))
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(tr("Set", "Serie", "Sèrie"))
                                }
                                IconButton(
                                    onClick = { exercises.removeAt(exIdx) },
                                    modifier = Modifier.testTag("template_remove_exercise_$exIdx")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = tr("Remove exercise", "Quitar ejercicio", "Treure exercici"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            ex.sets.forEachIndexed { setIdx, pSet ->
                                if (setIdx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                                var wText by remember(ex.id, exIdx, ex.sets.size, setIdx, pSet.targetWeightKg) {
                                    mutableStateOf(
                                        if (pSet.targetWeightKg % 1.0 == 0.0) pSet.targetWeightKg.toInt().toString()
                                        else String.format(Locale.US, "%.1f", pSet.targetWeightKg)
                                    )
                                }
                                var rText by remember(ex.id, exIdx, ex.sets.size, setIdx, pSet.targetReps) {
                                    mutableStateOf(pSet.targetReps.toString())
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "S${setIdx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(24.dp)
                                        )
                                        OutlinedTextField(
                                            value = wText,
                                            onValueChange = { raw ->
                                                wText = raw
                                                val w = raw.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: pSet.targetWeightKg
                                                val updatedSets = ex.sets.toMutableList()
                                                updatedSets[setIdx] = pSet.copy(targetWeightKg = w)
                                                exercises[exIdx] = ex.copy(sets = updatedSets)
                                            },
                                            label = { Text("kg") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = rText,
                                            onValueChange = { raw ->
                                                val d = raw.filter { it.isDigit() }
                                                rText = d
                                                val r = d.toIntOrNull()?.coerceIn(1, 100) ?: pSet.targetReps
                                                val updatedSets = ex.sets.toMutableList()
                                                updatedSets[setIdx] = pSet.copy(targetReps = r)
                                                exercises[exIdx] = ex.copy(sets = updatedSets)
                                            },
                                            label = { Text("Reps") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(0.85f)
                                        )
                                    }

                                    val resolvedType = pSet.resolvedSetType()
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 30.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SetTypeBadgeChip(
                                            setType = resolvedType,
                                            subEntryCount = pSet.subSets.size,
                                            onClick = { pickingSetType = exIdx to setIdx },
                                            testTag = "template_set_type_${exIdx}_${setIdx}"
                                        )
                                        val tone = rpeToneColor(pSet.targetRpe)
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, tone),
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clickable { pickingSetRpe = exIdx to setIdx }
                                                .testTag("program_rpe_${exIdx}_${setIdx}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "RPE ${formatRpe(pSet.targetRpe)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tone
                                                )
                                            }
                                        }
                                        if (ex.sets.size > 1) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .clickable {
                                                        val updated = ex.sets.toMutableList().apply { removeAt(setIdx) }
                                                        exercises[exIdx] = ex.copy(sets = updated)
                                                    }
                                                    .testTag("template_remove_set_${exIdx}_${setIdx}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = tr("Remove set ${setIdx + 1}", "Quitar serie ${setIdx + 1}", "Treure sèrie ${setIdx + 1}"),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = tr("Remove", "Quitar", "Treure"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (resolvedType != WorkoutSetType.NORMAL) {
                                        CompoundSubSetsEditor(
                                            keyPrefix = "tpl_${ex.id}_${setIdx}",
                                            setType = resolvedType,
                                            parentWeightKg = pSet.targetWeightKg,
                                            parentReps = pSet.targetReps,
                                            subSets = pSet.subSets,
                                            onUpdateSubSet = { subIdx, subW, subR, subName ->
                                                if (subIdx in pSet.subSets.indices) {
                                                    val nextSubs = pSet.subSets.toMutableList()
                                                    nextSubs[subIdx] = SetSubEntry(
                                                        weightKg = subW.coerceIn(0.0, 1000.0),
                                                        reps = subR.coerceIn(1, 100),
                                                        exerciseName = subName.take(80)
                                                    )
                                                    val updatedSets = ex.sets.toMutableList()
                                                    updatedSets[setIdx] = pSet.copy(subSets = nextSubs)
                                                    exercises[exIdx] = ex.copy(sets = updatedSets)
                                                }
                                            },
                                            onAddSubSet = {
                                                if (pSet.subSets.size < 6) {
                                                    val nextSub = resolvedType.defaultSubEntry(
                                                        parentWeightKg = pSet.targetWeightKg,
                                                        parentReps = pSet.targetReps,
                                                        lastSubEntry = pSet.subSets.lastOrNull()
                                                    )
                                                    val updatedSets = ex.sets.toMutableList()
                                                    updatedSets[setIdx] = pSet.copy(subSets = pSet.subSets + nextSub)
                                                    exercises[exIdx] = ex.copy(sets = updatedSets)
                                                }
                                            },
                                            onRemoveSubSet = { subIdx ->
                                                if (subIdx in pSet.subSets.indices) {
                                                    val nextSubs = pSet.subSets.toMutableList().apply { removeAt(subIdx) }
                                                    val updatedSets = ex.sets.toMutableList()
                                                    updatedSets[setIdx] = if (nextSubs.isEmpty()) {
                                                        pSet.copy(
                                                            setType = WorkoutSetType.NORMAL.name,
                                                            subSets = emptyList()
                                                        )
                                                    } else {
                                                        pSet.copy(subSets = nextSubs)
                                                    }
                                                    exercises[exIdx] = ex.copy(sets = updatedSets)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = tr("Add Exercise", "Añadir ejercicio", "Afegir exercici"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                OutlinedTextField(
                    value = newExName,
                    onValueChange = { newExName = it },
                    label = { Text(tr("Exercise Name", "Nombre del ejercicio", "Nom de l'exercici")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newExSets,
                        onValueChange = { raw ->
                            val d = raw.filter { c -> c.isDigit() }
                            newExSets = d
                            val count = d.toIntOrNull()?.coerceIn(1, 20) ?: return@OutlinedTextField
                            while (newExSetRpes.size < count) {
                                newExSetRpes.add(newExSetRpes.lastOrNull() ?: 8.0)
                            }
                            while (newExSetRpes.size > count) {
                                newExSetRpes.removeAt(newExSetRpes.lastIndex)
                            }
                        },
                        label = { Text(tr("Sets", "Series", "Sèries")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newExReps,
                        onValueChange = { newExReps = it.filter { c -> c.isDigit() } },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newExWeight,
                        onValueChange = { newExWeight = it },
                        label = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = tr(
                        "Program RPE per Set (tap each set to adjust)",
                        "Programar RPE por serie (toca cada serie para ajustar)",
                        "Programar RPE per sèrie (toca cada sèrie per ajustar)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    newExSetRpes.forEachIndexed { idx, setRpe ->
                        val tone = rpeToneColor(setRpe)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, tone),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clickable { pickingDraftSetRpeIdx = idx }
                                .testTag("draft_set_rpe_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "S${idx + 1} · RPE ${formatRpe(setRpe)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tone
                                )
                                if (newExSetRpes.size > 1) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Remove draft set ${idx + 1}", "Quitar serie ${idx + 1}", "Treure sèrie ${idx + 1}"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                newExSetRpes.removeAt(idx)
                                                newExSets = newExSetRpes.size.toString()
                                            }
                                            .testTag("draft_remove_set_$idx")
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = tr(
                        "Set Type (Normal, Dropset, Rest-Pause, Superset)",
                        "Tipo de serie (Normal, Dropset, Rest-Pause, Superserie)",
                        "Tipus de sèrie (Normal, Dropset, Rest-Pause, Supersèrie)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WorkoutSetType.entries.forEach { setTypeOption ->
                        FilterChip(
                            selected = newExDefaultSetType == setTypeOption,
                            onClick = { newExDefaultSetType = setTypeOption },
                            shape = RoundedCornerShape(4.dp),
                            label = {
                                Text(
                                    text = setTypeOption.localizedShortLabel(lang),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("draft_set_type_${setTypeOption.name.lowercase(Locale.US)}")
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (newExName.isNotBlank()) {
                            val count = newExSets.toIntOrNull()?.coerceIn(1, 20) ?: newExSetRpes.size.coerceAtLeast(1)
                            val reps = newExReps.toIntOrNull()?.coerceIn(1, 100) ?: 8
                            val weight = newExWeight.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 1000.0) ?: 60.0
                            val initialSubs = if (newExDefaultSetType == WorkoutSetType.NORMAL) {
                                emptyList()
                            } else {
                                listOf(newExDefaultSetType.defaultSubEntry(parentWeightKg = weight, parentReps = reps))
                            }
                            exercises.add(
                                EditableTemplateExercise(
                                    exerciseName = newExName.trim(),
                                    sets = List(count) { i ->
                                        PlannedSet(
                                            targetReps = reps,
                                            targetWeightKg = weight,
                                            targetRpe = newExSetRpes.getOrElse(i) { newExSetRpes.lastOrNull() ?: 8.0 },
                                            setType = newExDefaultSetType.name,
                                            subSets = initialSubs
                                        )
                                    }
                                )
                            )
                            newExName = ""
                            newExSets = "3"
                            newExDefaultSetType = WorkoutSetType.NORMAL
                            newExSetRpes.clear()
                            newExSetRpes.addAll(listOf(7.5, 8.0, 8.5))
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Append Exercise", "Añadir ejercicio", "Afegir exercici"))
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && exercises.isNotEmpty()) {
                        val planned = exercises.map { ex ->
                            val first = ex.sets.firstOrNull() ?: PlannedSet(8, 60.0, 8.0)
                            PlannedExercise(
                                exerciseName = ex.exerciseName,
                                targetSets = ex.sets.size,
                                targetReps = first.targetReps,
                                targetWeightKg = first.targetWeightKg,
                                targetRpe = first.targetRpe,
                                plannedSets = ex.sets
                            )
                        }
                        onSave(existing?.id, name.trim(), focusTag.trim(), planned)
                    }
                },
                enabled = name.isNotBlank() && exercises.isNotEmpty(),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("save_routine_button")
            ) {
                Text(tr("Save Routine", "Guardar rutina", "Desar rutina"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
        }
    )

    val pickTarget = pickingSetRpe
    if (pickTarget != null) {
        val exIdx = pickTarget.first
        val setIdx = pickTarget.second
        val targetEx = exercises.getOrNull(exIdx)
        val targetSet = targetEx?.sets?.getOrNull(setIdx)
        if (targetEx != null && targetSet != null) {
            RpePickerDialog(
                title = tr(
                    "Program Set ${setIdx + 1} Target RPE",
                    "RPE objetivo serie ${setIdx + 1}",
                    "RPE objectiu sèrie ${setIdx + 1}"
                ),
                subtitle = targetEx.exerciseName,
                selectedRpe = targetSet.targetRpe,
                allowClear = false,
                onSelect = { chosen ->
                    if (chosen != null) {
                        val updatedSets = targetEx.sets.toMutableList()
                        updatedSets[setIdx] = targetSet.copy(targetRpe = chosen)
                        exercises[exIdx] = targetEx.copy(sets = updatedSets)
                    }
                    pickingSetRpe = null
                },
                onDismiss = { pickingSetRpe = null }
            )
        }
    }

    val typePickTarget = pickingSetType
    if (typePickTarget != null) {
        val exIdx = typePickTarget.first
        val setIdx = typePickTarget.second
        val targetEx = exercises.getOrNull(exIdx)
        val targetSet = targetEx?.sets?.getOrNull(setIdx)
        if (targetEx != null && targetSet != null) {
            SetTypePickerDialog(
                title = tr(
                    "Set ${setIdx + 1} Type",
                    "Tipo de serie ${setIdx + 1}",
                    "Tipus de sèrie ${setIdx + 1}"
                ),
                selectedType = targetSet.resolvedSetType(),
                onSelect = { chosenType ->
                    val nextSubs = when {
                        chosenType == WorkoutSetType.NORMAL -> emptyList()
                        targetSet.subSets.isEmpty() -> listOf(
                            chosenType.defaultSubEntry(
                                parentWeightKg = targetSet.targetWeightKg,
                                parentReps = targetSet.targetReps
                            )
                        )
                        else -> targetSet.subSets
                    }
                    val updatedSets = targetEx.sets.toMutableList()
                    updatedSets[setIdx] = targetSet.copy(
                        setType = chosenType.name,
                        subSets = nextSubs
                    )
                    exercises[exIdx] = targetEx.copy(sets = updatedSets)
                    pickingSetType = null
                },
                onDismiss = { pickingSetType = null }
            )
        }
    }

    val draftPickIdx = pickingDraftSetRpeIdx
    if (draftPickIdx != null && draftPickIdx in newExSetRpes.indices) {
        RpePickerDialog(
            title = tr(
                "Set ${draftPickIdx + 1} Programmed RPE",
                "RPE programado serie ${draftPickIdx + 1}",
                "RPE programat sèrie ${draftPickIdx + 1}"
            ),
            subtitle = newExName.ifBlank { tr("New Exercise", "Nuevo ejercicio", "Nou exercici") },
            selectedRpe = newExSetRpes[draftPickIdx],
            allowClear = false,
            onSelect = { chosen ->
                if (chosen != null) newExSetRpes[draftPickIdx] = chosen
                pickingDraftSetRpeIdx = null
            },
            onDismiss = { pickingDraftSetRpeIdx = null }
        )
    }

    val renameIdx = renamingExerciseIndex
    if (renameIdx != null && renameIdx in exercises.indices) {
        RenameExerciseDialog(
            currentName = exercises[renameIdx].exerciseName,
            onDismiss = { renamingExerciseIndex = null },
            onConfirm = { newName ->
                exercises[renameIdx] = exercises[renameIdx].copy(exerciseName = newName)
                renamingExerciseIndex = null
            }
        )
    }
}

@Composable
internal fun RenameExerciseDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var editedName by remember(currentName) { mutableStateOf(currentName) }
    val trimmed = editedName.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(tr("Rename Exercise", "Renombrar ejercicio", "Canviar nom de l'exercici"))
        },
        text = {
            OutlinedTextField(
                value = editedName,
                onValueChange = { editedName = it.take(80) },
                label = { Text(tr("Exercise Name", "Nombre del ejercicio", "Nom de l'exercici")) },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_exercise_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (trimmed.isNotEmpty()) onConfirm(trimmed) },
                enabled = trimmed.isNotEmpty(),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_rename_exercise_button")
            ) {
                Text(tr("Save", "Guardar", "Desar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Cancelar", "Cancel·lar"))
            }
        }
    )
}

@Composable
private fun SaveSessionAsRoutineDialog(
    performedExercises: List<PerformedExercise>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, focusTag: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var routineName by remember { mutableStateOf("") }
    var focusTag by remember { mutableStateOf(lang.pick("Strength", "Fuerza", "Força")) }
    val previewExercises = remember(performedExercises) {
        MetabolicEngine.performedToPlannedExercises(performedExercises)
    }
    val trimmedName = routineName.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(tr("Save Freestyle as Routine", "Guardar sesión como rutina", "Desar sessió com a rutina"))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = tr(
                        "Give your new routine a name. All exercises, sets, weights, reps, and RPEs from this session will be carried over.",
                        "Pon un nombre a tu nueva rutina. Se conservarán todos los ejercicios, series, pesos, repeticiones y RPE de esta sesión.",
                        "Posa un nom a la teva nova rutina. Es conservaran tots els exercicis, sèries, pesos, repeticions i RPE d'aquesta sessió."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = routineName,
                    onValueChange = { routineName = it.take(80) },
                    label = { Text(tr("Routine Name", "Nombre de la rutina", "Nom de la rutina")) },
                    placeholder = { Text(tr("e.g., Upper Push A", "ej., Empuje Superior A", "p. ex., Empenta Superior A")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("freestyle_routine_name_input")
                )
                OutlinedTextField(
                    value = focusTag,
                    onValueChange = { focusTag = it.take(40) },
                    label = { Text(tr("Focus Tag", "Enfoque", "Enfocament")) },
                    placeholder = { Text(tr("Chest, Back, Full Body...", "Pecho, Espalda, Cuerpo completo...", "Pit, Esquena, Cos sencer...")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("freestyle_routine_tag_input")
                )
                if (previewExercises.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tr(
                                    "Included Exercises (${previewExercises.size})",
                                    "Ejercicios incluidos (${previewExercises.size})",
                                    "Exercicis inclosos (${previewExercises.size})"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            previewExercises.forEach { ex ->
                                val sets = ex.resolvedSets()
                                Text(
                                    text = "${ex.exerciseName} — ${sets.size}×${ex.targetReps} @ ${formatWeightKg(ex.targetWeightKg)} kg · RPE ${formatRpe(ex.targetRpe)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmedName.isNotEmpty() && previewExercises.isNotEmpty()) {
                        onConfirm(trimmedName, focusTag.trim().ifBlank { lang.pick("Strength", "Fuerza", "Força") })
                    }
                },
                enabled = trimmedName.isNotEmpty() && previewExercises.isNotEmpty(),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_save_freestyle_routine_button")
            ) {
                Text(tr("Create Routine", "Crear rutina", "Crear rutina"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Cancelar", "Cancel·lar"))
            }
        }
    )
}
