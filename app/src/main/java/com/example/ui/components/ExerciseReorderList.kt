package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.pick

data class ReorderableExerciseItem(
    val id: String,
    val title: String,
    val subtitle: String
)

/**
 * Pure list-move helper used by both template builder and active workout logger.
 */
fun <T> moveListItem(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
    if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
        return items
    }
    return items.toMutableList().apply {
        val moved = removeAt(fromIndex)
        add(toIndex, moved)
    }
}

/**
 * Compact, collapsed exercise list for clutter-free reordering.
 * Hides all set/weight/reps/RPE rows and lets the user shuffle order either by
 * dragging the handle vertically or tapping the Up/Down arrows.
 */
@Composable
fun CollapsedExerciseReorderList(
    items: List<ReorderableExerciseItem>,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val density = LocalDensity.current
    val spacingPx = with(density) { 8.dp.toPx() }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightsPx = remember { mutableStateMapOf<String, Int>() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { index, item ->
            key(item.id) {
                val isDragging = draggingId == item.id
                val currentIndex by rememberUpdatedState(index)
                val currentItems by rememberUpdatedState(items)
                val currentOnMove by rememberUpdatedState(onMove)

                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 6.dp else 0.dp,
                    label = "reorder_card_elevation"
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surface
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
                            itemHeightsPx[item.id] = size.height
                        }
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.015f else 1f
                            scaleY = if (isDragging) 1.015f else 1f
                        }
                        .testTag("${testTagPrefix}_collapsed_row_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Drag handle with 48dp touch target for direct vertical drag-and-drop
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .pointerInput(item.id) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggingId = item.id
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragOffsetY = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount

                                            val idx = currentIndex
                                            val list = currentItems
                                            val fallbackStep = (itemHeightsPx[item.id] ?: 140) + spacingPx

                                            if (dragOffsetY > 0f && idx < list.lastIndex) {
                                                val nextId = list[idx + 1].id
                                                val nextStep = (itemHeightsPx[nextId] ?: fallbackStep.toInt()) + spacingPx
                                                if (dragOffsetY >= nextStep * 0.55f) {
                                                    currentOnMove(idx, idx + 1)
                                                    dragOffsetY -= nextStep
                                                }
                                            } else if (dragOffsetY < 0f && idx > 0) {
                                                val prevId = list[idx - 1].id
                                                val prevStep = (itemHeightsPx[prevId] ?: fallbackStep.toInt()) + spacingPx
                                                if (dragOffsetY <= -prevStep * 0.55f) {
                                                    currentOnMove(idx, idx - 1)
                                                    dragOffsetY += prevStep
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("${testTagPrefix}_drag_handle_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = lang.pick(
                                    "Drag to reorder ${item.title}",
                                    "Arrastra para reordenar ${item.title}",
                                    "Arrossega per reordenar ${item.title}"
                                ),
                                tint = if (isDragging) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        // Position number badge
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isDragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDragging) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        // Exercise name + concise set count
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Up / Down one-tap arrows (48dp touch targets)
                        IconButton(
                            onClick = { onMove(index, index - 1) },
                            enabled = index > 0,
                            modifier = Modifier.testTag("${testTagPrefix}_move_up_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = lang.pick(
                                    "Move ${item.title} up",
                                    "Subir ${item.title}",
                                    "Pujar ${item.title}"
                                )
                            )
                        }
                        IconButton(
                            onClick = { onMove(index, index + 1) },
                            enabled = index < items.lastIndex,
                            modifier = Modifier.testTag("${testTagPrefix}_move_down_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = lang.pick(
                                    "Move ${item.title} down",
                                    "Bajar ${item.title}",
                                    "Baixar ${item.title}"
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
