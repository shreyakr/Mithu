package com.mithuseekho.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mithuseekho.domain.model.Sticker
import com.mithuseekho.ui.theme.CardShape
import com.mithuseekho.ui.theme.CoralOrange
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.SunshineYellowLight
import com.mithuseekho.ui.theme.WarmBrownLight

/**
 * A slot in the sticker book that shows an earned sticker or a locked placeholder.
 *
 * When a sticker is earned, displays the sticker's Hindi name in a warm card.
 * When locked, shows a gray "?" placeholder. If [isNew] is true, a "NEW!" badge
 * bounces in the top-right corner to draw attention.
 *
 * Note: Actual sticker images will be added in the polish phase. For now,
 * we display the Hindi name as the visual representation.
 *
 * @param sticker The earned sticker, or null if locked
 * @param isNew Whether to show the "NEW!" badge (only meaningful when sticker is non-null)
 * @param modifier Modifier for the card container
 */
@Composable
fun StickerSlot(
    sticker: Sticker?,
    isNew: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Card(
            shape = CardShape,
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (sticker != null) 4.dp else 1.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (sticker != null) PureWhite else SunshineYellowLight.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .size(100.dp)
                .semantics {
                    contentDescription = if (sticker != null) {
                        "Sticker: ${sticker.nameHindi}"
                    } else {
                        "Locked sticker"
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (sticker != null) {
                    // Show sticker name as placeholder for actual image
                    Text(
                        text = sticker.nameHindi,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                } else {
                    // Locked placeholder
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = WarmBrownLight.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // "NEW!" badge with bounce animation
        if (sticker != null && isNew) {
            NewBadge(
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }
}

/**
 * A small "NEW!" badge that bounces subtly to draw attention.
 */
@Composable
private fun NewBadge(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "new_badge_bounce")
    val bounceScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "new_badge_scale"
    )

    Box(
        modifier = modifier
            .scale(bounceScale)
            .background(
                color = CoralOrange,
                shape = CircleShape
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "NEW!",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun StickerSlotEarnedPreview() {
    MithuSeekhoTheme {
        StickerSlot(
            sticker = Sticker(
                id = "1",
                lessonId = "colors",
                imageResName = "sticker_parrot",
                nameHindi = "तोता"
            ),
            isNew = false,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun StickerSlotNewPreview() {
    MithuSeekhoTheme {
        StickerSlot(
            sticker = Sticker(
                id = "2",
                lessonId = "animals",
                imageResName = "sticker_elephant",
                nameHindi = "हाथी"
            ),
            isNew = true,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun StickerSlotLockedPreview() {
    MithuSeekhoTheme {
        StickerSlot(
            sticker = null,
            modifier = Modifier.padding(16.dp)
        )
    }
}
