package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DailyLog
import com.example.model.MetabolicEngine
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDate
import com.example.ui.i18n.localizedShortDayLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import java.util.Locale

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(accentColor)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

private data class MaskRevealMetrics(
    val enterEased: Float,
    val exitEased: Float
)

private fun computeMaskRevealMetrics(
    listState: LazyListState,
    itemKey: Any,
    enableTopExit: Boolean
): MaskRevealMetrics {
    val layoutInfo = listState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return MaskRevealMetrics(enterEased = 1f, exitEased = 1f)

    val viewportStart = layoutInfo.viewportStartOffset.toFloat()
    val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
    val viewportHeight = (viewportEnd - viewportStart).coerceAtLeast(1f)
    val itemTop = itemInfo.offset.toFloat()
    val itemHeight = itemInfo.size.toFloat().coerceAtLeast(1f)

    // Progressive bottom-entry mask reveal: unmasks smoothly as the card enters the viewport
    val distanceFromBottom = viewportEnd - itemTop
    val revealSpan = minOf(itemHeight * 0.85f, viewportHeight * 0.38f).coerceAtLeast(1f)
    val atBottomEnd = !listState.canScrollForward && itemInfo.index >= layoutInfo.totalItemsCount - 2
    val rawEnter = if (atBottomEnd) {
        1f
    } else {
        (distanceFromBottom / revealSpan).coerceIn(0f, 1f)
    }
    // Cubic ease-out for tactile aperture unmasking
    val invEnter = 1f - rawEnter
    val enterEased = 1f - invEnter * invEnter * invEnter

    // Gentle top-edge recession when scrolling past the top of the viewport
    val exitEased = if (enableTopExit && itemTop < viewportStart) {
        val visiblePortion = (itemTop + itemHeight - viewportStart).coerceAtLeast(0f)
        val exitSpan = minOf(itemHeight * 0.7f, viewportHeight * 0.28f).coerceAtLeast(1f)
        val rawExit = (visiblePortion / exitSpan).coerceIn(0f, 1f)
        rawExit * rawExit * (3f - 2f * rawExit)
    } else {
        1f
    }

    return MaskRevealMetrics(enterEased = enterEased, exitEased = exitEased)
}

/**
 * Scroll-driven mask-reveal wrapper for LazyColumn cards.
 * Runs exclusively in the draw phase (graphicsLayer + drawWithContent) for zero-recomposition 60/120fps scrolling.
 */
