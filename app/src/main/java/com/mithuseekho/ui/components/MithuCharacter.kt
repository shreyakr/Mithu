package com.mithuseekho.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mithuseekho.domain.model.MithuMood
import com.mithuseekho.ui.theme.CoralOrange
import com.mithuseekho.ui.theme.MithuGreen
import com.mithuseekho.ui.theme.MithuGreenDark
import com.mithuseekho.ui.theme.MithuGreenLight
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.PureWhite
import com.mithuseekho.ui.theme.SoftRed
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.WarmBrown
import kotlin.math.sin

// -- Parrot color palette ---------------------------------------------------

private val BodyGreen = MithuGreen
private val BellyGreen = MithuGreenLight
private val DarkGreen = MithuGreenDark
private val BeakOrange = CoralOrange
private val BeakTip = StarGold
private val EyeWhite = PureWhite
private val PupilBlack = Color(0xFF1A1A1A)
private val CrestRed = SoftRed
private val TailGreen = MithuGreenDark
private val TailAccent = SunshineYellow
private val FootBrown = WarmBrown

/**
 * The Mithu parrot character composable.
 *
 * Draws a charming, kid-friendly parrot using Compose Canvas with
 * mood-driven animations. The parrot faces right with a green body,
 * orange beak, big expressive eyes, a red crest, and tail feathers.
 *
 * Each [MithuMood] triggers a different animation:
 * - IDLE: gentle floating bob
 * - HAPPY: bounce + eye sparkle
 * - EXCITED: fast bounce + wing flap
 * - CELEBRATING: jump with rotation
 * - ENCOURAGING: nodding (rotation oscillation)
 * - THINKING: head tilt to the side
 * - WAVING: wing wave
 * - DANCING: side-to-side sway
 * - SLEEPING: closed eyes + breathing scale
 * - SILLY: random wiggle
 *
 * @param mood The current emotional state driving the animation.
 * @param modifier Standard Compose modifier.
 * @param size The overall size of the character. Default 120dp.
 */
