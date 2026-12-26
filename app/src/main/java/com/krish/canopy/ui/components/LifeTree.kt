package com.krish.canopy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.krish.canopy.ui.theme.CanopyMotion
import com.krish.canopy.ui.theme.CanopyPalette
import com.krish.canopy.ui.theme.canopy
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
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

// The Life Tree is the one bright element. Design standard: unslop by
// Damir Sokolovsky (@heydamir), CC BY 4.0. The chrome around it stays
// quiet so this can carry the color and the craft.
//
// Signature: one hairline day arc over the tree does three jobs. The
// sun (or moon) sits where the day actually is, the danger window is a
// marked segment of the same arc, and growth rings on the ground count
// the weeks behind the user. Light on the leaves follows the hour.
// Everything drawn here is real state: stage, growth, time, danger
// window, clean days, slips. Nothing loops or pulses. Growth tweens
// once when progress changes, then the tree sits still.

private data class Cluster(val x: Float, val y: Float, val scale: Float)

// Leaf-cluster centres in a 100x100 design space, ordered centre-out so
// lower stages simply draw fewer of them. Fully deterministic. The
// tree is identical on every device; variation is fixed sine offsets.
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

// Fallen-leaf spots on the ground line, one per slip, capped.
private val FallenSpots = listOf(34f, 42f, 58f, 66f, 38f, 62f)

/**
 * The Life Tree, drawn on Canvas.
 *
 * [stage] 0 seedling to 5 full bloom (Logic.treeStage). [growth] 0f to
 * 1f is progress within the stage (Logic.treeGrowth). Changes ease
 * over 500ms with the one system curve, newest clusters unfurling
 * last, so a check-in visibly grows the tree.
 *
 * Living-interface parameters, all optional with defaults so existing
 * call sites compile and already get time-of-day light:
 * - [hourOfDay] 0f to 24f. Null reads the device clock once. Drives
 *   sun/moon position on the day arc, leaf light (warm at dawn and
 *   dusk, cool at night) and shadow direction.
 * - [dangerWindow] the user's hard hours, end hour inclusive, like
 *   20..22 for 8pm to 11pm. Drawn as a marked segment of the day arc,
 *   full strength when the current hour is inside it.
 * - [cleanDays] total clean days. Growth rings on the ground count
 *   whole weeks, up to ten. Null falls back to one ring per stage.
 * - [slipDays] slips so far, drawn as fallen leaves. History stays
 *   visible and unshamed, up to six leaves.
 * - [showDayArc] false for small sizes where the dial would clutter,
 *   like a 48dp row thumbnail. Light and rings still apply.
 */
