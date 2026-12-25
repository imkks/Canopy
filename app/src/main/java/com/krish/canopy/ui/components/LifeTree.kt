package com.krish.canopy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.krish.canopy.ui.theme.Amber
import com.krish.canopy.ui.theme.AmberLight
import com.krish.canopy.ui.theme.Leaf
import com.krish.canopy.ui.theme.LeafLight
import com.krish.canopy.ui.theme.Teal500
import com.krish.canopy.ui.theme.Teal600
import com.krish.canopy.ui.theme.Teal700
import com.krish.canopy.ui.theme.TrunkBrown

/** Human label for a Life Tree stage (0..5, from Logic.treeStage). */
fun lifeTreeStageName(stage: Int): String = when (stage.coerceIn(0, 5)) {
    0 -> "Seedling"
    1 -> "Sprout"
    2 -> "Young sapling"
    3 -> "Growing tree"
    4 -> "Young tree"
    else -> "Full bloom"
}

// Canopy blob offsets (x, y, radius) in a 100x100 design space, centre-out
// so lower stages simply draw fewer of them. Deterministic — no randomness,
// the tree must look identical on every frame/device.
private data class Blob(val x: Float, val y: Float, val r: Float)

private val CanopyBlobs = listOf(
    Blob(50f, 30f, 15f), Blob(38f, 36f, 12f), Blob(62f, 36f, 12f),
    Blob(50f, 20f, 12f), Blob(31f, 44f, 10f), Blob(69f, 44f, 10f),
    Blob(42f, 26f, 11f), Blob(58f, 26f, 11f), Blob(50f, 40f, 13f),
    Blob(26f, 34f, 9f), Blob(74f, 34f, 9f), Blob(36f, 48f, 9f),
    Blob(64f, 48f, 9f), Blob(44f, 14f, 9f), Blob(57f, 14f, 9f),
    Blob(22f, 45f, 7.5f), Blob(78f, 45f, 7.5f), Blob(50f, 50f, 10f),
    Blob(33f, 24f, 8f), Blob(67f, 24f, 8f), Blob(50f, 8f, 7f),
)

private val FruitSpots = listOf(
    Offset(42f, 28f), Offset(60f, 24f), Offset(52f, 40f), Offset(34f, 40f),
    Offset(68f, 42f), Offset(47f, 16f), Offset(63f, 34f), Offset(38f, 50f),
    Offset(58f, 50f), Offset(28f, 32f), Offset(72f, 30f), Offset(50f, 30f),
)

private val LeafColors = listOf(Leaf, Teal500, LeafLight, Teal600, Leaf, Teal500)

/**
 * The signature Life Tree, drawn on Canvas. [stage] 0 = sprout … 5 = full
 * bloom with amber fruit (Logic.treeStage). [growth] 0f..1f gently scales
 * the canopy within a stage (Logic.treeGrowth). Works on cream and on
 * forest heroes.
 */
