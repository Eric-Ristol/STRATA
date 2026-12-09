package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DashboardCardType
import com.example.data.DashboardLayoutConfig
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectStepsUiState
import com.example.model.FitnessGoal
import com.example.model.MetabolicEngine
import com.example.ui.components.ComplianceMatrixGrid
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.DashboardCustomizeSheet
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.MaskRevealCard
import com.example.ui.components.ProgressArcRing
import com.example.ui.components.RecentWorkoutsDashboardCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryCard
import com.example.ui.components.TodaySplitDashboardCard
import com.example.ui.components.WeeklyCheckInSummaryDashboardCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import com.example.viewmodel.IronMetricUiState
import java.util.Locale

@Composable
fun DashboardScreen(
    state: IronMetricUiState.Ready,
    healthConnectStepsState: HealthConnectStepsUiState = HealthConnectStepsUiState(),
    dashboardLayout: DashboardLayoutConfig = DashboardLayoutConfig(),
    onUpdateDashboardLayout: (DashboardLayoutConfig) -> Unit = {},
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onSaveDailyLog: (String, Int, String?, Double?, Int?, Int?, Int?, String?) -> Unit,
    onSaveDailySteps: (String, Int) -> Unit,
    onConnectHealthConnect: () -> Unit = {},
    onSyncHealthConnectSteps: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onNavigateToDiet: () -> Unit,
    onNavigateToWorkouts: () -> Unit,
    onNavigateToProgress: () -> Unit
) {
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var milestoneQuery by remember { mutableStateOf("") }
    var showAllMilestones by remember { mutableStateOf(false) }
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val goal = FitnessGoal.fromRaw(state.profile.goal)
    val consumedKcal = state.selectedDayNutrition.effectiveCalories
    val targetKcal = state.metabolic.targetKcal
    val remainingKcal = targetKcal - consumedKcal
    val kcalProgress = if (targetKcal > 0) consumedKcal.toFloat() / targetKcal.toFloat() else 0f
    val loggedWeight = state.dailyLogs.lastOrNull { it.weightKg != null }?.weightKg
    val latestWeek = state.weeklySummaries.lastOrNull()
    val listState = rememberLazyListState()
    val filteredMilestones = remember(state.strengthMilestones, milestoneQuery) {
        MetabolicEngine.filterStrengthMilestones(state.strengthMilestones, milestoneQuery)
    }
    val visibleMilestones = remember(filteredMilestones, showAllMilestones, milestoneQuery) {
        if (showAllMilestones || milestoneQuery.isNotBlank()) filteredMilestones
        else filteredMilestones.take(10)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_mask_reveal_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Sober Editorial Masthead
        item(key = "dashboard_header") {
            MaskRevealCard(listState = listState, itemKey = "dashboard_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "STRATA",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = lang.pick(
                                en = "${goal.localizedLabel(lang)}  ·  ${targetKcal} kcal/day",
                                es = "${goal.localizedLabel(lang)}  ·  ${targetKcal} kcal/día",
                                ca = "${goal.localizedLabel(lang)}  ·  ${targetKcal} kcal/dia"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = lang.pick(
                                        en = "${state.compliance.activeStreakDays}D STREAK",
                                        es = "RACHA ${state.compliance.activeStreakDays}D",
                                        ca = "RATXA ${state.compliance.activeStreakDays}D"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = { showCustomizeSheet = true },
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dashboard_customize_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = tr(
                                        "Customize dashboard cards",
                                        "Personalizar tarjetas del panel",
                                        "Personalitzar targetes del tauler"
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Architectural Date Switcher
        item(key = "dashboard_date_nav") {
            MaskRevealCard(listState = listState, itemKey = "dashboard_date_nav") {
                DateNavigatorBar(
                    dateIso = state.selectedDateIso,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onJumpToday = onJumpToday
                )
            }
        }

        if (dashboardLayout.visibleCards.isEmpty()) {
            item(key = "dashboard_cards_empty") {
                MaskRevealCard(listState = listState, itemKey = "dashboard_cards_empty") {
                    EmptyStateCard(
                        icon = Icons.Default.Tune,
                        title = tr(
                            "No Dashboard Cards Visible",
                            "No hay tarjetas visibles",
                            "Cap targeta visible"
                        ),
                        description = tr(
                            "Add cards back or restore the default layout anytime from the layout customizer.",
                            "Vuelve a añadir tarjetas o restaura el diseño predeterminado desde el personalizador.",
                            "Torna a afegir targetes o restaura el disseny predeterminat des del personalitzador."
                        ),
                        actionLabel = tr("Customize Cards", "Personalizar tarjetas", "Personalitzar targetes"),
                        onAction = { showCustomizeSheet = true }
                    )
                }
            }
        } else {
            dashboardLayout.visibleCards.forEach { card ->
                when (card) {
                    DashboardCardType.DAILY_ENERGY -> {
                        item(key = "dashboard_hero_energy") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_hero_energy") {
                                TelemetryCard(accentColor = MaterialTheme.colorScheme.primary) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("DAILY ENERGY", "ENERGÍA DIARIA", "ENERGIA DIÀRIA"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val isOver = remainingKcal < 0
                                        val statusColor = if (isOver) telemetry.fatigueHigh else MaterialTheme.colorScheme.primary
                                        Text(
                                            text = if (!isOver) {
                                                lang.pick(
                                                    en = "$remainingKcal KCAL LEFT",
                                                    es = "QUEDAN $remainingKcal KCAL",
                                                    ca = "QUEDEN $remainingKcal KCAL"
                                                )
                                            } else {
                                                lang.pick(
                                                    en = "+${-remainingKcal} KCAL OVER",
                                                    es = "+${-remainingKcal} KCAL EXTRA",
                                                    ca = "+${-remainingKcal} KCAL EXTRA"
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor
                                        )
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        ProgressArcRing(
                                            progress = kcalProgress,
                                            centerValue = "$consumedKcal",
                                            centerSubtitle = lang.pick(
                                                en = "of $targetKcal",
                                                es = "de $targetKcal",
                                                ca = "de $targetKcal"
                                            ),
                                            ringColor = MaterialTheme.colorScheme.primary,
                                            sizeDp = 114.dp,
                                            strokeWidthDp = 7.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(11.dp)
                                        ) {
                                            MacroProgressBar(
                                                label = tr("Protein", "Proteína", "Proteïna"),
                                                currentG = state.selectedDayNutrition.consumedProteinG,
                                                targetG = state.metabolic.proteinTargetG,
                                                color = telemetry.protein
                                            )
                                            MacroProgressBar(
                                                label = tr("Carbs", "Carbos", "Carbs"),
                                                currentG = state.selectedDayNutrition.consumedCarbsG,
                                                targetG = state.metabolic.carbsTargetG,
                                                color = telemetry.carbs
                                            )
                                            MacroProgressBar(
                                                label = tr("Fat", "Grasas", "Greixos"),
                                                currentG = state.selectedDayNutrition.consumedFatG,
                                                targetG = state.metabolic.fatTargetG,
                                                color = telemetry.fat
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        HeroInlineStat(
                                            label = tr("Remaining", "Restantes", "Restants"),
                                            value = if (remainingKcal >= 0) "$remainingKcal" else "+${-remainingKcal}",
                                            unit = "kcal",
                                            accent = if (remainingKcal >= 0) MaterialTheme.colorScheme.primary else telemetry.fatigueHigh,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        HeroInlineStat(
                                            label = tr("Weight", "Peso", "Pes"),
                                            value = loggedWeight?.let { String.format(Locale.US, "%.2f", it) } ?: "—",
                                            unit = if (loggedWeight != null) "kg" else "",
                                            accent = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(start = 12.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                        HeroInlineStat(
                                            label = tr("Target", "Objetivo", "Objectiu"),
                                            value = "$targetKcal",
                                            unit = "kcal",
                                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DashboardCardType.QUICK_ACTIONS -> {
                        item(key = "dashboard_quick_actions") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_quick_actions") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickActionTile(
                                        icon = Icons.Default.MonitorWeight,
                                        label = tr("Log Weight", "Peso", "Pes"),
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        onClick = { showCheckInDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_log_weight_button")
                                    )
                                    QuickActionTile(
                                        icon = Icons.Default.Restaurant,
                                        label = tr("Log Meal", "Comida", "Àpat"),
                                        accentColor = MaterialTheme.colorScheme.tertiary,
                                        onClick = onNavigateToDiet,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_log_meal_button")
                                    )
                                    QuickActionTile(
                                        icon = Icons.Default.FitnessCenter,
                                        label = tr("Workout", "Entreno", "Entreno"),
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        onClick = onNavigateToWorkouts,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_start_workout_button")
                                    )
                                }
                            }
                        }
                    }

                    DashboardCardType.EXECUTIVE_PULSE -> {
                        item(key = "dashboard_bento_pulse") {
                            val deltaVsBase = loggedWeight?.let { it - state.profile.weightKg }
                            val deltaText = deltaVsBase?.let { d ->
                                val sign = if (d >= 0) "+" else ""
                                String.format(Locale.US, "%s%.2f kg", sign, d)
                            } ?: "—"
                            val weekWeighIns = latestWeek?.days?.count { it.weightKg != null } ?: 0

                            MaskRevealCard(listState = listState, itemKey = "dashboard_bento_pulse") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BentoMetricCard(
                                        icon = Icons.Default.ShowChart,
                                        kicker = tr("WEIGHT AVG", "MEDIA PESO", "MITJ. PES"),
                                        value = state.weeklyAvgWeightKg?.let { String.format(Locale.US, "%.2f", it) } ?: "—",
                                        unit = if (state.weeklyAvgWeightKg != null) "kg" else "",
                                        secondaryLine = lang.pick(
                                            en = "$deltaText vs base",
                                            es = "$deltaText vs inicio",
                                            ca = "$deltaText vs inici"
                                        ),
                                        footerText = if (latestWeek != null) {
                                            lang.pick(
                                                en = "W${latestWeek.weekNumber} · $weekWeighIns/7 weigh-ins",
                                                es = "S${latestWeek.weekNumber} · $weekWeighIns/7 pesajes",
                                                ca = "S${latestWeek.weekNumber} · $weekWeighIns/7 pesatges"
                                            )
                                        } else {
                                            tr("Tap to check in", "Toca para registrar", "Toca per registrar")
                                        },
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        onClick = { showCheckInDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("dashboard_bento_weight_card")
                                    )

                                    BentoMetricCard(
                                        icon = Icons.Default.CheckCircle,
                                        kicker = tr("7D ADHERENCE", "ADHERENCIA 7D", "ADHERÈNCIA 7D"),
                                        value = "${state.compliance.overallRatePct}",
                                        unit = "%",
                                        secondaryLine = lang.pick(
                                            en = "${state.compliance.workoutsThisWeek} workouts/wk",
                                            es = "${state.compliance.workoutsThisWeek} entrenos/sem",
                                            ca = "${state.compliance.workoutsThisWeek} entrenos/setm"
                                        ),
                                        footerText = state.compliance.averageFatigue?.let { avgF ->
                                            lang.pick(
                                                en = "Fatigue ${String.format(Locale.US, "%.1f", avgF)}/5 · Graphs",
                                                es = "Fatiga ${String.format(Locale.US, "%.1f", avgF)}/5 · Gráficas",
                                                ca = "Fatiga ${String.format(Locale.US, "%.1f", avgF)}/5 · Gràfics"
                                            )
                                        } ?: tr("Open progress graphs", "Ver gráficas", "Veure gràfics"),
                                        accentColor = telemetry.complianceGood,
                                        onClick = onNavigateToProgress,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("dashboard_bento_adherence_card")
                                    )
                                }
                            }
                        }
                    }

                    DashboardCardType.DAILY_STEPS -> {
                        item(key = "dashboard_daily_steps") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_daily_steps") {
                                DailyStepsLogCard(
                                    dateIso = state.selectedDateIso,
                                    loggedSteps = state.selectedDayLog?.steps,
                                    stepGoal = state.profile.dailyStepGoal,
                                    healthConnectState = healthConnectStepsState,
                                    onConnectHealthConnect = onConnectHealthConnect,
                                    onSyncHealthConnect = onSyncHealthConnectSteps,
                                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                    onSaveSteps = { steps -> onSaveDailySteps(state.selectedDateIso, steps) }
                                )
                            }
                        }
                    }

                    DashboardCardType.COMPLIANCE_MATRIX -> {
                        item(key = "dashboard_compliance") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_compliance") {
                                TelemetryCard {
                                    SectionHeader(
                                        title = tr("Compliance & Consistency", "Cumplimiento y constancia", "Compliment i constància"),
                                        subtitle = if (latestWeek != null) {
                                            lang.pick(
                                                en = "7-day rhythm · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}",
                                                es = "Ritmo 7 días · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}",
                                                ca = "Ritme 7 dies · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}"
                                            )
                                        } else {
                                            tr("7-day daily goal adherence", "Adherencia a objetivos en 7 días", "Adherència als objectius en 7 dies")
                                        },
                                        icon = Icons.Default.CheckCircle,
                                        actionLabel = tr("Graphs", "Gráficas", "Gràfics"),
                                        onActionClick = onNavigateToProgress
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ComplianceCell(
                                            label = tr("DIET", "DIETA", "DIETA"),
                                            value = "${state.compliance.dietConsistencyPct}%",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ComplianceCell(
                                            label = tr("WEIGH-INS", "PESAJES", "PESATGES"),
                                            value = "${state.compliance.weighInConsistencyPct}%",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ComplianceCell(
                                            label = tr("WORKOUTS", "ENTRENOS", "ENTRENOS"),
                                            value = lang.pick(
                                                en = "${state.compliance.workoutsThisWeek}/wk",
                                                es = "${state.compliance.workoutsThisWeek}/sem",
                                                ca = "${state.compliance.workoutsThisWeek}/setm"
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ComplianceCell(
                                            label = tr("FATIGUE", "FATIGA", "FATIGA"),
                                            value = state.compliance.averageFatigue?.let {
                                                String.format(Locale.US, "%.1f/5", it)
                                            } ?: "—",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(Modifier.height(14.dp))
                                    ComplianceMatrixGrid(days = state.compliance.recentDays)
                                }
                            }
                        }
                    }

                    DashboardCardType.STRENGTH_MILESTONES -> {
                        item(key = "dashboard_milestones_header") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_milestones_header") {
                                SectionHeader(
                                    title = tr("Strength Milestones", "Hitos de fuerza", "Fites de força"),
                                    subtitle = if (state.strengthMilestones.isEmpty()) {
                                        tr(
                                            "Automatic PRs & estimated 1RM from logged workouts",
                                            "Récords automáticos y 1RM estimado de tus entrenamientos",
                                            "Rècords automàtics i 1RM estimat dels teus entrenaments"
                                        )
                                    } else {
                                        lang.pick(
                                            en = "${state.strengthMilestones.size} exercises tracked · Balanced across your split",
                                            es = "${state.strengthMilestones.size} ejercicios registrados · Equilibrado por rutina",
                                            ca = "${state.strengthMilestones.size} exercicis registrats · Equilibrat per rutina"
                                        )
                                    },
                                    icon = Icons.Default.EmojiEvents,
                                    actionLabel = tr("Train", "Entrenar", "Entrenar"),
                                    onActionClick = onNavigateToWorkouts
                                )
                            }
                        }

                        if (state.strengthMilestones.isEmpty()) {
                            item(key = "dashboard_milestones_empty") {
                                MaskRevealCard(listState = listState, itemKey = "dashboard_milestones_empty") {
                                    EmptyStateCard(
                                        icon = Icons.Default.Bolt,
                                        title = tr("No Strength Milestones Yet", "Aún no hay hitos de fuerza", "Encara no hi ha fites de força"),
                                        description = tr(
                                            "Complete your first workout session to unlock live PR tracking, estimated 1RM badges, and volume progression graphs.",
                                            "Completa tu primera sesión para desbloquear récords en vivo, estimaciones de 1RM y gráficas de volumen.",
                                            "Completa la teva primera sessió per desbloquejar rècords en directe, estimacions d'1RM i gràfics de volum."
                                        ),
                                        actionLabel = tr("Start a Workout", "Empezar entrenamiento", "Començar entrenament"),
                                        onAction = onNavigateToWorkouts
                                    )
                                }
                            }
                        } else {
                            item(key = "dashboard_milestones_search") {
                                MaskRevealCard(listState = listState, itemKey = "dashboard_milestones_search") {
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
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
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
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dashboard_milestones_search_input")
                                    )
                                }
                            }

                            if (visibleMilestones.isEmpty()) {
                                item(key = "dashboard_milestones_no_match") {
                                    MaskRevealCard(listState = listState, itemKey = "dashboard_milestones_no_match") {
                                        TelemetryCard {
                                            Text(
                                                text = lang.pick(
                                                    en = "No recorded PR matches \"$milestoneQuery\".",
                                                    es = "Ningún PR registrado coincide con \"$milestoneQuery\".",
                                                    ca = "Cap PR registrat coincideix amb \"$milestoneQuery\"."
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = visibleMilestones,
                                    key = { pr -> "dashboard_pr_${pr.exerciseName.lowercase()}" }
                                ) { pr ->
                                    val prKey = "dashboard_pr_${pr.exerciseName.lowercase()}"
                                    MaskRevealCard(listState = listState, itemKey = prKey) {
                                        TelemetryCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = pr.exerciseName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = lang.pick(
                                                            en = "Best ${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps}  ·  Peak ${String.format(Locale.US, "%,.0f", pr.bestSessionVolumeKg)} kg",
                                                            es = "Mejor ${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps}  ·  Vol. ${String.format(Locale.US, "%,.0f", pr.bestSessionVolumeKg)} kg",
                                                            ca = "Millor ${String.format(Locale.US, "%.1f", pr.bestWeightKg)} kg × ${pr.bestReps}  ·  Vol. ${String.format(Locale.US, "%,.0f", pr.bestSessionVolumeKg)} kg"
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = String.format(Locale.US, "%.1f kg", pr.estimated1RmKg),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = tr("EST. 1RM", "1RM EST.", "1RM EST."),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (milestoneQuery.isBlank() && filteredMilestones.size > 10) {
                                    item(key = "dashboard_milestones_expand") {
                                        MaskRevealCard(listState = listState, itemKey = "dashboard_milestones_expand") {
                                            OutlinedButton(
                                                onClick = { showAllMilestones = !showAllMilestones },
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("dashboard_milestones_expand_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (showAllMilestones) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (showAllMilestones) {
                                                        tr(
                                                            "Show top 10 PRs",
                                                            "Mostrar 10 PRs",
                                                            "Mostrar 10 PRs"
                                                        )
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
                    }

                    DashboardCardType.TODAY_SPLIT -> {
                        item(key = "dashboard_today_split") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_today_split") {
                                TodaySplitDashboardCard(
                                    splitWeeks = state.workoutSplitWeeks,
                                    onNavigateToWorkouts = onNavigateToWorkouts
                                )
                            }
                        }
                    }

                    DashboardCardType.RECENT_WORKOUTS -> {
                        item(key = "dashboard_recent_workouts") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_recent_workouts") {
                                RecentWorkoutsDashboardCard(
                                    sessions = state.workoutSessions,
                                    onNavigateToWorkouts = onNavigateToWorkouts
                                )
                            }
                        }
                    }

                    DashboardCardType.WEEKLY_CHECKIN_PULSE -> {
                        item(key = "dashboard_weekly_checkin") {
                            MaskRevealCard(listState = listState, itemKey = "dashboard_weekly_checkin") {
                                WeeklyCheckInSummaryDashboardCard(
                                    latestWeek = latestWeek,
                                    onOpenCheckIn = { showCheckInDialog = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckInDialog) {
        val firstLogDateIso = remember(state.dailyLogs) { state.dailyLogs.minOfOrNull { it.dateIso } }
        DailyCheckInDialog(
            dateIso = state.selectedDateIso,
            existingLog = state.selectedDayLog,
            defaultWeightKg = state.latestWeightKg,
            firstLogDateIso = firstLogDateIso,
            onDismiss = { showCheckInDialog = false },
            onSave = onSaveDailyLog
        )
    }

    if (showCustomizeSheet) {
        DashboardCustomizeSheet(
            config = dashboardLayout,
            onUpdateConfig = onUpdateDashboardLayout,
            onDismiss = { showCustomizeSheet = false }
        )
    }
}

@Composable
private fun HeroInlineStat(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoMetricCard(
    icon: ImageVector,
    kicker: String,
    value: String,
    unit: String,
    secondaryLine: String,
    footerText: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = kicker,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (unit.isNotEmpty()) {
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = secondaryLine,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ComplianceCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyStepsLogCard(
    dateIso: String,
    loggedSteps: Int?,
    stepGoal: Int,
    healthConnectState: HealthConnectStepsUiState,
    onConnectHealthConnect: () -> Unit,
    onSyncHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onSaveSteps: (Int) -> Unit
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val safeGoal = stepGoal.coerceAtLeast(1000)
    val liveHcSteps = if (healthConnectState.hasPermission && healthConnectState.lastSyncedDateIso == dateIso) {
        healthConnectState.lastSyncedSteps
    } else null
    val effectiveSteps = when {
        loggedSteps != null && liveHcSteps != null -> maxOf(loggedSteps, liveHcSteps)
        loggedSteps != null -> loggedSteps
        liveHcSteps != null -> liveHcSteps
        else -> 0
    }
    val progress = (effectiveSteps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val pct = ((effectiveSteps.toDouble() / safeGoal.toDouble()) * 100.0).toInt().coerceAtLeast(0)
    val goalReached = effectiveSteps >= safeGoal
    val barColor = if (goalReached) telemetry.complianceGood else MaterialTheme.colorScheme.primary

    var stepsInput by remember(dateIso, loggedSteps, liveHcSteps) {
        val displayVal = when {
            loggedSteps != null -> loggedSteps.toString()
            liveHcSteps != null && liveHcSteps > 0 -> liveHcSteps.toString()
            else -> ""
        }
        mutableStateOf(displayVal)
    }
    var showManualInput by remember(dateIso) { mutableStateOf(false) }
    var errorMsg by remember(dateIso, loggedSteps) { mutableStateOf<String?>(null) }

    TelemetryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = tr("Daily Steps", "Pasos diarios", "Passos diaris"),
                subtitle = lang.pick(
                    en = String.format(Locale.US, "Goal %,d · %d%%", safeGoal, pct),
                    es = String.format(Locale.US, "Objetivo %,d · %d%%", safeGoal, pct),
                    ca = String.format(Locale.US, "Objectiu %,d · %d%%", safeGoal, pct)
                ),
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (healthConnectState.availability == HealthConnectAvailability.AVAILABLE && healthConnectState.hasPermission) {
                    IconButton(
                        onClick = onSyncHealthConnect,
                        enabled = !healthConnectState.isSyncing,
                        modifier = Modifier.testTag("dashboard_hc_sync_button")
                    ) {
                        if (healthConnectState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = tr(
                                    "Sync steps from Health Connect",
                                    "Sincronizar pasos desde Health Connect",
                                    "Sincronitzar passos des de Health Connect"
                                ),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showManualInput = !showManualInput },
                    modifier = Modifier.testTag("dashboard_toggle_steps_editor")
                ) {
                    Icon(
                        imageVector = if (showManualInput) Icons.Default.KeyboardArrowUp else Icons.Default.Edit,
                        contentDescription = tr("Edit steps", "Editar pasos", "Editar passos"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format(Locale.US, "%,d", effectiveSteps),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = lang.pick(
                        en = "/ %,d".format(Locale.US, safeGoal),
                        es = "/ %,d".format(Locale.US, safeGoal),
                        ca = "/ %,d".format(Locale.US, safeGoal)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = barColor
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (progress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepQuickChip(
                label = "+1,000",
                highlighted = false,
                onClick = {
                    val base = stepsInput.toIntOrNull() ?: effectiveSteps
                    val next = (base + 1000).coerceAtMost(150000)
                    stepsInput = next.toString()
                    errorMsg = null
                    onSaveSteps(next)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_steps_add_1k")
            )
            StepQuickChip(
                label = "+2,500",
                highlighted = false,
                onClick = {
                    val base = stepsInput.toIntOrNull() ?: effectiveSteps
                    val next = (base + 2500).coerceAtMost(150000)
                    stepsInput = next.toString()
                    errorMsg = null
                    onSaveSteps(next)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_steps_add_2500")
            )
            StepQuickChip(
                label = lang.pick(
                    en = "Goal",
                    es = "Objetivo",
                    ca = "Objectiu"
                ),
                highlighted = goalReached,
                onClick = {
                    stepsInput = safeGoal.toString()
                    errorMsg = null
                    onSaveSteps(safeGoal)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_steps_set_goal")
            )
        }

        AnimatedVisibility(visible = showManualInput) {
            Column {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = stepsInput,
                        onValueChange = { raw ->
                            stepsInput = raw.filter { ch -> ch.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text(tr("Steps", "Pasos", "Passos")) },
                        placeholder = { Text(safeGoal.toString()) },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_steps_input")
                    )
                    Button(
                        onClick = {
                            val parsed = stepsInput.trim().toIntOrNull()
                            if (parsed == null || parsed !in 0..150000) {
                                errorMsg = lang.pick(
                                    en = "Enter a valid step count (0–150,000).",
                                    es = "Introduce una cifra de pasos válida (0–150.000).",
                                    ca = "Introdueix una xifra de passos vàlida (0–150.000)."
                                )
                            } else {
                                errorMsg = null
                                onSaveSteps(parsed)
                                showManualInput = false
                            }
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("dashboard_save_steps_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Save", "Guardar", "Desar"))
                    }
                }
                if (errorMsg != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            healthConnectState.availability == HealthConnectAvailability.AVAILABLE && healthConnectState.hasPermission -> {
                val noRecordsYet = healthConnectState.lastSyncedDateIso == dateIso &&
                    (healthConnectState.lastRecordCount == 0) &&
                    (healthConnectState.lastSyncedSteps == 0)
                val sourceSummary = healthConnectState.lastSourceLabels.joinToString(", ")

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (sourceSummary.isNotBlank()) {
                                    "Health Connect · $sourceSummary"
                                } else {
                                    tr(
                                        "Health Connect · Live Auto-Sync",
                                        "Health Connect · Sincronización automática",
                                        "Health Connect · Sincronització automàtica"
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = telemetry.complianceGood
                            )
                            Text(
                                text = buildString {
                                    if (healthConnectState.lastSyncedTimeLabel != null) {
                                        append(
                                            lang.pick(
                                                en = "Synced ${healthConnectState.lastSyncedTimeLabel} · ",
                                                es = "Sinc. ${healthConnectState.lastSyncedTimeLabel} · ",
                                                ca = "Sinc. ${healthConnectState.lastSyncedTimeLabel} · "
                                            )
                                        )
                                    }
                                    append(
                                        lang.pick(
                                            en = "Refreshes every 1m · Resets at midnight",
                                            es = "Actualiza cada 1 min · Reinicio a medianoche",
                                            ca = "S'actualitza cada 1 min · Reinici a mitjanit"
                                        )
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (noRecordsYet) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, telemetry.carbs.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "Health Connect currently has 0 step records for this day. Make sure Samsung Health has \"Allow write: Steps\" enabled in Health Connect, then open Samsung Health briefly to push steps.",
                                        "Health Connect tiene ahora mismo 0 registros de pasos para este día. Comprueba que Samsung Health tenga activado «Permitir escribir: Pasos» en Health Connect y abre Samsung Health un momento para enviarlos.",
                                        "Health Connect té ara mateix 0 registres de passos per a aquest dia. Comprova que Samsung Health tingui activat «Permetre escriure: Passos» a Health Connect i obre Samsung Health un moment per enviar-los."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedButton(
                                    onClick = onOpenHealthConnectSettings,
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("dashboard_open_hc_settings_button")
                                ) {
                                    Text(
                                        tr(
                                            "Open Health Connect Settings",
                                            "Abrir ajustes de Health Connect",
                                            "Obrir configuració de Health Connect"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            healthConnectState.availability == HealthConnectAvailability.AVAILABLE -> {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    "Sync with Health Connect",
                                    "Sincronizar con Health Connect",
                                    "Sincronitzar amb Health Connect"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Auto-pull steps from Samsung Health, Google Fit & phone",
                                    "Importa pasos de Samsung Health, Google Fit y tu móvil",
                                    "Importa passos de Samsung Health, Google Fit i el mòbil"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onConnectHealthConnect,
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dashboard_hc_connect_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Connect", "Conectar", "Connectar"))
                        }
                    }
                }
            }

            healthConnectState.availability == HealthConnectAvailability.UPDATE_REQUIRED -> {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    "Health Connect Update Needed",
                                    "Actualización de Health Connect necesaria",
                                    "Cal actualitzar Health Connect"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Install or update Health Connect to auto-sync steps",
                                    "Instala o actualiza Health Connect para sincronizar pasos",
                                    "Instal·la o actualitza Health Connect per sincronitzar passos"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onConnectHealthConnect,
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dashboard_hc_update_button")
                        ) {
                            Text(tr("Install", "Instalar", "Instal·lar"))
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = tr(
                        "Resets daily at midnight · Tap pencil to enter exact count",
                        "Reinicio diario a medianoche · Toca el lápiz para introducir cifra exacta",
                        "Reinici diari a mitjanit · Toca el llapis per introduir la xifra exacta"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StepQuickChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = LocalTelemetryColors.current
    val border = if (highlighted) telemetry.complianceGood else MaterialTheme.colorScheme.outlineVariant
    val fg = if (highlighted) telemetry.complianceGood else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 38.dp),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}