@Composable
fun LifeTree(
    stage: Int,
    modifier: Modifier = Modifier,
    growth: Float = 1f,
    hourOfDay: Float? = null,
    dangerWindow: IntRange? = null,
    cleanDays: Int? = null,
    slipDays: Int = 0,
    showDayArc: Boolean = true,
) {
    val palette = MaterialTheme.canopy
    val s = stage.coerceIn(0, 5)
    val g = growth.coerceIn(0f, 1f)
    val deviceHour = remember {
        val now = LocalTime.now()
        now.hour + now.minute / 60f
    }
    val hour = (hourOfDay ?: deviceHour).coerceIn(0f, 24f)
    val inDanger = dangerWindow?.let { window ->
        val h = hour.toInt() % 24
        if (window.first <= window.last) h in window
        else h >= window.first || h <= window.last
    } ?: false
    val maturity by animateFloatAsState(
        targetValue = s + g,
        animationSpec = tween(
            durationMillis = CanopyMotion.growthMs,
            easing = CanopyMotion.easing,
        ),
        label = "lifeTreeGrowth",
    )
    val description = buildString {
        append("Life tree, ${lifeTreeStageName(s)}, stage ${s + 1} of 6")
        if (cleanDays != null) append(", $cleanDays clean days")
        if (dangerWindow != null) {
            append(", danger window ${dangerWindow.first} to ${dangerWindow.last}")
            if (inDanger) append(", you are in it now")
        }
    }
    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val unit = size.minDimension / 100f
        val dx = (size.width - size.minDimension) / 2f
        val dy = (size.height - size.minDimension) / 2f
        fun q(x: Float, y: Float) = Offset(dx + x * unit, dy + y * unit)
        val light = lightAt(hour)

        if (showDayArc) {
            drawDayArc(
                q = ::q,
                unit = unit,
                hour = hour,
                dangerWindow = dangerWindow,
                inDanger = inDanger,
                palette = palette,
            )
        }
        drawShadow(q = ::q, unit = unit, hour = hour, palette = palette)
        drawGround(
            q = ::q,
            unit = unit,
            stage = s,
            rings = cleanDays?.let { (it / 7).coerceIn(0, 10) } ?: s,
            slipDays = slipDays.coerceIn(0, FallenSpots.size),
            palette = palette,
            light = light,
        )

        if (s == 0) {
            drawSprout(q = ::q, unit = unit, palette = palette, light = light)
            return@Canvas
        }

        val canopyScale = 0.56f + 0.087f * maturity
        fun canopyPoint(x: Float, y: Float): Offset =
            q(50f + (x - 50f) * canopyScale, 34f + (y - 34f) * canopyScale)

        val trunkTopY = 60f - 2.6f * maturity
        drawTrunk(
            q = ::q,
            unit = unit,
            topY = trunkTopY,
            maturity = maturity,
            palette = palette,
        )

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
                palette = palette,
            )
        }

        // Two passes, back dark then front light. Each cluster unfurls
        // as maturity passes its threshold, so growth is continuous
        // rather than a stage pop.
        clusters.forEachIndexed { i, cluster ->
            val reveal = clusterReveal(maturity, i)
            if (reveal <= 0f) return@forEachIndexed
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                designX = cluster.x,
                designY = cluster.y,
                leafLength = 10.5f * cluster.scale * canopyScale * reveal * unit,
                index = i,
                front = false,
                palette = palette,
                light = light,
            )
        }
        clusters.forEachIndexed { i, cluster ->
            val reveal = clusterReveal(maturity, i)
            if (reveal <= 0f) return@forEachIndexed
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                designX = cluster.x,
                designY = cluster.y,
                leafLength = 7.6f * cluster.scale * canopyScale * reveal * unit,
                index = i,
                front = true,
                palette = palette,
                light = light,
            )
        }

        // Fruit from stage 3 up, in the theme accent. Earned, not decor.
        val fruitCount = when (s) {
            3 -> 5
            4 -> 8
            5 -> FruitSpots.size
            else -> 0
        }
        FruitSpots.take(fruitCount).forEach { spot ->
            val centre = canopyPoint(spot.x, spot.y)
            drawCircle(
                lerp(palette.fruit, light.color, light.fraction * 0.6f),
                radius = 2.4f * unit,
                center = centre,
            )
            drawCircle(
                palette.onHero.copy(alpha = 0.7f),
                radius = 0.7f * unit,
                center = centre + Offset(-0.8f * unit, -0.8f * unit),
            )
        }
    }
}

/** Cluster i unfurls as maturity crosses its threshold across stages. */
private fun clusterReveal(maturity: Float, index: Int): Float {
    val threshold = 0.8f + index * 0.23f
    val raw = ((maturity - threshold) / 0.5f).coerceIn(0f, 1f)
    // Ease-out so new growth settles instead of snapping.
    return 1f - (1f - raw) * (1f - raw)
}

private data class Light(val color: Color, val fraction: Float)

private val WarmLight = Color(0xFFE8A33D)
private val CoolLight = Color(0xFF33415E)
private val NoLight = Color(0xFF000000)

/**
 * Leaf light by hour, interpolated between keyframes: cool at night,
 * warm at dawn and dusk, neutral through the day. Fraction is how far
 * leaf colors move toward the light color.
 */
private fun lightAt(hour: Float): Light {
    // hour, color, fraction
    val keys = listOf(
        Triple(0f, CoolLight, 0.30f),
        Triple(5f, CoolLight, 0.30f),
        Triple(6.5f, WarmLight, 0.20f),
        Triple(9f, NoLight, 0f),
        Triple(16.5f, NoLight, 0f),
        Triple(18.5f, WarmLight, 0.24f),
        Triple(20f, CoolLight, 0.30f),
        Triple(24f, CoolLight, 0.30f),
    )
    val next = keys.firstOrNull { it.first >= hour } ?: keys.last()
    val prev = keys.lastOrNull { it.first <= hour } ?: keys.first()
    if (next.first == prev.first) return Light(next.second, next.third)
    val t = (hour - prev.first) / (next.first - prev.first)
    return Light(
        color = lerp(prev.second, next.second, t),
        fraction = prev.third + (next.third - prev.third) * t,
    )
}

/** Hour to dial angle. 6h west, 12h top, 18h east on the upper arc. */
private fun dialAngle(hour: Float): Float {
    val dialHour = if (hour in 6f..18f) hour else (hour + 12f) % 24f
    return 180f + (dialHour - 6f) * 15f
}

