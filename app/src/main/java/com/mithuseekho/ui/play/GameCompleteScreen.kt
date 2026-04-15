package com.mithuseekho.ui.play

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.components.StickerSlot
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.WarmBrown
import kotlinx.coroutines.delay

private const val AUTO_ADVANCE_DELAY_MS = 2600L

/**
 * Celebration screen shown immediately after Color Sort. Invokes
 * [CompleteLessonUseCase] via the ViewModel, reveals the earned
 * sticker with a bounce, then auto-advances to the Closing Ritual.
 */
@Composable
fun GameCompleteScreen(
    onGameCompleteFinished: () -> Unit,
    viewModel: GameCompleteViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            delay(AUTO_ADVANCE_DELAY_MS)
            onGameCompleteFinished()
        }
    }

    val stickerScale by animateFloatAsState(
        targetValue = if (uiState.isLoading) 0.4f else 1f,
        animationSpec = tween(durationMillis = 700, easing = EaseOutBack),
        label = "sticker_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(SunshineYellow.copy(alpha = 0.4f), CreamWhite)
                )
            )
    ) {
        StarBurst(onAnimationComplete = {}, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            MithuCharacter(mood = MithuMood.CELEBRATING, size = 160.dp)
            Spacer(Modifier.height(24.dp))

            Text(
                text = "बहुत अच्छा!",
                style = MithuTypography.displayMedium.copy(color = WarmBrown),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(150.dp).scale(stickerScale),
                contentAlignment = Alignment.Center
            ) {
                StickerSlot(
                    sticker = uiState.awardedSticker,
                    isNew = uiState.awardedSticker?.isNew == true
                )
            }
        }
    }
}
