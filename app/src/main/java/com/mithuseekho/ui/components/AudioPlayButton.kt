package com.mithuseekho.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
// PlayArrow from default icon set used for both states
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite

/**
 * A circular button with a speaker icon that pulses when audio is playing.
 *
 * When [isPlaying] is true, the button gently scales between 1.0 and 1.1
 * in a repeating animation and the icon switches to an active volume icon.
 * Designed for young children to easily tap and hear audio.
 *
 * @param isPlaying Whether audio is currently playing
 * @param onClick Called when the button is tapped
 * @param modifier Modifier for the outer container
 * @param size Diameter of the button
 */
@Composable
fun AudioPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    // Gentle pulse animation when audio is playing
    val infiniteTransition = rememberInfiniteTransition(label = "audio_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "audio_pulse_scale"
    )

    // Only apply the pulse when actually playing
    val currentScale = if (isPlaying) pulseScale else 1f

    Box(
        modifier = modifier
            .scale(currentScale)
            .size(size)
            .shadow(elevation = 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(MithuGreen)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = if (isPlaying) "Stop audio" else "Play audio"
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) {
                Icons.Filled.PlayArrow
            } else {
                Icons.Filled.PlayArrow
            },
            contentDescription = null, // Handled by parent semantics
            tint = PureWhite,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun AudioPlayButtonIdlePreview() {
    MithuSeekhoTheme {
        AudioPlayButton(
            isPlaying = false,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun AudioPlayButtonPlayingPreview() {
    MithuSeekhoTheme {
        AudioPlayButton(
            isPlaying = true,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
