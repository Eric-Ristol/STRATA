package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DailyLog
import com.example.model.MealEntry
import com.example.model.MetabolicEngine
import com.example.model.WeeklyLogSummary
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TelemetryCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortDayLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.viewmodel.IronMetricUiState
import java.util.Locale

@Composable
fun CheckInHistoryScreen(
    state: IronMetricUiState.Ready,
    onSaveDailyLog: (String, Int, String?, Double?, Int?, Int?, Int?, String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val lang = LocalAppLanguage.current
    var editingLogDate by remember { mutableStateOf<Pair<String, DailyLog?>?>(null) }

    val orderedWeeks = remember(state.weeklySummaries) {
        state.weeklySummaries.reversed()
    }
    val allWeighIns = remember(state.dailyLogs) {
        state.dailyLogs.mapNotNull { it.weightKg }
    }
    val overallAvgWeight = remember(allWeighIns) {
        allWeighIns.takeIf { it.isNotEmpty() }?.average()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("checkin_history_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("checkin_history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back", "Volver", "Tornar")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("CHECK-IN LOG", "REGISTRO DIARIO", "REGISTRE DIARI"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr("Check-In History", "Historial de registros", "Historial de registres"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = lang.pick(
                                en = "${orderedWeeks.size} week${if (orderedWeeks.size == 1) "" else "s"} • Tap any day to edit",
                                es = "${orderedWeeks.size} semana${if (orderedWeeks.size == 1) "" else "s"} • Toca un día para editar",
                                ca = "${orderedWeeks.size} setman${if (orderedWeeks.size == 1) "a" else "es"} • Toca un dia per editar"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = {
                        val today = MetabolicEngine.todayIso()
                        val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
                        editingLogDate = today to existing
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("checkin_history_log_today_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Today", "Hoy", "Avui"))
                }
            }
        }

        if (orderedWeeks.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HistorySummaryMetric(
                            label = tr("Weeks", "Semanas", "Setmanes"),
                            value = "${orderedWeeks.size}"
                        )
                        HistorySummaryMetric(
                            label = tr("Check-Ins", "Registros", "Registres"),
                            value = "${state.dailyLogs.size}",
                            alignment = Alignment.CenterHorizontally
                        )
                        HistorySummaryMetric(
                            label = tr("All-Time Avg", "Media total", "Mitjana total"),
                            value = overallAvgWeight?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—",
                            alignment = Alignment.End
                        )
                    }
                }
            }
        }

        if (orderedWeeks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.TableChart,
                    title = tr("No Check-Ins Yet", "Sin registros aún", "Encara no hi ha registres"),
                    description = tr(
                        "Log your body weight, steps, or fatigue to start building your weekly check-in history.",
                        "Registra tu peso corporal, pasos o fatiga para empezar a construir tu historial semanal.",
                        "Registra el teu pes corporal, passos o fatiga per començar a crear el teu historial setmanal."
                    ),
                    actionLabel = tr("Log Today", "Registrar hoy", "Registrar avui"),
                    onAction = {
                        val today = MetabolicEngine.todayIso()
                        val existing = state.dailyLogs.firstOrNull { it.dateIso == today }
                        editingLogDate = today to existing
                    }
                )
            }
        } else {
            items(orderedWeeks, key = { it.weekNumber }) { week ->
                WeeklyCheckInCard(
                    week = week,
                    mealEntriesAll = state.mealEntriesAll,
                    onEditDay = { day -> editingLogDate = day.dateIso to day }
                )
            }
        }
    }

    val editTarget = editingLogDate
    if (editTarget != null) {
        val firstLogDateIso = remember(state.dailyLogs) { state.dailyLogs.minOfOrNull { it.dateIso } }
        DailyCheckInDialog(
            dateIso = editTarget.first,
            existingLog = editTarget.second,
            defaultWeightKg = state.latestWeightKg,
            firstLogDateIso = firstLogDateIso,
            onDismiss = { editingLogDate = null },
            onSave = onSaveDailyLog
        )
    }
}

@Composable
internal fun WeeklyCheckInCard(
    week: WeeklyLogSummary,
    mealEntriesAll: List<MealEntry>,
    onEditDay: (DailyLog) -> Unit
) {
    val lang = LocalAppLanguage.current
    TelemetryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("Week ${week.weekNumber}", "Semana ${week.weekNumber}", "Setmana ${week.weekNumber}"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${localizedShortDate(week.startDateIso, lang)} – ${localizedShortDate(week.endDateIso, lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))

        // Table header
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(tr("DAY", "DÍA", "DIA"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f))
            Text(tr("WEIGHT", "PESO", "PES"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(tr("STEPS", "PASOS", "PASSOS"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.9f))
            Text("KCAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.8f))
            Text(tr("FAT.", "FAT.", "FAT."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.5f))
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)

        week.days.forEachIndexed { idx, day ->
            val dayNut = MetabolicEngine.calculateDayNutrition(day.dateIso, mealEntriesAll, day)
            val kcal = dayNut.effectiveCalories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditDay(day) }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = "${localizedShortDayLabel(day.dateIso, lang)} ${localizedShortDate(day.dateIso, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (!day.timeLabel.isNullOrBlank()) {
                        Text(day.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = day.weightKg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = day.steps?.let { String.format(Locale.US, "%,d", it) } ?: "—",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = if (kcal > 0) "$kcal" else "—",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.8f)
                )
                Text(
                    text = day.fatigue?.toString() ?: "—",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.5f)
                )
            }
            if (idx < week.days.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        // Weekly AVERAGE footer row
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("AVERAGE", "MEDIA", "MITJANA"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1.2f)
                )
                Text(
                    text = week.avgWeightKg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = week.avgSteps?.let { String.format(Locale.US, "%,d", it) } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = week.avgKcal?.toString() ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(0.8f)
                )
                Text(
                    text = week.avgFatigue?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(0.5f)
                )
            }
        }
    }
}

@Composable
private fun HistorySummaryMetric(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
