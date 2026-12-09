package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CompletedWorkoutSummary
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

fun formatWorkoutDuration(durationSeconds: Long, durationMinutes: Int): String {
    val safeSec = durationSeconds.coerceAtLeast(0L)
    if (safeSec < 60L) {
        return "${safeSec}s"
    }
    val hours = safeSec / 3600L
    val mins = (safeSec % 3600L) / 60L
    val secs = safeSec % 60L
    return when {
        hours > 0L -> String.format(Locale.US, "%dh %02dm", hours, mins)
        mins > 0L && secs > 0L -> String.format(Locale.US, "%dm %02ds", mins, secs)
        else -> "${durationMinutes.coerceAtLeast(1)} min"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutSummaryDialog(
    summary: CompletedWorkoutSummary,
    onDismiss: () -> Unit,
    onSaveAsRoutine: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val durationLabel = formatWorkoutDuration(summary.durationSeconds, summary.durationMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("workout_summary_card"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, telemetry.complianceGood),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (summary.newPrExercises.isNotEmpty()) Icons.Default.EmojiEvents else Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = telemetry.complianceGood,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("WORKOUT LOGGED", "ENTRENO REGISTRADO", "ENTRENAMENT REGISTRAT"),
                        style = MaterialTheme.typography.labelSmall,
                        color = telemetry.complianceGood
                    )
                    Text(
                        text = summary.workoutName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = localizedShortDate(summary.dateIso, lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = tr("Workout Duration", "Duración del entreno", "Durada de l'entrenament"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = durationLabel,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("summary_duration_text")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val volDiff = summary.previousVolumeKg?.let { prev -> summary.totalVolumeKg - prev }
                    val volSubtitle = if (volDiff != null) {
                        val sign = if (volDiff >= 0) "+" else ""
                        val vsLast = lang.pick("vs last", "vs anterior", "vs anterior")
                        String.format(Locale.US, "%s%,.0f kg %s", sign, volDiff, vsLast)
                    } else null
                    SummaryStatTile(
                        label = tr("Total Volume", "Volumen total", "Volum total"),
                        value = String.format(Locale.US, "%,.0f kg", summary.totalVolumeKg),
                        subtitle = volSubtitle,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatTile(
                        label = tr("Sets Completed", "Series completadas", "Sèries completades"),
                        value = "${summary.completedSets} / ${summary.totalSets}",
                        subtitle = lang.pick(
                            "${summary.exercisesCount} exercise${if (summary.exercisesCount == 1) "" else "s"}",
                            "${summary.exercisesCount} ejercicio${if (summary.exercisesCount == 1) "" else "s"}",
                            "${summary.exercisesCount} exercici${if (summary.exercisesCount == 1) "" else "s"}"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatTile(
                        label = tr("Average RPE", "RPE medio", "RPE mitjà"),
                        value = summary.averageRpe?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                        subtitle = if (summary.averageRpe != null) {
                            tr("Logged effort", "Esfuerzo registrado", "Esforç registrat")
                        } else {
                            tr("No RPE logged", "Sin RPE registrado", "Sense RPE registrat")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatTile(
                        label = tr("Session Fatigue", "Fatiga de sesión", "Fatiga de sessió"),
                        value = "${summary.fatigueRating} / 5",
                        subtitle = when (summary.fatigueRating) {
                            1 -> tr("Very fresh", "Muy fresco", "Molt fresc")
                            2 -> tr("Light fatigue", "Fatiga ligera", "Fatiga lleugera")
                            3 -> tr("Moderate", "Moderada", "Moderada")
                            4 -> tr("High fatigue", "Fatiga alta", "Fatiga alta")
                            else -> tr("Max fatigue", "Fatiga máxima", "Fatiga màxima")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (summary.newPrExercises.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, telemetry.complianceGood),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr("NEW PERSONAL RECORDS", "NUEVOS RÉCORDS PERSONALES", "NOUS RÈCORDS PERSONALS"),
                                style = MaterialTheme.typography.labelSmall,
                                color = telemetry.complianceGood
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                summary.newPrExercises.forEach { exName ->
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, telemetry.complianceGood)
                                    ) {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = telemetry.complianceGood,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onSaveAsRoutine != null && summary.isFreestyle && summary.performedExercises.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onSaveAsRoutine,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("summary_save_as_routine_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Save as Routine", "Guardar como rutina", "Desar com a rutina"))
                    }
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dismiss_workout_summary_button")
                ) {
                    Text(tr("Done", "Listo", "Fet"))
                }
            }
        }
    )
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