private fun DrawScope.drawDayArc(
    q: (Float, Float) -> Offset,
    unit: Float,
    hour: Float,
    dangerWindow: IntRange?,
    inDanger: Boolean,
    palette: CanopyPalette,
) {
    val arcTopLeft = q(4f, 40f)
    val arcSize = Size(92f * unit, 92f * unit)
    // The dial itself: one hairline, behind the canopy.
    drawArc(
        color = palette.groundLine.copy(alpha = 0.45f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 1f * unit, cap = StrokeCap.Round),
    )
    // Hour ticks at 6, 12 and 18.
    listOf(6f, 12f, 18f).forEach { tickHour ->
        val angle = dialAngle(tickHour) * PI / 180.0
        val inner = q(
            50f + 43.5f * cos(angle).toFloat(),
            86f + 43.5f * sin(angle).toFloat(),
        )
        val outer = q(
            50f + 46f * cos(angle).toFloat(),
            86f + 46f * sin(angle).toFloat(),
        )
        drawLine(palette.groundLine.copy(alpha = 0.7f), inner, outer, 1f * unit, StrokeCap.Round)
    }
    // Danger window segment on the same arc. Static, no pulse. Full
    // strength inside the window, quieter outside it.
    if (dangerWindow != null) {
        val startHour = dangerWindow.first.toFloat()
        val lengthHours = if (dangerWindow.first <= dangerWindow.last) {
            (dangerWindow.last - dangerWindow.first + 1).toFloat()
        } else {
            (24 - dangerWindow.first + dangerWindow.last + 1).toFloat()
        }
        drawArc(
            color = palette.danger.copy(alpha = if (inDanger) 1f else 0.55f),
            startAngle = dialAngle(startHour),
            sweepAngle = lengthHours * 15f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round),
        )
    }
    // Sun by day, moon by night, where the hour actually is.
    val angle = dialAngle(hour) * PI / 180.0
    val body = q(
        50f + 46f * cos(angle).toFloat(),
        86f + 46f * sin(angle).toFloat(),
    )
    if (hour in 6f..18f) {
        drawCircle(palette.accent, radius = 2.6f * unit, center = body)
        drawCircle(
            palette.accent.copy(alpha = 0.5f),
            radius = 4f * unit,
            center = body,
            style = Stroke(width = 1f * unit),
        )
    } else {
        drawCircle(palette.onHeroMuted, radius = 2.2f * unit, center = body)
    }
    if (inDanger) {
        drawCircle(palette.danger, radius = 1.4f * unit, center = body)
    }
}

private fun DrawScope.drawShadow(
    q: (Float, Float) -> Offset,
    unit: Float,
    hour: Float,
    palette: CanopyPalette,
) {
    // Shadow falls away from the sun, longer at the day's edges.
    val dayFraction = ((hour - 6f) / 12f).coerceIn(0f, 1f)
    val offsetX = if (hour in 6f..18f) (0.5f - dayFraction) * 18f else 0f
    val width = if (hour in 6f..18f) {
        26f + 14f * kotlin.math.abs(dayFraction - 0.5f) * 2f
    } else {
        22f
    }
    drawOval(
        color = palette.hero.copy(alpha = if (hour in 6f..18f) 0.14f else 0.08f),
        topLeft = q(50f + offsetX - width / 2f, 84.6f),
        size = Size(width * unit, 3.2f * unit),
    )
}

private fun DrawScope.drawGround(
    q: (Float, Float) -> Offset,
    unit: Float,
    stage: Int,
    rings: Int,
    slipDays: Int,
    palette: CanopyPalette,
    light: Light,
) {
    // Growth rings: one ellipse per week behind the user.
    for (i in 0 until rings) {
        val rx = 9f + i * 3.4f
        val ry = 2.2f + i * 0.85f
        drawOval(
            color = palette.groundLine.copy(alpha = 0.4f),
            topLeft = q(50f - rx, 86f - ry),
            size = Size(rx * 2f * unit, ry * 2f * unit),
            style = Stroke(width = 0.9f * unit),
        )
    }
    // Ground line.
    drawLine(
        palette.groundLine.copy(alpha = 0.8f),
        q(18f, 86f),
        q(82f, 86f),
        strokeWidth = 1.4f * unit,
        cap = StrokeCap.Round,
    )
    // Grass ticks, fixed positions.
    listOf(26f, 33f, 40f, 61f, 68f, 75f).forEachIndexed { i, x ->
        val lean = if (i % 2 == 0) -1.2f else 1.2f
        drawLine(
            lerp(palette.leaf, light.color, light.fraction).copy(alpha = 0.8f),
            q(x, 86f),
            q(x + lean, 82.5f),
            strokeWidth = 1.1f * unit,
            cap = StrokeCap.Round,
        )
    }
    // Fallen leaves for slips. History on the ground, not hidden.
    FallenSpots.take(slipDays).forEachIndexed { i, x ->
        drawLeaf(
            base = q(x, 86.5f),
            length = 5f * unit,
            width = 2.4f * unit,
            angleDeg = if (i % 2 == 0) 78f else -78f,
            color = lerp(palette.leafDeep, light.color, light.fraction)
                .copy(alpha = 0.75f),
        )
    }
    // Fallen fruit under a mature tree.
    if (stage >= 4) {
        listOf(38f, 63f).forEach { x ->
            drawCircle(palette.fruit, radius = 1.8f * unit, center = q(x, 84.2f))
        }
    }
}

