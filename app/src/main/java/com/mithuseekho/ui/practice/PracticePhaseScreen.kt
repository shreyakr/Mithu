package com.mithuseekho.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.DifficultyTier
import com.mithuseekho.domain.model.LessonWord
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.AudioPlayButton
import com.mithuseekho.ui.components.ColorCircle
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.SkyBluePale
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.WarmBrown
import com.mithuseekho.ui.theme.WarmBrownLight

/**
 * Full-screen Practice phase UI. Shows the current question prompt, a
 * grid of colored choices sized by difficulty, and visual feedback after
 * each tap. Navigates onward via [onPracticeComplete] once all rounds
 * have been answered.
 */
@Composable
fun PracticePhaseScreen(
    onPracticeComplete: () -> Unit,
    viewModel: PracticePhaseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) onPracticeComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyBluePale.copy(alpha = 0.4f), CreamWhite)
                )
            )
    ) {
        when (uiState.phase) {
            PracticePhaseViewModel.PracticePhase.LOADING,
            PracticePhaseViewModel.PracticePhase.ERROR -> {
                CenteredMithu(
                    mood = if (uiState.phase == PracticePhaseViewModel.PracticePhase.ERROR)
                        MithuMood.THINKING else MithuMood.IDLE
                )
            }
            PracticePhaseViewModel.PracticePhase.QUESTION,
            PracticePhaseViewModel.PracticePhase.FEEDBACK_CORRECT,
            PracticePhaseViewModel.PracticePhase.FEEDBACK_INCORRECT -> {
                QuestionContent(
                    targetWord = uiState.targetWord,
                    choices = uiState.choices,
                    difficulty = uiState.difficulty,
                    mithuMood = uiState.mithuMood,
                    roundIndex = uiState.roundIndex,
                    totalRounds = uiState.totalRounds,
                    selectedWordId = uiState.selectedWordId,
                    isAwaitingCorrect = uiState.phase ==
                            PracticePhaseViewModel.PracticePhase.FEEDBACK_INCORRECT,
                    onChoice = viewModel::onChoiceSelected,
                    onReplay = viewModel::onReplayQuestion
                )

                if (uiState.phase == PracticePhaseViewModel.PracticePhase.FEEDBACK_CORRECT) {
                    StarBurst(
                        onAnimationComplete = {},
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            PracticePhaseViewModel.PracticePhase.COMPLETE -> {
                CenteredMithu(mood = MithuMood.CELEBRATING, size = 180)
            }
        }
    }
}

@Composable
private fun QuestionContent(
    targetWord: LessonWord?,
    choices: List<LessonWord>,
    difficulty: DifficultyTier,
    mithuMood: MithuMood,
    roundIndex: Int,
    totalRounds: Int,
    selectedWordId: String?,
    isAwaitingCorrect: Boolean,
    onChoice: (LessonWord) -> Unit,
    onReplay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RoundPill(roundIndex = roundIndex, totalRounds = totalRounds)
            MithuCharacter(mood = mithuMood, size = 96.dp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (targetWord != null) {
            Text(
                text = targetWord.hindiWord,
                style = MithuTypography.displayMedium.copy(color = WarmBrown),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        AudioPlayButton(
            isPlaying = false,
            onClick = onReplay,
            size = 56.dp
        )

        Spacer(modifier = Modifier.height(24.dp))

        ChoiceGrid(
            choices = choices,
            difficulty = difficulty,
            targetWordId = targetWord?.id,
            selectedWordId = selectedWordId,
            highlightCorrect = isAwaitingCorrect,
            onChoice = onChoice
        )
    }
}

@Composable
private fun ChoiceGrid(
    choices: List<LessonWord>,
    difficulty: DifficultyTier,
    targetWordId: String?,
    selectedWordId: String?,
    highlightCorrect: Boolean,
    onChoice: (LessonWord) -> Unit
) {
    val columns = when (difficulty) {
        DifficultyTier.EASY -> 2
        DifficultyTier.MEDIUM -> 2
        DifficultyTier.HARD -> 3
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
    ) {
        items(choices, key = { it.id }) { word ->
            val color = parsePracticeHexColor(word.colorHex) ?: CreamWhite
            val isSelected = word.id == selectedWordId
            val isCorrectHighlight = highlightCorrect && word.id == targetWordId
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ColorCircle(
                    color = color,
                    onClick = { onChoice(word) },
                    size = 110.dp,
                    isSelected = isSelected || isCorrectHighlight,
                    borderColor = if (isCorrectHighlight) MithuGreen else null,
                    label = word.englishWord
                )
            }
        }
    }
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

private fun parsePracticeHexColor(hex: String?): Color? {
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