@Composable
fun MaskRevealCard(
    listState: LazyListState,
    itemKey: Any,
    modifier: Modifier = Modifier,
    enableTopExit: Boolean = true,
    content: @Composable () -> Unit
) {
    val veilColor = MaterialTheme.colorScheme.background
    val clipPathObj = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val metrics = computeMaskRevealMetrics(listState, itemKey, enableTopExit)
                val enter = metrics.enterEased
                val exit = metrics.exitEased
                translationY = (1f - enter) * 26.dp.toPx()
                val scale = (0.955f + 0.045f * enter) * (0.97f + 0.03f * exit)
                scaleX = scale
                scaleY = scale
                alpha = (0.22f + 0.78f * enter) * (0.38f + 0.62f * exit)
            }
            .drawWithContent {
                val metrics = computeMaskRevealMetrics(listState, itemKey, enableTopExit)
                val enter = metrics.enterEased
                if (enter >= 0.995f) {
                    drawContent()
                } else {
                    val revealFraction = 0.08f + 0.92f * enter
                    val revealBottom = (size.height * revealFraction).coerceIn(1f, size.height)
                    val cornerPx = 8.dp.toPx()

                    clipPathObj.reset()
                    clipPathObj.addRoundRect(
                        RoundRect(
                            rect = Rect(0f, 0f, size.width, revealBottom),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                    )

                    clipPath(clipPathObj) {
                        this@drawWithContent.drawContent()
                        val veilHeight = minOf(56.dp.toPx(), revealBottom * 0.45f)
                        val veilTop = (revealBottom - veilHeight).coerceAtLeast(0f)
                        val veilAlpha = ((1f - enter) * 0.62f).coerceIn(0f, 0.62f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, veilColor.copy(alpha = veilAlpha)),
                                startY = veilTop,
                                endY = revealBottom
                            ),
                            topLeft = Offset(0f, veilTop),
                            size = Size(size.width, revealBottom - veilTop)
                        )
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(4.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentG: Double,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val fraction = if (targetG > 0) (currentG / targetG.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = 280f),
        label = "macro_progress"
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${currentG.toInt()}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "/${targetG}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (animatedFraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun DateNavigatorBar(
    dateIso: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isToday = dateIso == MetabolicEngine.todayIso()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("prev_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = tr("Previous day", "Día anterior", "Dia anterior"),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onJumpToday)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${localizedShortDayLabel(dateIso, lang)}, ${localizedShortDate(dateIso, lang)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isToday) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text(
                            text = tr("TODAY", "HOY", "AVUI"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier.testTag("next_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = tr("Next day", "Día siguiente", "Dia següent"),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    TelemetryCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun DailyCheckInDialog(
    dateIso: String,
    existingLog: DailyLog?,
    defaultWeightKg: Double,
    firstLogDateIso: String?,
    onDismiss: () -> Unit,
    onSave: (
        dateIso: String,
        weekNumber: Int,
        timeLabel: String?,
        weightKg: Double?,
        steps: Int?,
        manualKcal: Int?,
        fatigue: Int?,
        notes: String?
    ) -> Unit
) {
    val lang = LocalAppLanguage.current
    val computedWeekNumber = remember(dateIso, firstLogDateIso) {
        MetabolicEngine.naturalWeekNumber(dateIso = dateIso, firstLogDateIso = firstLogDateIso)
    }

    val currentTime = remember { MetabolicEngine.currentTimeLabel() }

    var weightText by remember(existingLog, dateIso) {
        mutableStateOf(
            existingLog?.weightKg?.let { String.format(Locale.US, "%.2f", it) }
                ?: String.format(Locale.US, "%.2f", defaultWeightKg)
        )
    }
    var timeText by remember(existingLog, dateIso) {
        mutableStateOf(existingLog?.timeLabel?.takeIf { it.isNotBlank() } ?: currentTime)
    }
    var fatigueRating by remember(existingLog, dateIso) {
        mutableIntStateOf(existingLog?.fatigue ?: 2)
    }
    var notesText by remember(existingLog, dateIso) {
        mutableStateOf(existingLog?.notes ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Daily Check-In", "Registro diario", "Registre diari"),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = lang.pick("Week $computedWeekNumber", "Semana $computedWeekNumber", "Setmana $computedWeekNumber"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${localizedShortDayLabel(dateIso, lang)}, ${localizedShortDate(dateIso, lang)} ($dateIso)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it; errorMsg = null },
                        label = { Text(tr("Weight (kg)", "Peso (kg)", "Pes (kg)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("checkin_weight_input")
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text(tr("Time", "Hora", "Hora")) },
                        placeholder = { Text(currentTime) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("checkin_time_input")
                    )
                }

                Column {
                    Text(
                        text = tr(
                            "Fatigue Level (1 = Fresh, 5 = Exhausted)",
                            "Nivel de fatiga (1 = Fresco, 5 = Agotado)",
                            "Nivell de fatiga (1 = Fresc, 5 = Esgotat)"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..5).forEach { level ->
                            FilterChip(
                                selected = fatigueRating == level,
                                onClick = { fatigueRating = level },
                                label = { Text("$level") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it.take(300) },
                    label = { Text(tr("Notes (optional)", "Notas (opcional)", "Notes (opcional)")) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val weightVal = weightText.trim().takeIf { it.isNotEmpty() }?.replace(",", ".")?.toDoubleOrNull()
                    if (weightText.isNotBlank() && (weightVal == null || weightVal !in 25.0..300.0)) {
                        errorMsg = lang.pick(
                            "Enter a valid body weight between 25 and 300 kg.",
                            "Introduce un peso corporal válido entre 25 y 300 kg.",
                            "Introdueix un pes corporal vàlid entre 25 i 300 kg."
                        )
                        return@Button
                    }
                    onSave(
                        dateIso,
                        computedWeekNumber,
                        timeText.trim().takeIf { it.isNotEmpty() } ?: currentTime,
                        weightVal,
                        existingLog?.steps,
                        null,
                        fatigueRating,
                        notesText.trim().takeIf { it.isNotEmpty() }
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_checkin_button")
            ) {
                Text(tr("Save Check-In", "Guardar registro", "Desa registre"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel", "Cancelar", "Cancel·la"))
            }
        }
    )
}
