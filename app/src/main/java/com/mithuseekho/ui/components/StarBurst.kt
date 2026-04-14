package com.mithuseekho.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mithuseekho.ui.theme.ConfettiBlue
import com.mithuseekho.ui.theme.ConfettiGreen
import com.mithuseekho.ui.theme.ConfettiPink
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.SunshineYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STAR_COUNT = 8
private const val ANIMATION_STAGGER_MS = 60L

/**
 * A celebration animation that bursts stars outward from the center.
 *
 * Displays when a child answers correctly. Multiple gold/colored stars
 * explode outward with staggered spring animations, rotate, and fade out.
 * Automatically plays once and then becomes invisible.
 *
 * @param onAnimationComplete Called after the entire burst animation finishes
 * @param modifier Modifier for the animation container
 */
@Composable
fun StarBurst(
    onAnimationComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val starColors = remember {
        listOf(
            StarGold, SunshineYellow, ConfettiPink,
            ConfettiBlue, ConfettiGreen, StarGold,
            ConfettiPink, SunshineYellow
        )
    }

    // Each star has its own animatable for staggered explosion
    val starProgress = remember {
        List(STAR_COUNT) { Animatable(0f) }
    }
    val starAlpha = remember {
        List(STAR_COUNT) { Animatable(0f) }
    }
    val starRotation = remember {
        List(STAR_COUNT) { Animatable(0f) }
    }

    LaunchedEffect(Unit) {
        // Launch each star with a staggered delay
        starProgress.forEachIndexed { index, animatable ->
            launch {
                delay(index * ANIMATION_STAGGER_MS)

                // Fade in quickly
                launch {
                    starAlpha[index].animateTo(1f, tween(100))
                }
                // Spin the star
                launch {
                    starRotation[index].animateTo(
                        targetValue = 360f,
                        animationSpec = tween(800)
                    )
                }
                // Burst outward with spring physics
                animatable.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
                // Fade out after reaching destination
                starAlpha[index].animateTo(0f, tween(300))
            }
        }

        // Wait for all animations to finish then notify caller
        val totalDuration = (STAR_COUNT * ANIMATION_STAGGER_MS) + 1200L
        delay(totalDuration)
        onAnimationComplete()
    }

    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val maxRadius = size.minDimension / 2f * 0.85f

            starProgress.forEachIndexed { index, animatable ->
                val angle = (2 * PI * index / STAR_COUNT).toFloat()
                val progress = animatable.value
                val alpha = starAlpha[index].value
                val rotation = starRotation[index].value

                if (alpha > 0f) {
                    val offsetX = cos(angle) * maxRadius * progress
                    val offsetY = sin(angle) * maxRadius * progress
                    val starScale = (1f - progress * 0.3f).coerceAtLeast(0.3f)

                    translate(
                        left = centerX + offsetX - 12f,
                        top = centerY + offsetY - 12f
                    ) {
                        rotate(degrees = rotation, pivot = Offset(12f, 12f)) {
                            scale(scale = starScale, pivot = Offset(12f, 12f)) {
                                drawStar(
                                    color = starColors[index % starColors.size],
                                    alpha = alpha,
                                    size = 24f
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws a five-pointed star centered at (size/2, size/2).
 */
private fun DrawScope.drawStar(
    color: Color,
    alpha: Float,
    size: Float
) {
    val path = Path()
    val halfSize = size / 2f
    val outerRadius = halfSize
    val innerRadius = halfSize * 0.4f
    val points = 5

    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (PI / 2 + PI * i / points).toFloat()
        val x = halfSize + radius * cos(angle)
        val y = halfSize - radius * sin(angle)

        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()

    drawPath(path = path, color = color, alpha = alpha)
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun StarBurstPreview() {
    MithuSeekhoTheme {
        StarBurst(
            onAnimationComplete = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