@Composable
fun LifeTree(
    stage: Int,
    modifier: Modifier = Modifier,
    growth: Float = 1f,
) {
    val s = stage.coerceIn(0, 5)
    val g = growth.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 100f
        // Centre the 100x100 design space if the canvas isn't square.
        val dx = (size.width - size.minDimension) / 2f
        val dy = (size.height - size.minDimension) / 2f
        fun q(x: Float, y: Float) = Offset(dx + x * unit, dy + y * unit)

        // Warm glow behind a mature tree.
        if (s >= 4) {
            drawCircle(
                color = Amber.copy(alpha = if (s == 5) 0.20f else 0.13f),
                radius = 40f * unit,
                center = q(50f, 32f),
            )
        }

        // Ground mound.
        drawOval(
            color = Teal700.copy(alpha = 0.85f),
            topLeft = q(24f, 82f),
            size = Size(52f * unit, 10f * unit),
        )
        drawOval(
            color = Leaf.copy(alpha = 0.55f),
            topLeft = q(32f, 81f),
            size = Size(36f * unit, 7f * unit),
        )

        if (s == 0) {
            // Sprout: curved stem + two leaves.
            val stem = Path().apply {
                moveTo(dx + 50f * unit, dy + 84f * unit)
                quadraticBezierTo(
                    dx + 49f * unit, dy + 68f * unit,
                    dx + 50f * unit, dy + 56f * unit,
                )
            }
            drawPath(
                stem,
                color = Teal600,
                style = Stroke(width = 3.2f * unit, cap = StrokeCap.Round),
            )
            // Leaves as rotated ellipses approximated with ovals + tip circles.
            drawOval(
                color = Leaf,
                topLeft = q(32f, 42f),
                size = Size(20f * unit, 11f * unit),
            )
            drawOval(
                color = LeafLight,
                topLeft = q(49f, 38f),
                size = Size(20f * unit, 11f * unit),
            )
            drawCircle(Amber, radius = 2.6f * unit, center = q(50f, 54f))
            return@Canvas
        }

        // Trunk height/width grow with stage.
        val trunkTopY = when (s) {
            1 -> 58f
            2 -> 52f
            else -> 48f
        }
        val trunkHalf = 1.8f + s * 0.55f
        val trunk = Path().apply {
            moveTo(dx + (50f - trunkHalf - 1.2f) * unit, dy + 85f * unit)
            quadraticBezierTo(
                dx + (50f - trunkHalf) * unit, dy + 66f * unit,
                dx + (50f - trunkHalf * 0.55f) * unit, dy + trunkTopY * unit,
            )
            lineTo(dx + (50f + trunkHalf * 0.55f) * unit, dy + trunkTopY * unit)
            quadraticBezierTo(
                dx + (50f + trunkHalf) * unit, dy + 66f * unit,
                dx + (50f + trunkHalf + 1.2f) * unit, dy + 85f * unit,
            )
            close()
        }
        drawPath(trunk, color = TrunkBrown)

        // Branches reaching into the canopy.
        if (s >= 2) {
            val branchWidth = (1.6f + s * 0.35f) * unit
            val branchColor = TrunkBrown
            drawLine(branchColor, q(50f, 56f), q(36f, 40f), branchWidth, StrokeCap.Round)
            drawLine(branchColor, q(50f, 54f), q(64f, 40f), branchWidth, StrokeCap.Round)
            drawLine(branchColor, q(50f, 52f), q(50f, 34f), branchWidth, StrokeCap.Round)
            if (s >= 4) {
                drawLine(branchColor, q(50f, 58f), q(28f, 46f), branchWidth * 0.8f, StrokeCap.Round)
                drawLine(branchColor, q(50f, 58f), q(72f, 46f), branchWidth * 0.8f, StrokeCap.Round)
            }
        }

        // Canopy: more + bigger blobs per stage, scaled by growth.
        val blobCount = when (s) {
            1 -> 5
            2 -> 9
            3 -> 13
            4 -> 17
            else -> CanopyBlobs.size
        }
        val canopyScale = (0.62f + s * 0.085f) * (0.88f + g * 0.14f)
        CanopyBlobs.take(blobCount).forEachIndexed { i, blob ->
            val cx = 50f + (blob.x - 50f) * canopyScale
            val cy = 34f + (blob.y - 34f) * canopyScale
            drawCircle(
                color = LeafColors[i % LeafColors.size],
                radius = blob.r * canopyScale * unit,
                center = q(cx, cy),
            )
        }
        // Highlight leaves on top for depth.
        CanopyBlobs.take(blobCount / 2).forEach { blob ->
            val cx = 50f + (blob.x - 50f) * canopyScale - 2.5f
            val cy = 34f + (blob.y - 34f) * canopyScale - 3f
            drawCircle(
                color = LeafLight.copy(alpha = 0.75f),
                radius = blob.r * canopyScale * 0.42f * unit,
                center = q(cx, cy),
            )
        }

        // Amber fruit from stage 3 up.
        val fruitCount = when (s) {
            3 -> 4
            4 -> 8
            5 -> FruitSpots.size
            else -> 0
        }
        FruitSpots.take(fruitCount).forEachIndexed { i, spot ->
            val cx = 50f + (spot.x - 50f) * canopyScale
            val cy = 34f + (spot.y - 34f) * canopyScale
            drawCircle(
                color = if (i % 3 == 0) AmberLight else Amber,
                radius = 2.7f * unit,
                center = q(cx, cy),
            )
        }
    }
}
