package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.model.SetSubEntry
import com.example.model.WorkoutSetType
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedAddSubEntryLabel
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.localizedSubEntryPrefix
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale

@Composable
fun setTypeAccentColor(type: WorkoutSetType): Color {
    val telemetry = LocalTelemetryColors.current
    return when (type) {
        WorkoutSetType.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
        WorkoutSetType.DROPSET -> telemetry.carbs
        WorkoutSetType.REST_PAUSE -> MaterialTheme.colorScheme.tertiary
        WorkoutSetType.SUPERSET -> MaterialTheme.colorScheme.primary
    }
}

fun setTypeIcon(type: WorkoutSetType): ImageVector = when (type) {
    WorkoutSetType.NORMAL -> Icons.Default.Bolt
    WorkoutSetType.DROPSET -> Icons.Default.TrendingDown
    WorkoutSetType.REST_PAUSE -> Icons.Default.PauseCircleOutline
    WorkoutSetType.SUPERSET -> Icons.Default.Link
}

@Composable
fun SetTypeBadgeChip(
    setType: WorkoutSetType,
    subEntryCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val accent = setTypeAccentColor(setType)
    val isCompound = setType != WorkoutSetType.NORMAL
    val totalParts = (1 + subEntryCount).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompound) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 36.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isCompound) {
                Icon(
                    imageVector = setTypeIcon(setType),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = if (isCompound) {
                    "${setType.localizedShortLabel(lang)} · $totalParts"
                } else {
                    setType.localizedShortLabel(lang)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isCompound) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = tr("Change set type", "Cambiar tipo de serie", "Canviar tipus de sèrie"),
                tint = if (isCompound) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun SetTypePickerDialog(
    title: String,
    selectedType: WorkoutSetType,
    onSelect: (WorkoutSetType) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = tr(
                        "Dropsets, rest-pause, and supersets count as 1 set with multiple weight/rep stages inside.",
                        "Dropsets, rest-pause y superseries cuentan como 1 serie con varios pesos y reps dentro.",
                        "Dropsets, rest-pause i supersèries compten com 1 sèrie amb diversos pesos i reps a dins."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkoutSetType.entries.forEach { option ->
                    val isSelected = option == selectedType
                    val accent = if (option == WorkoutSetType.NORMAL) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        setTypeAccentColor(option)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onSelect(option) }
                            .testTag("set_type_option_${option.name.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(
                                    imageVector = setTypeIcon(option),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.localizedLabel(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = option.localizedDescription(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = tr("Selected", "Seleccionado", "Seleccionat"),
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close", "Cerrar", "Tancar"))
            }
        }
    )
}

@Composable
fun CompoundSubSetsEditor(
    keyPrefix: String,
    setType: WorkoutSetType,
    parentWeightKg: Double,
    parentReps: Int,
    subSets: List<SetSubEntry>,
    onUpdateSubSet: (subIndex: Int, weightKg: Double, reps: Int, exerciseName: String) -> Unit,
    onAddSubSet: () -> Unit,
    onRemoveSubSet: (subIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (setType == WorkoutSetType.NORMAL) return
    val lang = LocalAppLanguage.current
    val accent = setTypeAccentColor(setType)
    val totalParts = 1 + subSets.size
    val combinedVolume = (parentWeightKg.coerceAtLeast(0.0) * parentReps.coerceAtLeast(0)) +
        subSets.sumOf { it.weightKg.coerceAtLeast(0.0) * it.reps.coerceAtLeast(0) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sharp vertical structural bar linking all sub-sets into this 1 counted set
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(1.dp))
                .background(accent)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lang.pick(
                        en = "${setType.localizedLabel(lang)} · Counts as 1 set ($totalParts parts)",
                        es = "${setType.localizedLabel(lang)} · Cuenta como 1 serie ($totalParts partes)",
                        ca = "${setType.localizedLabel(lang)} · Compta com 1 sèrie ($totalParts parts)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                if (combinedVolume > 0.0) {
                    Text(
                        text = String.format(Locale.US, "%,.0f kg", combinedVolume),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            subSets.forEachIndexed { subIdx, sub ->
                val stepNum = subIdx + 2
                var subWeightStr by remember(keyPrefix, subSets.size, subIdx, sub.weightKg) {
                    mutableStateOf(
                        if (sub.weightKg % 1.0 == 0.0) sub.weightKg.toInt().toString()
                        else String.format(Locale.US, "%.1f", sub.weightKg)
                    )
                }
                var subRepsStr by remember(keyPrefix, subSets.size, subIdx, sub.reps) {
                    mutableStateOf(sub.reps.toString())
                }
                var subExerciseName by remember(keyPrefix, subSets.size, subIdx, sub.exerciseName) {
                    mutableStateOf(sub.exerciseName)
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (setType == WorkoutSetType.SUPERSET) {
                            OutlinedTextField(
                                value = subExerciseName,
                                onValueChange = { raw ->
                                    subExerciseName = raw
                                    onUpdateSubSet(subIdx, sub.weightKg, sub.reps, raw)
                                },
                                label = {
                                    Text(
                                        tr(
                                            "Paired exercise (optional)",
                                            "Ejercicio emparejado (opcional)",
                                            "Exercici emparellat (opcional)"
                                        )
                                    )
                                },
                                placeholder = {
                                    Text(
                                        tr(
                                            "e.g., Tricep Pushdown",
                                            "ej., Extensión de tríceps",
                                            "p. ex., Extensió de tríceps"
                                        )
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("${keyPrefix}_sub_name_$subIdx")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, accent)
                            ) {
                                Text(
                                    text = setType.localizedSubEntryPrefix(lang, stepNum),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }

                            OutlinedTextField(
                                value = subWeightStr,
                                onValueChange = { raw ->
                                    subWeightStr = raw
                                    val w = raw.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 1000.0)
                                        ?: sub.weightKg
                                    onUpdateSubSet(subIdx, w, sub.reps, sub.exerciseName)
                                },
                                label = { Text("kg") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${keyPrefix}_sub_weight_$subIdx")
                            )

                            OutlinedTextField(
                                value = subRepsStr,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }
                                    subRepsStr = digits
                                    val r = digits.toIntOrNull()?.coerceIn(0, 200) ?: sub.reps
                                    onUpdateSubSet(subIdx, sub.weightKg, r, sub.exerciseName)
                                },
                                label = { Text("Reps") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("${keyPrefix}_sub_reps_$subIdx")
                            )

                            IconButton(
                                onClick = { onRemoveSubSet(subIdx) },
                                modifier = Modifier.testTag("${keyPrefix}_sub_remove_$subIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr(
                                        "Remove ${setType.localizedSubEntryPrefix(lang, stepNum)}",
                                        "Quitar ${setType.localizedSubEntryPrefix(lang, stepNum)}",
                                        "Treure ${setType.localizedSubEntryPrefix(lang, stepNum)}"
                                    ),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (subSets.size < 6) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clickable(onClick = onAddSubSet)
                        .testTag("${keyPrefix}_add_sub")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = setType.localizedAddSubEntryLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}
