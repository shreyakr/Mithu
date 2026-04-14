package com.mithuseekho.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mithuseekho.ui.theme.MithuGreenLight
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import com.mithuseekho.ui.theme.StarGold
import com.mithuseekho.ui.theme.SunshineYellow
import com.mithuseekho.ui.theme.WarmBrown
import com.mithuseekho.ui.theme.WarmBrownLight
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The state of a lesson node on the progress tree.
 */
enum class LessonNodeState {
    /** The lesson is locked — the child hasn't unlocked it yet. */
    LOCKED,
    /** The lesson is the current/next lesson to play. Pulses to attract attention. */
    CURRENT,
    /** The lesson has been completed. Shows a star badge. */
    COMPLETED
}

/**
 * Data for a single lesson node rendered on the tree.
 *
 * @param lessonId Unique identifier for navigation when tapped.
 * @param title Display name shown below the node (e.g., "Colors", "Animals").
 * @param iconResName Resource name for the lesson icon (for future use with actual icons).
 * @param state Whether the lesson is locked, current, or completed.
 */
data class LessonNode(
    val lessonId: String,
    val title: String,
    val iconResName: String,
    val state: LessonNodeState
)

// -- Node position layout for 6 lessons ------------------------------------
// Each position is expressed as a fraction of the tree's width and height.
// Row 1 (bottom): centered
// Row 2: left and right
// Row 3: centered
// Row 4 (top): left and right

private data class TreeNodePosition(val xFraction: Float, val yFraction: Float)

private val NODE_POSITIONS = listOf(
    TreeNodePosition(0.50f, 0.88f),  // Lesson 1 — bottom center
    TreeNodePosition(0.25f, 0.70f),  // Lesson 2 — left
    TreeNodePosition(0.75f, 0.70f),  // Lesson 3 — right
    TreeNodePosition(0.50f, 0.50f),  // Lesson 4 — center
    TreeNodePosition(0.25f, 0.30f),  // Lesson 5 — left
    TreeNodePosition(0.75f, 0.30f),  // Lesson 6 — right
)

// -- Colors for lesson nodes ------------------------------------------------

private val NodeColorCompleted = SunshineYellow
private val NodeColorCurrent = MithuGreenLight
private val NodeColorLocked = Color(0xFFBDBDBD) // Material gray 400
private val NodeBorderCompleted = StarGold
private val NodeBorderCurrent = Color(0xFF66BB6A) // Green 400
private val NodeBorderLocked = Color(0xFF9E9E9E) // Gray 500
private val StarColor = StarGold
private val LockColor = Color(0xFF757575)

// -- Trunk and branch colors ------------------------------------------------

private val TrunkBrownDark = WarmBrown
private val TrunkBrownLight = WarmBrownLight
private val LeafGreen = MithuGreenLight
private val LeafGreenDark = Color(0xFF81C784) // Green 300

/**
 * The Progress Tree — the home screen centerpiece.
 *
 * Displays a whimsical tree drawn with Canvas. The trunk curves gently
 * upward and branches extend outward to hold lesson nodes. Each node
 * is a colorful circle that the child can tap to start or revisit a lesson.
 *
 * Visual states:
 * - **COMPLETED**: Full-color node (yellow) with a small gold star badge.
 * - **CURRENT**: Green pulsing node that gently scales up and down to
 *   attract attention. This is the next lesson to play.
 * - **LOCKED**: Gray node with a small lock icon. Not tappable.
 *
 * The tree feels alive: small leaf shapes sway gently in the background.
 *
 * @param lessons List of lesson nodes to display. Supports up to 6 for Level 1.
 * @param onLessonTap Callback when a non-locked lesson is tapped, with the lesson ID.
 * @param modifier Standard modifier.
 */
@Composable
fun ProgressTree(
    lessons: List<LessonNode>,
    onLessonTap: (lessonId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tree")

    // Leaf sway animation
    val leafSway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leaf_sway"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val treeWidth = constraints.maxWidth.toFloat()
        val treeHeight = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        // -- Canvas layer: trunk, branches, and leaves -----------------------
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTrunk(treeWidth, treeHeight)
            drawBranches(treeWidth, treeHeight, lessons.size)
            drawLeaves(treeWidth, treeHeight, leafSway)
        }

        // -- Overlay: lesson nodes as composables ----------------------------
        val nodeSize = 56.dp // Minimum 56dp touch target

        lessons.forEachIndexed { index, lesson ->
            if (index < NODE_POSITIONS.size) {
                val position = NODE_POSITIONS[index]
                val nodeSizePx = with(density) { nodeSize.toPx() }

                LessonNodeComposable(
                    node = lesson,
                    infiniteTransition = infiniteTransition,
                    onTap = { onLessonTap(lesson.lessonId) },
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (treeWidth * position.xFraction - nodeSizePx / 2).roundToInt(),
                                y = (treeHeight * position.yFraction - nodeSizePx / 2).roundToInt()
                            )
                        }
                        .size(nodeSize)
                )
            }
        }
    }
}

