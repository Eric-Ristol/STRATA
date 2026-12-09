package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MetabolicEngine
import com.example.model.WorkoutSession
import com.example.model.WorkoutSetType
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.localizedSubEntryPrefix
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

private fun formatDetailWeight(weightKg: Double): String {
    return if (weightKg % 1.0 == 0.0) "${weightKg.toInt()}" else String.format(Locale.US, "%.1f", weightKg)
}

private fun formatDetailRpe(rpe: Double): String {
    return if (rpe % 1.0 == 0.0) "${rpe.toInt()}.0" else String.format(Locale.US, "%.1f", rpe)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordedWorkoutDetailSheet(
    session: WorkoutSession,
    canSaveAsRoutine: Boolean,
    onSaveAsRoutine: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val avgRpe = session.averageActualRpe()
    val totalSets = session.exercises.sumOf { it.sets.size }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
                .testTag("recorded_workout_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("RECORDED WORKOUT", "ENTRENO REGISTRADO", "ENTRENAMENT REGISTRAT"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = session.templateName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lang.pick(
                            en = "${localizedShortDate(session.dateIso, lang)} · ${session.durationMinutes} min · Fatigue ${session.fatigueRating}/5",
                            es = "${localizedShortDate(session.dateIso, lang)} · ${session.durationMinutes} min · Fatiga ${session.fatigueRating}/5",
                            ca = "${localizedShortDate(session.dateIso, lang)} · ${session.durationMinutes} min · Fatiga ${session.fatigueRating}/5"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Session Summary Telemetry Row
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
                    DetailKpiStat(
                        label = tr("Tonnage", "Tonelaje", "Tonatge"),
                        value = String.format(Locale.US, "%,.0f kg", session.totalVolumeKg)
                    )
                    DetailKpiStat(
                        label = tr("Sets", "Series", "Sèries"),
                        value = "${session.completedSets}/${totalSets.coerceAtLeast(session.completedSets)}",
                        alignment = Alignment.CenterHorizontally
                    )
                    DetailKpiStat(
                        label = tr("Avg RPE", "RPE med.", "RPE mitj."),
                        value = avgRpe?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        alignment = Alignment.CenterHorizontally
                    )
                    DetailKpiStat(
                        label = tr("Exercises", "Ejercicios", "Exercicis"),
                        value = "${session.exercises.size}",
                        alignment = Alignment.End
                    )
                }
            }

            if (session.exercises.isEmpty()) {
                TelemetryCard {
                    Text(
                        text = tr(
                            "No individual exercises were stored for this workout.",
                            "No se guardaron ejercicios individuales para este entreno.",
                            "No es van desar exercicis individuals per a aquest entrenament."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                session.exercises.forEachIndexed { exIdx, exercise ->
                    val exVolume = exercise.sets
                        .filter { it.completed }
                        .sumOf { it.totalVolumeKg() }
                    val best1Rm = exercise.sets
                        .filter { it.completed && it.weightKg > 0.0 && it.reps > 0 }
                        .maxOfOrNull { set ->
                            MetabolicEngine.estimate1RmFromSet(set.weightKg, set.reps, set.actualRpe)
                        }

                    TelemetryCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", exIdx + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exercise.exerciseName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val meta = buildList {
                                    if (exVolume > 0.0) {
                                        add(String.format(Locale.US, "%,.0f kg vol", exVolume))
                                    }
                                    if (best1Rm != null && best1Rm > 0.0) {
                                        add("e1RM ${String.format(Locale.US, "%.1f", best1Rm)} kg")
                                    }
                                }
                                if (meta.isNotEmpty()) {
                                    Text(
                                        text = meta.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))

                        exercise.sets.forEachIndexed { setIdx, set ->
                            if (setIdx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                            val rpeColor = when {
                                set.actualRpe == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                set.actualRpe >= 9.0 -> telemetry.fatigueHigh
                                set.actualRpe >= 8.0 -> telemetry.carbs
                                else -> telemetry.complianceGood
                            }

                            val resolvedType = set.resolvedSetType()
                            val isCompound = resolvedType != WorkoutSetType.NORMAL
                            val typeAccent = setTypeAccentColor(resolvedType)

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                1.dp,
                                                if (set.completed) telemetry.complianceGood else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (set.completed) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = telemetry.complianceGood,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "S${setIdx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (set.completed) {
                                                        telemetry.complianceGood
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }

                                        if (isCompound) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, typeAccent)
                                            ) {
                                                Text(
                                                    text = resolvedType.localizedShortLabel(lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = typeAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = "${formatDetailWeight(set.weightKg)} kg × ${set.reps} ${tr("reps", "reps", "reps")}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (set.completed) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (set.actualRpe != null) rpeColor else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = set.actualRpe?.let { "RPE ${formatDetailRpe(it)}" }
                                                ?: "${tr("Est.", "Est.", "Est.")} ${formatDetailRpe(set.targetRpe)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rpeColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (isCompound && set.subSets.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        set.subSets.forEachIndexed { subIdx, sub ->
                                            val prefix = resolvedType.localizedSubEntryPrefix(lang, subIdx + 2)
                                            val pairedLabel = if (resolvedType == WorkoutSetType.SUPERSET && sub.exerciseName.isNotBlank()) {
                                                " (${sub.exerciseName.trim()})"
                                            } else ""
                                            Text(
                                                text = "↳ $prefix$pairedLabel: ${formatDetailWeight(sub.weightKg)} kg × ${sub.reps} ${tr("reps", "reps", "reps")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canSaveAsRoutine && session.exercises.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSaveAsRoutine()
                    },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_save_as_routine_button")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Save as Routine", "Guardar como rutina", "Desar com a rutina"))
                }
            }
        }
    }
}

@Composable
private fun DetailKpiStat(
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
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
