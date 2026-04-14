package com.mithuseekho.ui.learn

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.theme.CardShape
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.WarmBrown
import com.mithuseekho.ui.theme.WarmBrownLight

/**
 * Full-screen Learn phase UI. Displays one color card at a time while the
 * ViewModel plays the teach-a-word audio sequence. Between batches the
 * screen briefly shows a silly Mithu moment; on completion it invokes
 * [onLearnPhaseComplete] so the nav graph can move on to Practice.
 */
@Composable
fun LearnPhaseScreen(
    onLearnPhaseComplete: () -> Unit,
    viewModel: LearnPhaseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) onLearnPhaseComplete()
    }

    val backgroundColor = remember(uiState.currentWord?.colorHex) {
        parseHexColor(uiState.currentWord?.colorHex)?.tintedBackground() ?: CreamWhite
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(backgroundColor, CreamWhite)
                )
            )
    ) {
        when (uiState.phase) {
            LearnPhaseViewModel.LearnPhase.LOADING,
            LearnPhaseViewModel.LearnPhase.ERROR -> {
                LoadingOrError(isError = uiState.phase == LearnPhaseViewModel.LearnPhase.ERROR)
            }
            LearnPhaseViewModel.LearnPhase.CARD -> {
                CardContent(
                    word = uiState.currentWord,
                    mood = uiState.mithuMood,
                    batchIndex = uiState.batchIndex,
                    cardIndex = uiState.cardIndexInBatch,
                    totalCards = uiState.lesson?.batches?.getOrNull(uiState.batchIndex)?.words?.size ?: 0,
                    onCardTap = viewModel::onCardTapped
                )
            }
            LearnPhaseViewModel.LearnPhase.SILLY_INTERLUDE -> {
                SillyInterlude()
            }
            LearnPhaseViewModel.LearnPhase.COMPLETE -> {
                // Brief celebratory hold while LaunchedEffect navigates away.
                CompleteTransition()
            }
        }
    }
}

@Composable
private fun CardContent(
    word: LessonWord?,
    mood: MithuMood,
    batchIndex: Int,
    cardIndex: Int,
    totalCards: Int,
    onCardTap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CardProgressDots(current = cardIndex, total = totalCards)
            MithuCharacter(mood = mood, size = 96.dp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = word,
            transitionSpec = {
                (slideInHorizontally { it / 2 } + fadeIn(tween(400))) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut(tween(200)))
            },
            label = "card_transition"
        ) { currentWord ->
            if (currentWord != null) {
                WordCard(word = currentWord, onTap = onCardTap)
            }
        }
    }
}

@Composable
private fun WordCard(word: LessonWord, onTap: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(1f)
                .scale(scale)
                .shadow(elevation = 12.dp, shape = CardShape)
                .clip(CardShape)
                .background(PureWhite)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onTap
                ),
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current
            val drawableId = remember(word.imageResName) {
                context.resources.getIdentifier(
                    word.imageResName, "drawable", context.packageName
                )
            }
            if (drawableId != 0) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = word.englishWord,
                    modifier = Modifier.fillMaxSize(0.8f)
                )
            } else {
                // Fallback to a solid color swatch derived from the word
                val fallback = parseHexColor(word.colorHex) ?: CreamWhite
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.8f)
                        .clip(CardShape)
                        .background(fallback)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = word.hindiWord,
            style = MithuTypography.displayLarge.copy(
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = WarmBrown
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = word.hindiTransliteration,
            style = MithuTypography.titleMedium.copy(color = WarmBrownLight),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CardProgressDots(current: Int, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val isActive = index <= current
            Box(
                modifier = Modifier
                    .size(if (isActive) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(if (isActive) WarmBrown else WarmBrownLight.copy(alpha = 0.3f))
            )
        }
    }
}

@Composable
private fun SillyInterlude() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        MithuCharacter(mood = MithuMood.SILLY, size = 200.dp)
    }
}

@Composable
private fun CompleteTransition() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        MithuCharacter(mood = MithuMood.CELEBRATING, size = 180.dp)
    }
}

@Composable
private fun LoadingOrError(isError: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MithuCharacter(
                mood = if (isError) MithuMood.THINKING else MithuMood.IDLE,
                size = 140.dp
            )
            if (isError) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Oops!",
                    style = MithuTypography.headlineMedium.copy(color = WarmBrown)
                )
            }
        }
    }
}

private fun parseHexColor(hex: String?): Color? {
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

private fun Color.tintedBackground(): Color {
    // Soften the full-saturation lesson color into a gentle background tint.
    return copy(alpha = 0.25f)
}