// =============================================================================
// Tree Drawing (Canvas)
// =============================================================================

/** Draws the main tree trunk — a slightly curved brown shape. */
private fun DrawScope.drawTrunk(width: Float, height: Float) {
    val trunkPath = Path().apply {
        // Left edge of trunk
        moveTo(width * 0.44f, height * 0.95f)
        cubicTo(
            width * 0.43f, height * 0.80f,
            width * 0.42f, height * 0.60f,
            width * 0.44f, height * 0.22f
        )
        // Top of trunk (slightly wider)
        lineTo(width * 0.56f, height * 0.22f)
        // Right edge of trunk
        cubicTo(
            width * 0.58f, height * 0.60f,
            width * 0.57f, height * 0.80f,
            width * 0.56f, height * 0.95f
        )
        close()
    }

    // Gradient from dark brown at base to lighter brown at top
    drawPath(
        path = trunkPath,
        brush = Brush.verticalGradient(
            colors = listOf(TrunkBrownLight, TrunkBrownDark),
            startY = height * 0.22f,
            endY = height * 0.95f
        )
    )

    // Bark texture: a few subtle lines
    val barkColor = TrunkBrownDark.copy(alpha = 0.3f)
    drawLine(
        color = barkColor,
        start = Offset(width * 0.47f, height * 0.40f),
        end = Offset(width * 0.48f, height * 0.60f),
        strokeWidth = 2f
    )
    drawLine(
        color = barkColor,
        start = Offset(width * 0.52f, height * 0.50f),
        end = Offset(width * 0.51f, height * 0.75f),
        strokeWidth = 2f
    )
}

