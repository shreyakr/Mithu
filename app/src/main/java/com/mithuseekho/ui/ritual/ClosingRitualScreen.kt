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
import kotlinx.coroutines.launch
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.components.StickerSlot
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.SunshineYellowLight
import com.mithuseekho.ui.theme.WarmBrown

/**
 * The closing ritual screen shown after every lesson.
 *
 * Creates a celebratory sequence that rewards the child:
 * 1. Mithu dances with star bursts and "Bahut accha!"
 * 2. A sticker card flips in with scale + rotation animation
 * 3. "Mithu ko ek taali do!" — child taps for a high-five
 * 4. Mithu dances, then waves "Bye bye!" and auto-navigates
 *
 * The sticker reveal is the key emotional moment — it should feel
 * special and earned, reinforcing the child's accomplishment.
 *
 * @param lessonId The lesson that was just completed, used to load the earned sticker
 * @param onRitualComplete Called when the ritual finishes and the app should navigate
 * @param viewModel Injected by Hilt — manages ritual state and audio playback
 */
@Composable
fun ClosingRitualScreen(
    lessonId: String,
    onRitualComplete: () -> Unit,
    viewModel: RitualViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Start the closing ritual when the screen first appears
    LaunchedEffect(Unit) {
        viewModel.startClosingRitual(lessonId)
    }

    // Navigate away when the ritual completes
    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onRitualComplete()
        }
    }

    // Warm gradient background — celebratory, golden feel
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(SunshineYellowLight, SunshineYellow)
                )
            )
            .semantics { contentDescription = "Closing ritual with Mithu" },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Phase-specific header text
            PhaseHeaderText(phase = uiState.phase)

            Spacer(modifier = Modifier.height(24.dp))

            // Mithu character — tappable during HIGH_FIVE phase
            Box(
                modifier = Modifier.then(
                    if (uiState.phase == RitualViewModel.RitualPhase.HIGH_FIVE) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { viewModel.onHighFiveTap() }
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

            Spacer(modifier = Modifier.height(24.dp))

            // Sticker reveal — the key reward moment
            AnimatedVisibility(
                visible = uiState.showSticker && uiState.earnedSticker != null,
                enter = scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(),
                exit = fadeOut()
            ) {
                StickerRevealCard(
                    sticker = uiState.earnedSticker
                )
            }

            // High-five hint during closing HIGH_FIVE phase
            AnimatedVisibility(
                visible = uiState.phase == RitualViewModel.RitualPhase.HIGH_FIVE,
                enter = fadeIn(animationSpec = tween(durationMillis = 500)),
                exit = fadeOut()
            ) {
                PulsingClosingHintText(text = "Mithu ko ek taali do!")
            }

            Spacer(modifier = Modifier.weight(1f))
        }

        // Star burst overlay for celebration moments
        if (uiState.showStarBurst) {
            StarBurst(
                onAnimationComplete = { /* decorative animation */ },
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

/**
 * Displays the appropriate header text for each closing ritual phase.
 *
 * Each phase has distinct text that guides the child through the celebration:
 * - CELEBRATING: "Bahut accha!" (Well done!)
 * - STICKER_REVEAL: "Tumhara sticker!" (Your sticker!)
 * - FAREWELL: "Bye bye!"
 */
@Composable
private fun PhaseHeaderText(phase: RitualViewModel.RitualPhase) {
    val text = when (phase) {
        RitualViewModel.RitualPhase.CELEBRATING -> "Bahut accha!"
        RitualViewModel.RitualPhase.STICKER_REVEAL -> "Tumhara sticker!"
        RitualViewModel.RitualPhase.FAREWELL -> "Bye bye!"
        RitualViewModel.RitualPhase.HIGH_FIVE -> "Shabash!"
        else -> ""
    }

    AnimatedVisibility(
        visible = text.isNotEmpty(),
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        ) + fadeIn(),
        exit = fadeOut()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = WarmBrown
            ),
            modifier = Modifier.semantics {
                contentDescription = "Mithu says $text"
            }
        )
    }
}

/**
 * The sticker reveal card with a flip-and-scale animation.
 *
 * This is the emotional peak of the closing ritual. The card scales in from nothing
 * with a rotation effect, making the sticker feel like a genuine reward the child
 * has earned. Uses the existing [StickerSlot] component for consistent visual style.
 */
@Composable
private fun StickerRevealCard(
    sticker: com.mithuseekho.domain.model.Sticker?
) {
    if (sticker == null) return

    // Animate scale and rotation for the "flip reveal" effect
    val revealScale = remember { Animatable(0f) }
    val revealRotation = remember { Animatable(-180f) }

    LaunchedEffect(sticker) {
        // Scale up from nothing — run concurrently with rotation
        launch {
            revealScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        // Rotate from flipped to upright
        revealRotation.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(
        modifier = Modifier
            .scale(revealScale.value)
            .graphicsLayer {
                rotationY = revealRotation.value
                // Ensure the card is not visible when fully flipped
                alpha = if (revealRotation.value < -90f) 0f else 1f
                cameraDistance = 12f * density
            }
    ) {
        StickerSlot(
            sticker = sticker,
            isNew = true
        )
    }
}

/**
 * Pulsing hint text for the closing ritual's high-five prompt.
 * Same concept as the opening ritual but styled for the warm background.
 */
@Composable
private fun PulsingClosingHintText(text: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "closing_hint_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "closing_hint_scale"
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
