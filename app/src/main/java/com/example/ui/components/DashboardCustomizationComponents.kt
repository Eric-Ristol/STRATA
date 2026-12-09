package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.DashboardCardType
import com.example.data.DashboardLayoutConfig
import com.example.model.SplitDayOfWeek
import com.example.model.WeeklyLogSummary
import com.example.model.WorkoutSession
import com.example.model.WorkoutSplitWeek
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import java.util.Locale

fun DashboardCardType.icon(): ImageVector = when (this) {
    DashboardCardType.DAILY_ENERGY -> Icons.Default.LocalFireDepartment
    DashboardCardType.QUICK_ACTIONS -> Icons.Default.Bolt
    DashboardCardType.EXECUTIVE_PULSE -> Icons.Default.ShowChart
    DashboardCardType.DAILY_STEPS -> Icons.AutoMirrored.Filled.DirectionsWalk
    DashboardCardType.COMPLIANCE_MATRIX -> Icons.Default.CheckCircle
    DashboardCardType.STRENGTH_MILESTONES -> Icons.Default.EmojiEvents
    DashboardCardType.TODAY_SPLIT -> Icons.Default.CalendarMonth
    DashboardCardType.RECENT_WORKOUTS -> Icons.Default.History
    DashboardCardType.WEEKLY_CHECKIN_PULSE -> Icons.Default.MonitorWeight
}

fun DashboardCardType.localizedTitle(lang: AppLanguage): String = when (this) {
    DashboardCardType.DAILY_ENERGY -> lang.pick("Daily Energy & Macros", "Energía diaria y macros", "Energia diària i macros")
    DashboardCardType.QUICK_ACTIONS -> lang.pick("Quick Actions Bar", "Barra de acciones rápidas", "Barra d'accions ràpides")
    DashboardCardType.EXECUTIVE_PULSE -> lang.pick("Weight Avg & 7D Adherence", "Media de peso y adherencia 7D", "Mitjana de pes i adherència 7D")
    DashboardCardType.DAILY_STEPS -> lang.pick("Daily Steps", "Pasos diarios", "Passos diaris")
    DashboardCardType.COMPLIANCE_MATRIX -> lang.pick("Compliance & Consistency", "Cumplimiento y constancia", "Compliment i constància")
    DashboardCardType.STRENGTH_MILESTONES -> lang.pick("Strength Milestones", "Hitos de fuerza", "Fites de força")
    DashboardCardType.TODAY_SPLIT -> lang.pick("Today's Training Split", "Rutina programada hoy", "Rutina programada avui")
    DashboardCardType.RECENT_WORKOUTS -> lang.pick("Recent Workouts", "Entrenamientos recientes", "Entrenaments recents")
    DashboardCardType.WEEKLY_CHECKIN_PULSE -> lang.pick("Weekly Check-In Averages", "Promedios semanales", "Mitjanes setmanals")
}

