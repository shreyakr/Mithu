package com.mithuseekho.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.MithuGreenLight
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.SunshineYellow
import kotlinx.coroutines.delay

/**
 * A composable that visually indicates a valid drop target for drag-and-drop.
 *
 * When [isHighlighted] is true (a dragged item is hovering over this zone),
 * the zone scales up slightly and displays a glowing border to invite the drop.
 * When an item is successfully dropped, a "pop" animation plays — a quick
 * scale overshoot that settles back with spring physics.
 *
 * The zone's shape is a rounded rectangle with a dashed-style border when
 * not highlighted, switching to a solid glowing border when highlighted.
 *
 * @param isHighlighted Whether a dragged item is currently hovering over this zone.
 * @param modifier Standard modifier.
 * @param onDropSuccess Call this to trigger the "pop" animation after a successful drop.
 *   The composable tracks this internally via [LaunchedEffect].
 * @param content The content displayed inside the drop zone.
 */
@Composable
fun DropZone(
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    onDropSuccess: Boolean = false,
    content: @Composable () -> Unit
) {
    // -- Pop animation on successful drop ------------------------------------
    var showPop by remember { mutableStateOf(false) }

    LaunchedEffect(onDropSuccess) {
        if (onDropSuccess) {
            showPop = true
            // The pop auto-resets after the animation has time to play
            delay(500)
            showPop = false
        }
    }

    // -- Animated values -----------------------------------------------------

    // Scale: normal -> slight grow on highlight -> pop overshoot on drop
    val targetScale = when {
        showPop -> 1.15f
        isHighlighted -> 1.06f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = if (showPop) {
                Spring.DampingRatioMediumBouncy
            } else {
                Spring.DampingRatioNoBouncy
            },
            stiffness = if (showPop) {
                Spring.StiffnessMedium
            } else {
                Spring.StiffnessMediumLow
            }
        ),
        label = "dropzone_scale"
    )

    // Border color: muted when idle, bright green glow when highlighted
    val borderColor by animateColorAsState(
        targetValue = when {
            showPop -> SunshineYellow
            isHighlighted -> MithuGreen
            else -> MithuGreenLight.copy(alpha = 0.4f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dropzone_border"
    )

    // Border width: thicker when highlighted
    val borderWidth by animateFloatAsState(
        targetValue = if (isHighlighted || showPop) 3f else 1.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dropzone_border_width"
    )

    // Background alpha: slightly more opaque when highlighted
    val backgroundAlpha by animateFloatAsState(
        targetValue = if (isHighlighted) 0.15f else 0.05f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dropzone_bg_alpha"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .border(
                border = BorderStroke(borderWidth.dp, borderColor),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Semi-transparent background fill
        Surface(
            color = MithuGreen.copy(alpha = backgroundAlpha),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier.padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

// =============================================================================
// Previews
// =============================================================================

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun DropZoneIdlePreview() {
    MithuSeekhoTheme {
        Box(
            modifier = Modifier.size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            DropZone(isHighlighted = false) {
                Text(
                    text = "Drop here",
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun DropZoneHighlightedPreview() {
    MithuSeekhoTheme {
        Box(
            modifier = Modifier.size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            DropZone(isHighlighted = true) {
                Text(
                    text = "Drop here!",
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
    }
}
