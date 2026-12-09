package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MetabolicEngine
import com.example.model.VolumeComparisonMode
import com.example.ui.components.BodyWeightLineChart
import com.example.ui.components.CalorieConsistencyPoint
import com.example.ui.components.CalorieMacroConsistencyChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.components.VolumeChartPoint
import com.example.ui.components.WeightChartPoint
import com.example.ui.components.WorkoutVolumeBarChart
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.viewmodel.IronMetricUiState
import com.example.viewmodel.ProgressTimeframe
import java.util.Locale
import kotlin.math.abs

@Composable
fun ProgressScreen(
    state: IronMetricUiState.Ready,
    onNavigateToWorkouts: () -> Unit,
    onNavigateToDiet: () -> Unit,
    onNavigateBack: (() -> Unit)? = null
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }
    val lang = LocalAppLanguage.current
    var timeframe by remember { mutableStateOf(ProgressTimeframe.ALL) }
    var milestoneQuery by remember { mutableStateOf("") }
    var showAllMilestones by remember { mutableStateOf(false) }

    // Volume progression comparison mode + active workout / exercise selectors
    var volumeMode by rememberSaveable { mutableStateOf(VolumeComparisonMode.SAME_WORKOUT) }
    val workoutNames = remember(state.workoutSessions) {
        MetabolicEngine.distinctLoggedWorkoutNames(state.workoutSessions)
    }
    val exerciseNames = remember(state.workoutSessions) {
        MetabolicEngine.distinctLoggedExerciseNames(state.workoutSessions)
    }
    var selectedWorkoutName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedExerciseName by rememberSaveable { mutableStateOf<String?>(null) }

    val effectiveWorkoutName = selectedWorkoutName
        ?.takeIf { sel -> workoutNames.any { it.equals(sel, ignoreCase = true) } }
        ?: workoutNames.firstOrNull()
    val effectiveExerciseName = selectedExerciseName
        ?.takeIf { sel -> exerciseNames.any { it.equals(sel, ignoreCase = true) } }
        ?: exerciseNames.firstOrNull()

    // Weight points filtered by timeframe
    val allWeightPoints = remember(state.dailyLogs, lang) {
        state.dailyLogs
            .filter { it.weightKg != null }
            .sortedBy { it.dateIso }
            .map { log ->
                WeightChartPoint(
                    dateIso = log.dateIso,
                    label = localizedShortDate(log.dateIso, lang),
                    weightKg = log.weightKg!!
                )
            }
    }
    val weightPoints = remember(allWeightPoints, timeframe) {
        val limit = timeframe.days
        if (limit == null || allWeightPoints.size <= limit) allWeightPoints
        else allWeightPoints.takeLast(limit)
    }
    val weightAvg = remember(weightPoints) {
        weightPoints.takeIf { it.isNotEmpty() }?.map { it.weightKg }?.average()
    }
    val weightDelta = remember(weightPoints) {
        if (weightPoints.size >= 2) weightPoints.last().weightKg - weightPoints.first().weightKg else 0.0
    }

    // Meaningful Workout Volume Progression series (Same Workout / Exercise / Weekly Total)
    val volumeSeries = remember(
        state.workoutSessions,
        volumeMode,
        effectiveWorkoutName,
        effectiveExerciseName,
        timeframe
    ) {
        val raw = when (volumeMode) {
            VolumeComparisonMode.SAME_WORKOUT -> {
                if (effectiveWorkoutName != null) {
                    MetabolicEngine.buildSameWorkoutVolumeSeries(state.workoutSessions, effectiveWorkoutName)
                } else emptyList()
            }
            VolumeComparisonMode.EXERCISE -> {
                if (effectiveExerciseName != null) {
                    MetabolicEngine.buildExerciseVolumeSeries(state.workoutSessions, effectiveExerciseName)
                } else emptyList()
            }
            VolumeComparisonMode.WEEKLY_TOTAL -> {
                MetabolicEngine.buildWeeklyVolumeSeries(state.workoutSessions)
            }
        }
        when (volumeMode) {
            VolumeComparisonMode.WEEKLY_TOTAL -> when (timeframe) {
                ProgressTimeframe.SEVEN_DAYS -> raw.takeLast(4)
                ProgressTimeframe.FOUR_WEEKS -> raw.takeLast(8)
                ProgressTimeframe.ALL -> raw
            }
            VolumeComparisonMode.SAME_WORKOUT, VolumeComparisonMode.EXERCISE -> when (timeframe) {
                ProgressTimeframe.SEVEN_DAYS -> raw.takeLast(6)
                ProgressTimeframe.FOUR_WEEKS -> raw.takeLast(12)
                ProgressTimeframe.ALL -> raw
            }
        }
    }

    val volumePoints = remember(volumeSeries, volumeMode, lang) {
        volumeSeries.map { pt ->
            val shortStart = localizedShortDate(pt.dateIso, lang)
            when (volumeMode) {
                VolumeComparisonMode.SAME_WORKOUT -> VolumeChartPoint(
                    dateIso = pt.dateIso,
                    label = shortStart,
                    sessionName = pt.title,
                    volumeKg = pt.volumeKg,
                    sets = pt.sets,
                    detailSubtitle = lang.pick(
                        en = "$shortStart • ${pt.sets} sets completed",
                        es = "$shortStart • ${pt.sets} series completadas",
                        ca = "$shortStart • ${pt.sets} sèries completades"
                    ),
                    deltaKg = pt.deltaKg,
                    deltaPct = pt.deltaPct
                )

                VolumeComparisonMode.EXERCISE -> {
                    val bestSetText = if (pt.bestSetWeightKg != null && pt.bestSetReps != null) {
                        val wStr = if (pt.bestSetWeightKg % 1.0 == 0.0) {
                            "${pt.bestSetWeightKg.toInt()}"
                        } else {
                            String.format(Locale.US, "%.1f", pt.bestSetWeightKg)
                        }
                        lang.pick(
                            en = " · Best ${wStr}kg×${pt.bestSetReps}",
                            es = " · Mejor ${wStr}kg×${pt.bestSetReps}",
                            ca = " · Millor ${wStr}kg×${pt.bestSetReps}"
                        )
                    } else ""
                    VolumeChartPoint(
                        dateIso = pt.dateIso,
                        label = shortStart,
                        sessionName = pt.title,
                        volumeKg = pt.volumeKg,
                        sets = pt.sets,
                        detailSubtitle = lang.pick(
                            en = "$shortStart • ${pt.sets} sets$bestSetText",
                            es = "$shortStart • ${pt.sets} series$bestSetText",
                            ca = "$shortStart • ${pt.sets} sèries$bestSetText"
                        ),
                        deltaKg = pt.deltaKg,
                        deltaPct = pt.deltaPct
                    )
                }

                VolumeComparisonMode.WEEKLY_TOTAL -> {
                    val weekNum = pt.weekNumber ?: 1
                    val shortEnd = localizedShortDate(pt.endDateIso, lang)
                    val weekPrefix = lang.pick("W", "S", "S")
                    VolumeChartPoint(
                        dateIso = pt.dateIso,
                        label = "$weekPrefix$weekNum",
                        sessionName = lang.pick(
                            en = "Week $weekNum ($shortStart–$shortEnd)",
                            es = "Semana $weekNum ($shortStart–$shortEnd)",
                            ca = "Setmana $weekNum ($shortStart–$shortEnd)"
                        ),
                        volumeKg = pt.volumeKg,
                        sets = pt.sets,
                        detailSubtitle = lang.pick(
                            en = "${pt.sessionCount} workout${if (pt.sessionCount == 1) "" else "s"} • ${pt.sets} sets",
                            es = "${pt.sessionCount} entreno${if (pt.sessionCount == 1) "" else "s"} • ${pt.sets} series",
                            ca = "${pt.sessionCount} entreno${if (pt.sessionCount == 1) "" else "s"} • ${pt.sets} sèries"
                        ),
                        deltaKg = pt.deltaKg,
                        deltaPct = pt.deltaPct
                    )
                }
            }
        }
    }

    val latestVolume = volumePoints.lastOrNull()?.volumeKg ?: 0.0
    val latestDeltaKg = volumePoints.lastOrNull()?.deltaKg
    val avgVolume = remember(volumePoints) {
        volumePoints.takeIf { it.isNotEmpty() }?.map { it.volumeKg }?.average() ?: 0.0
    }
    val peakVolume = remember(volumePoints) {
        volumePoints.maxOfOrNull { it.volumeKg } ?: 0.0
    }

    // Daily Calorie & Macro Consistency points (last 7 or 14 days ending at selectedDateIso)
    val caloriePoints = remember(state.dailyLogs, state.mealEntriesAll, state.selectedDateIso, timeframe, lang) {
        val logMap = state.dailyLogs.associateBy { it.dateIso }
        val dayCount = when (timeframe) {
            ProgressTimeframe.SEVEN_DAYS -> 7
            ProgressTimeframe.FOUR_WEEKS -> 14
            ProgressTimeframe.ALL -> 14
        }
        val dates = MetabolicEngine.lastNDatesEndingAt(state.selectedDateIso, dayCount)
        dates.map { dateIso ->
            val dayNut = MetabolicEngine.calculateDayNutrition(dateIso, state.mealEntriesAll, logMap[dateIso])
            val isManualOnly = dayNut.consumedCalories == 0 && (dayNut.manualOverrideKcal ?: 0) > 0
            CalorieConsistencyPoint(
                dateIso = dateIso,
                label = localizedShortDate(dateIso, lang),
                proteinKcal = (dayNut.consumedProteinG * 4.0).toFloat(),
                carbsKcal = (dayNut.consumedCarbsG * 4.0).toFloat(),
                fatKcal = (dayNut.consumedFatG * 9.0).toFloat(),
                totalKcal = dayNut.effectiveCalories,
                isManualOnly = isManualOnly
            )
        }
    }
    val loggedCalorieDays = caloriePoints.filter { it.totalKcal > 0 }
    val onTargetDays = loggedCalorieDays.count {
        val tol = (state.metabolic.targetKcal * 0.12).coerceAtLeast(250.0)
        abs(it.totalKcal - state.metabolic.targetKcal) <= tol
    }
    val avgCalories = loggedCalorieDays.takeIf { it.isNotEmpty() }?.map { it.totalKcal }?.average()?.toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack != null) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("progress_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back to Dashboard", "Volver al panel", "Tornar al tauler")
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("ANALYTICS", "ANALÍTICA", "ANALÍTICA"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Progress Analytics", "Análisis de progreso", "Anàlisi de progrés"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr(
                            "Tap any chart point or bar to inspect exact values",
                            "Toca cualquier punto o barra para ver el valor exacto",
                            "Toca qualsevol punt o barra per veure el valor exacte"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Timeframe chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressTimeframe.entries.forEach { tf ->
                    val isSelected = timeframe == tf
                    FilterChip(
                        selected = isSelected,
                        onClick = { timeframe = tf },
                        label = { Text(tf.localizedLabel(lang)) },
                        shape = RoundedCornerShape(4.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("timeframe_${tf.name.lowercase()}")
                    )
                }
            }
        }

        // 1. Body Weight Progression Graph
        item {
            TelemetryCard {
                SectionHeader(
                    title = tr("Body Weight Progression", "Evolución del peso corporal", "Evolució del pes corporal"),
                    subtitle = tr("Daily weigh-ins vs. period average", "Pesajes diarios vs. media del periodo", "Pesatges diaris vs. mitjana del període"),
                    icon = Icons.Default.MonitorWeight
                )
                Spacer(Modifier.height(12.dp))
                if (weightPoints.isEmpty()) {
                    Text(
                        text = tr(
                            "Log at least one body weight check-in to plot your progression trend.",
                            "Registra al menos un pesaje corporal para dibujar tu tendencia.",
                            "Registra almenys un pesatge corporal per dibuixar la teva tendència."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnalyticsMiniMetric(
                            label = tr("Latest", "Último", "Últim"),
                            value = String.format(Locale.US, "%.2f kg", weightPoints.last().weightKg),
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsMiniMetric(
                            label = tr("Average", "Media", "Mitjana"),
                            value = weightAvg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        val sign = if (weightDelta >= 0) "+" else ""
                        AnalyticsMiniMetric(
                            label = tr("Net Change", "Cambio neto", "Canvi net"),
                            value = String.format(Locale.US, "%s%.2f kg", sign, weightDelta),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    BodyWeightLineChart(
                        points = weightPoints,
                        averageWeightKg = weightAvg
                    )
                }
            }
        }

        // 2. Daily Calorie & Macro Consistency Graph
        item {
            TelemetryCard {
                SectionHeader(
                    title = tr("Calorie & Macro Consistency", "Constancia de calorías y macros", "Constància de calories i macros"),
                    subtitle = lang.pick(
                        en = "Stacked P/C/F intake vs. ${state.metabolic.targetKcal} kcal target",
                        es = "Ingesta P/C/G vs. objetivo de ${state.metabolic.targetKcal} kcal",
                        ca = "Ingesta P/C/G vs. objectiu de ${state.metabolic.targetKcal} kcal"
                    ),
                    icon = Icons.Default.LocalFireDepartment,
                    actionLabel = tr("Log Diet", "Ir a dieta", "Anar a dieta"),
                    onActionClick = onNavigateToDiet
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsMiniMetric(
                        label = tr("Avg Intake", "Ingesta media", "Ingesta mitjana"),
                        value = avgCalories?.let { "$it kcal" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMiniMetric(
                        label = tr("On Target", "En objetivo", "En objectiu"),
                        value = "$onTargetDays / ${loggedCalorieDays.size.coerceAtLeast(1)} d",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMiniMetric(
                        label = tr("Diet Rate", "Constancia", "Constància"),
                        value = "${state.compliance.dietConsistencyPct}%",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                CalorieMacroConsistencyChart(
                    points = caloriePoints,
                    targetKcal = state.metabolic.targetKcal
                )
            }
        }

        // 3. Workout Volume Progression Graph (Same Workout / Exercise / Weekly Total)
        item {
            if (state.workoutSessions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.FitnessCenter,
                    title = tr("Workout Volume Progression", "Progresión de volumen", "Progressió de volum"),
                    description = tr(
                        "Complete a strength session to compare tonnage across the same workout, per exercise, or week to week.",
                        "Completa una sesión de fuerza para comparar el tonelaje entre mismos entrenos, por ejercicio o semana a semana.",
                        "Completa una sessió de força per comparar el tonatge entre mateixos entrenos, per exercici o setmana a setmana."
                    ),
                    actionLabel = tr("Start a Workout", "Empezar entreno", "Començar entreno"),
                    onAction = onNavigateToWorkouts
                )
            } else {
                val volumeSubtitle = when (volumeMode) {
                    VolumeComparisonMode.SAME_WORKOUT -> lang.pick(
                        en = "Apples-to-apples tonnage for the same workout",
                        es = "Tonelaje comparable entre sesiones del mismo entreno",
                        ca = "Tonatge comparable entre sessions del mateix entreno"
                    )
                    VolumeComparisonMode.EXERCISE -> lang.pick(
                        en = "Session-by-session tonnage for a single exercise",
                        es = "Tonelaje sesión a sesión para un mismo ejercicio",
                        ca = "Tonatge sessió a sessió per a un mateix exercici"
                    )
                    VolumeComparisonMode.WEEKLY_TOTAL -> lang.pick(
                        en = "Total training tonnage week over week (Mon–Sun)",
                        es = "Tonelaje total de entrenamiento semana a semana (Lun–Dom)",
                        ca = "Tonatge total d'entrenament setmana a setmana (Dll–Dmg)"
                    )
                }

                TelemetryCard {
                    SectionHeader(
                        title = tr("Workout Volume Progression", "Progresión de volumen", "Progressió de volum"),
                        subtitle = volumeSubtitle,
                        icon = Icons.Default.FitnessCenter,
                        actionLabel = tr("Train", "Entrenar", "Entrenar"),
                        onActionClick = onNavigateToWorkouts
                    )
                    Spacer(Modifier.height(12.dp))

                    // 3-mode comparison toggle: Same Workout | Exercise | Weekly Total
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VolumeComparisonMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = volumeMode == mode,
                                onClick = { volumeMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = VolumeComparisonMode.entries.size,
                                    baseShape = RoundedCornerShape(6.dp)
                                ),
                                icon = {},
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primary,
                                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                                    activeBorderColor = MaterialTheme.colorScheme.primary,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.testTag("volume_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.localizedLabel(lang), maxLines = 1)
                            }
                        }
                    }

                    // Entity selector chips for Same Workout or Exercise mode
                    if (volumeMode == VolumeComparisonMode.SAME_WORKOUT && workoutNames.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(workoutNames, key = { it.lowercase() }) { name ->
                                val isSelected = name.equals(effectiveWorkoutName, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedWorkoutName = name },
                                    label = { Text(name, maxLines = 1) },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("volume_workout_chip_${name.lowercase().replace(' ', '_')}")
                                )
                            }
                        }
                    } else if (volumeMode == VolumeComparisonMode.EXERCISE && exerciseNames.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(exerciseNames, key = { it.lowercase() }) { exName ->
                                val isSelected = exName.equals(effectiveExerciseName, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedExerciseName = exName },
                                    label = { Text(exName, maxLines = 1) },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("volume_exercise_chip_${exName.lowercase().replace(' ', '_')}")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (volumePoints.isEmpty()) {
                        Text(
                            text = tr(
                                "No weighted sets logged for this selection yet.",
                                "Aún no hay series con peso registradas para esta selección.",
                                "Encara no hi ha sèries amb pes registrades per a aquesta selecció."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val deltaDisplay = latestDeltaKg?.let { d ->
                            val sign = if (d >= 0) "+" else ""
                            String.format(Locale.US, "%s%,.0f kg", sign, d)
                        } ?: "—"

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsMiniMetric(
                                label = when (volumeMode) {
                                    VolumeComparisonMode.WEEKLY_TOTAL -> tr("Latest Week", "Últ. semana", "Últ. setmana")
                                    else -> tr("Latest", "Último", "Últim")
                                },
                                value = String.format(Locale.US, "%,.0f kg", latestVolume),
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMiniMetric(
                                label = when (volumeMode) {
                                    VolumeComparisonMode.WEEKLY_TOTAL -> tr("vs Prev Wk", "vs Sem. ant.", "vs Setm. ant.")
                                    else -> tr("vs Prev", "vs Anterior", "vs Anterior")
                                },
                                value = deltaDisplay,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMiniMetric(
                                label = when (volumeMode) {
                                    VolumeComparisonMode.WEEKLY_TOTAL -> tr("Weekly Avg", "Media sem.", "Mitj. setm.")
                                    VolumeComparisonMode.EXERCISE -> tr("Peak Vol", "Vol. máx.", "Vol. màx.")
                                    VolumeComparisonMode.SAME_WORKOUT -> tr("Average", "Media", "Mitjana")
                                },
                                value = when (volumeMode) {
                                    VolumeComparisonMode.EXERCISE -> String.format(Locale.US, "%,.0f kg", peakVolume)
                                    else -> String.format(Locale.US, "%,.0f kg", avgVolume)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        WorkoutVolumeBarChart(points = volumePoints)
                    }
                }
            }
        }

        // 4. Strength Milestones Leaderboard (Balanced + Searchable + 10-PR First-Glance Limit)
        if (state.strengthMilestones.isNotEmpty()) {
            item {
                val filteredMilestones = remember(state.strengthMilestones, milestoneQuery) {
                    MetabolicEngine.filterStrengthMilestones(state.strengthMilestones, milestoneQuery)
                }
                val visibleMilestones = remember(filteredMilestones, showAllMilestones, milestoneQuery) {
                    if (showAllMilestones || milestoneQuery.isNotBlank()) filteredMilestones
                    else filteredMilestones.take(10)
                }
                TelemetryCard {
                    SectionHeader(
                        title = tr("Exercise PR Progression", "Progresión de récords (PR)", "Progressió de rècords (PR)"),
                        subtitle = lang.pick(
                            en = "${state.strengthMilestones.size} tracked exercises • Peak 1RM & best working set",
                            es = "${state.strengthMilestones.size} ejercicios • Mejor 1RM estimado y serie de trabajo",
                            ca = "${state.strengthMilestones.size} exercicis • Millor 1RM estimat i sèrie de treball"
                        ),
                        icon = Icons.Default.EmojiEvents
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = milestoneQuery,
                        onValueChange = { milestoneQuery = it },
                        placeholder = {
                            Text(
                                tr(
                                    "Search exercise PR...",
                                    "Buscar PR de ejercicio...",
                                    "Cercar PR d'exercici..."
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (milestoneQuery.isNotEmpty()) {
                                IconButton(onClick = { milestoneQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Clear search", "Limpiar búsqueda", "Netejar cerca")
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_milestones_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    if (visibleMilestones.isEmpty()) {
                        Text(
                            text = lang.pick(
                                en = "No recorded PR matches \"$milestoneQuery\".",
                                es = "Ningún PR registrado coincide con \"$milestoneQuery\".",
                                ca = "Cap PR registrat coincideix amb \"$milestoneQuery\"."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleMilestones.forEach { pr ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pr.exerciseName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lang.pick(
                                                    en = "${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps} reps • ${pr.totalSessionsLogged}x logged",
                                                    es = "${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps} reps • ${pr.totalSessionsLogged} registros",
                                                    ca = "${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps} reps • ${pr.totalSessionsLogged} registres"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%.1f kg 1RM", pr.estimated1RmKg),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (milestoneQuery.isBlank() && filteredMilestones.size > 10) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { showAllMilestones = !showAllMilestones },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("progress_milestones_expand_button")
                            ) {
                                Icon(
                                    imageVector = if (showAllMilestones) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (showAllMilestones) {
                                        tr("Show top 10 PRs", "Mostrar 10 PRs", "Mostrar 10 PRs")
                                    } else {
                                        lang.pick(
                                            en = "Show all ${filteredMilestones.size} PRs",
                                            es = "Ver todos los ${filteredMilestones.size} PRs",
                                            ca = "Veure tots els ${filteredMilestones.size} PRs"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Activity Steps & Fatigue Recovery Summary
        item {
            val stepsLogged = state.dailyLogs.mapNotNull { it.steps }
            val fatiguesLogged = state.dailyLogs.mapNotNull { it.fatigue }
            TelemetryCard {
                SectionHeader(
                    title = tr("Steps & Fatigue Telemetry", "Telemetría de pasos y fatiga", "Telemetria de passos i fatiga"),
                    subtitle = lang.pick(
                        en = "Goal: ${String.format(Locale.US, "%,d", state.profile.dailyStepGoal)} steps/day",
                        es = "Objetivo: ${String.format(Locale.US, "%,d", state.profile.dailyStepGoal)} pasos/día",
                        ca = "Objectiu: ${String.format(Locale.US, "%,d", state.profile.dailyStepGoal)} passos/dia"
                    ),
                    icon = Icons.Default.DirectionsWalk
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsMiniMetric(
                        label = tr("Avg Steps", "Media pasos", "Mitjana passos"),
                        value = stepsLogged.takeIf { it.isNotEmpty() }?.average()?.toInt()?.let {
                            String.format(Locale.US, "%,d", it)
                        } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMiniMetric(
                        label = tr("Steps Hit", "Obj. pasos", "Obj. passos"),
                        value = "${state.compliance.stepsConsistencyPct}%",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMiniMetric(
                        label = tr("Avg Fatigue", "Fatiga media", "Fatiga mitjana"),
                        value = fatiguesLogged.takeIf { it.isNotEmpty() }?.average()?.let {
                            String.format(Locale.US, "%.1f / 5", it)
                        } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsMiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
