package com.krish.canopy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.krish.canopy.ui.theme.Amber
import com.krish.canopy.ui.theme.Cream
import com.krish.canopy.ui.theme.ForestDeep
import com.krish.canopy.ui.theme.Leaf
import com.krish.canopy.ui.theme.LeafLight
import com.krish.canopy.ui.theme.Teal500
import com.krish.canopy.ui.theme.Teal600
import com.krish.canopy.ui.theme.Teal700
import com.krish.canopy.ui.theme.TrunkBrown
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

/** Human label for a Life Tree stage (0..5, from Logic.treeStage). */
fun lifeTreeStageName(stage: Int): String = when (stage.coerceIn(0, 5)) {
    0 -> "Seedling"
    1 -> "Sprout"
    2 -> "Young sapling"
    3 -> "Growing tree"
    4 -> "Young tree"
    else -> "Full bloom"
}

// Leaf-cluster centres in a 100x100 design space, ordered centre-out so
// lower stages simply draw fewer of them. Fully deterministic — no
// randomness, the tree is identical on every frame and device; the only
// variation is fixed sine offsets per leaf index.
private data class Cluster(val x: Float, val y: Float, val scale: Float)

private val CanopyClusters = listOf(
    Cluster(50f, 32f, 1.15f), Cluster(40f, 36f, 1.0f), Cluster(60f, 36f, 1.0f),
    Cluster(50f, 22f, 1.0f), Cluster(34f, 28f, 0.9f), Cluster(66f, 28f, 0.9f),
    Cluster(42f, 44f, 0.95f), Cluster(58f, 44f, 0.95f), Cluster(28f, 38f, 0.8f),
    Cluster(72f, 38f, 0.8f), Cluster(38f, 18f, 0.8f), Cluster(62f, 18f, 0.8f),
    Cluster(50f, 14f, 0.75f), Cluster(30f, 48f, 0.7f), Cluster(70f, 48f, 0.7f),
    Cluster(44f, 28f, 0.85f), Cluster(56f, 28f, 0.85f), Cluster(36f, 52f, 0.65f),
    Cluster(64f, 52f, 0.65f), Cluster(50f, 50f, 0.8f),
)

private val FruitSpots = listOf(
    Offset(44f, 30f), Offset(58f, 26f), Offset(52f, 40f), Offset(36f, 40f),
    Offset(66f, 42f), Offset(48f, 18f), Offset(62f, 34f), Offset(40f, 48f),
    Offset(58f, 48f), Offset(30f, 32f), Offset(70f, 30f),
)

// Back layer sits darker, front layer catches the light. Flat fills only.
private val BackLeafColors = listOf(Teal700, Teal600, Leaf, Teal600)
private val FrontLeafColors = listOf(Leaf, LeafLight, Teal500, Leaf)

/**
 * The signature Life Tree, drawn on Canvas. [stage] 0 = seedling …
 * 5 = full bloom with amber fruit (Logic.treeStage). [growth] 0f..1f is
 * progress within the stage (Logic.treeGrowth); changes to either ease
 * over ~700ms so a check-in visibly grows the tree, then it sits still —
 * no idle sway, no glow, no floating decoration. Works flat on cream
 * and on the forest hero.
 */
