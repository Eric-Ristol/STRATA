package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MetabolicEngine
import com.example.model.PerformedExercise
import com.example.model.WorkoutSetType
import com.example.ui.components.CollapsedExerciseReorderList
import com.example.ui.components.CompoundSubSetsEditor
import com.example.ui.components.ReorderableExerciseItem
import com.example.ui.components.SetTypeBadgeChip
import com.example.ui.components.SetTypePickerDialog
import com.example.ui.components.TelemetryCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import com.example.viewmodel.ActiveWorkoutDraft
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun formatLiveStopwatch(elapsedSeconds: Long): String {
    val safe = elapsedSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ActiveWorkoutLoggerView(
    draft: ActiveWorkoutDraft,
    restoredSessionBanner: Boolean,
    onUpdateSet: (Int, Int, Double, Int, Double?, Boolean) -> Unit,
    onUpdateSetType: (Int, Int, WorkoutSetType) -> Unit,
    onAddSubSet: (Int, Int) -> Unit,
    onUpdateSubSet: (Int, Int, Int, Double, Int, String) -> Unit,
    onRemoveSubSet: (Int, Int, Int) -> Unit,
    onAddSet: (Int) -> Unit,
    onRemoveSet: (Int, Int) -> Unit,
    onAddExercise: (String, Double, Int, List<Double>, WorkoutSetType) -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onMoveExercise: (Int, Int) -> Unit,
    onRenameExercise: (Int, String) -> Unit,
    onUpdateFatigue: (Int) -> Unit,
    onCancel: () -> Unit,
    onFinish: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val scope = rememberCoroutineScope()

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showLiveSessionSheet by remember { mutableStateOf(false) }
    var showOverviewSheet by remember { mutableStateOf(false) }
    var isDragReorderingInSheet by remember { mutableStateOf(false) }
    var rpePickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var setTypePickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var renamingExerciseIndex by remember { mutableStateOf<Int?>(null) }
    var pendingScrollToExerciseIndex by remember { mutableStateOf<Int?>(null) }

    val activeReorderIds = remember { mutableStateListOf<String>() }
    var elapsedSeconds by remember(draft.startTimeMillis) {
        mutableLongStateOf(((System.currentTimeMillis() - draft.startTimeMillis) / 1000L).coerceAtLeast(0L))
    }

    val totalPages = draft.exercises.size + 1
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { totalPages })

    LaunchedEffect(draft.exercises.size) {
        if (draft.exercises.size < 2 && isDragReorderingInSheet) {
            isDragReorderingInSheet = false
        }
        while (activeReorderIds.size < draft.exercises.size) {
            activeReorderIds.add(UUID.randomUUID().toString())
        }
        while (activeReorderIds.size > draft.exercises.size) {
            activeReorderIds.removeAt(activeReorderIds.lastIndex)
        }
        val targetIdx = pendingScrollToExerciseIndex
        if (targetIdx != null && targetIdx in draft.exercises.indices) {
            pendingScrollToExerciseIndex = null
            pagerState.animateScrollToPage(targetIdx)
        } else if (pagerState.currentPage >= totalPages) {
            pagerState.scrollToPage((totalPages - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(draft.startTimeMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - draft.startTimeMillis) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    BackHandler(onBack = {
        when {
            showOverviewSheet -> {
                showOverviewSheet = false
                isDragReorderingInSheet = false
            }
            showLiveSessionSheet -> showLiveSessionSheet = false
            else -> showDiscardConfirm = true
        }
    })

    fun performMoveExercise(from: Int, to: Int) {
        if (from !in draft.exercises.indices || to !in draft.exercises.indices || from == to) return
        if (from in activeReorderIds.indices && to in activeReorderIds.indices) {
            val movedId = activeReorderIds.removeAt(from)
            activeReorderIds.add(to, movedId)
        }
        val currentPage = pagerState.currentPage
        val updatedPage = when {
            currentPage == from -> to
            from < currentPage && to >= currentPage -> currentPage - 1
            from > currentPage && to <= currentPage -> currentPage + 1
            else -> currentPage
        }
        onMoveExercise(from, to)
        if (updatedPage != currentPage && updatedPage in 0 until totalPages) {
            scope.launch { pagerState.scrollToPage(updatedPage) }
        }
    }

    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.14f,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Vertical snap pager: one exercise per page + final session wrap-up page
        VerticalPager(
            state = pagerState,
            flingBehavior = pagerFlingBehavior,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .testTag("active_workout_vertical_pager")
        ) { pageIndex ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = abs(
                            (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                        ).coerceIn(0f, 1f)
                        val scale = 1f - 0.045f * pageOffset
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.45f * pageOffset
                    }
            ) {
                if (pageIndex < draft.exercises.size) {
                    val ex = draft.exercises[pageIndex]
                    ExerciseSnapPage(
                        exIndex = pageIndex,
                        totalExercises = draft.exercises.size,
                        exercise = ex,
                        draft = draft,
                        nextExerciseName = draft.exercises.getOrNull(pageIndex + 1)?.exerciseName,
                        onRenameClick = { renamingExerciseIndex = pageIndex },
                        onRemoveExercise = { onRemoveExercise(pageIndex) },
                        onUpdateSet = { setIdx, weight, reps, rpe, completed ->
                            onUpdateSet(pageIndex, setIdx, weight, reps, rpe, completed)
                        },
                        onPickSetType = { setIdx -> setTypePickerTarget = pageIndex to setIdx },
                        onAddSubSet = { setIdx -> onAddSubSet(pageIndex, setIdx) },
                        onUpdateSubSet = { setIdx, subIdx, weight, reps, exName ->
                            onUpdateSubSet(pageIndex, setIdx, subIdx, weight, reps, exName)
                        },
                        onRemoveSubSet = { setIdx, subIdx -> onRemoveSubSet(pageIndex, setIdx, subIdx) },
                        onPickRpe = { setIdx -> rpePickerTarget = pageIndex to setIdx },
                        onAddSet = { onAddSet(pageIndex) },
                        onRemoveSet = { setIdx -> onRemoveSet(pageIndex, setIdx) },
                        onJumpNext = {
                            scope.launch {
                                pagerState.animateScrollToPage((pageIndex + 1).coerceAtMost(totalPages - 1))
                            }
                        }
                    )
                } else {
                    SessionWrapUpSnapPage(
                        draft = draft,
                        elapsedSeconds = elapsedSeconds,
                        onAddExerciseClick = { showAddExerciseDialog = true },
                        onUpdateFatigue = onUpdateFatigue,
                        onFinish = onFinish,
                        onOpenOverview = { showOverviewSheet = true }
                    )
                }
            }
        }

        // Top Floating Live Timer Button (always visible; opens Live Session HUD on press)
        FloatingLiveTimerButton(
            elapsedSeconds = elapsedSeconds,
            completedSets = draft.completedSetsCount,
            totalSets = draft.totalSetsCount,
            onClick = { showLiveSessionSheet = true },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        )

        // Right-Side Vertical Pagination Dots Rail (press to view full workout & reorder)
        VerticalPaginationDotsRail(
            exercises = draft.exercises,
            currentPage = pagerState.currentPage,
            onClick = {
                if (activeReorderIds.size != draft.exercises.size) {
                    activeReorderIds.clear()
                    repeat(draft.exercises.size) { activeReorderIds.add(UUID.randomUUID().toString()) }
                }
                isDragReorderingInSheet = false
                showOverviewSheet = true
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
        )
    }

    // Live Session HUD Bottom Sheet (always accessible via top floating live timer)
    if (showLiveSessionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLiveSessionSheet = false },
            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            LiveSessionHudSheetContent(
                draft = draft,
                elapsedSeconds = elapsedSeconds,
                restoredSessionBanner = restoredSessionBanner,
                onUpdateFatigue = onUpdateFatigue,
                onAddExercise = {
                    showLiveSessionSheet = false
                    showAddExerciseDialog = true
                },
                onFinish = {
                    showLiveSessionSheet = false
                    onFinish()
                },
                onDiscard = {
                    showLiveSessionSheet = false
                    showDiscardConfirm = true
                }
            )
        }
    }

    // Whole Workout Overview & Reorder Bottom Sheet (opened via vertical pagination dots)
    if (showOverviewSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showOverviewSheet = false
                isDragReorderingInSheet = false
            },
            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            WorkoutOverviewAndReorderSheetContent(
                draft = draft,
                currentPage = pagerState.currentPage,
                activeReorderIds = activeReorderIds,
                isDragReordering = isDragReorderingInSheet,
                onToggleDragReorder = { isDragReorderingInSheet = !isDragReorderingInSheet },
                onSelectExercise = { idx ->
                    showOverviewSheet = false
                    isDragReorderingInSheet = false
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
                onMoveExercise = { from, to -> performMoveExercise(from, to) },
                onAddExercise = {
                    showOverviewSheet = false
                    isDragReorderingInSheet = false
                    showAddExerciseDialog = true
                },
                onJumpToFinish = {
                    showOverviewSheet = false
                    isDragReorderingInSheet = false
                    scope.launch { pagerState.animateScrollToPage(draft.exercises.size) }
                }
            )
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Discard Active Workout?", "¿Descartar entreno activo?", "Descartar entrenament actiu?")) },
            text = {
                Text(
                    tr(
                        "Your workout progress is auto-saved if you leave the app. Discarding will permanently clear this in-progress session.",
                        "Tu progreso se guarda automáticamente si sales de la app. Descartarlo borrará permanentemente esta sesión en curso.",
                        "El teu progrés es desa automàticament si surts de l'app. Descartar-lo esborrarà permanentment aquesta sessió en curs."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        onCancel()
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_discard_workout_button")
                ) {
                    Text(tr("Discard Session", "Descartar sesión", "Descartar sessió"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(tr("Keep Logging", "Seguir entrenando", "Continuar entrenant"))
                }
            }
        )
    }

    val targetPair = rpePickerTarget
    if (targetPair != null) {
        val exIdx = targetPair.first
        val setIdx = targetPair.second
        val targetSet = draft.exercises.getOrNull(exIdx)?.sets?.getOrNull(setIdx)
        if (targetSet != null) {
            RpePickerDialog(
                title = tr("Log Set ${setIdx + 1} RPE", "RPE de la serie ${setIdx + 1}", "RPE de la sèrie ${setIdx + 1}"),
                subtitle = "${draft.exercises[exIdx].exerciseName} • ${tr("Est. RPE", "RPE est.", "RPE est.")} ${formatRpe(targetSet.targetRpe)}",
                selectedRpe = targetSet.actualRpe,
                allowClear = true,
                onSelect = { chosen ->
                    onUpdateSet(
                        exIdx,
                        setIdx,
                        targetSet.weightKg,
                        targetSet.reps,
                        chosen,
                        chosen != null
                    )
                    rpePickerTarget = null
                },
                onDismiss = { rpePickerTarget = null }
            )
        }
    }

    val typeTargetPair = setTypePickerTarget
    if (typeTargetPair != null) {
        val exIdx = typeTargetPair.first
        val setIdx = typeTargetPair.second
        val targetSet = draft.exercises.getOrNull(exIdx)?.sets?.getOrNull(setIdx)
        if (targetSet != null) {
            SetTypePickerDialog(
                title = tr(
                    "Set ${setIdx + 1} Type",
                    "Tipo de serie ${setIdx + 1}",
                    "Tipus de sèrie ${setIdx + 1}"
                ),
                selectedType = targetSet.resolvedSetType(),
                onSelect = { chosenType ->
                    onUpdateSetType(exIdx, setIdx, chosenType)
                    setTypePickerTarget = null
                },
                onDismiss = { setTypePickerTarget = null }
            )
        }
    }

    if (showAddExerciseDialog) {
        AddActiveExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { name, weight, reps, rpes, setType ->
                pendingScrollToExerciseIndex = draft.exercises.size
                onAddExercise(name, weight, reps, rpes, setType)
                showAddExerciseDialog = false
            }
        )
    }

    val renameIdx = renamingExerciseIndex
    if (renameIdx != null && renameIdx in draft.exercises.indices) {
        RenameExerciseDialog(
            currentName = draft.exercises[renameIdx].exerciseName,
            onDismiss = { renamingExerciseIndex = null },
            onConfirm = { newName ->
                onRenameExercise(renameIdx, newName)
                renamingExerciseIndex = null
            }
        )
    }
}

@Composable
private fun FloatingLiveTimerButton(
    elapsedSeconds: Long,
    completedSets: Int,
    totalSets: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val pulseTransition = rememberInfiniteTransition(label = "live_dot_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("active_live_timer_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(telemetry.complianceGood.copy(alpha = dotAlpha))
            )
            Text(
                text = tr("LIVE", "EN VIVO", "EN DIRECTE"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = formatLiveStopwatch(elapsedSeconds),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Text(
                text = "$completedSets/$totalSets",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = tr(
                    "Open live session overview",
                    "Abrir panel de sesión en directo",
                    "Obrir panell de sessió en directe"
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun VerticalPaginationDotsRail(
    exercises: List<PerformedExercise>,
    currentPage: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val maxDots = exercises.size.coerceAtMost(14)

    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("active_pagination_dots_button"),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = tr(
                        "View full workout and reorder exercises",
                        "Ver todo el entreno y reordenar ejercicios",
                        "Veure tot l'entrenament i reordenar exercicis"
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )

                for (idx in 0 until maxDots) {
                    val ex = exercises[idx]
                    val isSelected = currentPage == idx
                    val allDone = ex.sets.isNotEmpty() && ex.sets.all { it.completed }
                    val anyDone = ex.sets.any { it.completed }
                    val dotHeight by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 5.dp,
                        label = "dot_height_$idx"
                    )
                    val dotColor = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        allDone -> telemetry.complianceGood
                        anyDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(dotHeight)
                            .clip(RoundedCornerShape(1.dp))
                            .background(dotColor)
                    )
                }

                if (exercises.size > maxDots) {
                    Text(
                        text = "+${exercises.size - maxDots}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Final wrap-up / finish page tick
                val isFinishPage = currentPage == exercises.size
                val finishHeight by animateDpAsState(
                    targetValue = if (isFinishPage) 16.dp else 6.dp,
                    label = "dot_finish_height"
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(finishHeight)
                        .clip(RoundedCornerShape(1.dp))
                        .background(
                            if (isFinishPage) {
                                telemetry.complianceGood
                            } else {
                                telemetry.complianceGood.copy(alpha = 0.38f)
                            }
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseSnapPage(
    exIndex: Int,
    totalExercises: Int,
    exercise: PerformedExercise,
    draft: ActiveWorkoutDraft,
    nextExerciseName: String?,
    onRenameClick: () -> Unit,
    onRemoveExercise: () -> Unit,
    onUpdateSet: (Int, Double, Int, Double?, Boolean) -> Unit,
    onPickSetType: (Int) -> Unit,
    onAddSubSet: (Int) -> Unit,
    onUpdateSubSet: (Int, Int, Double, Int, String) -> Unit,
    onRemoveSubSet: (Int, Int) -> Unit,
    onPickRpe: (Int) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onJumpNext: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val completedInEx = exercise.sets.count { it.completed }
    val allDoneInEx = exercise.sets.isNotEmpty() && completedInEx == exercise.sets.size

    val calibrated1Rm = exercise.sets.mapNotNull { s ->
        if (s.actualRpe != null && s.weightKg > 0 && s.reps > 0) {
            MetabolicEngine.estimate1RmFromSet(s.weightKg, s.reps, s.actualRpe)
        } else null
    }.takeIf { it.isNotEmpty() }?.average()
        ?: draft.reference1RmByExercise[exercise.exerciseName.lowercase()]

    val prevExerciseSets = draft.previousWorkout?.setsForExercise(exercise.exerciseName).orEmpty()

    val setsScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 74.dp, bottom = 14.dp)
    ) {
        // Prominent Session Exercise Number + Progress Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", exIndex + 1),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = lang.pick(
                        en = "EXERCISE ${exIndex + 1} OF $totalExercises",
                        es = "EJERCICIO ${exIndex + 1} DE $totalExercises",
                        ca = "EXERCICI ${exIndex + 1} DE $totalExercises"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("active_exercise_number_$exIndex")
                )
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (allDoneInEx) telemetry.complianceGood
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (allDoneInEx) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = telemetry.complianceGood,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = lang.pick(
                            en = "$completedInEx/${exercise.sets.size} sets",
                            es = "$completedInEx/${exercise.sets.size} series",
                            ca = "$completedInEx/${exercise.sets.size} sèries"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allDoneInEx) telemetry.complianceGood else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Big Exercise Name + Rename / Delete Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onRenameClick)
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("active_exercise_title_$exIndex")
                )
                val subParts = buildList {
                    if (calibrated1Rm != null && calibrated1Rm > 0.0) {
                        add("e1RM ${String.format(Locale.US, "%.1f", calibrated1Rm)} kg")
                    }
                    if (prevExerciseSets.isNotEmpty()) {
                        add(
                            lang.pick(
                                "Prev ${draft.templateName}: ${prevExerciseSets.size} sets",
                                "Ant. ${draft.templateName}: ${prevExerciseSets.size} series",
                                "Ant. ${draft.templateName}: ${prevExerciseSets.size} sèries"
                            )
                        )
                    }
                }
                if (subParts.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onRenameClick,
                    modifier = Modifier.testTag("active_rename_exercise_$exIndex")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = tr("Rename exercise", "Renombrar ejercicio", "Canviar nom de l'exercici"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRemoveExercise,
                    modifier = Modifier.testTag("active_remove_exercise_$exIndex")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = tr("Remove exercise", "Quitar ejercicio", "Treure exercici"),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Sets Card (single exercise only for clutter-free focus; full width side-to-side)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(setsScrollState, enabled = setsScrollState.maxValue > 0),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TelemetryCard {
                exercise.sets.forEachIndexed { setIndex, set ->
                    if (setIndex > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    var weightStr by remember(exIndex, exercise.exerciseName, exercise.sets.size, setIndex, set.weightKg) {
                        mutableStateOf(
                            if (set.weightKg % 1.0 == 0.0) set.weightKg.toInt().toString()
                            else String.format(Locale.US, "%.1f", set.weightKg)
                        )
                    }
                    var repsStr by remember(exIndex, exercise.exerciseName, exercise.sets.size, setIndex, set.reps) {
                        mutableStateOf(set.reps.toString())
                    }

                    val estRpe = set.targetRpe
                    val estColor = rpeToneColor(estRpe)
                    val isSetDone = set.actualRpe != null || set.completed

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSetDone) telemetry.complianceGood
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isSetDone) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = tr("Set completed", "Serie completada", "Sèrie completada"),
                                            tint = telemetry.complianceGood,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = "S${setIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSetDone) {
                                            telemetry.complianceGood
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = weightStr,
                                onValueChange = { raw ->
                                    weightStr = raw
                                    val w = raw.replace(",", ".").toDoubleOrNull() ?: set.weightKg
                                    onUpdateSet(setIndex, w, set.reps, set.actualRpe, isSetDone)
                                },
                                label = { Text("kg") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = repsStr,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }
                                    repsStr = digits
                                    val r = digits.toIntOrNull() ?: set.reps
                                    onUpdateSet(setIndex, set.weightKg, r, set.actualRpe, isSetDone)
                                },
                                label = { Text("Reps") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )

                            val actualRpe = set.actualRpe
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (actualRpe != null) 1.5.dp else 1.dp,
                                    color = if (actualRpe != null) {
                                        rpeToneColor(actualRpe)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .widthIn(min = 68.dp)
                                    .clickable { onPickRpe(setIndex) }
                                    .testTag("set_rpe_picker_${exIndex}_${setIndex}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "RPE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (actualRpe != null) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = rpeToneColor(actualRpe),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = actualRpe?.let { formatRpe(it) } ?: tr("Log", "Anotar", "Posar"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (actualRpe != null) rpeToneColor(actualRpe) else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        val prevSet = prevExerciseSets.getOrNull(setIndex)
                        val resolvedSetType = set.resolvedSetType()
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SetTypeBadgeChip(
                                setType = resolvedSetType,
                                subEntryCount = set.subSets.size,
                                onClick = { onPickSetType(setIndex) },
                                testTag = "active_set_type_${exIndex}_${setIndex}"
                            )
                            if (prevSet != null) {
                                val rpeSuffix = prevSet.actualRpe?.let { " @${formatRpe(it)}" } ?: ""
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clickable {
                                            onUpdateSet(
                                                setIndex,
                                                prevSet.weightKg,
                                                prevSet.reps,
                                                set.actualRpe,
                                                set.completed
                                            )
                                        }
                                        .testTag("set_prev_record_${exIndex}_${setIndex}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = tr(
                                                "Copy previous set weight and reps",
                                                "Copiar peso y reps de la serie anterior",
                                                "Copiar pes i reps de la sèrie anterior"
                                            ),
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${tr("Prev", "Ant.", "Ant.")}: ${formatWeightKg(prevSet.weightKg)}kg × ${prevSet.reps}$rpeSuffix",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                val weightDiff = set.weightKg - prevSet.weightKg
                                val repsDiff = set.reps - prevSet.reps
                                val isImproved = (weightDiff > 0.01 && repsDiff >= 0) ||
                                    (abs(weightDiff) <= 0.01 && repsDiff > 0)
                                val isMatched = abs(weightDiff) <= 0.01 && repsDiff == 0
                                val progressionLabel = when {
                                    weightDiff > 0.01 && repsDiff != 0 -> {
                                        val rSign = if (repsDiff > 0) "+" else ""
                                        "+${formatWeightKg(weightDiff)}kg · $rSign$repsDiff rep"
                                    }
                                    weightDiff > 0.01 -> "+${formatWeightKg(weightDiff)}kg"
                                    weightDiff < -0.01 && repsDiff != 0 -> {
                                        val rSign = if (repsDiff > 0) "+" else ""
                                        "${formatWeightKg(weightDiff)}kg · $rSign$repsDiff rep"
                                    }
                                    weightDiff < -0.01 -> "${formatWeightKg(weightDiff)}kg"
                                    repsDiff > 0 -> "+$repsDiff rep${if (repsDiff == 1) "" else "s"}"
                                    repsDiff < 0 -> "$repsDiff rep${if (repsDiff == -1) "" else "s"}"
                                    else -> lang.pick("Matched", "Igualado", "Igualat")
                                }
                                val progressionColor = when {
                                    isImproved -> telemetry.complianceGood
                                    isMatched -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> telemetry.carbs
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, progressionColor)
                                ) {
                                    Text(
                                        text = progressionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = progressionColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (draft.previousWorkout != null) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "${tr("Prev", "Ant.", "Ant.")}: —",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, estColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = estColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${tr("Est. RPE", "RPE est.", "RPE est.")} ${formatRpe(estRpe)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = estColor
                                    )
                                }
                            }

                            if (set.actualRpe != null) {
                                val delta = set.actualRpe - estRpe
                                val deltaLabel = when {
                                    delta > 0.0 -> lang.pick("+${formatRpe(delta)} harder", "+${formatRpe(delta)} más duro", "+${formatRpe(delta)} més dur")
                                    delta < 0.0 -> lang.pick("${formatRpe(delta)} easier", "${formatRpe(delta)} más suave", "${formatRpe(delta)} més suau")
                                    else -> lang.pick("On estimate", "Según estimado", "Segons estimació")
                                }
                                Text(
                                    text = deltaLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            if (exercise.sets.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .clickable { onRemoveSet(setIndex) }
                                        .testTag("active_remove_set_${exIndex}_${setIndex}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = tr(
                                                "Remove set ${setIndex + 1}",
                                                "Quitar serie ${setIndex + 1}",
                                                "Treure sèrie ${setIndex + 1}"
                                            ),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = tr("Remove set", "Quitar serie", "Treure sèrie"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        if (resolvedSetType != WorkoutSetType.NORMAL) {
                            CompoundSubSetsEditor(
                                keyPrefix = "active_${exIndex}_${setIndex}",
                                setType = resolvedSetType,
                                parentWeightKg = set.weightKg,
                                parentReps = set.reps,
                                subSets = set.subSets,
                                onUpdateSubSet = { subIdx, subW, subR, subName ->
                                    onUpdateSubSet(setIndex, subIdx, subW, subR, subName)
                                },
                                onAddSubSet = { onAddSubSet(setIndex) },
                                onRemoveSubSet = { subIdx -> onRemoveSubSet(setIndex, subIdx) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onAddSet,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("active_add_set_$exIndex")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Add Set", "Añadir serie", "Afegir sèrie"))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Subtle Bottom Snap Prompt (tappable or swipeable)
        Surface(
            onClick = onJumpNext,
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("active_next_exercise_hint_$exIndex")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (nextExerciseName != null) {
                        lang.pick(
                            en = "Next #${exIndex + 2}: $nextExerciseName",
                            es = "Siguiente #${exIndex + 2}: $nextExerciseName",
                            ca = "Següent #${exIndex + 2}: $nextExerciseName"
                        )
                    } else {
                        tr(
                            "Swipe up to Finish Session",
                            "Desliza arriba para finalizar",
                            "Llisca amunt per finalitzar"
                        )
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (nextExerciseName != null) Icons.Default.KeyboardArrowDown else Icons.Default.Flag,
                    contentDescription = null,
                    tint = if (nextExerciseName != null) MaterialTheme.colorScheme.primary else telemetry.complianceGood,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SessionWrapUpSnapPage(
    draft: ActiveWorkoutDraft,
    elapsedSeconds: Long,
    onAddExerciseClick: () -> Unit,
    onUpdateFatigue: (Int) -> Unit,
    onFinish: () -> Unit,
    onOpenOverview: () -> Unit
) {
    val telemetry = LocalTelemetryColors.current
    val wrapUpScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 74.dp, bottom = 20.dp)
            .verticalScroll(wrapUpScrollState, enabled = wrapUpScrollState.maxValue > 0),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (draft.exercises.isEmpty()) {
            TelemetryCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = draft.templateName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "Add your first exercise to start logging sets, reps, and RPE one focused screen at a time.",
                            "Añade tu primer ejercicio para registrar series, repeticiones y RPE pantalla por pantalla.",
                            "Afegeix el teu primer exercici per registrar sèries, repeticions i RPE pantalla per pantalla."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onAddExerciseClick,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("active_add_first_exercise_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Add First Exercise", "Añadir primer ejercicio", "Afegir primer exercici"))
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, telemetry.complianceGood)
                ) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        tint = telemetry.complianceGood,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                Text(
                    text = tr("SESSION WRAP-UP", "CIERRE DE SESIÓN", "TANCAMENT DE SESSIÓ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = telemetry.complianceGood
                )
            }

            Text(
                text = draft.templateName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            TelemetryCard(accentColor = telemetry.complianceGood) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiveStatColumn(
                        label = tr("Duration", "Duración", "Durada"),
                        value = formatLiveStopwatch(elapsedSeconds)
                    )
                    LiveStatColumn(
                        label = tr("Tonnage", "Tonelaje", "Tonatge"),
                        value = String.format(Locale.US, "%,.0f kg", draft.liveVolumeKg),
                        alignment = Alignment.CenterHorizontally
                    )
                    LiveStatColumn(
                        label = tr("Sets", "Series", "Sèries"),
                        value = "${draft.completedSetsCount}/${draft.totalSetsCount}",
                        alignment = Alignment.End
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAddExerciseClick,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("active_wrapup_add_exercise_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Add Exercise", "Añadir", "Afegir"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenOverview,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("active_wrapup_overview_button")
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("All Exercises", "Ver todos", "Veure tots"), maxLines = 1)
                }
            }

            TelemetryCard {
                Text(
                    text = tr("SESSION FATIGUE RATING (1–5)", "FATIGA DE LA SESIÓN (1–5)", "FATIGA DE LA SESSIÓ (1–5)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { level ->
                        FilterChip(
                            selected = draft.fatigueRating == level,
                            onClick = { onUpdateFatigue(level) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text("$level") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onFinish,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("finish_workout_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Finish & Log Workout", "Finalizar y guardar entreno", "Finalitzar i desar entrenament"))
                }
            }
        }
    }
}

@Composable
private fun LiveSessionHudSheetContent(
    draft: ActiveWorkoutDraft,
    elapsedSeconds: Long,
    restoredSessionBanner: Boolean,
    onUpdateFatigue: (Int) -> Unit,
    onAddExercise: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit
) {
    val lang = LocalAppLanguage.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("LIVE SESSION", "SESIÓN EN DIRECTO", "SESSIÓ EN DIRECTE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatLiveStopwatch(elapsedSeconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = draft.templateName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val prevRef = draft.previousWorkout
                    Text(
                        text = if (prevRef != null) {
                            val prevDate = localizedShortDate(prevRef.dateIso, lang)
                            tr(
                                "Comparing vs. previous ${prevRef.workoutName} ($prevDate)",
                                "Comparando con ${prevRef.workoutName} anterior ($prevDate)",
                                "Comparant amb ${prevRef.workoutName} anterior ($prevDate)"
                            )
                        } else {
                            tr(
                                "First logged ${draft.templateName} session",
                                "Primera sesión registrada de ${draft.templateName}",
                                "Primera sessió registrada de ${draft.templateName}"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (restoredSessionBanner) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                "Resumed automatically where you left off",
                                "Reanudada automáticamente donde lo dejaste",
                                "Represa automàticament on ho vas deixar"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = tr("LIVE TONNAGE", "TONELAJE ACTUAL", "TONATGE ACTUAL"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f kg", draft.liveVolumeKg),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("AVG RPE", "RPE MEDIO", "RPE MITJÀ"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = draft.averageLoggedRpe?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = tr("SETS DONE", "SERIES HECHAS", "SÈRIES FETES"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${draft.completedSetsCount} / ${draft.totalSetsCount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Fatigue quick selector
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr("SESSION FATIGUE RATING (1–5)", "FATIGA DE LA SESIÓN (1–5)", "FATIGA DE LA SESSIÓ (1–5)"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..5).forEach { level ->
                    FilterChip(
                        selected = draft.fatigueRating == level,
                        onClick = { onUpdateFatigue(level) },
                        shape = RoundedCornerShape(4.dp),
                        label = { Text("$level") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onAddExercise,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("live_sheet_add_exercise_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Add Exercise to Session", "Añadir ejercicio a la sesión", "Afegir exercici a la sessió"))
        }

        Button(
            onClick = onFinish,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("live_sheet_finish_workout_button")
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Finish & Log Workout", "Finalizar y guardar entreno", "Finalitzar i desar entrenament"))
        }

        TextButton(
            onClick = onDiscard,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("discard_active_workout_button")
        ) {
            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Discard Active Session", "Descartar sesión activa", "Descartar sessió activa"))
        }
    }
}

@Composable
private fun WorkoutOverviewAndReorderSheetContent(
    draft: ActiveWorkoutDraft,
    currentPage: Int,
    activeReorderIds: List<String>,
    isDragReordering: Boolean,
    onToggleDragReorder: () -> Unit,
    onSelectExercise: (Int) -> Unit,
    onMoveExercise: (Int, Int) -> Unit,
    onAddExercise: () -> Unit,
    onJumpToFinish: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = draft.templateName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lang.pick(
                        en = "${draft.exercises.size} exercises • ${draft.completedSetsCount}/${draft.totalSetsCount} sets done",
                        es = "${draft.exercises.size} ejercicios • ${draft.completedSetsCount}/${draft.totalSetsCount} series",
                        ca = "${draft.exercises.size} exercicis • ${draft.completedSetsCount}/${draft.totalSetsCount} sèries"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (draft.exercises.size >= 2) {
                OutlinedButton(
                    onClick = onToggleDragReorder,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("active_toggle_reorder_button")
                ) {
                    Icon(
                        imageVector = if (isDragReordering) Icons.Default.Check else Icons.Default.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isDragReordering) {
                            tr("Done", "Listo", "Fet")
                        } else {
                            tr("Drag Order", "Arrastrar", "Arrossegar")
                        }
                    )
                }
            }
        }

        if (draft.exercises.isEmpty()) {
            Text(
                text = tr(
                    "No exercises in this session yet.",
                    "Todavía no hay ejercicios en esta sesión.",
                    "Encara no hi ha exercicis en aquesta sessió."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (isDragReordering) {
            Text(
                text = tr(
                    "Drag handles or tap arrows to rearrange exercise sequence.",
                    "Arrastra las asas o toca las flechas para cambiar el orden.",
                    "Arrossega les nanses o toca les fletxes per canviar l'ordre."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val reorderItems = draft.exercises.mapIndexed { idx, ex ->
                val doneCount = ex.sets.count { it.completed }
                ReorderableExerciseItem(
                    id = activeReorderIds.getOrElse(idx) { "active_ex_$idx" },
                    title = ex.exerciseName,
                    subtitle = lang.pick(
                        "$doneCount / ${ex.sets.size} sets done",
                        "$doneCount / ${ex.sets.size} series hechas",
                        "$doneCount / ${ex.sets.size} sèries fetes"
                    )
                )
            }
            CollapsedExerciseReorderList(
                items = reorderItems,
                onMove = onMoveExercise,
                testTagPrefix = "active_reorder"
            )
        } else {
            Text(
                text = tr(
                    "Tap any exercise to jump straight to it, or use arrows to change order.",
                    "Toca un ejercicio para ir directo a él, o usa las flechas para cambiar el orden.",
                    "Toca un exercici per anar-hi directe, o usa les fletxes per canviar l'ordre."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                draft.exercises.forEachIndexed { idx, ex ->
                    val isCurrent = idx == currentPage
                    val doneCount = ex.sets.count { it.completed }
                    val allDone = ex.sets.isNotEmpty() && doneCount == ex.sets.size

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectExercise(idx) }
                            .testTag("overview_exercise_row_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isCurrent -> MaterialTheme.colorScheme.primary
                                            allDone -> telemetry.complianceGood
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.onPrimary
                                        allDone -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrent) {
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = tr("NOW", "ACTUAL", "ARA"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = lang.pick(
                                        "$doneCount / ${ex.sets.size} sets done",
                                        "$doneCount / ${ex.sets.size} series hechas",
                                        "$doneCount / ${ex.sets.size} sèries fetes"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (allDone) telemetry.complianceGood else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (draft.exercises.size >= 2) {
                                IconButton(
                                    onClick = { onMoveExercise(idx, idx - 1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("overview_move_up_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = tr("Move up", "Subir", "Pujar")
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveExercise(idx, idx + 1) },
                                    enabled = idx < draft.exercises.lastIndex,
                                    modifier = Modifier.testTag("overview_move_down_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = tr("Move down", "Bajar", "Baixar")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onAddExercise,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("overview_add_exercise_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Add Exercise", "Añadir ejercicio", "Afegir exercici"), maxLines = 1)
            }
            Button(
                onClick = onJumpToFinish,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("overview_jump_finish_button")
            ) {
                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr("Finish Page", "Finalizar", "Finalitzar"), maxLines = 1)
            }
        }
    }
}

@Composable
private fun LiveStatColumn(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddActiveExerciseDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int, List<Double>, WorkoutSetType) -> Unit
) {
    val lang = LocalAppLanguage.current
    var exName by remember { mutableStateOf("") }
    var exSetsText by remember { mutableStateOf("3") }
    var exWeight by remember { mutableStateOf("60") }
    var exReps by remember { mutableStateOf("8") }
    val exSetRpes = remember { mutableStateListOf(8.0, 8.0, 8.0) }
    var exDefaultSetType by remember { mutableStateOf(WorkoutSetType.NORMAL) }
    var pickingActiveNewSetIdx by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("Add Exercise", "Añadir ejercicio", "Afegir exercici")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = exName,
                    onValueChange = { exName = it },
                    label = { Text(tr("Exercise Name", "Nombre del ejercicio", "Nom de l'exercici")) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = exSetsText,
                        onValueChange = { raw ->
                            val d = raw.filter { ch -> ch.isDigit() }
                            exSetsText = d
                            val targetCount = d.toIntOrNull()?.coerceIn(1, 20) ?: return@OutlinedTextField
                            while (exSetRpes.size < targetCount) {
                                exSetRpes.add(exSetRpes.lastOrNull() ?: 8.0)
                            }
                            while (exSetRpes.size > targetCount) {
                                exSetRpes.removeAt(exSetRpes.lastIndex)
                            }
                        },
                        label = { Text(tr("Sets", "Series", "Sèries")) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = exWeight,
                        onValueChange = { exWeight = it },
                        label = { Text("kg") },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = exReps,
                        onValueChange = { exReps = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Reps") },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Text(
                    text = tr(
                        "Set Type (Normal, Dropset, Rest-Pause, Superset)",
                        "Tipo de serie (Normal, Dropset, Rest-Pause, Superserie)",
                        "Tipus de sèrie (Normal, Dropset, Rest-Pause, Supersèrie)"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WorkoutSetType.entries.forEach { option ->
                        FilterChip(
                            selected = exDefaultSetType == option,
                            onClick = { exDefaultSetType = option },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(option.localizedShortLabel(lang)) },
                            modifier = Modifier.testTag("active_new_set_type_${option.name.lowercase(Locale.US)}")
                        )
                    }
                }
                Text(
                    text = tr(
                        "Est. RPE per Set (tap each set to customize)",
                        "RPE est. por serie (toca cada serie para ajustar)",
                        "RPE est. per sèrie (toca cada sèrie per ajustar)"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    exSetRpes.forEachIndexed { idx, rpeVal ->
                        val tone = rpeToneColor(rpeVal)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, tone),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clickable { pickingActiveNewSetIdx = idx }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "S${idx + 1} · RPE ${formatRpe(rpeVal)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tone
                                )
                                if (exSetRpes.size > 1) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Remove set ${idx + 1}", "Quitar serie ${idx + 1}", "Treure sèrie ${idx + 1}"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                exSetRpes.removeAt(idx)
                                                exSetsText = exSetRpes.size.toString()
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (exName.isNotBlank()) {
                        onAdd(
                            exName.trim(),
                            exWeight.replace(",", ".").toDoubleOrNull() ?: 60.0,
                            exReps.toIntOrNull() ?: 8,
                            exSetRpes.toList(),
                            exDefaultSetType
                        )
                    }
                },
                shape = RoundedCornerShape(6.dp)
            ) { Text(tr("Add", "Añadir", "Afegir")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar", "Cancel·lar")) }
        }
    )

    val pickIdx = pickingActiveNewSetIdx
    if (pickIdx != null && pickIdx in exSetRpes.indices) {
        RpePickerDialog(
            title = tr("Set ${pickIdx + 1} Est. RPE", "RPE est. serie ${pickIdx + 1}", "RPE est. sèrie ${pickIdx + 1}"),
            subtitle = exName.ifBlank { tr("New Exercise", "Nuevo ejercicio", "Nou exercici") },
            selectedRpe = exSetRpes[pickIdx],
            allowClear = false,
            onSelect = { chosen ->
                if (chosen != null) exSetRpes[pickIdx] = chosen
                pickingActiveNewSetIdx = null
            },
            onDismiss = { pickingActiveNewSetIdx = null }
        )
    }
}
