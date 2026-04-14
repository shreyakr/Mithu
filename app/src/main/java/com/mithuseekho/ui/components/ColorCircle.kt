package com.mithuseekho.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mithuseekho.ui.theme.LessonBlue
import com.mithuseekho.ui.theme.LessonRed
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.StarGold

/**
 * A large colored circle used as an answer choice in the Colors lesson.
 *
 * Supports a selected state with a bouncy golden ring, and scales up on tap
 * for tactile feedback. Includes a subtle radial gradient for visual depth.
 *
 * @param color The fill color for this circle
 * @param onClick Called when the circle is tapped
 * @param modifier Modifier for the outer container
 * @param size Diameter of the circle
 * @param isSelected Whether this circle is currently selected (shows ring)
 * @param borderColor Color for the optional border
 * @param label Accessibility label describing this color
 */
@Composable
fun ColorCircle(
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 100.dp,
    isSelected: Boolean = false,
    borderColor: Color? = null,
    label: String = ""
) {
    // Bouncy scale when selected
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "color_circle_scale"
    )

    // Ring width animates in when selected
    val ringWidth by animateFloatAsState(
        targetValue = if (isSelected) 4f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "color_circle_ring"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = ringWidth.dp,
                        color = StarGold,
                        shape = CircleShape
                    )
                } else if (borderColor != null) {
                    Modifier.border(
                        width = 2.dp,
                        color = borderColor,
                        shape = CircleShape
                    )
                } else {
                    Modifier
                }
            )
            .shadow(elevation = 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = 0.85f),
                        color
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = label.ifEmpty { "Color choice" }
            },
        contentAlignment = Alignment.Center
    ) {
        // Inner highlight for depth — a small bright spot near top-left
        Box(
            modifier = Modifier
                .size(size * 0.3f)
                .align(Alignment.TopStart)
                .padding(size * 0.12f)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = 0.25f))
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun ColorCirclePreview() {
    MithuSeekhoTheme {
        ColorCircle(
            color = LessonRed,
            onClick = {},
            label = "Red",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun ColorCircleSelectedPreview() {
    MithuSeekhoTheme {
        ColorCircle(
            color = LessonBlue,
            onClick = {},
            isSelected = true,
            label = "Blue",
            modifier = Modifier.padding(16.dp)
        )
    }
}
