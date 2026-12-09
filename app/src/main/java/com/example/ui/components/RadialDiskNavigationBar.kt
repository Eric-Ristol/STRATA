package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.localizedShortLabel
import com.example.ui.i18n.pick
import com.example.ui.i18n.tr
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Primary navigation destinations reachable via the expanding radial disk menu.
 */
enum class DiskNavDestination(
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val angleDegrees: Double
) {
    DASHBOARD(
        label = "Dashboard",
        shortLabel = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        angleDegrees = -160.0
    ),
    DIET(
        label = "Diet",
        shortLabel = "Diet",
        selectedIcon = Icons.Filled.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant,
        angleDegrees = -125.0
    ),
    AI_BUDDY(
        label = "AI Buddy",
        shortLabel = "AI Buddy",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        angleDegrees = -90.0
    ),
    WORKOUT(
        label = "Workout",
        shortLabel = "Workout",
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        angleDegrees = -55.0
    ),
    BODY_WEIGHT(
        label = "Body Weight",
        shortLabel = "Weight",
        selectedIcon = Icons.Filled.MonitorWeight,
        unselectedIcon = Icons.Outlined.MonitorWeight,
        angleDegrees = -20.0
    )
}

/**
 * Floating press-hold-and-slide expanding disk navigation overlay.
 *
 * - Compact resting state: a tactile circular disk anchored at bottom center displaying
 *   the active screen's icon and compact label pill. Only the disk intercepts touches so
 *   content behind it remains completely scrollable and tappable.
 * - Press & Hold: smoothly expands into an ergonomic semicircular radial fan above the disk.
 * - Slide: gliding the thumb outward selects the nearest destination with crisp haptic ticks,
 *   a live directional glow beam, and scale/label emphasis.
 * - Release: switches to the hovered screen and collapses immediately back into the compact disk.
 *   Releasing near the center deadzone cancels cleanly without switching.
 * - Quick Tap: shows a subtle auto-dismissing "Hold & slide to switch" hint for discoverability.
 */