fun DashboardCardType.localizedSubtitle(lang: AppLanguage): String = when (this) {
    DashboardCardType.DAILY_ENERGY -> lang.pick("Calories ring, P/C/F bars & daily targets", "Anillo calórico, macros y objetivo diario", "Anell calòric, macros i objectiu diari")
    DashboardCardType.QUICK_ACTIONS -> lang.pick("Log weight, meal or start a session", "Registrar peso, comida o entrenar", "Registrar pes, àpat o entrenar")
    DashboardCardType.EXECUTIVE_PULSE -> lang.pick("2-column weight average and 7-day score", "Media de peso y adherencia semanal", "Mitjana de pes i adherència setmanal")
    DashboardCardType.DAILY_STEPS -> lang.pick("Step progress, Health Connect & manual log", "Progreso de pasos, Health Connect y registro", "Progrés de passos, Health Connect i registre")
    DashboardCardType.COMPLIANCE_MATRIX -> lang.pick("4-pillar breakdown and 7-day grid", "Resumen de 4 pilares y matriz de 7 días", "Resum de 4 pilars i matriu de 7 dies")
    DashboardCardType.STRENGTH_MILESTONES -> lang.pick("Searchable PR list and estimated 1RM", "Búsqueda de récords y 1RM estimado", "Cerca de rècords i 1RM estimat")
    DashboardCardType.TODAY_SPLIT -> lang.pick("Scheduled session for today from your split", "Sesión asignada para hoy en tu split", "Sessió assignada per avui al teu split")
    DashboardCardType.RECENT_WORKOUTS -> lang.pick("Last 3 logged sessions with tonnage", "Últimas 3 sesiones registradas y tonelaje", "Últimes 3 sessions registrades i tonatge")
    DashboardCardType.WEEKLY_CHECKIN_PULSE -> lang.pick("Latest week weight, steps, kcal & fatigue", "Peso, pasos, kcal y fatiga de la última semana", "Pes, passos, kcal i fatiga de l'última setmana")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardCustomizeSheet(
    config: DashboardLayoutConfig,
    onUpdateConfig: (DashboardLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val density = LocalDensity.current
    val spacingPx = with(density) { 8.dp.toPx() }
    var draggingCard by remember { mutableStateOf<DashboardCardType?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightsPx = remember { mutableStateMapOf<DashboardCardType, Int>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .testTag("dashboard_customize_sheet")
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("DASHBOARD LAYOUT", "DISEÑO DEL PANEL", "DISSENY DEL TAULER"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Customize Cards", "Personalizar tarjetas", "Personalitzar targetes"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = { onUpdateConfig(config.reset()) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_layout_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Reset", "Restablecer", "Restablir"))
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    "Drag the handle or tap arrows to reorder. Hide or add cards anytime.",
                    "Arrastra o usa las flechas para reordenar. Oculta o añade tarjetas cuando quieras.",
                    "Arrossega o usa les fletxes per reordenar. Amaga o afegeix targetes quan vulguis."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Card Lists
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Active / Visible Cards Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("VISIBLE ON DASHBOARD", "VISIBLES EN EL PANEL", "VISIBLES AL TAULER"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${config.visibleCards.size}/${DashboardCardType.entries.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (config.visibleCards.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    "All cards are currently hidden. Add cards from the list below.",
                                    "Todas las tarjetas están ocultas. Añade tarjetas desde la lista inferior.",
                                    "Totes les targetes estan amagades. Afegeix targetes des de la llista inferior."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        config.visibleCards.forEachIndexed { index, card ->
                            key(card.name) {
                                val isDragging = draggingCard == card
                                val currentIndex by rememberUpdatedState(index)
                                val currentConfig by rememberUpdatedState(config)
                                val currentOnUpdate by rememberUpdatedState(onUpdateConfig)

                                val elevation by animateDpAsState(
                                    targetValue = if (isDragging) 6.dp else 0.dp,
                                    label = "dashboard_card_drag_elevation"
                                )

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDragging) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isDragging) 1.5.dp else 1.dp,
                                        color = if (isDragging) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    shadowElevation = elevation,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .onSizeChanged { size ->
                                            itemHeightsPx[card] = size.height
                                        }
                                        .graphicsLayer {
                                            translationY = if (isDragging) dragOffsetY else 0f
                                            scaleX = if (isDragging) 1.015f else 1f
                                            scaleY = if (isDragging) 1.015f else 1f
                                        }
                                        .testTag("dashboard_visible_row_${card.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Drag handle (48dp touch target)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .pointerInput(card) {
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            draggingCard = card
                                                            dragOffsetY = 0f
                                                        },
                                                        onDragEnd = {
                                                            draggingCard = null
                                                            dragOffsetY = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggingCard = null
                                                            dragOffsetY = 0f
                                                        },
                                                        onVerticalDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetY += dragAmount

                                                            val idx = currentIndex
                                                            val list = currentConfig.visibleCards
                                                            val fallbackStep = (itemHeightsPx[card] ?: 140) + spacingPx

                                                            if (dragOffsetY > 0f && idx < list.lastIndex) {
                                                                val nextCard = list[idx + 1]
                                                                val nextStep = (itemHeightsPx[nextCard] ?: fallbackStep.toInt()) + spacingPx
                                                                if (dragOffsetY >= nextStep * 0.55f) {
                                                                    currentOnUpdate(currentConfig.moveCard(idx, idx + 1))
                                                                    dragOffsetY -= nextStep
                                                                }
                                                            } else if (dragOffsetY < 0f && idx > 0) {
                                                                val prevCard = list[idx - 1]
                                                                val prevStep = (itemHeightsPx[prevCard] ?: fallbackStep.toInt()) + spacingPx
                                                                if (dragOffsetY <= -prevStep * 0.55f) {
                                                                    currentOnUpdate(currentConfig.moveCard(idx, idx - 1))
                                                                    dragOffsetY += prevStep
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                                .testTag("dashboard_drag_${card.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DragHandle,
                                                contentDescription = lang.pick(
                                                    "Drag to reorder ${card.localizedTitle(lang)}",
                                                    "Arrastra para reordenar ${card.localizedTitle(lang)}",
                                                    "Arrossega per reordenar ${card.localizedTitle(lang)}"
                                                ),
                                                tint = if (isDragging) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        // Index badge
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (isDragging) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDragging) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = card.localizedTitle(lang),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = card.localizedSubtitle(lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = { onUpdateConfig(config.moveCardUp(card)) },
                                            enabled = index > 0,
                                            modifier = Modifier.testTag("dashboard_move_up_${card.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowUp,
                                                contentDescription = lang.pick(
                                                    "Move ${card.localizedTitle(lang)} up",
                                                    "Subir ${card.localizedTitle(lang)}",
                                                    "Pujar ${card.localizedTitle(lang)}"
                                                ),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onUpdateConfig(config.moveCardDown(card)) },
                                            enabled = index < config.visibleCards.lastIndex,
                                            modifier = Modifier.testTag("dashboard_move_down_${card.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = lang.pick(
                                                    "Move ${card.localizedTitle(lang)} down",
                                                    "Bajar ${card.localizedTitle(lang)}",
                                                    "Baixar ${card.localizedTitle(lang)}"
                                                ),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onUpdateConfig(config.hideCard(card)) },
                                            modifier = Modifier.testTag("dashboard_hide_${card.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VisibilityOff,
                                                contentDescription = lang.pick(
                                                    "Hide ${card.localizedTitle(lang)}",
                                                    "Ocultar ${card.localizedTitle(lang)}",
                                                    "Amagar ${card.localizedTitle(lang)}"
                                                ),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Hidden / Addable Cards Section
                val hiddenCards = config.hiddenCards
                if (hiddenCards.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("AVAILABLE TO ADD", "DISPONIBLES PARA AÑADIR", "DISPONIBLES PER AFEGIR"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${hiddenCards.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        hiddenCards.forEach { card ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_hidden_row_${card.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = card.icon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = card.localizedTitle(lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = card.localizedSubtitle(lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onUpdateConfig(config.addCard(card)) },
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dashboard_add_${card.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = tr("Add", "Añadir", "Afegir"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_layout_done_button")
            ) {
                Text(tr("Done", "Listo", "Fet"))
            }
        }
    }
}

@Composable
fun TodaySplitDashboardCard(
    splitWeeks: List<WorkoutSplitWeek>,
    onNavigateToWorkouts: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val today = remember { SplitDayOfWeek.today() }
    val activeWeek = splitWeeks.firstOrNull()
    val scheduledWorkout = activeWeek?.workoutForDay(today)

    TelemetryCard(accentColor = MaterialTheme.colorScheme.secondary) {
        SectionHeader(
            title = tr("Today's Training Split", "Rutina programada hoy", "Rutina programada avui"),
            subtitle = activeWeek?.let { week ->
                lang.pick(
                    en = "${today.fullLabel} · ${week.label}",
                    es = "${localizedDayName(today, lang)} · ${week.label}",
                    ca = "${localizedDayName(today, lang)} · ${week.label}"
                )
            } ?: tr("Weekly schedule", "Plan semanal", "Pla setmanal"),
            icon = Icons.Default.CalendarMonth,
            actionLabel = tr("Train", "Entrenar", "Entrenar"),
            onActionClick = onNavigateToWorkouts
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))

        if (activeWeek == null) {
            Text(
                text = tr(
                    "No weekly split configured yet. Create a split inside Workouts to see today's session here.",
                    "Aún no tienes un split semanal. Crea uno en Entrenos para ver aquí la sesión de hoy.",
                    "Encara no tens un split setmanal. Crea'n un a Entrenos per veure aquí la sessió d'avui."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (scheduledWorkout != null) {
                            tr("SCHEDULED SESSION", "SESIÓN PROGRAMADA", "SESSIÓ PROGRAMADA")
                        } else {
                            tr("RECOVERY DAY", "DÍA DE DESCANSO", "DIA DE DESCANS")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = scheduledWorkout ?: tr("Rest & Recovery", "Descanso y recuperación", "Descans i recuperació"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (scheduledWorkout != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = lang.pick(
                            en = "${activeWeek.trainingDaysCount}d/wk",
                            es = "${activeWeek.trainingDaysCount}d/sem",
                            ca = "${activeWeek.trainingDaysCount}d/setm"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RecentWorkoutsDashboardCard(
    sessions: List<WorkoutSession>,
    onNavigateToWorkouts: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val recent = remember(sessions) {
        sessions.sortedByDescending { it.dateIso }.take(3)
    }

    TelemetryCard {
        SectionHeader(
            title = tr("Recent Workouts", "Entrenamientos recientes", "Entrenaments recents"),
            subtitle = if (sessions.isEmpty()) {
                tr("Latest logged training sessions", "Últimas sesiones registradas", "Últimes sessions registrades")
            } else {
                lang.pick(
                    en = "Last ${recent.size} of ${sessions.size} sessions",
                    es = "Últimas ${recent.size} de ${sessions.size} sesiones",
                    ca = "Últimes ${recent.size} de ${sessions.size} sessions"
                )
            },
            icon = Icons.Default.FitnessCenter,
            actionLabel = tr("All", "Todos", "Tots"),
            onActionClick = onNavigateToWorkouts
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))

        if (recent.isEmpty()) {
            Text(
                text = tr(
                    "No workouts logged yet. Complete a session to track tonnage and set volume here.",
                    "Aún no hay entrenamientos registrados. Completa una sesión para ver aquí tu volumen.",
                    "Encara no hi ha entrenaments registrats. Completa una sessió per veure aquí el teu volum."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { session ->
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
                                    text = session.templateName.ifBlank { tr("Workout", "Entreno", "Entreno") },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${localizedShortDate(session.dateIso, lang)} · ${session.completedSets} ${tr("sets", "series", "sèries")} · ${session.durationMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "%,.0f kg", session.totalVolumeKg),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyCheckInSummaryDashboardCard(
    latestWeek: WeeklyLogSummary?,
    onOpenCheckIn: () -> Unit
) {
    val lang = LocalAppLanguage.current

    TelemetryCard {
        SectionHeader(
            title = tr("Weekly Check-In Averages", "Promedios semanales", "Mitjanes setmanals"),
            subtitle = if (latestWeek != null) {
                lang.pick(
                    en = "Week ${latestWeek.weekNumber} · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}",
                    es = "Semana ${latestWeek.weekNumber} · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}",
                    ca = "Setmana ${latestWeek.weekNumber} · ${localizedShortDate(latestWeek.startDateIso, lang)}–${localizedShortDate(latestWeek.endDateIso, lang)}"
                )
            } else {
                tr("Weekly weight, steps, kcal & fatigue", "Peso, pasos, kcal y fatiga semanal", "Pes, passos, kcal i fatiga setmanal")
            },
            icon = Icons.Default.MonitorWeight,
            actionLabel = tr("Check In", "Registrar", "Registrar"),
            onActionClick = onOpenCheckIn
        )
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))

        if (latestWeek == null) {
            Text(
                text = tr(
                    "Log your weight, steps, or fatigue to populate your weekly check-in averages.",
                    "Registra peso, pasos o fatiga para calcular tus promedios semanales.",
                    "Registra pes, passos o fatiga per calcular les teves mitjanes setmanals."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeeklyPulseStatCell(
                    label = tr("WEIGHT", "PESO", "PES"),
                    value = latestWeek.avgWeightKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                WeeklyPulseStatCell(
                    label = tr("STEPS", "PASOS", "PASSOS"),
                    value = latestWeek.avgSteps?.let { String.format(Locale.US, "%,d", it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                WeeklyPulseStatCell(
                    label = tr("KCAL", "KCAL", "KCAL"),
                    value = latestWeek.avgKcal?.let { "$it" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                WeeklyPulseStatCell(
                    label = tr("FATIGUE", "FATIGA", "FATIGA"),
                    value = latestWeek.avgFatigue?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeeklyPulseStatCell(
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
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun localizedDayName(day: SplitDayOfWeek, lang: AppLanguage): String = when (day) {
    SplitDayOfWeek.MON -> lang.pick("Monday", "Lunes", "Dilluns")
    SplitDayOfWeek.TUE -> lang.pick("Tuesday", "Martes", "Dimarts")
    SplitDayOfWeek.WED -> lang.pick("Wednesday", "Miércoles", "Dimecres")
    SplitDayOfWeek.THU -> lang.pick("Thursday", "Jueves", "Dijous")
    SplitDayOfWeek.FRI -> lang.pick("Friday", "Viernes", "Divendres")
    SplitDayOfWeek.SAT -> lang.pick("Saturday", "Sábado", "Dissabte")
    SplitDayOfWeek.SUN -> lang.pick("Sunday", "Domingo", "Diumenge")
}
