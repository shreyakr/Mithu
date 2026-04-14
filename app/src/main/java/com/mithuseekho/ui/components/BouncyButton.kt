package com.mithuseekho.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mithuseekho.ui.theme.ButtonShape
import com.mithuseekho.ui.theme.CoralOrange
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite

/**
 * A large, playful button designed for young children.
 *
 * Features a bouncy spring-physics scale animation on press, extra-rounded
 * corners, and generous touch targets (minimum 72dp height). Used for
 * primary actions throughout the kid-facing UI.
 *
 * @param text Button label text
 * @param onClick Called when the button is tapped
 * @param modifier Modifier for the button container
 * @param backgroundColor Background color, defaults to CoralOrange
 * @param contentColor Text/icon color, defaults to PureWhite
 * @param enabled Whether the button is interactive
 * @param icon Optional leading icon composable
 */
@Composable
fun BouncyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = CoralOrange,
    contentColor: Color = PureWhite,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Bouncy scale animation: shrinks to 0.9 on press, springs back on release
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_button_scale"
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (isPressed) 2.dp else 6.dp,
                shape = ButtonShape
            )
            .defaultMinSize(minHeight = 64.dp)
            .semantics { role = Role.Button },
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor,
            disabledContainerColor = backgroundColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.4f)
        ),
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
        interactionSource = interactionSource
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun BouncyButtonPreview() {
    MithuSeekhoTheme {
        BouncyButton(
            text = "Play!",
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun BouncyButtonDisabledPreview() {
    MithuSeekhoTheme {
        BouncyButton(
            text = "Locked",
            onClick = {},
            enabled = false,
            modifier = Modifier.padding(16.dp)
        )
    }
}