@Composable
fun RadialDiskNavigationOverlay(
    currentDestination: DiskNavDestination,
    onSelectDestination: (DiskNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val lang = LocalAppLanguage.current

    var isExpanded by remember { mutableStateOf(false) }
    var hoveredDestination by remember { mutableStateOf<DiskNavDestination?>(null) }
    var dragVectorPx by remember { mutableStateOf(Offset.Zero) }
    var showTapHint by remember { mutableStateOf(false) }

    val latestOnSelect by rememberUpdatedState(onSelectDestination)
    val latestCurrent by rememberUpdatedState(currentDestination)

    LaunchedEffect(showTapHint) {
        if (showTapHint) {
            delay(2200L)
            showTapHint = false
        }
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 440f
        ),
        label = "disk_expand_progress"
    )

    val diskScale by animateFloatAsState(
        targetValue = if (isExpanded) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "disk_press_scale"
    )

    val orbitRadiusDp = 128.dp
    val orbitRadiusPx = with(density) { orbitRadiusDp.toPx() }
    val deadzonePx = with(density) { 26.dp.toPx() }
    val diskDiameterDp = 64.dp
    val bottomPaddingDp = 16.dp

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val scrimColor = MaterialTheme.colorScheme.scrim

    Box(modifier = modifier.fillMaxSize()) {
        // Soft full-screen scrim visible only while expanded (does not block touches when collapsed)
        if (expandProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                scrimColor.copy(alpha = 0.16f * expandProgress),
                                scrimColor.copy(alpha = 0.42f * expandProgress),
                                scrimColor.copy(alpha = 0.62f * expandProgress)
                            )
                        )
                    )
            )
        }

        // Expanded radial stage anchored to bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = bottomPaddingDp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // 1. Live guidance pill positioned cleanly above the highest radial fan node
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + scaleIn(initialScale = 0.88f),
                exit = fadeOut() + scaleOut(targetScale = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(10f)
                    .offset(y = -(orbitRadiusDp + 136.dp))
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hoveredDestination != null) primaryColor else surfaceColor,
                    border = BorderStroke(
                        1.dp,
                        if (hoveredDestination != null) primaryColor else outlineVariant
                    ),
                    shadowElevation = 8.dp
                ) {
                    val caption = hoveredDestination?.let { dest ->
                        val destLabel = dest.localizedLabel(lang)
                        if (dest == currentDestination) {
                            lang.pick("$destLabel (Current)", "$destLabel (Actual)", "$destLabel (Actual)")
                        } else {
                            lang.pick("Release for $destLabel", "Suelta para $destLabel", "Deixa anar per $destLabel")
                        }
                    } ?: tr(
                        "Slide to menu · Release to cancel",
                        "Desliza al menú · Suelta para cancelar",
                        "Llisca al menú · Deixa anar per cancel·lar"
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hoveredDestination != null) onPrimary else onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. Tap-discoverability hint pill (shown briefly if user taps without holding)
            AnimatedVisibility(
                visible = showTapHint && !isExpanded,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(diskDiameterDp + 34.dp))
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = tr(
                            "Hold & slide to switch screens",
                            "Mantén y desliza para cambiar de pantalla",
                            "Mantén i llisca per canviar de pantalla"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // 3. Orbital track arc + glowing directional beam from disk center to hovered node
            if (expandProgress > 0.02f) {
                val canvasSizeDp = (orbitRadiusDp * 2) + 84.dp
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = -(diskDiameterDp / 2f) + (canvasSizeDp / 2f) - 22.dp)
                        .size(canvasSizeDp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = orbitRadiusPx * expandProgress

                    // Outer soft orbital backdrop ring
                    drawArc(
                        color = surfaceColor.copy(alpha = 0.88f * expandProgress),
                        startAngle = -172f,
                        sweepAngle = 164f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 48.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Subtle border track
                    drawArc(
                        color = outlineVariant.copy(alpha = 0.65f * expandProgress),
                        startAngle = -172f,
                        sweepAngle = 164f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Highlighted sector beam toward hovered destination
                    val hovered = hoveredDestination
                    if (hovered != null) {
                        val rad = hovered.angleDegrees * (PI / 180.0)
                        val nodeEnd = Offset(
                            x = center.x + (cos(rad) * r).toFloat(),
                            y = center.y + (sin(rad) * r).toFloat()
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.15f * expandProgress),
                                    primaryColor.copy(alpha = 0.85f * expandProgress)
                                ),
                                start = center,
                                end = nodeEnd
                            ),
                            start = center,
                            end = nodeEnd,
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Highlighted arc segment behind hovered node
                        drawArc(
                            color = primaryColor.copy(alpha = 0.30f * expandProgress),
                            startAngle = (hovered.angleDegrees - 15.0).toFloat(),
                            sweepAngle = 30f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 48.dp.toPx(), cap = StrokeCap.Round)
                        )
                    } else if (hypot(dragVectorPx.x, dragVectorPx.y) > 4f) {
                        // Subtle thumb direction tether inside deadzone
                        val clampedLen = hypot(dragVectorPx.x, dragVectorPx.y).coerceAtMost(deadzonePx)
                        val angle = atan2(dragVectorPx.y, dragVectorPx.x)
                        val tip = Offset(
                            center.x + cos(angle) * clampedLen,
                            center.y + sin(angle) * clampedLen
                        )
                        drawLine(
                            color = primaryColor.copy(alpha = 0.45f * expandProgress),
                            start = center,
                            end = tip,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // 4. Four radial destination nodes fanning outward from the disk center
                DiskNavDestination.entries.forEach { dest ->
                    val isHovered = hoveredDestination == dest
                    val isSelected = currentDestination == dest
                    val rad = dest.angleDegrees * (PI / 180.0)
                    val targetX = (cos(rad) * orbitRadiusPx * expandProgress).roundToInt()
                    val targetY = (sin(rad) * orbitRadiusPx * expandProgress).roundToInt()

                    val nodeScale by animateFloatAsState(
                        targetValue = when {
                            isHovered -> 1.22f
                            isExpanded -> 1.0f
                            else -> 0.4f
                        },
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = 500f
                        ),
                        label = "node_scale_${dest.name}"
                    )

                    val nodeContainerColor = when {
                        isHovered -> primaryColor
                        isSelected -> primaryContainer
                        else -> surfaceColor
                    }
                    val nodeIconTint = when {
                        isHovered -> onPrimary
                        isSelected -> onPrimaryContainer
                        else -> onSurface
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset {
                                IntOffset(
                                    x = targetX,
                                    y = targetY - with(density) { 26.dp.roundToPx() }
                                )
                            }
                            .alpha(expandProgress.coerceIn(0f, 1f))
                            .scale(nodeScale)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = nodeContainerColor,
                            border = BorderStroke(
                                width = if (isHovered || isSelected) 2.dp else 1.dp,
                                color = if (isHovered) primaryColor else if (isSelected) primaryColor.copy(alpha = 0.7f) else outlineVariant
                            ),
                            shadowElevation = if (isHovered) 10.dp else 4.dp,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("disk_node_${dest.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isHovered || isSelected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.localizedLabel(lang),
                                    tint = nodeIconTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.size(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isHovered) primaryColor else surfaceColor.copy(alpha = 0.94f),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = dest.localizedShortLabel(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isHovered || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isHovered) onPrimary else onSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 5. Compact Interactive Center Disk (the ONLY pointer-capturing surface)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .semantics {
                        val currentLabel = currentDestination.localizedLabel(lang)
                        contentDescription = lang.pick(
                            "Navigation disk. Current screen: $currentLabel. Press, hold, and slide to switch menus.",
                            "Disco de navegación. Pantalla actual: $currentLabel. Mantén pulsado y desliza para cambiar.",
                            "Disc de navegació. Pantalla actual: $currentLabel. Mantén premut i llisca per canviar."
                        )
                        customActions = DiskNavDestination.entries.map { dest ->
                            val dLabel = dest.localizedLabel(lang)
                            CustomAccessibilityAction(
                                label = lang.pick("Switch to $dLabel", "Ir a $dLabel", "Ves a $dLabel")
                            ) {
                                latestOnSelect(dest)
                                true
                            }
                        }
                    }
                    .testTag("radial_nav_disk")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTimeMs = System.currentTimeMillis()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            var maxDist = 0f

                            showTapHint = false
                            isExpanded = true
                            hoveredDestination = null
                            dragVectorPx = Offset.Zero
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    change.consume()
                                    val elapsed = System.currentTimeMillis() - downTimeMs
                                    val target = hoveredDestination
                                    isExpanded = false
                                    hoveredDestination = null
                                    dragVectorPx = Offset.Zero

                                    if (target != null) {
                                        if (target != latestCurrent) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestOnSelect(target)
                                        }
                                    } else if (elapsed < 280L && maxDist < deadzonePx) {
                                        // Quick tap without dragging: show friendly hint
                                        showTapHint = true
                                    }
                                    break
                                }

                                change.consume()
                                val delta = change.position - center
                                dragVectorPx = delta
                                val dist = hypot(delta.x, delta.y)
                                if (dist > maxDist) maxDist = dist

                                val candidate = if (dist < deadzonePx) {
                                    null
                                } else {
                                    resolveDiskDestinationFromVector(delta.x, delta.y)
                                }

                                if (candidate != hoveredDestination) {
                                    hoveredDestination = candidate
                                    if (candidate != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                    }
            ) {
                // Circular Disk Body with tactile vinyl/dial concentric rings
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(diskDiameterDp)
                        .scale(diskScale)
                        .shadow(
                            elevation = if (isExpanded) 14.dp else 10.dp,
                            shape = CircleShape,
                            clip = false
                        )
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (isExpanded) primaryColor else primaryContainer,
                                    if (isExpanded) primaryColor.copy(alpha = 0.88f) else surfaceColor
                                )
                            ),
                            shape = CircleShape
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Outer precision ring
                        drawCircle(
                            color = primaryColor.copy(alpha = if (isExpanded) 1f else 0.72f),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        // Subtle tactile inner dial groove
                        drawCircle(
                            color = (if (isExpanded) onPrimary else primaryColor).copy(alpha = 0.22f),
                            radius = size.minDimension * 0.37f,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    Icon(
                        imageVector = (hoveredDestination ?: currentDestination).selectedIcon,
                        contentDescription = null,
                        tint = if (isExpanded) onPrimary else onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Compact resting screen label pill directly below the disk
                Surface(
                    shape = CircleShape,
                    color = surfaceColor.copy(alpha = if (isExpanded) 0.55f else 0.96f),
                    border = BorderStroke(1.dp, outlineVariant.copy(alpha = 0.7f)),
                    shadowElevation = if (isExpanded) 0.dp else 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(primaryColor, CircleShape)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isExpanded) {
                                tr("HOLD & SLIDE", "MANTÉN Y DESLIZA", "MANTÉN I LLISCA")
                            } else {
                                currentDestination.localizedLabel(lang)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Maps a thumb drag vector `(dx, dy)` relative to the disk center to the nearest
 * destination along the upper semicircular arc. Forgivingly clamps slightly downward
 * side-swipes to the far-left (Dashboard) or far-right (Body Weight) destinations so
 * one-handed thumb arcs always feel responsive and accurate.
 */
private fun resolveDiskDestinationFromVector(dx: Float, dy: Float): DiskNavDestination? {
    // If dragging strongly straight downward (away from the fan), treat as cancel
    if (dy > 52f && kotlin.math.abs(dx) < dy * 0.75f) {
        return null
    }

    // Clamp slight downward angle to horizontal left (-180°) or right (0°)
    val clampedDy = if (dy > 0f) -1f else dy
    val angleDeg = Math.toDegrees(atan2(clampedDy.toDouble(), dx.toDouble()))

    return DiskNavDestination.entries.minByOrNull { dest ->
        val diff = kotlin.math.abs(angleDeg - dest.angleDegrees)
        minOf(diff, 360.0 - diff)
    }
}