private fun DrawScope.drawSprout(
    q: (Float, Float) -> Offset,
    unit: Float,
    palette: CanopyPalette,
    light: Light,
) {
    fun lit(color: Color) = lerp(color, light.color, light.fraction)
    drawOval(
        color = palette.trunk,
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
        color = lit(palette.leafDeep),
        style = Stroke(width = 2.6f * unit, cap = StrokeCap.Round),
    )
    drawLeaf(
        q(50f, 59f), 16f * unit, 7f * unit, -42f,
        lit(palette.leaf), lit(palette.leafDeep).copy(alpha = 0.45f),
    )
    drawLeaf(
        q(50f, 57f), 18f * unit, 7.5f * unit, 40f,
        lit(palette.leafLight), lit(palette.leafDeep).copy(alpha = 0.45f),
    )
    drawLeaf(q(50f, 56f), 10f * unit, 4.5f * unit, 0f, lit(palette.leaf))
}

private fun DrawScope.drawTrunk(
    q: (Float, Float) -> Offset,
    unit: Float,
    topY: Float,
    maturity: Float,
    palette: CanopyPalette,
) {
    val half = 1.6f + 0.5f * maturity
    val trunk = Path().apply {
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
    drawPath(trunk, color = palette.trunk)
    listOf(-0.45f, 0.35f).forEach { offset ->
        val bark = Path().apply {
            moveTo(q(50f + half * offset, 84f).x, q(50f + half * offset, 84f).y)
            quadraticBezierTo(
                q(50f + half * offset * 0.8f, 72f).x, q(50f + half * offset * 0.8f, 72f).y,
                q(50f + half * offset * 0.5f, topY + 4f).x,
                q(50f + half * offset * 0.5f, topY + 4f).y,
            )
        }
        drawPath(
            bark,
            color = palette.hero.copy(alpha = 0.25f),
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
    palette: CanopyPalette,
) {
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
        val joint = Offset(
            start.x + (end.x - start.x) * 0.55f,
            start.y + (end.y - start.y) * 0.55f - 2f * unit,
        )
        drawLine(palette.trunk, start, joint, baseWidth, StrokeCap.Round)
        drawLine(palette.trunk, joint, end, baseWidth * 0.55f, StrokeCap.Round)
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
    palette: CanopyPalette,
    light: Light,
) {
    // Leaves fan outward from the canopy centre, reaching for light.
    val outward = (atan2(designX - 50f, -(designY - 34f)) * 180.0 / PI).toFloat()
    val fan = if (front) listOf(-30f, 0f, 30f) else listOf(-55f, -28f, 0f, 28f, 55f)
    val colours = if (front) {
        listOf(palette.leaf, palette.leafLight, palette.leaf, palette.leafLight)
    } else {
        listOf(palette.leafDeep, palette.leaf, palette.leafDeep, palette.leaf)
    }
    fan.forEachIndexed { j, offset ->
        val edgeFactor = 1f - 0.22f * (kotlin.math.abs(offset) / 55f)
        val variation = 1f + 0.07f * sin(index * 2.39f + j * 1.71f)
        val length = leafLength * edgeFactor * variation
        drawLeaf(
            base = centre,
            length = length,
            width = length * if (front) 0.40f else 0.44f,
            angleDeg = outward + offset,
            color = lerp(colours[(index + j) % colours.size], light.color, light.fraction),
            vein = if (front) {
                lerp(palette.leafDeep, light.color, light.fraction).copy(alpha = 0.45f)
            } else {
                null
            },
        )
    }
}