/** Draws branches extending from the trunk to each lesson node position. */
private fun DrawScope.drawBranches(width: Float, height: Float, lessonCount: Int) {
    val branchStroke = Stroke(
        width = width * 0.025f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val branchColor = TrunkBrownLight

    // Trunk center X at various heights
    fun trunkX(yFraction: Float): Float {
        // Slight curve matching the trunk path
        return width * (0.50f + (yFraction - 0.5f) * 0.02f)
    }

    // Draw branches to each node position that has a lesson
    val positionsToRender = NODE_POSITIONS.take(lessonCount)
    positionsToRender.forEachIndexed { index, pos ->
        val startX = trunkX(pos.yFraction)
        val startY = height * pos.yFraction
        val endX = width * pos.xFraction
        val endY = height * pos.yFraction

        // Only draw a branch if the node isn't on the trunk center line
        val isOffset = (pos.xFraction - 0.5f).let { it > 0.05f || it < -0.05f }
        if (isOffset) {
            val branchPath = Path().apply {
                moveTo(startX, startY)
                val controlX = (startX + endX) / 2
                // Branch curves slightly upward
                val controlY = startY - height * 0.03f
                quadraticTo(controlX, controlY, endX, endY)
            }
            drawPath(
                path = branchPath,
                color = branchColor,
                style = branchStroke
            )
        } else {
            // For centered nodes, draw a small horizontal platform
            drawLine(
                color = branchColor,
                start = Offset(startX - width * 0.04f, startY),
                end = Offset(startX + width * 0.04f, startY),
                strokeWidth = branchStroke.width
            )
        }
    }
}

/** Draws decorative leaves around the tree to give it life. */
private fun DrawScope.drawLeaves(width: Float, height: Float, sway: Float) {
    // Leaf cluster positions
    val leafClusters = listOf(
        Offset(width * 0.18f, height * 0.25f),
        Offset(width * 0.82f, height * 0.25f),
        Offset(width * 0.15f, height * 0.45f),
        Offset(width * 0.85f, height * 0.45f),
        Offset(width * 0.30f, height * 0.18f),
        Offset(width * 0.70f, height * 0.18f),
        Offset(width * 0.42f, height * 0.15f),
        Offset(width * 0.58f, height * 0.15f),
        Offset(width * 0.20f, height * 0.62f),
        Offset(width * 0.80f, height * 0.62f),
    )

    val leafSize = width * 0.04f

    leafClusters.forEachIndexed { index, center ->
        // Each leaf sways at a slightly different phase
        val phase = index * 0.7f
        val localSway = sin(sway * Math.PI.toFloat() + phase) * leafSize * 0.3f

        val leafPath = Path().apply {
            moveTo(center.x + localSway, center.y - leafSize)
            cubicTo(
                center.x + leafSize + localSway, center.y - leafSize * 0.5f,
                center.x + leafSize + localSway, center.y + leafSize * 0.5f,
                center.x + localSway, center.y + leafSize
            )
            cubicTo(
                center.x - leafSize + localSway, center.y + leafSize * 0.5f,
                center.x - leafSize + localSway, center.y - leafSize * 0.5f,
                center.x + localSway, center.y - leafSize
            )
            close()
        }

        val leafColor = if (index % 2 == 0) LeafGreen else LeafGreenDark
        drawPath(leafPath, color = leafColor.copy(alpha = 0.6f))
    }
}

// =============================================================================
// Lesson Node Composable
// =============================================================================

/**
 * A single lesson node on the tree.
 *
 * Renders as a colored circle with a label. State determines color and behavior:
 * - COMPLETED: yellow with star, tappable
 * - CURRENT: green with pulse animation, tappable
 * - LOCKED: gray with lock icon, not tappable
 */
@Composable
private fun LessonNodeComposable(
    node: LessonNode,
    infiniteTransition: InfiniteTransition,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for CURRENT node
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_${node.lessonId}"
    )

    val currentScale = when (node.state) {
        LessonNodeState.CURRENT -> pulseScale
        else -> 1f
    }

    val nodeColor = when (node.state) {
        LessonNodeState.COMPLETED -> NodeColorCompleted
        LessonNodeState.CURRENT -> NodeColorCurrent
        LessonNodeState.LOCKED -> NodeColorLocked
    }

    val borderColor = when (node.state) {
        LessonNodeState.COMPLETED -> NodeBorderCompleted
        LessonNodeState.CURRENT -> NodeBorderCurrent
        LessonNodeState.LOCKED -> NodeBorderLocked
    }

    val isTappable = node.state != LessonNodeState.LOCKED

    Box(
        modifier = modifier
            .scale(currentScale)
            .semantics {
                contentDescription = when (node.state) {
                    LessonNodeState.LOCKED -> "${node.title} lesson, locked"
                    LessonNodeState.CURRENT -> "${node.title} lesson, tap to play"
                    LessonNodeState.COMPLETED -> "${node.title} lesson, completed"
                }
                if (isTappable) {
                    role = Role.Button
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isTappable) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onTap
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = CircleShape,
            color = nodeColor,
            border = androidx.compose.foundation.BorderStroke(3.dp, borderColor),
            shadowElevation = if (node.state == LessonNodeState.CURRENT) 6.dp else 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (node.state) {
                    LessonNodeState.LOCKED -> {
                        // Lock icon drawn with text (simple placeholder)
                        Text(
                            text = "\uD83D\uDD12",
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    LessonNodeState.COMPLETED -> {
                        // Star icon for completed
                        Text(
                            text = "\u2B50",
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    LessonNodeState.CURRENT -> {
                        // Show first letter of title as an inviting label
                        Text(
                            text = node.title.take(1),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Previews
// =============================================================================

private val sampleLessons = listOf(
    LessonNode("colors", "Colors", "ic_colors", LessonNodeState.COMPLETED),
    LessonNode("animals", "Animals", "ic_animals", LessonNodeState.COMPLETED),
    LessonNode("fruits", "Fruits", "ic_fruits", LessonNodeState.CURRENT),
    LessonNode("numbers", "Numbers", "ic_numbers", LessonNodeState.LOCKED),
    LessonNode("family", "Family", "ic_family", LessonNodeState.LOCKED),
    LessonNode("body", "Body", "ic_body", LessonNodeState.LOCKED),
)

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFF8E1,
    widthDp = 360,
    heightDp = 640
)
@Composable
private fun ProgressTreePreview() {
    MithuSeekhoTheme {
        ProgressTree(
            lessons = sampleLessons,
            onLessonTap = {}
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFF8E1,
    widthDp = 360,
    heightDp = 640
)
@Composable
private fun ProgressTreeAllCompletedPreview() {
    MithuSeekhoTheme {
        ProgressTree(
            lessons = sampleLessons.map { it.copy(state = LessonNodeState.COMPLETED) },
            onLessonTap = {}
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFF8E1,
    widthDp = 360,
    heightDp = 640
)
@Composable
private fun ProgressTreeFirstLessonPreview() {
    MithuSeekhoTheme {
        ProgressTree(
            lessons = listOf(
                sampleLessons[0].copy(state = LessonNodeState.CURRENT),
                sampleLessons[1].copy(state = LessonNodeState.LOCKED),
                sampleLessons[2].copy(state = LessonNodeState.LOCKED),
            ),
            onLessonTap = {}
        )
    }
}
