package com.mithuseekho.ui.play.colorsort

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.components.ColorCircle
import com.mithuseekho.ui.components.DraggableItem
import com.mithuseekho.ui.components.DropZone
import com.mithuseekho.ui.components.MithuCharacter
import com.mithuseekho.ui.components.StarBurst
import com.mithuseekho.ui.theme.CreamWhite
import com.mithuseekho.ui.theme.MithuTypography
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.SunshineYellowLight
import com.mithuseekho.ui.theme.WarmBrown

/**
 * Color Sort drag-and-drop game screen. Renders the current queue
 * item at the top and a row of color buckets at the bottom; drops
 * are resolved against measured bucket bounds.
 */
@Composable
fun ColorSortGameScreen(
    onGameComplete: () -> Unit,
    viewModel: ColorSortGameViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) onGameComplete()
    }

    // Measured bucket bounds in root coordinates; updated by each DropZone.
    var bucketBounds by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    // Position of the draggable item's origin, needed to convert drag offset
    // (relative) into absolute coordinates for hit-testing.
    var itemOrigin by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SunshineYellowLight.copy(alpha = 0.5f), CreamWhite)
                )
            )
    ) {
        when (uiState.phase) {
            ColorSortGameViewModel.GamePhase.LOADING,
            ColorSortGameViewModel.GamePhase.ERROR -> CenteredMithu(
                mood = if (uiState.phase == ColorSortGameViewModel.GamePhase.ERROR)
                    MithuMood.THINKING else MithuMood.IDLE
            )
            ColorSortGameViewModel.GamePhase.PLAYING,
            ColorSortGameViewModel.GamePhase.ITEM_CORRECT -> {
                GameContent(
                    uiState = uiState,
                    onItemDropped = { localOffset ->
                        val absolute = itemOrigin + localOffset
                        val hit = bucketBounds.entries.firstOrNull {
                            it.value.contains(absolute)
                        }?.key
                        viewModel.onItemDropped(hit)
                    },
                    onItemOriginMeasured = { itemOrigin = it },
                    onBucketMeasured = { id, rect ->
                        bucketBounds = bucketBounds + (id to rect)
                    }
                )
                if (uiState.phase == ColorSortGameViewModel.GamePhase.ITEM_CORRECT) {
                    StarBurst(
                        onAnimationComplete = {},
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            ColorSortGameViewModel.GamePhase.COMPLETE -> CenteredMithu(
                mood = MithuMood.CELEBRATING, size = 180
            )
        }
    }
}

@Composable
private fun GameContent(
    uiState: ColorSortGameViewModel.ColorSortUiState,
    onItemDropped: (Offset) -> Unit,
    onItemOriginMeasured: (Offset) -> Unit,
    onBucketMeasured: (String, Rect) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ProgressPill(uiState.itemsPlaced, uiState.totalItems)
            MithuCharacter(mood = uiState.mithuMood, size = 96.dp)
        }

        // Drag area (upper half)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.6f),
            contentAlignment = Alignment.Center
        ) {
            val item = uiState.currentItem
            if (item != null) {
                DraggableItem(
                    onDragEnd = { offset -> onItemDropped(offset) }
                ) {
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            onItemOriginMeasured(coords.positionInRoot())
                        }
                    ) {
                        ColorCircle(
                            color = parseHex(item.colorHex) ?: CreamWhite,
                            onClick = {},
                            size = 120.dp,
                            label = item.wordId
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bucket row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            uiState.buckets.forEach { bucket ->
                BucketView(
                    bucket = bucket,
                    isHighlighted = uiState.lastCorrectBucketId == bucket.id,
                    popSuccess = uiState.lastCorrectBucketId == bucket.id,
                    onMeasured = { rect -> onBucketMeasured(bucket.id, rect) }
                )
            }
        }
    }
}

@Composable
private fun BucketView(
    bucket: ColorSortGameViewModel.BucketSlot,
    isHighlighted: Boolean,
    popSuccess: Boolean,
    onMeasured: (Rect) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DropZone(
            isHighlighted = isHighlighted,
            onDropSuccess = popSuccess,
            modifier = Modifier
                .size(84.dp)
                .onGloballyPositioned { coords ->
                    onMeasured(coords.boundsInRoot())
                }
        ) {
            ColorCircle(
                color = parseHex(bucket.colorHex) ?: CreamWhite,
                onClick = {},
                size = 70.dp,
                label = bucket.wordId
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = bucket.hindiWord,
            style = MithuTypography.titleMedium.copy(color = WarmBrown),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ProgressPill(placed: Int, total: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(StarGold.copy(alpha = 0.35f))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "$placed / $total",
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
