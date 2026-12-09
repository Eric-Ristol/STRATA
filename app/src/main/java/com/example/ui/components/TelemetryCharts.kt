package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DayComplianceSnapshot
import com.example.model.MetabolicEngine
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedShortDayLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import com.example.ui.theme.LocalTelemetryColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class WeightChartPoint(
    val dateIso: String,
    val label: String,
    val weightKg: Double
)

data class VolumeChartPoint(
    val dateIso: String,
    val label: String,
    val sessionName: String,
    val volumeKg: Double,
    val sets: Int,
    val detailSubtitle: String? = null,
    val deltaKg: Double? = null,
    val deltaPct: Double? = null
)

data class CalorieConsistencyPoint(
    val dateIso: String,
    val label: String,
    val proteinKcal: Float,
    val carbsKcal: Float,
    val fatKcal: Float,
    val totalKcal: Int,
    val isManualOnly: Boolean
)

@Composable
fun ProgressArcRing(
    progress: Float,
    centerValue: String,
    centerSubtitle: String,
    ringColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    sizeDp: Dp = 116.dp,
    strokeWidthDp: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 220f),
        label = "ring_sweep"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val strokePx = strokeWidthDp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val sweep = 270f * animatedProgress

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            if (sweep > 0.5f) {
                drawArc(
                    color = ringColor,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BodyWeightLineChart(
    points: List<WeightChartPoint>,
    averageWeightKg: Double?,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val minVal = points.minOf { it.weightKg }
    val maxVal = points.maxOf { it.weightKg }
    val span = (maxVal - minVal).coerceAtLeast(1.0)
    val yMin = minVal - span * 0.25
    val yMax = maxVal + span * 0.25

    Column(modifier = modifier.fillMaxWidth()) {
        // Interactive selected tooltip pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f kg", selected.weightKg),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (averageWeightKg != null) {
                val lang = LocalAppLanguage.current
                Text(
                    text = lang.pick(
                        en = String.format(Locale.US, "Avg %.2f kg", averageWeightKg),
                        es = String.format(Locale.US, "Media %.2f kg", averageWeightKg),
                        ca = String.format(Locale.US, "Mitj. %.2f kg", averageWeightKg)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryColor
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val usableW = size.width - 24f
                            val stepX = if (points.size > 1) usableW / (points.size - 1) else 0f
                            val nearest = points.indices.minByOrNull { idx ->
                                val x = if (points.size == 1) size.width / 2f else 12f + idx * stepX
                                abs(offset.x - x)
                            } ?: points.lastIndex
                            selectedIndex = nearest
                        }
                    }
            ) {
                val padH = 16.dp.toPx()
                val padV = 14.dp.toPx()
                val chartW = size.width - padH * 2
                val chartH = size.height - padV * 2

                // Horizontal grid lines
                for (i in 0..3) {
                    val y = padV + chartH * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padH, y),
                        end = Offset(size.width - padH, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Average dashed reference line
                if (averageWeightKg != null) {
                    val normAvg = ((averageWeightKg - yMin) / (yMax - yMin)).toFloat().coerceIn(0f, 1f)
                    val avgY = padV + chartH * (1f - normAvg)
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.85f),
                        start = Offset(padH, avgY),
                        end = Offset(size.width - padH, avgY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) size.width / 2f else padH + (idx.toFloat() / (points.size - 1)) * chartW
                    val normY = ((pt.weightKg - yMin) / (yMax - yMin)).toFloat().coerceIn(0f, 1f)
                    val y = padV + chartH * (1f - normY)
                    Offset(x, y)
                }

                if (coords.size > 1) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, padV + chartH)
                        lineTo(coords.first().x, padV + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.12f), primaryColor.copy(alpha = 0.0f)),
                            startY = padV,
                            endY = padV + chartH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }

                // Draw points & selected marker
                coords.forEachIndexed { idx, offset ->
                    val isSelected = idx == safeIndex
                    if (isSelected) {
                        drawLine(
                            color = primaryColor.copy(alpha = 0.4f),
                            start = Offset(offset.x, padV),
                            end = Offset(offset.x, padV + chartH),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    drawCircle(
                        color = surfaceColor,
                        radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                        center = offset
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = if (isSelected) 3.5.dp.toPx() else 2.5.dp.toPx(),
                        center = offset
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val lang = LocalAppLanguage.current
            Text(
                text = lang.pick(
                    en = String.format(Locale.US, "Range %.1f–%.1f kg", minVal, maxVal),
                    es = String.format(Locale.US, "Rango %.1f–%.1f kg", minVal, maxVal),
                    ca = String.format(Locale.US, "Rang %.1f–%.1f kg", minVal, maxVal)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WorkoutVolumeBarChart(
    points: List<VolumeChartPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]

    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val barColor = MaterialTheme.colorScheme.secondary
    val selectedBarColor = MaterialTheme.colorScheme.primary
    val avgLineColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVolume = max(points.maxOf { it.volumeKg }, 100.0)
    val avgVolume = points.map { it.volumeKg }.average()

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected.sessionName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selected.detailSubtitle ?: lang.pick(
                            en = "${selected.label} • ${selected.sets} sets completed",
                            es = "${selected.label} • ${selected.sets} series completadas",
                            ca = "${selected.label} • ${selected.sets} sèries completades"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "%,.0f kg", selected.volumeKg),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val deltaKg = selected.deltaKg
                    if (deltaKg != null) {
                        val sign = if (deltaKg >= 0) "+" else ""
                        val pctPart = selected.deltaPct?.let { pct ->
                            String.format(Locale.US, " (%s%.1f%%)", if (pct >= 0) "+" else "", pct)
                        } ?: ""
                        val deltaColor = when {
                            deltaKg > 0.5 -> telemetry.complianceGood
                            deltaKg < -0.5 -> telemetry.carbs
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = String.format(Locale.US, "%s%,.0f kg%s", sign, deltaKg, pctPart),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = deltaColor
                        )
                    } else {
                        Text(
                            text = tr("Baseline", "Referencia", "Referència"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slotW = size.width / points.size.coerceAtLeast(1)
                        val idx = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = idx
                    }
                }
        ) {
            val padV = 10.dp.toPx()
            val chartH = size.height - padV * 2
            for (i in 0..3) {
                val y = padV + chartH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size > 1 && avgVolume > 0.0) {
                val avgRatio = (avgVolume / maxVolume).toFloat().coerceIn(0.05f, 1f)
                val avgY = padV + chartH * (1f - avgRatio)
                drawLine(
                    color = avgLineColor.copy(alpha = 0.7f),
                    start = Offset(0f, avgY),
                    end = Offset(size.width, avgY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            val slotW = size.width / points.size.coerceAtLeast(1)
            val barW = min(slotW * 0.54f, 32.dp.toPx())
            val centers = mutableListOf<Offset>()

            points.forEachIndexed { idx, pt ->
                val ratio = (pt.volumeKg / maxVolume).toFloat().coerceIn(0.05f, 1f)
                val barH = chartH * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = padV + (chartH - barH)
                val active = idx == safeIndex
                drawRoundRect(
                    color = if (active) selectedBarColor else barColor.copy(alpha = 0.72f),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                centers.add(Offset(left + barW / 2f, top))
            }

            if (centers.size > 1) {
                val trend = Path().apply {
                    moveTo(centers.first().x, centers.first().y)
                    for (i in 1 until centers.size) {
                        lineTo(centers[i].x, centers[i].y)
                    }
                }
                drawPath(
                    path = trend,
                    color = selectedBarColor.copy(alpha = 0.6f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                centers.forEachIndexed { idx, c ->
                    drawCircle(
                        color = if (idx == safeIndex) selectedBarColor else selectedBarColor.copy(alpha = 0.7f),
                        radius = if (idx == safeIndex) 4.dp.toPx() else 2.5.dp.toPx(),
                        center = c
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        if (points.size <= 6) {
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEachIndexed { idx, pt ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == safeIndex) selectedBarColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = lang.pick(
                        en = String.format(Locale.US, "Avg %,.0f kg · Peak %,.0f kg", avgVolume, maxVolume),
                        es = String.format(Locale.US, "Media %,.0f kg · Máx. %,.0f kg", avgVolume, maxVolume),
                        ca = String.format(Locale.US, "Mitj. %,.0f kg · Màx. %,.0f kg", avgVolume, maxVolume)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CalorieMacroConsistencyChart(
    points: List<CalorieConsistencyPoint>,
    targetKcal: Int,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]

    val telemetry = LocalTelemetryColors.current
    val targetLineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxScale = max(
        max(points.maxOf { it.totalKcal }, targetKcal) * 1.15f,
        1500f
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.label}: ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${selected.totalKcal} kcal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            val lang = LocalAppLanguage.current
            Text(
                text = lang.pick(
                    en = "Target: $targetKcal kcal",
                    es = "Objetivo: $targetKcal kcal",
                    ca = "Objectiu: $targetKcal kcal"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = targetLineColor,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slotW = size.width / points.size.coerceAtLeast(1)
                        selectedIndex = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                    }
                }
        ) {
            val padV = 10.dp.toPx()
            val chartH = size.height - padV * 2

            for (i in 0..3) {
                val y = padV + chartH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // +/-10% compliance band around targetKcal
            val bandTopY = padV + chartH * (1f - ((targetKcal * 1.10f) / maxScale).coerceIn(0f, 1f))
            val bandBotY = padV + chartH * (1f - ((targetKcal * 0.90f) / maxScale).coerceIn(0f, 1f))
            drawRect(
                color = targetLineColor.copy(alpha = 0.08f),
                topLeft = Offset(0f, bandTopY),
                size = Size(size.width, (bandBotY - bandTopY).coerceAtLeast(2f))
            )

            val slotW = size.width / points.size.coerceAtLeast(1)
            val barW = min(slotW * 0.56f, 24.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val left = idx * slotW + (slotW - barW) / 2f
                val alpha = if (idx == safeIndex) 1f else 0.72f
                val baseBottom = padV + chartH

                if (pt.totalKcal <= 0) {
                    drawRoundRect(
                        color = gridColor,
                        topLeft = Offset(left, baseBottom - 4.dp.toPx()),
                        size = Size(barW, 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                } else if (pt.isManualOnly) {
                    val h = (pt.totalKcal / maxScale).coerceIn(0.03f, 1f) * chartH
                    drawRoundRect(
                        color = targetLineColor.copy(alpha = alpha),
                        topLeft = Offset(left, baseBottom - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                } else {
                    val macroSum = (pt.proteinKcal + pt.carbsKcal + pt.fatKcal).coerceAtLeast(1f)
                    val totalH = (pt.totalKcal / maxScale).coerceIn(0.03f, 1f) * chartH
                    val pH = totalH * (pt.proteinKcal / macroSum)
                    val cH = totalH * (pt.carbsKcal / macroSum)
                    val fH = totalH * (pt.fatKcal / macroSum)

                    var cursorY = baseBottom
                    // Protein bottom
                    cursorY -= pH
                    drawRect(
                        color = telemetry.protein.copy(alpha = alpha),
                        topLeft = Offset(left, cursorY),
                        size = Size(barW, pH)
                    )
                    // Carbs middle
                    cursorY -= cH
                    drawRect(
                        color = telemetry.carbs.copy(alpha = alpha),
                        topLeft = Offset(left, cursorY),
                        size = Size(barW, cH)
                    )
                    // Fat top
                    cursorY -= fH
                    drawRoundRect(
                        color = telemetry.fat.copy(alpha = alpha),
                        topLeft = Offset(left, cursorY),
                        size = Size(barW, fH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }

            // Target kcal dashed line
            val targetY = padV + chartH * (1f - (targetKcal / maxScale).coerceIn(0f, 1f))
            drawLine(
                color = targetLineColor,
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = telemetry.protein, label = tr("Protein", "Proteína", "Proteïna"))
            ChartLegendDot(color = telemetry.carbs, label = tr("Carbs", "Carbos", "Carbs"))
            ChartLegendDot(color = telemetry.fat, label = tr("Fat", "Grasas", "Greixos"))
            ChartLegendDot(color = targetLineColor, label = tr("Target", "Objetivo", "Objectiu"))
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ComplianceMatrixGrid(
    days: List<DayComplianceSnapshot>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val telemetry = LocalTelemetryColors.current
    val todayIso = remember { MetabolicEngine.todayIso() }
    val inactiveColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val pillars = listOf(
        tr("Weight", "Peso", "Pes") to { d: DayComplianceSnapshot -> d.weightLogged },
        tr("Diet ±12%", "Dieta ±12%", "Dieta ±12%") to { d: DayComplianceSnapshot -> d.caloriesOnTarget },
        tr("Steps", "Pasos", "Passos") to { d: DayComplianceSnapshot -> d.stepsHit },
        tr("Workout", "Entreno", "Entreno") to { d: DayComplianceSnapshot -> d.workoutCompleted }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(72.dp))
            days.forEach { day ->
                val isToday = day.dateIso == todayIso
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = localizedShortDayLabel(day.dateIso, lang).take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        pillars.forEachIndexed { idx, (label, predicate) ->
            val dotColor = when (idx) {
                0 -> MaterialTheme.colorScheme.primary
                1 -> telemetry.complianceGood
                2 -> telemetry.carbs
                else -> telemetry.protein
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(72.dp)
                )
                days.forEach { day ->
                    val hit = predicate(day)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (hit) dotColor else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (hit) dotColor else outlineColor,
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}