@Composable
fun LifeTree(
    stage: Int,
    modifier: Modifier = Modifier,
    growth: Float = 1f,
) {
    val s = stage.coerceIn(0, 5)
    val g = growth.coerceIn(0f, 1f)
    // One eased maturity value drives canopy scale, trunk and branches,
    // so stage changes grow instead of popping. Starts at target, so
    // first composition is still — motion only follows real progress.
    val maturity by animateFloatAsState(
        targetValue = s + g,
        animationSpec = tween(durationMillis = 700),
        label = "lifeTreeGrowth",
    )
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Life tree, ${lifeTreeStageName(s)}, stage ${s + 1} of 6"
        },
    ) {
        val unit = size.minDimension / 100f
        // Centre the 100x100 design space if the canvas isn't square.
        val dx = (size.width - size.minDimension) / 2f
        val dy = (size.height - size.minDimension) / 2f
        fun q(x: Float, y: Float) = Offset(dx + x * unit, dy + y * unit)

        drawGround(q = ::q, unit = unit, stage = s)

        if (s == 0) {
            drawSprout(q = ::q, unit = unit)
            return@Canvas
        }

        val canopyScale = 0.56f + 0.087f * maturity
        fun canopyPoint(x: Float, y: Float): Offset =
            q(50f + (x - 50f) * canopyScale, 34f + (y - 34f) * canopyScale)

        val trunkTopY = 60f - 2.6f * maturity
        drawTrunk(q = ::q, unit = unit, topY = trunkTopY, maturity = maturity)

        val clusterCount = when (s) {
            1 -> 5
            2 -> 9
            3 -> 13
            4 -> 17
            else -> CanopyClusters.size
        }
        val clusters = CanopyClusters.take(clusterCount)

        if (s >= 2) {
            drawBranches(
                clusters = clusters,
                stage = s,
                trunkTopY = trunkTopY,
                unit = unit,
                maturity = maturity,
                point = ::canopyPoint,
                q = ::q,
            )
        }

        // Canopy: two passes of leaf clusters, back (dark) then front
        // (light, veined). Each cluster fans leaves outward from the
        // canopy centre, like real growth reaching for light.
        clusters.forEachIndexed { i, cluster ->
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                designX = cluster.x,
                designY = cluster.y,
                leafLength = 10.5f * cluster.scale * canopyScale * unit,
                index = i,
                front = false,
            )
        }
        clusters.forEachIndexed { i, cluster ->
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                designX = cluster.x,
                designY = cluster.y,
                leafLength = 7.6f * cluster.scale * canopyScale * unit,
                index = i,
                front = true,
            )
        }

        // Amber fruit from stage 3 up — the one warm accent, earned.
        val fruitCount = when (s) {
            3 -> 5
            4 -> 8
            5 -> FruitSpots.size
            else -> 0
        }
        FruitSpots.take(fruitCount).forEach { spot ->
            val centre = canopyPoint(spot.x, spot.y)
            drawCircle(Amber, radius = 2.4f * unit, center = centre)
            drawCircle(
                Cream.copy(alpha = 0.85f),
                radius = 0.7f * unit,
                center = centre + Offset(-0.8f * unit, -0.8f * unit),
            )
        }
    }
}

