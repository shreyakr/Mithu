package com.mithuseekho.ui.ritual

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.SkyBlue
import com.mithuseekho.ui.theme.SkyBluePale
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.WarmBrown

/**
 * The opening ritual screen shown before every lesson.
 *
 * Creates a familiar, comforting sequence:
 * 1. Mithu flies in from the right with a spring animation
 * 2. Mithu waves and says "Namaste!"
 * 3. Mithu extends wing for a high-five — child taps to continue
 * 4. Celebration burst, then auto-navigates to the lesson
 *
 * The entire ritual takes about 5-8 seconds if the child taps quickly,
 * providing just enough ritual to build anticipation without dragging.
 *
 * @param lessonId The lesson that will start after the ritual (passed for future use)
 * @param onRitualComplete Called when the ritual finishes and the lesson should begin
 * @param viewModel Injected by Hilt — manages ritual state and audio playback
 */
@Composable
fun OpeningRitualScreen(
    lessonId: String,
    onRitualComplete: () -> Unit,
    viewModel: RitualViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Start the ritual when the screen first appears
    LaunchedEffect(Unit) {
        viewModel.startOpeningRitual()
    }

    // Navigate away when the ritual completes
    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onRitualComplete()
        }
    }

    // Sky blue gradient background — outdoor, welcoming feel
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(SkyBluePale, SkyBlue)
                )
            )
            .semantics { contentDescription = "Opening ritual with Mithu" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Greeting text — visible during GREETING and HIGH_FIVE phases
            AnimatedVisibility(
                visible = uiState.phase == RitualViewModel.RitualPhase.GREETING
                        || uiState.phase == RitualViewModel.RitualPhase.HIGH_FIVE,
                enter = scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(),
                exit = fadeOut()
            ) {
                BouncyGreetingText(text = "Namaste!")
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Mithu character with entrance animation
            MithuWithEntrance(
                uiState = uiState,
                onTap = { viewModel.onHighFiveTap() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // High-five hint text — visible only during HIGH_FIVE phase
            AnimatedVisibility(
                visible = uiState.phase == RitualViewModel.RitualPhase.HIGH_FIVE,
                enter = fadeIn(animationSpec = tween(durationMillis = 500)),
                exit = fadeOut()
            ) {
                PulsingHintText(text = "Mithu ko taali do!")
            }

            Spacer(modifier = Modifier.weight(1f))
        }

        // Star burst overlay — shown during READY phase celebration
        if (uiState.showStarBurst) {
            StarBurst(
                onAnimationComplete = { /* star burst is decorative here */ },
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

/**
 * Mithu character with a slide-in entrance animation.
 *
 * During the ENTERING phase, Mithu slides in from the right side of the screen
 * with a spring animation. After that, Mithu stays centered and responds to taps
 * during the HIGH_FIVE phase.
 */
@Composable
private fun MithuWithEntrance(
    uiState: RitualViewModel.RitualUiState,
    onTap: () -> Unit
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    // Animate Mithu's horizontal offset: starts off-screen right, springs to center
    val offsetX = remember { Animatable(screenWidthDp.toFloat()) }

    LaunchedEffect(uiState.phase) {
        if (uiState.phase == RitualViewModel.RitualPhase.ENTERING) {
            // Start off-screen to the right
            offsetX.snapTo(screenWidthDp.toFloat())
            // Spring into the center
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(x = offsetX.value.toInt(), y = 0) }
            .then(
                if (uiState.phase == RitualViewModel.RitualPhase.HIGH_FIVE) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTap
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        MithuCharacter(
            mood = uiState.mithuMood,
            size = 160.dp
        )
    }
}

/**
 * Greeting text with a bouncy scale-in animation.
 * Uses a large, warm font that feels friendly and inviting.
 */
@Composable
private fun BouncyGreetingText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
            color = WarmBrown
        ),
        modifier = Modifier.semantics {
            contentDescription = "Mithu says $text"
        }
    )
}

/**
 * Hint text that gently pulses to draw the child's attention.
 * The pulsing scale animation makes the text feel alive without being distracting.
 */
@Composable
private fun PulsingHintText(text: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "hint_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_scale"
    )

    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.SemiBold,
            color = PureWhite
        ),
        modifier = Modifier
            .scale(pulseScale)
            .semantics {
                contentDescription = "Tap Mithu for a high five"
            }
    )
}
