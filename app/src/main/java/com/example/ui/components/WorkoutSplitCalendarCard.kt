package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SplitDayOfWeek
import com.example.model.WorkoutSplitWeek
import com.example.model.WorkoutTemplate
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedFullLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr

@Composable
fun WorkoutSplitCalendarCard(
    splitWeeks: List<WorkoutSplitWeek>,
    templates: List<WorkoutTemplate>,
    onCreateWeek: (copyFromWeek: WorkoutSplitWeek?) -> Unit,
    onAssignDay: (week: WorkoutSplitWeek, day: SplitDayOfWeek, workoutName: String?) -> Unit,
    onDeleteWeek: (weekId: String, label: String) -> Unit,
    onStartTemplate: (WorkoutTemplate) -> Unit,
    onRequestCreateRoutine: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedWeekId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingDayTarget by remember { mutableStateOf<Pair<WorkoutSplitWeek, SplitDayOfWeek>?>(null) }
    var confirmingDeleteWeek by remember { mutableStateOf<WorkoutSplitWeek?>(null) }
    var showAddWeekOptions by remember { mutableStateOf(false) }

    val sortedWeeks = remember(splitWeeks) { splitWeeks.sortedBy { it.weekNumber } }
    val activeWeek = remember(sortedWeeks, selectedWeekId) {
        sortedWeeks.firstOrNull { it.id == selectedWeekId } ?: sortedWeeks.firstOrNull()
    }
    val todayDay = remember { SplitDayOfWeek.today() }
    val templatesByNameLower = remember(templates) {
        templates.associateBy { it.name.trim().lowercase() }
    }

    fun localizedWeekLabel(week: WorkoutSplitWeek): String =
        lang.pick("Week ${week.weekNumber}", "Semana ${week.weekNumber}", "Setmana ${week.weekNumber}")

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    TelemetryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = tr("Weekly Split Calendar", "Calendario semanal", "Calendari setmanal"),
                subtitle = if (activeWeek != null) {
                    lang.pick(
                        "${activeWeek.trainingDaysCount} training · ${7 - activeWeek.trainingDaysCount} rest days",
                        "${activeWeek.trainingDaysCount} de entreno · ${7 - activeWeek.trainingDaysCount} de descanso",
                        "${activeWeek.trainingDaysCount} d'entrenament · ${7 - activeWeek.trainingDaysCount} de descans"
                    )
                } else {
                    tr(
                        "Distribute your workouts across Mon–Sun",
                        "Distribuye tus entrenos de lunes a domingo",
                        "Distribueix els entrenaments de dilluns a diumenge"
                    )
                },
                icon = Icons.Default.CalendarMonth,
                modifier = Modifier.weight(1f)
            )
            if (activeWeek != null) {
                IconButton(
                    onClick = { confirmingDeleteWeek = activeWeek },
                    modifier = Modifier.testTag("delete_split_week_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = lang.pick(
                            "Delete ${localizedWeekLabel(activeWeek)}",
                            "Eliminar ${localizedWeekLabel(activeWeek)}",
                            "Elimina ${localizedWeekLabel(activeWeek)}"
                        ),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (sortedWeeks.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr(
                            "Build a 1 to 3+ week training split",
                            "Crea una rutina semanal de 1 a 3+ semanas",
                            "Crea una rutina setmanal d'1 a 3+ setmanes"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "Assign your created workouts to specific days of the week and add extra weeks for rotating splits.",
                            "Asigna tus entrenamientos a días concretos de la semana y añade más semanas para rotaciones.",
                            "Assigna els teus entrenaments a dies concrets de la setmana i afegeix més setmanes per a rotacions."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onCreateWeek(null) },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("create_first_split_week_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Create Week 1 Split", "Crear Semana 1", "Crea Setmana 1"))
                    }
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(sortedWeeks, key = { it.id }) { week ->
                    val isSelected = week.id == activeWeek?.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedWeekId = week.id },
                        shape = RoundedCornerShape(4.dp),
                        colors = chipColors,
                        label = {
                            Text(
                                text = localizedWeekLabel(week),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("split_week_tab_${week.weekNumber}")
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            if (activeWeek != null && activeWeek.trainingDaysCount > 0) {
                                showAddWeekOptions = true
                            } else {
                                onCreateWeek(null)
                            }
                        },
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("add_split_week_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tr("Add Week", "Añadir semana", "Afegeix setmana"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (activeWeek != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitDayOfWeek.entries.forEach { day ->
                        val assignedName = activeWeek.workoutForDay(day)
                        val matchedTemplate = assignedName?.let { templatesByNameLower[it.lowercase()] }
                        val isToday = day == todayDay

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (assignedName != null) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isToday) 1.5.dp else 1.dp,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { editingDayTarget = activeWeek to day }
                                .testTag("split_day_${activeWeek.weekNumber}_${day.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isToday) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = if (isToday) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.width(50.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = day.localizedShortLabel(lang).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isToday) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else if (assignedName != null) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                        if (isToday) {
                                            Text(
                                                text = tr("TODAY", "HOY", "AVUI"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    if (assignedName != null) {
                                        Text(
                                            text = assignedName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = if (matchedTemplate != null) {
                                            val exLabel = lang.pick("exercises", "ejercicios", "exercicis")
                                            "${matchedTemplate.focusTag} · ${matchedTemplate.exercises.size} $exLabel"
                                        } else {
                                            tr("Tap to change workout", "Pulsa para cambiar de rutina", "Toca per canviar de rutina")
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Hotel,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = tr("Rest Day", "Día de descanso", "Dia de descans"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = tr("Tap to assign workout", "Pulsa para asignar entreno", "Toca per assignar entrenament"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                        )
                                    }
                                }

                                if (matchedTemplate != null) {
                                    IconButton(
                                        onClick = { onStartTemplate(matchedTemplate) },
                                        modifier = Modifier.testTag("start_split_day_${day.key}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = lang.pick(
                                                "Start ${matchedTemplate.name}",
                                                "Empezar ${matchedTemplate.name}",
                                                "Inicia ${matchedTemplate.name}"
                                            ),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val dayTarget = editingDayTarget
    if (dayTarget != null) {
        val (week, day) = dayTarget
        val currentAssigned = week.workoutForDay(day)
        val dayFull = day.localizedFullLabel(lang)
        AlertDialog(
            onDismissRequest = { editingDayTarget = null },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("${localizedWeekLabel(week)} · $dayFull") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (templates.isEmpty()) {
                        Text(
                            text = lang.pick(
                                "You haven't created any workout routines yet. Create a routine first, then assign it to $dayFull.",
                                "Aún no has creado ninguna rutina. Crea una rutina primero y luego asígnala al $dayFull.",
                                "Encara no has creat cap rutina. Crea primer una rutina i després assigna-la a $dayFull."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                editingDayTarget = null
                                onRequestCreateRoutine()
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Create Workout Routine", "Crear rutina", "Crea rutina"))
                        }
                    } else {
                        Text(
                            text = lang.pick(
                                "Choose a routine for $dayFull or set as a Rest Day:",
                                "Elige una rutina para el $dayFull o márcalo como descanso:",
                                "Tria una rutina per a $dayFull o marca'l com a dia de descans:"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        templates.forEach { tpl ->
                            val isChosen = currentAssigned?.equals(tpl.name, ignoreCase = true) == true
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isChosen) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onAssignDay(week, day, tpl.name)
                                        editingDayTarget = null
                                    }
                                    .testTag("assign_template_${tpl.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        val exWord = lang.pick("exercises", "ejercicios", "exercicis")
                                        Text(
                                            text = "${tpl.focusTag} · ${tpl.exercises.size} $exWord",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = tr("Selected", "Seleccionado", "Seleccionat"),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        OutlinedButton(
                            onClick = {
                                onAssignDay(week, day, null)
                                editingDayTarget = null
                            },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assign_rest_day_button")
                        ) {
                            Icon(Icons.Default.Hotel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Set as Rest Day", "Marcar como descanso", "Marca com a descans"))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingDayTarget = null }) { Text(tr("Close", "Cerrar", "Tanca")) }
            }
        )
    }

    if (showAddWeekOptions && activeWeek != null) {
        val nextNum = (1..52).firstOrNull { n -> sortedWeeks.none { it.weekNumber == n } } ?: (sortedWeeks.size + 1)
        val activeLabel = localizedWeekLabel(activeWeek)
        AlertDialog(
            onDismissRequest = { showAddWeekOptions = false },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    lang.pick("Add Week $nextNum Split", "Añadir Semana $nextNum", "Afegeix Setmana $nextNum")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lang.pick(
                            "Start Week $nextNum with a blank Mon–Sun calendar, or copy $activeLabel's schedule and adjust specific days.",
                            "Empieza la Semana $nextNum en blanco o duplica la planificación de $activeLabel para ajustar días concretos.",
                            "Comença la Setmana $nextNum en blanc o duplica la planificació de $activeLabel per ajustar dies concrets."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showAddWeekOptions = false
                            onCreateWeek(activeWeek)
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_week_copy_current_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(lang.pick("Copy $activeLabel Split", "Copiar $activeLabel", "Copia $activeLabel"))
                    }
                    OutlinedButton(
                        onClick = {
                            showAddWeekOptions = false
                            onCreateWeek(null)
                        },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_week_blank_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(lang.pick("Start Empty Week $nextNum", "Empezar Semana $nextNum vacía", "Comença Setmana $nextNum buida"))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddWeekOptions = false }) { Text(tr("Cancel", "Cancelar", "Cancel·la")) }
            }
        )
    }

    val weekToDelete = confirmingDeleteWeek
    if (weekToDelete != null) {
        val delLabel = localizedWeekLabel(weekToDelete)
        AlertDialog(
            onDismissRequest = { confirmingDeleteWeek = null },
            shape = RoundedCornerShape(8.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(lang.pick("Delete $delLabel?", "¿Eliminar $delLabel?", "Vols eliminar $delLabel?")) },
            text = {
                Text(
                    lang.pick(
                        "This removes the $delLabel calendar schedule. Your saved workout routines and workout history will not be affected.",
                        "Esto elimina el calendario de $delLabel. Tus rutinas guardadas y tu historial de entrenamientos no se verán afectados.",
                        "Això elimina el calendari de $delLabel. Les rutines desades i l'historial d'entrenaments no es veuran afectats."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingDeleteWeek = null
                        if (selectedWeekId == weekToDelete.id) {
                            selectedWeekId = sortedWeeks.firstOrNull { it.id != weekToDelete.id }?.id
                        }
                        onDeleteWeek(weekToDelete.id, delLabel)
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_split_week_button")
                ) {
                    Text(tr("Delete Week", "Eliminar semana", "Elimina setmana"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDeleteWeek = null }) { Text(tr("Cancel", "Cancelar", "Cancel·la")) }
            }
        )
    }
}