@Composable
fun MithuCharacter(
    mood: MithuMood,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mithu_infinite")

    // -- Mood-driven animation values ----------------------------------------

    val bobOffset = animateBob(infiniteTransition, mood)
    val bounceScale = animateBounce(infiniteTransition, mood)
    val rotationDegrees = animateRotation(infiniteTransition, mood)
    val swayOffset = animateSway(infiniteTransition, mood)
    val wingFlapAngle = animateWingFlap(infiniteTransition, mood)
    val breathScale = animateBreathing(infiniteTransition, mood)
    val eyeOpenFraction = animateEyes(infiniteTransition, mood)
    val sparkleAlpha = animateSparkle(infiniteTransition, mood)

    // Spring-based transition when mood changes
    val moodTransitionScale = remember { Animatable(1f) }
    LaunchedEffect(mood) {
        // Quick squish-and-bounce when mood changes
        moodTransitionScale.animateTo(
            targetValue = 0.85f,
            animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
        )
        moodTransitionScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val overallScale = bounceScale * breathScale * moodTransitionScale.value

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Mithu the parrot is ${mood.name.lowercase()}"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasWidth = this.size.width
            val canvasHeight = this.size.height

            // Apply mood transforms: bob, sway, rotation, scale
            translate(
                left = swayOffset * canvasWidth * 0.05f,
                top = bobOffset * canvasHeight * 0.04f
            ) {
                rotate(
                    degrees = rotationDegrees,
                    pivot = Offset(canvasWidth * 0.45f, canvasHeight * 0.5f)
                ) {
                    // Scale from center
                    val scaledWidth = canvasWidth * overallScale
                    val scaledHeight = canvasHeight * overallScale
                    val offsetX = (canvasWidth - scaledWidth) / 2f
                    val offsetY = (canvasHeight - scaledHeight) / 2f

                    translate(left = offsetX, top = offsetY) {
                        drawMithuParrot(
                            width = scaledWidth,
                            height = scaledHeight,
                            wingFlapAngle = wingFlapAngle,
                            eyeOpenFraction = eyeOpenFraction,
                            sparkleAlpha = sparkleAlpha
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Parrot Drawing
// =============================================================================

/**
 * Draws the complete Mithu parrot character.
 *
 * Rendering order (back to front):
 * 1. Tail feathers
 * 2. Left wing (behind body)
 * 3. Body (main oval)
 * 4. Belly patch
 * 5. Head
 * 6. Crest
 * 7. Eyes
 * 8. Beak
 * 9. Right wing (in front, animated for flapping)
 * 10. Feet
 * 11. Sparkle effects (mood-dependent)
 */
private fun DrawScope.drawMithuParrot(
    width: Float,
    height: Float,
    wingFlapAngle: Float,
    eyeOpenFraction: Float,
    sparkleAlpha: Float
) {
    // -- Reference coordinates -----------------------------------------------
    // All positions are relative fractions of width/height so the parrot
    // scales cleanly to any size.

    val bodyCenterX = width * 0.45f
    val bodyCenterY = height * 0.52f
    val bodyRadiusX = width * 0.22f
    val bodyRadiusY = height * 0.25f

    val headCenterX = width * 0.48f
    val headCenterY = height * 0.25f
    val headRadius = width * 0.17f

    // -- 1. Tail feathers ----------------------------------------------------
    drawTailFeathers(width, height)

    // -- 2. Left wing (behind body) ------------------------------------------
    drawWingBehind(width, height)

    // -- 3. Body (main oval) -------------------------------------------------
    drawOval(
        color = BodyGreen,
        topLeft = Offset(bodyCenterX - bodyRadiusX, bodyCenterY - bodyRadiusY),
        size = Size(bodyRadiusX * 2, bodyRadiusY * 2)
    )

    // -- 4. Belly patch (lighter green oval) ---------------------------------
    val bellyRadiusX = bodyRadiusX * 0.65f
    val bellyRadiusY = bodyRadiusY * 0.7f
    drawOval(
        color = BellyGreen,
        topLeft = Offset(
            bodyCenterX - bellyRadiusX + width * 0.02f,
            bodyCenterY - bellyRadiusY * 0.3f
        ),
        size = Size(bellyRadiusX * 2, bellyRadiusY * 2)
    )

    // -- 5. Head (circle) ----------------------------------------------------
    drawCircle(
        color = BodyGreen,
        radius = headRadius,
        center = Offset(headCenterX, headCenterY)
    )

    // -- 6. Crest (red tuft on top) ------------------------------------------
    drawCrest(headCenterX, headCenterY, headRadius, width)

    // -- 7. Eyes -------------------------------------------------------------
    drawEyes(headCenterX, headCenterY, headRadius, width, eyeOpenFraction)

    // -- 8. Beak -------------------------------------------------------------
    drawBeak(headCenterX, headCenterY, headRadius, width, height)

    // -- 9. Right wing (front, animated) -------------------------------------
    drawWingFront(width, height, wingFlapAngle)

    // -- 10. Feet ------------------------------------------------------------
    drawFeet(bodyCenterX, bodyCenterY, bodyRadiusY, width, height)

    // -- 11. Sparkle effects -------------------------------------------------
    if (sparkleAlpha > 0.01f) {
        drawSparkles(width, height, sparkleAlpha)
    }
}

/** Draws three layered tail feathers sweeping to the left. */
private fun DrawScope.drawTailFeathers(width: Float, height: Float) {
    val tailPath = Path().apply {
        // Long green feather
        moveTo(width * 0.23f, height * 0.60f)
        cubicTo(
            width * 0.05f, height * 0.70f,
            width * 0.02f, height * 0.85f,
            width * 0.10f, height * 0.95f
        )
        cubicTo(
            width * 0.15f, height * 0.88f,
            width * 0.18f, height * 0.75f,
            width * 0.28f, height * 0.65f
        )
        close()
    }
    drawPath(tailPath, color = TailGreen)

    // Middle accent feather (yellow)
    val tailAccentPath = Path().apply {
        moveTo(width * 0.26f, height * 0.58f)
        cubicTo(
            width * 0.10f, height * 0.66f,
            width * 0.08f, height * 0.78f,
            width * 0.14f, height * 0.88f
        )
        cubicTo(
            width * 0.18f, height * 0.80f,
            width * 0.20f, height * 0.70f,
            width * 0.30f, height * 0.62f
        )
        close()
    }
    drawPath(tailAccentPath, color = TailAccent)

    // Short feather on top
    val shortFeather = Path().apply {
        moveTo(width * 0.28f, height * 0.55f)
        cubicTo(
            width * 0.14f, height * 0.62f,
            width * 0.13f, height * 0.72f,
            width * 0.18f, height * 0.80f
        )
        cubicTo(
            width * 0.21f, height * 0.74f,
            width * 0.23f, height * 0.65f,
            width * 0.32f, height * 0.58f
        )
        close()
    }
    drawPath(shortFeather, color = BodyGreen)
}

/** Draws the wing partially hidden behind the body. */
private fun DrawScope.drawWingBehind(width: Float, height: Float) {
    val wingPath = Path().apply {
        moveTo(width * 0.28f, height * 0.42f)
        cubicTo(
            width * 0.15f, height * 0.48f,
            width * 0.12f, height * 0.60f,
            width * 0.20f, height * 0.68f
        )
        cubicTo(
            width * 0.26f, height * 0.62f,
            width * 0.30f, height * 0.52f,
            width * 0.33f, height * 0.45f
        )
        close()
    }
    drawPath(wingPath, color = DarkGreen)
}

/** Draws the red crest (tuft of feathers on top of the head). */
private fun DrawScope.drawCrest(
    headCenterX: Float,
    headCenterY: Float,
    headRadius: Float,
    width: Float
) {
    val crestPath = Path().apply {
        // Three little pointed feather tufts
        val baseY = headCenterY - headRadius * 0.85f
        val centerX = headCenterX + width * 0.02f

        moveTo(centerX - width * 0.04f, baseY)
        cubicTo(
            centerX - width * 0.06f, baseY - headRadius * 0.5f,
            centerX - width * 0.01f, baseY - headRadius * 0.7f,
            centerX, baseY - headRadius * 0.55f
        )
        cubicTo(
            centerX + width * 0.01f, baseY - headRadius * 0.75f,
            centerX + width * 0.04f, baseY - headRadius * 0.6f,
            centerX + width * 0.05f, baseY - headRadius * 0.35f
        )
        cubicTo(
            centerX + width * 0.06f, baseY - headRadius * 0.55f,
            centerX + width * 0.08f, baseY - headRadius * 0.3f,
            centerX + width * 0.06f, baseY
        )
        close()
    }
    drawPath(crestPath, color = CrestRed)
}

/**
 * Draws Mithu's big expressive eyes.
 *
 * @param eyeOpenFraction 1.0 = fully open, 0.0 = closed (sleeping).
 *   When closed, the eyes render as curved lines instead of circles.
 */
private fun DrawScope.drawEyes(
    headCenterX: Float,
    headCenterY: Float,
    headRadius: Float,
    width: Float,
    eyeOpenFraction: Float
) {
    val leftEyeX = headCenterX - headRadius * 0.35f
    val rightEyeX = headCenterX + headRadius * 0.35f
    val eyeY = headCenterY - headRadius * 0.05f
    val eyeRadius = headRadius * 0.22f

    if (eyeOpenFraction > 0.1f) {
        // Open eyes: white circle with black pupil
        val scaledEyeHeight = eyeRadius * eyeOpenFraction

        // Left eye
        drawOval(
            color = EyeWhite,
            topLeft = Offset(leftEyeX - eyeRadius, eyeY - scaledEyeHeight),
            size = Size(eyeRadius * 2, scaledEyeHeight * 2)
        )
        drawCircle(
            color = PupilBlack,
            radius = eyeRadius * 0.5f * eyeOpenFraction,
            center = Offset(leftEyeX + eyeRadius * 0.15f, eyeY)
        )
        // Pupil highlight
        drawCircle(
            color = EyeWhite,
            radius = eyeRadius * 0.15f,
            center = Offset(
                leftEyeX + eyeRadius * 0.3f,
                eyeY - eyeRadius * 0.15f
            )
        )

        // Right eye
        drawOval(
            color = EyeWhite,
            topLeft = Offset(rightEyeX - eyeRadius, eyeY - scaledEyeHeight),
            size = Size(eyeRadius * 2, scaledEyeHeight * 2)
        )
        drawCircle(
            color = PupilBlack,
            radius = eyeRadius * 0.5f * eyeOpenFraction,
            center = Offset(rightEyeX + eyeRadius * 0.15f, eyeY)
        )
        // Pupil highlight
        drawCircle(
            color = EyeWhite,
            radius = eyeRadius * 0.15f,
            center = Offset(
                rightEyeX + eyeRadius * 0.3f,
                eyeY - eyeRadius * 0.15f
            )
        )
    } else {
        // Sleeping: draw curved closed-eye lines
        val lineHalfWidth = eyeRadius * 0.9f
        val strokeWidth = width * 0.015f

        // Left eye closed line
        drawLine(
            color = PupilBlack,
            start = Offset(leftEyeX - lineHalfWidth, eyeY),
            end = Offset(leftEyeX + lineHalfWidth, eyeY),
            strokeWidth = strokeWidth
        )
        // Right eye closed line
        drawLine(
            color = PupilBlack,
            start = Offset(rightEyeX - lineHalfWidth, eyeY),
            end = Offset(rightEyeX + lineHalfWidth, eyeY),
            strokeWidth = strokeWidth
        )
    }
}

/** Draws the orange beak pointing to the right. */
private fun DrawScope.drawBeak(
    headCenterX: Float,
    headCenterY: Float,
    headRadius: Float,
    width: Float,
    height: Float
) {
    // Upper beak
    val beakPath = Path().apply {
        val startX = headCenterX + headRadius * 0.65f
        val startY = headCenterY + headRadius * 0.1f

        moveTo(startX, startY - height * 0.025f)
        cubicTo(
            startX + width * 0.10f, startY - height * 0.03f,
            startX + width * 0.16f, startY + height * 0.005f,
            startX + width * 0.14f, startY + height * 0.02f
        )
        // Lower curve of upper beak
        cubicTo(
            startX + width * 0.12f, startY + height * 0.025f,
            startX + width * 0.06f, startY + height * 0.015f,
            startX, startY + height * 0.01f
        )
        close()
    }
    drawPath(beakPath, color = BeakOrange)

    // Beak tip highlight
    val tipPath = Path().apply {
        val startX = headCenterX + headRadius * 0.65f + width * 0.10f
        val startY = headCenterY + headRadius * 0.1f

        moveTo(startX, startY - height * 0.015f)
        cubicTo(
            startX + width * 0.04f, startY - height * 0.01f,
            startX + width * 0.06f, startY + height * 0.005f,
            startX + width * 0.04f, startY + height * 0.018f
        )
        lineTo(startX, startY + height * 0.01f)
        close()
    }
    drawPath(tipPath, color = BeakTip)

    // Lower beak (smaller)
    val lowerBeakPath = Path().apply {
        val startX = headCenterX + headRadius * 0.7f
        val startY = headCenterY + headRadius * 0.18f

        moveTo(startX, startY)
        cubicTo(
            startX + width * 0.06f, startY + height * 0.005f,
            startX + width * 0.08f, startY + height * 0.015f,
            startX + width * 0.06f, startY + height * 0.02f
        )
        cubicTo(
            startX + width * 0.04f, startY + height * 0.025f,
            startX + width * 0.01f, startY + height * 0.015f,
            startX, startY + height * 0.008f
        )
        close()
    }
    drawPath(lowerBeakPath, color = BeakOrange.copy(alpha = 0.8f))
}

/**
 * Draws the front wing with flap animation.
 *
 * @param wingFlapAngle Rotation angle for wing flapping. 0 = resting.
 */
private fun DrawScope.drawWingFront(
    width: Float,
    height: Float,
    wingFlapAngle: Float
) {
    val pivotX = width * 0.55f
    val pivotY = height * 0.40f

    rotate(
        degrees = wingFlapAngle,
        pivot = Offset(pivotX, pivotY)
    ) {
        val wingPath = Path().apply {
            moveTo(pivotX, pivotY)
            cubicTo(
                width * 0.68f, height * 0.44f,
                width * 0.75f, height * 0.52f,
                width * 0.72f, height * 0.64f
            )
            cubicTo(
                width * 0.68f, height * 0.60f,
                width * 0.60f, height * 0.54f,
                width * 0.52f, height * 0.50f
            )
            close()
        }
        drawPath(wingPath, color = DarkGreen)

        // Wing feather detail lines
        val featherPath = Path().apply {
            moveTo(width * 0.56f, height * 0.46f)
            cubicTo(
                width * 0.64f, height * 0.50f,
                width * 0.68f, height * 0.56f,
                width * 0.66f, height * 0.62f
            )
        }
        drawPath(featherPath, color = BodyGreen.copy(alpha = 0.5f))
    }
}

/** Draws two small feet at the bottom of the body. */
private fun DrawScope.drawFeet(
    bodyCenterX: Float,
    bodyCenterY: Float,
    bodyRadiusY: Float,
    width: Float,
    height: Float
) {
    val footY = bodyCenterY + bodyRadiusY - height * 0.02f
    val footWidth = width * 0.04f
    val footHeight = height * 0.06f
    val toeLength = width * 0.035f
    val toeWidth = width * 0.012f

    // Left foot
    val leftFootX = bodyCenterX - width * 0.07f
    drawRoundRect(
        color = FootBrown,
        topLeft = Offset(leftFootX - footWidth / 2, footY),
        size = Size(footWidth, footHeight),
        cornerRadius = CornerRadius(footWidth * 0.3f)
    )
    // Left foot toes
    for (i in -1..1) {
        drawRoundRect(
            color = FootBrown,
            topLeft = Offset(
                leftFootX + i * toeLength * 0.7f - toeWidth / 2,
                footY + footHeight - toeWidth * 0.5f
            ),
            size = Size(toeWidth, toeLength),
            cornerRadius = CornerRadius(toeWidth * 0.4f)
        )
    }

    // Right foot
    val rightFootX = bodyCenterX + width * 0.07f
    drawRoundRect(
        color = FootBrown,
        topLeft = Offset(rightFootX - footWidth / 2, footY),
        size = Size(footWidth, footHeight),
        cornerRadius = CornerRadius(footWidth * 0.3f)
    )
    // Right foot toes
    for (i in -1..1) {
        drawRoundRect(
            color = FootBrown,
            topLeft = Offset(
                rightFootX + i * toeLength * 0.7f - toeWidth / 2,
                footY + footHeight - toeWidth * 0.5f
            ),
            size = Size(toeWidth, toeLength),
            cornerRadius = CornerRadius(toeWidth * 0.4f)
        )
    }
}

/** Draws small star-like sparkles around Mithu when happy/excited. */
private fun DrawScope.drawSparkles(width: Float, height: Float, alpha: Float) {
    val sparkleColor = StarGold.copy(alpha = alpha)
    val sparklePositions = listOf(
        Offset(width * 0.15f, height * 0.12f),
        Offset(width * 0.80f, height * 0.08f),
        Offset(width * 0.88f, height * 0.30f),
        Offset(width * 0.10f, height * 0.35f)
    )
    val sparkleSize = width * 0.03f

    sparklePositions.forEach { pos ->
        // Four-pointed star: draw two crossing lines
        drawLine(
            color = sparkleColor,
            start = Offset(pos.x - sparkleSize, pos.y),
            end = Offset(pos.x + sparkleSize, pos.y),
            strokeWidth = sparkleSize * 0.4f
        )
        drawLine(
            color = sparkleColor,
            start = Offset(pos.x, pos.y - sparkleSize),
            end = Offset(pos.x, pos.y + sparkleSize),
            strokeWidth = sparkleSize * 0.4f
        )
        // Diagonal lines for 8-pointed star
        val diag = sparkleSize * 0.6f
        drawLine(
            color = sparkleColor.copy(alpha = alpha * 0.6f),
            start = Offset(pos.x - diag, pos.y - diag),
            end = Offset(pos.x + diag, pos.y + diag),
            strokeWidth = sparkleSize * 0.25f
        )
        drawLine(
            color = sparkleColor.copy(alpha = alpha * 0.6f),
            start = Offset(pos.x + diag, pos.y - diag),
            end = Offset(pos.x - diag, pos.y + diag),
            strokeWidth = sparkleSize * 0.25f
        )
    }
}

// =============================================================================
// Animation helpers
// =============================================================================

/** Gentle floating bob for IDLE, faster bounce for HAPPY/EXCITED/CELEBRATING. */
@Composable
private fun animateBob(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val duration = when (mood) {
        MithuMood.IDLE -> 2400
        MithuMood.HAPPY -> 1200
        MithuMood.EXCITED, MithuMood.CELEBRATING -> 600
        MithuMood.ENCOURAGING -> 800
        MithuMood.SLEEPING -> 3000
        else -> 2400
    }
    val amplitude = when (mood) {
        MithuMood.IDLE -> 1f
        MithuMood.HAPPY -> 1.5f
        MithuMood.EXCITED, MithuMood.CELEBRATING -> 2.5f
        MithuMood.SLEEPING -> 0.3f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    return raw * amplitude
}

/** Scale bounce for HAPPY/EXCITED/CELEBRATING moods. */
@Composable
private fun animateBounce(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAmplitude = when (mood) {
        MithuMood.HAPPY -> 0.04f
        MithuMood.EXCITED -> 0.07f
        MithuMood.CELEBRATING -> 0.09f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MithuMood.EXCITED, MithuMood.CELEBRATING -> 400
                    else -> 600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )

    // Smooth transition between moods via spring
    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bounce_amplitude"
    )

    return 1f + raw * amplitude
}

/** Rotation: nodding for ENCOURAGING, tilt for THINKING, celebrating spin. */
@Composable
private fun animateRotation(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAmplitude = when (mood) {
        MithuMood.ENCOURAGING -> 8f
        MithuMood.THINKING -> 12f
        MithuMood.CELEBRATING -> 15f
        MithuMood.SILLY -> 20f
        else -> 0f
    }

    val duration = when (mood) {
        MithuMood.ENCOURAGING -> 600
        MithuMood.THINKING -> 2000  // Slow thoughtful tilt
        MithuMood.CELEBRATING -> 350
        MithuMood.SILLY -> 250
        else -> 1000
    }

    val repeatMode = when (mood) {
        MithuMood.THINKING -> RepeatMode.Reverse  // Tilt and hold, then come back
        else -> RepeatMode.Reverse
    }

    val raw by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = FastOutSlowInEasing),
            repeatMode = repeatMode
        ),
        label = "rotation"
    )

    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "rotation_amplitude"
    )

    return raw * amplitude
}

/** Side-to-side sway for DANCING. */
@Composable
private fun animateSway(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAmplitude = when (mood) {
        MithuMood.DANCING -> 1.5f
        MithuMood.SILLY -> 1f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mood == MithuMood.SILLY) 300 else 500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "sway_amplitude"
    )

    return raw * amplitude
}

/** Wing flap rotation for EXCITED and WAVING. */
@Composable
private fun animateWingFlap(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAmplitude = when (mood) {
        MithuMood.EXCITED -> 25f
        MithuMood.WAVING -> 35f
        MithuMood.CELEBRATING -> 20f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MithuMood.EXCITED -> 250
                    MithuMood.WAVING -> 400
                    else -> 350
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wing_flap"
    )

    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "wing_flap_amplitude"
    )

    return raw * amplitude
}

