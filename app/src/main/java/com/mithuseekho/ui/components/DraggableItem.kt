package com.mithuseekho.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.SunshineYellow
import kotlin.math.roundToInt

/**
 * A composable that wraps its [content] and makes it draggable.
 *
 * When the user touches and drags, the item follows their finger with
 * a slight scale-up (1.1x) and elevated shadow to indicate it's "picked up."
 * On release, the item springs back to its origin with bouncy physics unless
 * the caller handles placement via [onDragEnd].
 *
 * The [onDragEnd] callback receives the final drag [Offset] (in pixels,
 * relative to the item's original position) so the parent can perform
 * hit-testing against drop zones.
 *
 * Touch target: The entire content area is the drag handle, and the
 * minimum touch area is enforced by the caller via content sizing
 * (should be at least 56dp per accessibility guidelines).
 *
 * @param modifier Standard modifier applied to the outer container.
 * @param onDragStart Called when the user begins dragging.
 * @param onDragEnd Called with the final offset when the user lifts their finger.
 * @param onDragCancel Called if the drag gesture is cancelled by the system.
 * @param content The composable content to make draggable.
 */
@Composable
fun DraggableItem(
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit = {},
    onDragEnd: (offset: Offset) -> Unit = {},
    onDragCancel: () -> Unit = {},
    content: @Composable () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    // Animate scale: 1.0 when resting, 1.1 when dragging
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "drag_scale"
    )

    // Animate shadow elevation
    val elevation by animateFloatAsState(
        targetValue = if (isDragging) 12f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "drag_elevation"
    )

    // Spring-back animation for X and Y when drag ends
    val springBackX by animateFloatAsState(
        targetValue = if (isDragging) dragOffset.x else 0f,
        animationSpec = if (isDragging) {
            // While dragging, snap immediately to follow the finger
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            // On release, bounce back to origin
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "spring_x"
    )

    val springBackY by animateFloatAsState(
        targetValue = if (isDragging) dragOffset.y else 0f,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "spring_y"
    )

    Box(
        modifier = modifier
            .zIndex(if (isDragging) 10f else 0f)
            .offset { IntOffset(springBackX.roundToInt(), springBackY.roundToInt()) }
            .scale(scale)
            .shadow(
                elevation = elevation.dp,
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        onDragStart()
                    },
                    onDragEnd = {
                        val finalOffset = dragOffset
                        isDragging = false
                        dragOffset = Offset.Zero
                        onDragEnd(finalOffset)
                    },
                    onDragCancel = {
                        isDragging = false
                        dragOffset = Offset.Zero
                        onDragCancel()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset = Offset(
                            x = dragOffset.x + dragAmount.x,
                            y = dragOffset.y + dragAmount.y
                        )
                    }
                )
            }
    ) {
        content()
    }
}

// =============================================================================
// Previews
// =============================================================================

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun DraggableItemPreview() {
    MithuSeekhoTheme {
        Box(
            modifier = Modifier.size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            DraggableItem {
                Surface(
                    color = SunshineYellow,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "Drag me!",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