/** One pointed leaf: base at [base], tip up, rotated by [angleDeg]. */
private fun DrawScope.drawLeaf(
    base: Offset,
    length: Float,
    width: Float,
    angleDeg: Float,
    color: Color,
    vein: Color? = null,
) {
    withTransform({ rotate(angleDeg, base) }) {
        val leaf = Path().apply {
            moveTo(base.x, base.y)
            quadraticBezierTo(
                base.x - width / 2f, base.y - length * 0.42f,
                base.x, base.y - length,
            )
            quadraticBezierTo(
                base.x + width / 2f, base.y - length * 0.42f,
                base.x, base.y,
            )
            close()
        }
        drawPath(leaf, color)
        if (vein != null) {
            drawLine(
                vein,
                Offset(base.x, base.y - length * 0.08f),
                Offset(base.x, base.y - length * 0.86f),
                strokeWidth = length * 0.045f,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawCluster(
    centre: Offset,
    designX: Float,
    designY: Float,
    leafLength: Float,
    index: Int,
    front: Boolean,
) {
    // Outward direction from canopy centre (50, 34), as a rotation from
    // straight up. Bottom clusters fringe downward, top ones reach up.
    val outward = (atan2(designX - 50f, -(designY - 34f)) * 180.0 / PI).toFloat()
    val fan = if (front) listOf(-30f, 0f, 30f) else listOf(-55f, -28f, 0f, 28f, 55f)
    val colours = if (front) FrontLeafColors else BackLeafColors
    fan.forEachIndexed { j, offset ->
        val edgeFactor = 1f - 0.22f * (kotlin.math.abs(offset) / 55f)
        val variation = 1f + 0.07f * sin(index * 2.39f + j * 1.71f)
        val length = leafLength * edgeFactor * variation
        drawLeaf(
            base = centre,
            length = length,
            width = length * if (front) 0.40f else 0.44f,
            angleDeg = outward + offset,
            color = colours[(index + j) % colours.size],
            vein = if (front) Teal700.copy(alpha = 0.45f) else null,
        )
    }
}

private fun DrawScope.drawGround(
    q: (Float, Float) -> Offset,
    unit: Float,
    stage: Int,
) {
    // Flat horizon line — no mound blob.
    drawLine(
        Teal700.copy(alpha = 0.55f),
        q(20f, 86f),
        q(80f, 86f),
        strokeWidth = 1.6f * unit,
        cap = StrokeCap.Round,
    )
    // Grass ticks, fixed positions.
    listOf(26f, 33f, 40f, 61f, 68f, 75f).forEachIndexed { i, x ->
        val lean = if (i % 2 == 0) -1.2f else 1.2f
        drawLine(
            Leaf.copy(alpha = 0.8f),
            q(x, 86f),
            q(x + lean, 82.5f),
            strokeWidth = 1.1f * unit,
            cap = StrokeCap.Round,
        )
    }
    // Fallen fruit under a mature tree.
    if (stage >= 4) {
        listOf(38f, 63f).forEach { x ->
            drawCircle(Amber, radius = 1.8f * unit, center = q(x, 84.2f))
        }
    }
}

private fun DrawScope.drawSprout(q: (Float, Float) -> Offset, unit: Float) {
    // Seed at the soil line.
    drawOval(
        color = TrunkBrown,
        topLeft = q(46.5f, 82.5f),
        size = Size(7f * unit, 4.5f * unit),
    )
    val stem = Path().apply {
        moveTo(q(50f, 84f).x, q(50f, 84f).y)
        quadraticBezierTo(
            q(49f, 70f).x, q(49f, 70f).y,
            q(50f, 58f).x, q(50f, 58f).y,
        )
    }
    drawPath(
        stem,
        color = Teal600,
        style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round),
    )
    drawLeaf(q(50f, 59f), length = 16f * unit, width = 7f * unit, angleDeg = -42f, color = Leaf, vein = Teal700.copy(alpha = 0.45f))
    drawLeaf(q(50f, 57f), length = 18f * unit, width = 7.5f * unit, angleDeg = 40f, color = LeafLight, vein = Teal700.copy(alpha = 0.45f))
    drawLeaf(q(50f, 56f), length = 10f * unit, width = 4.5f * unit, angleDeg = 0f, color = Teal500)
}

private fun DrawScope.drawTrunk(
    q: (Float, Float) -> Offset,
    unit: Float,
    topY: Float,
    maturity: Float,
) {
    val half = 1.6f + 0.5f * maturity
    val trunk = Path().apply {
        // Root flare at the base, gentle taper to the crown.
        moveTo(q(50f - half - 1.6f, 86f).x, q(50f - half - 1.6f, 86f).y)
        quadraticBezierTo(
            q(50f - half, 70f).x, q(50f - half, 70f).y,
            q(50f - half * 0.5f, topY).x, q(50f - half * 0.5f, topY).y,
        )
        lineTo(q(50f + half * 0.5f, topY).x, q(50f + half * 0.5f, topY).y)
        quadraticBezierTo(
            q(50f + half, 70f).x, q(50f + half, 70f).y,
            q(50f + half + 1.6f, 86f).x, q(50f + half + 1.6f, 86f).y,
        )
        close()
    }
    drawPath(trunk, color = TrunkBrown)
    // Bark lines.
    listOf(-0.45f, 0.35f).forEach { offset ->
        val bark = Path().apply {
            moveTo(q(50f + half * offset, 84f).x, q(50f + half * offset, 84f).y)
            quadraticBezierTo(
                q(50f + half * offset * 0.8f, 72f).x, q(50f + half * offset * 0.8f, 72f).y,
                q(50f + half * offset * 0.5f, topY + 4f).x, q(50f + half * offset * 0.5f, topY + 4f).y,
            )
        }
        drawPath(
            bark,
            color = ForestDeep.copy(alpha = 0.25f),
            style = Stroke(width = 0.7f * unit, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawBranches(
    clusters: List<Cluster>,
    stage: Int,
    trunkTopY: Float,
    unit: Float,
    maturity: Float,
    point: (Float, Float) -> Offset,
    q: (Float, Float) -> Offset,
) {
    // Limb endpoints: side clusters first, outer limbs as the tree ages.
    val limbIndices = when {
        stage >= 4 -> listOf(1, 2, 3, 4, 5, 8, 9)
        stage == 3 -> listOf(1, 2, 3, 4, 5)
        else -> listOf(1, 2, 3)
    }
    val baseWidth = (1.5f + 0.35f * maturity) * unit
    limbIndices.forEachIndexed { i, clusterIndex ->
        val cluster = clusters.getOrNull(clusterIndex) ?: return@forEachIndexed
        val start = q(50f, trunkTopY + 10f - (i % 3) * 3f)
        val end = point(cluster.x, cluster.y)
        // Two tapered segments with a slight upward bow at the joint.
        val joint = Offset(
            start.x + (end.x - start.x) * 0.55f,
            start.y + (end.y - start.y) * 0.55f - 2f * unit,
        )
        drawLine(TrunkBrown, start, joint, baseWidth, StrokeCap.Round)
        drawLine(TrunkBrown, joint, end, baseWidth * 0.55f, StrokeCap.Round)
    }
}