/** Breathing scale for SLEEPING mood. */
@Composable
private fun animateBreathing(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAmplitude = when (mood) {
        MithuMood.SLEEPING -> 0.04f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "breathing_amplitude"
    )

    return 1f + raw * amplitude
}

/** Eye open fraction: 1.0 = open, 0.0 = closed (SLEEPING). Includes blink for SILLY. */
@Composable
private fun animateEyes(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    // For blinking moods, oscillate between open and closed
    val blinkRaw by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mood == MithuMood.SILLY) 300 else 3000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink"
    )

    val targetOpen by animateFloatAsState(
        targetValue = when (mood) {
            MithuMood.SLEEPING -> 0f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "eye_open"
    )

    return when (mood) {
        MithuMood.SLEEPING -> targetOpen
        MithuMood.SILLY -> {
            // Exaggerated blinks: mostly open, quick close
            if (blinkRaw < 0.15f) blinkRaw / 0.15f else 1f
        }
        else -> targetOpen
    }
}

/** Sparkle alpha for HAPPY and EXCITED moods. */
@Composable
private fun animateSparkle(
    transition: InfiniteTransition,
    mood: MithuMood
): Float {
    val targetAlpha = when (mood) {
        MithuMood.HAPPY -> 0.7f
        MithuMood.EXCITED -> 0.9f
        MithuMood.CELEBRATING -> 1f
        else -> 0f
    }

    val raw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle"
    )

    val amplitude by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "sparkle_amplitude"
    )

    return raw * amplitude
}

// =============================================================================
// Previews
// =============================================================================

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuIdlePreview() {
    MithuSeekhoTheme {
        MithuCharacter(mood = MithuMood.IDLE, size = 200.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuHappyPreview() {
    MithuSeekhoTheme {
        MithuCharacter(mood = MithuMood.HAPPY, size = 200.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuSleepingPreview() {
    MithuSeekhoTheme {
        MithuCharacter(mood = MithuMood.SLEEPING, size = 200.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuExcitedPreview() {
    MithuSeekhoTheme {
        MithuCharacter(mood = MithuMood.EXCITED, size = 200.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuSmallPreview() {
    MithuSeekhoTheme {
        MithuCharacter(mood = MithuMood.IDLE, size = 60.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF8E1)
@Composable
private fun MithuAllMoodsPreview() {
    MithuSeekhoTheme {
        androidx.compose.foundation.layout.Column {
            androidx.compose.foundation.layout.Row {
                MithuMood.entries.take(5).forEach { mood ->
                    MithuCharacter(mood = mood, size = 80.dp)
                }
            }
            androidx.compose.foundation.layout.Row {
                MithuMood.entries.drop(5).forEach { mood ->
                    MithuCharacter(mood = mood, size = 80.dp)
                }
            }
        }
    }
}
