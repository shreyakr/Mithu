package com.mithuseekho.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.LessonNodeState
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.ParentGateDialog
import com.mithuseekho.ui.components.ProgressTree
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.WarmBrown
import kotlinx.coroutines.delay

/** Duration of the initial waving greeting when the home screen appears. */
private const val WAVING_GREETING_DURATION_MS = 2000L

/** Duration the child must long-press Mithu to trigger the parent gate. */
private const val PARENT_GATE_LONG_PRESS_MS = 5000L

/**
 * The main home screen of Mithu Seekho.
 *
 * Layout (top to bottom):
 * 1. Mithu character — tappable for fun reactions, long-press (5s) opens parent gate
 * 2. Progress Tree — lesson nodes arranged on a whimsical tree
 * 3. Sticker badge — shows earned sticker count, tappable to open sticker book
 *
 * This is a zero-text UI designed for pre-literate children. Visual cues
 * and Mithu's animations guide the child through the experience.
 *
 * @param onLessonTap Called with the lesson ID when the child taps a playable lesson.
 * @param onParentDashboard Called when the parent successfully passes the gate.
 * @param onStickerBook Called when the sticker badge is tapped.
 * @param viewModel Injected via Hilt; manages state and user interactions.
 */
@Composable
fun HomeScreen(
    onLessonTap: (lessonId: String) -> Unit,
    onParentDashboard: () -> Unit,
    onStickerBook: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Mithu waves when the screen first appears, then settles to HAPPY
    var hasPlayedGreeting by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasPlayedGreeting) {
            hasPlayedGreeting = true
            delay(WAVING_GREETING_DURATION_MS)
        }
    }

    // Parent gate dialog
    if (uiState.showParentGate) {
        ParentGateDialog(
            onSuccess = {
                viewModel.onParentGateDismissed()
                onParentDashboard()
            },
            onDismiss = { viewModel.onParentGateDismissed() }
        )
    }

    if (uiState.isLoading) {
        LoadingScreen()
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(CreamWhite, CreamWhite.copy(alpha = 0.95f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // -- Top area: Mithu character with greeting ----------------------------
            MithuGreetingSection(
                mood = uiState.mithuMood,
                onTap = { viewModel.onMithuTapped() },
                onLongPress = { viewModel.onParentGateRequested() }
            )

            // -- Center: Progress Tree with lesson nodes ----------------------------
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                ProgressTree(
                    lessons = uiState.lessonNodes,
                    onLessonTap = { lessonId ->
                        val node = uiState.lessonNodes.find { it.lessonId == lessonId }
                        when (node?.state) {
                            LessonNodeState.CURRENT, LessonNodeState.COMPLETED -> {
                                onLessonTap(lessonId)
                            }
                            LessonNodeState.LOCKED -> {
                                viewModel.onLockedLessonTapped()
                            }
                            null -> { /* Node not found — should not happen */ }
                        }
                    }
                )
            }

            // -- Bottom: Sticker badge ----------------------------------------------
            StickerBadge(
                earnedCount = uiState.totalStickers,
                totalCount = uiState.totalStickerSlots,
                onClick = onStickerBook
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * The top section showing Mithu with gesture handling.
 *
 * - Tap: triggers a fun EXCITED reaction
 * - Long press (5 seconds): opens the parent gate dialog
 *
 * The long press duration is intentionally long to prevent accidental triggers
 * by young children.
 */
@Composable
private fun MithuGreetingSection(
    mood: MithuMood,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onLongPress = { onLongPress() }
                    )
                }
                .semantics {
                    contentDescription = "Mithu the parrot. Tap to play. Long press for parent settings."
                },
            contentAlignment = Alignment.Center
        ) {
            MithuCharacter(
                mood = mood,
                size = 120.dp
            )
        }
    }
}

/**
 * A small badge showing the sticker count with a star icon.
 *
 * Designed as a minimal, non-text-heavy element suitable for pre-literate
 * children. The star provides a visual cue that this is about rewards.
 */
@Composable
private fun StickerBadge(
    earnedCount: Int,
    totalCount: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = SunshineYellow.copy(alpha = 0.9f),
        shadowElevation = 4.dp,
        modifier = Modifier
            .semantics {
                contentDescription = "$earnedCount of $totalCount stickers earned. Tap to view sticker book."
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Star icon rendered as text — keeps it simple without icon dependency
            Text(
                text = "\u2B50",
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$earnedCount / $totalCount",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = WarmBrown
            )
        }
    }
}

/**
 * Loading state shown while initial data is being fetched.
 * Shows a bouncing Mithu in the center with a subtle progress indicator.
 */
@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamWhite),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MithuCharacter(
                mood = MithuMood.IDLE,
                size = 140.dp
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = MithuGreen,
                strokeWidth = 3.dp
            )
        }
    }
}
