package com.mithuseekho.ui.play.ispy

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.AudioPlayButton
import com.mithuseekho.ui.components.ColorCircle
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuGreenLight
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.WarmBrown

/**
 * I Spy Game screen. Presents a scene of scattered colored circles with
 * Mithu prompting the child to find the target color. Correct taps
 * burst stars and advance; wrong taps wobble the selected object.
 */
@Composable
fun ISpyGameScreen(
    onGameComplete: () -> Unit,
    viewModel: ISpyGameViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) onGameComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MithuGreenLight.copy(alpha = 0.35f), CreamWhite)
                )
            )
    ) {
        when (uiState.phase) {
            ISpyGameViewModel.IspyPhase.LOADING,
            ISpyGameViewModel.IspyPhase.ERROR -> CenteredMithu(
                mood = if (uiState.phase == ISpyGameViewModel.IspyPhase.ERROR)
                    MithuMood.THINKING else MithuMood.IDLE
            )
            ISpyGameViewModel.IspyPhase.ROUND,
            ISpyGameViewModel.IspyPhase.FEEDBACK_CORRECT -> {
                GameContent(
                    uiState = uiState,
                    onObjectTapped = viewModel::onObjectTapped,
                    onReplayPrompt = viewModel::onReplayPrompt
                )
                if (uiState.phase == ISpyGameViewModel.IspyPhase.FEEDBACK_CORRECT) {
                    StarBurst(
                        onAnimationComplete = {},
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            ISpyGameViewModel.IspyPhase.COMPLETE -> CenteredMithu(
                mood = MithuMood.CELEBRATING, size = 180
            )
        }
    }
}

@Composable
private fun GameContent(
    uiState: ISpyGameViewModel.IspyUiState,
    onObjectTapped: (ISpyGameViewModel.SceneObject) -> Unit,
    onReplayPrompt: () -> Unit
) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RoundPill(uiState.roundIndex, uiState.totalRounds)
            AudioPlayButton(
                isPlaying = false,
                onClick = onReplayPrompt,
                size = 56.dp
            )
            MithuCharacter(mood = uiState.mithuMood, size = 96.dp)
        }

        if (uiState.targetWord != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.targetWord.hindiWord,
                style = MithuTypography.headlineLarge.copy(color = WarmBrown),
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = maxWidth
            val heightPx = maxHeight

            uiState.scene.forEach { sceneObject ->
                val wobble = sceneObject.id == uiState.lastWrongTapId
                SceneObjectView(
                    sceneObject = sceneObject,
                    wobble = wobble,
                    onTap = { onObjectTapped(sceneObject) },
                    parentWidthDp = widthPx.value,
                    parentHeightDp = heightPx.value
                )
            }
        }
    }
}

@Composable
private fun SceneObjectView(
    sceneObject: ISpyGameViewModel.SceneObject,
    wobble: Boolean,
    onTap: () -> Unit,
    parentWidthDp: Float,
    parentHeightDp: Float
) {
    val rotation by rememberWobble(active = wobble, key = sceneObject.id)
    val color = parseHex(sceneObject.colorHex) ?: CreamWhite

    val xDp = (sceneObject.relativeX * parentWidthDp - sceneObject.sizeDp / 2f).dp
    val yDp = (sceneObject.relativeY * parentHeightDp - sceneObject.sizeDp / 2f).dp

    Box(
        modifier = Modifier
            .offset(x = xDp, y = yDp)
            .rotate(rotation)
    ) {
        ColorCircle(
            color = color,
            onClick = onTap,
            size = sceneObject.sizeDp.dp,
            label = sceneObject.wordId
        )
    }
}

/** Brief back-and-forth rotation while [active]; stays at 0 when not. */
@Composable
private fun rememberWobble(
    active: Boolean,
    key: String
): androidx.compose.runtime.State<Float> {
    val transition = rememberInfiniteTransition(label = "wobble_$key")
    return transition.animateFloat(
        initialValue = if (active) -WOBBLE_DEGREES else 0f,
        targetValue = if (active) WOBBLE_DEGREES else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wobble_value_$key"
    )
}

@Composable
private fun RoundPill(roundIndex: Int, totalRounds: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(StarGold.copy(alpha = 0.35f))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "${roundIndex + 1} / $totalRounds",
            style = MithuTypography.titleMedium.copy(color = WarmBrown)
        )
    }
}

@Composable
private fun CenteredMithu(mood: MithuMood, size: Int = 140) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        MithuCharacter(mood = mood, size = size.dp)
    }
}

private fun parseHex(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(radix = 16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> null
        }
    } catch (_: NumberFormatException) {
        null
    }
}

private const val WOBBLE_DEGREES = 8f
