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
import kotlin.math.abs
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
// bracketed segment of the same arc, and growth rings on the ground
// count the weeks behind the user. Light on the leaves follows the
// hour and the sun's side. Everything drawn is real state: stage,
// growth, time, danger window, clean days, slips. Nothing loops or
// pulses. Growth tweens once when progress changes, then sits still.
//
// v4 second cycle, after Krish read v3 as clip-art: the canopy was
// mirror-symmetric clusters fanning leaves at equal angles, fruit
// were glossy circles with a white specular dot, the sun wore a halo
// ring, grass ticks marched in a row. Now the tree leans, limbs taper
// and fork, foliage is irregular layered clusters lit from the sun's
// side and shaded opposite, fruit is a persimmon with a calyx that
// appears only at clean-day milestones, the moon is a crescent, and
// the light itself comes from the theme palette instead of two
// hardcoded colours that ignored Midnight and Dawn.

private data class Cluster(val x: Float, val y: Float, val scale: Float, val seed: Int)

// Foliage clusters in a 100x100 design space, growth order first.
// Deliberately not mirror pairs: a real tree on a windowsill reaches
// unevenly toward the light. Fully deterministic on every device.
private val CanopyClusters = listOf(
    Cluster(47f, 30f, 1.12f, 3), Cluster(38f, 35f, 0.95f, 7),
    Cluster(58f, 33f, 1.00f, 11), Cluster(50f, 20f, 0.92f, 5),
    Cluster(31f, 27f, 0.82f, 13), Cluster(66f, 25f, 0.88f, 17),
    Cluster(41f, 43f, 0.90f, 19), Cluster(60f, 44f, 0.84f, 23),
    Cluster(25f, 37f, 0.72f, 29), Cluster(73f, 36f, 0.76f, 31),
    Cluster(36f, 16f, 0.74f, 37), Cluster(61f, 15f, 0.70f, 41),
    Cluster(48f, 11f, 0.66f, 43), Cluster(28f, 47f, 0.62f, 47),
    Cluster(70f, 48f, 0.60f, 53), Cluster(43f, 25f, 0.80f, 59),
    Cluster(55f, 24f, 0.78f, 61), Cluster(34f, 52f, 0.56f, 67),
    Cluster(64f, 53f, 0.54f, 71), Cluster(50f, 48f, 0.70f, 73),
)

// Fruit hangs where branches can hold it, never in a pattern.
private val FruitSpots = listOf(
    Offset(43f, 33f), Offset(59f, 29f), Offset(52f, 42f),
    Offset(34f, 41f), Offset(67f, 40f), Offset(47f, 19f),
    Offset(63f, 20f), Offset(39f, 49f),
)

// Clean-day milestones. Fruit is earned at these, not sprinkled by
// stage: a week, a month, a season, half a year, a year.
private val FruitMilestones = listOf(7, 30, 60, 90, 180, 365, 545, 730)

// Fallen leaves rest where they fell, one per slip, capped.
private val FallenSpots = listOf(
    Offset(33f, 89.5f), Offset(44f, 90.5f), Offset(59f, 89.8f),
    Offset(67f, 90.8f), Offset(38f, 91.2f), Offset(63f, 91.4f),
)

/** Deterministic 0f..1f jitter from a seed, same on every device. */
private fun jitter(seed: Int): Float {
    val v = sin(seed * 127.1f) * 43758.5453f
    return v - kotlin.math.floor(v)
}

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
 *   dusk, cool at night, from the theme palette) and shadow direction.
 * - [dangerWindow] the user's hard hours, end hour inclusive, like
 *   20..22 for 8pm to 11pm. Drawn as a bracketed segment of the day
 *   arc, full strength when the current hour is inside it.
 * - [cleanDays] total clean days. Growth rings on the ground count
 *   whole weeks, the outer ring partial for the week in progress,
 *   and fruit appears at clean-day milestones. Null falls back to
 *   one ring per stage and fruit by stage.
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
        val light = lightAt(hour, palette)
        // Sun azimuth: -1 at dawn (west of the dial), 1 at dusk.
        val sunSide = ((hour - 12f) / 6f).coerceIn(-1f, 1f)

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
        val fruitCount = if (cleanDays != null) {
            FruitMilestones.count { cleanDays >= it }
        } else {
            when (s) {
                4 -> 1
                5 -> 3
                else -> 0
            }
        }
        drawGround(
            q = ::q,
            unit = unit,
            rings = cleanDays?.let { (it / 7).coerceIn(0, 10) } ?: s,
            ringFraction = cleanDays?.let { (it % 7) / 7f } ?: 1f,
            slipDays = slipDays.coerceIn(0, FallenSpots.size),
            fallenFruit = fruitCount > 0 && s >= 4,
            palette = palette,
            light = light,
        )

        if (s == 0) {
            drawSprout(q = ::q, unit = unit, palette = palette, light = light)
            return@Canvas
        }

        val canopyScale = 0.56f + 0.087f * maturity
        fun canopyPoint(x: Float, y: Float): Offset =
            q(49f + (x - 49f) * canopyScale, 34f + (y - 34f) * canopyScale)

        val trunkTopY = 62f - 2.6f * maturity
        val trunkTopX = 50f - 0.35f * maturity // the lean toward light
        val clusterCount = when (s) {
            1 -> 5
            2 -> 9
            3 -> 13
            4 -> 17
            else -> CanopyClusters.size
        }
        val clusters = CanopyClusters.take(clusterCount)

        drawTrunk(
            q = ::q,
            unit = unit,
            topX = trunkTopX,
            topY = trunkTopY,
            maturity = maturity,
            palette = palette,
        )
        if (s >= 2) {
            drawBranches(
                clusters = clusters,
                stage = s,
                trunkTopX = trunkTopX,
                trunkTopY = trunkTopY,
                unit = unit,
                maturity = maturity,
                point = ::canopyPoint,
                q = ::q,
                palette = palette,
            )
        }

        // Back layer first, top of the canopy furthest away, then the
        // lit front leaves. Reveal follows growth order, draw order
        // follows depth, so new growth unfurls without popping forward.
        val drawOrder = clusters.indices.sortedBy { clusters[it].y }
        drawOrder.forEach { i ->
            val cluster = clusters[i]
            val reveal = clusterReveal(maturity, i)
            if (reveal <= 0f) return@forEach
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                cluster = cluster,
                leafLength = 11f * cluster.scale * canopyScale * reveal * unit,
                front = false,
                sunSide = sunSide,
                palette = palette,
                light = light,
            )
        }
        drawOrder.forEach { i ->
            val cluster = clusters[i]
            val reveal = clusterReveal(maturity, i)
            if (reveal <= 0f) return@forEach
            drawCluster(
                centre = canopyPoint(cluster.x, cluster.y),
                cluster = cluster,
                leafLength = 7.8f * cluster.scale * canopyScale * reveal * unit,
                front = true,
                sunSide = sunSide,
                palette = palette,
                light = light,
            )
        }

        FruitSpots.take(fruitCount).forEachIndexed { i, spot ->
            drawFruit(
                centre = canopyPoint(spot.x, spot.y),
                unit = unit,
                seed = i * 7 + 3,
                palette = palette,
                light = light,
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

/**
 * Leaf light by hour, interpolated between keyframes: the theme's
 * cool at night, its warm at dawn and dusk, neutral through the day.
 * Fraction is how far leaf colours move toward the light colour.
 */
private fun lightAt(hour: Float, palette: CanopyPalette): Light {
    val keys = listOf(
        Triple(0f, palette.lightCool, 0.26f),
        Triple(5f, palette.lightCool, 0.26f),
        Triple(6.5f, palette.lightWarm, 0.18f),
        Triple(9f, palette.lightWarm, 0f),
        Triple(16.5f, palette.lightWarm, 0f),
        Triple(18.5f, palette.lightWarm, 0.22f),
        Triple(20f, palette.lightCool, 0.26f),
        Triple(24f, palette.lightCool, 0.26f),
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
    // Dial centre on the ground line, radius 47 in design units.
    val arcTopLeft = q(3f, 41f)
    val arcSize = Size(94f * unit, 94f * unit)
    fun onArc(h: Float, radius: Float): Offset {
        val angle = dialAngle(h) * PI / 180.0
        return q(
            50f + radius * cos(angle).toFloat(),
            88f + radius * sin(angle).toFloat(),
        )
    }
    drawArc(
        color = palette.groundLine.copy(alpha = 0.40f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = 0.9f * unit, cap = StrokeCap.Round),
    )
    // Hour ticks every three hours, longer at 6, 12 and 18. Exact
    // about hours, quiet about it.
    listOf(6f, 9f, 12f, 15f, 18f).forEach { tickHour ->
        val major = tickHour % 6f == 0f
        drawLine(
            palette.groundLine.copy(alpha = if (major) 0.75f else 0.45f),
            onArc(tickHour, 44.6f),
            onArc(tickHour, if (major) 47f else 46f),
            strokeWidth = 0.9f * unit,
            cap = StrokeCap.Butt,
        )
    }
    // Danger window: a bracketed segment of the same arc. Static, no
    // pulse. Full strength inside the window, quieter outside it.
    if (dangerWindow != null) {
        val startHour = dangerWindow.first.toFloat()
        val lengthHours = if (dangerWindow.first <= dangerWindow.last) {
            (dangerWindow.last - dangerWindow.first + 1).toFloat()
        } else {
            (24 - dangerWindow.first + dangerWindow.last + 1).toFloat()
        }
        val dangerColor = palette.danger.copy(alpha = if (inDanger) 1f else 0.60f)
        drawArc(
            color = dangerColor,
            startAngle = dialAngle(startHour),
            sweepAngle = lengthHours * 15f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.4f * unit, cap = StrokeCap.Butt),
        )
        listOf(startHour, startHour + lengthHours).forEach { edgeHour ->
            drawLine(
                dangerColor,
                onArc(edgeHour, 43.8f),
                onArc(edgeHour, 47f),
                strokeWidth = 1.1f * unit,
                cap = StrokeCap.Butt,
            )
        }
    }
    // Sun by day, crescent moon by night, where the hour actually is.
    // Ringed in the hero ground so the body reads on the hairline;
    // no halo, no glow.
    val body = onArc(hour, 47f)
    drawCircle(palette.hero, radius = 3.1f * unit, center = body)
    if (hour in 6f..18f) {
        drawCircle(palette.sun, radius = 2.5f * unit, center = body)
    } else {
        drawCircle(palette.moon, radius = 2.5f * unit, center = body)
        drawCircle(
            palette.hero,
            radius = 2.1f * unit,
            center = body + Offset(1.3f * unit, -0.7f * unit),
        )
    }
    if (inDanger) {
        drawCircle(palette.danger, radius = 1.1f * unit, center = body)
    }
}

private fun DrawScope.drawShadow(
    q: (Float, Float) -> Offset,
    unit: Float,
    hour: Float,
    palette: CanopyPalette,
) {
    // Shadow falls away from the sun, longer at the day's edges, and
    // stays a wash of the ground rather than a dark blob under a
    // clip-art tree.
    val dayFraction = ((hour - 6f) / 12f).coerceIn(0f, 1f)
    val offsetX = if (hour in 6f..18f) (0.5f - dayFraction) * 16f else 0f
    val width = if (hour in 6f..18f) {
        30f + 16f * abs(dayFraction - 0.5f) * 2f
    } else {
        26f
    }
    drawOval(
        color = palette.hero.copy(alpha = if (hour in 6f..18f) 0.10f else 0.06f),
        topLeft = q(50f + offsetX - width / 2f, 87.2f),
        size = Size(width * unit, 3.6f * unit),
    )
}

private fun DrawScope.drawGround(
    q: (Float, Float) -> Offset,
    unit: Float,
    rings: Int,
    ringFraction: Float,
    slipDays: Int,
    fallenFruit: Boolean,
    palette: CanopyPalette,
    light: Light,
) {
    // Soil mound the trunk actually stands in.
    drawOval(
        color = lerp(palette.trunk, palette.hero, 0.35f).copy(alpha = 0.55f),
        topLeft = q(41f, 85.4f),
        size = Size(18f * unit, 4.6f * unit),
    )
    // Growth rings: one arc per week behind the user, drawn on the
    // ground plane below the line, fading outward. The outermost is
    // partial — the week in progress, not yet a whole ring.
    for (i in 0 until rings) {
        val rx = 10f + i * 3.2f
        val ry = 2.4f + i * 0.8f
        val isOuter = i == rings - 1
        drawArc(
            color = palette.groundLine.copy(alpha = 0.42f - i * 0.022f),
            startAngle = 8f,
            sweepAngle = if (isOuter) 164f * ringFraction.coerceIn(0.08f, 1f) else 164f,
            useCenter = false,
            topLeft = q(50f - rx, 88f - ry),
            size = Size(rx * 2f * unit, ry * 2f * unit),
            style = Stroke(width = 0.85f * unit, cap = StrokeCap.Round),
        )
    }
    // Ground line, hand-drawn: three segments, a breath of unevenness.
    val groundColor = palette.groundLine.copy(alpha = 0.80f)
    val points = listOf(
        q(14f, 88.2f), q(38f, 87.8f), q(62f, 88.1f), q(86f, 87.9f),
    )
    for (i in 0 until points.lastIndex) {
        drawLine(
            groundColor,
            points[i],
            points[i + 1],
            strokeWidth = 1.3f * unit,
            cap = StrokeCap.Round,
        )
    }
    // Fallen leaves for slips, each at its own angle and shade.
    // History on the ground, not hidden and not shamed.
    FallenSpots.take(slipDays).forEachIndexed { i, spot ->
        drawLeaf(
            base = q(spot.x, spot.y),
            length = (4.6f + jitter(i * 13 + 1) * 1.6f) * unit,
            width = 2.2f * unit,
            angleDeg = (if (i % 2 == 0) 72f else -68f) + jitter(i * 17 + 2) * 22f,
            color = lerp(
                lerp(palette.leafDeep, palette.trunk, 0.35f),
                light.color,
                light.fraction,
            ).copy(alpha = 0.80f),
        )
    }
    if (fallenFruit) {
        drawFruit(
            centre = q(61f, 86.6f),
            unit = unit,
            seed = 5,
            palette = palette,
            light = light,
        )
    }
}

private fun DrawScope.drawSprout(
    q: (Float, Float) -> Offset,
    unit: Float,
    palette: CanopyPalette,
    light: Light,
) {
    fun lit(color: Color) = lerp(color, light.color, light.fraction)
    // Split seed husk at the base, two halves leaning apart.
    drawLeaf(q(49.4f, 86.8f), 5.5f * unit, 3f * unit, -64f, palette.trunk)
    drawLeaf(q(50.6f, 86.8f), 5f * unit, 2.8f * unit, 58f, palette.trunk)
    val stem = Path().apply {
        moveTo(q(50f, 87f).x, q(50f, 87f).y)
        cubicTo(
            q(48.6f, 76f).x, q(48.6f, 76f).y,
            q(51.2f, 68f).x, q(51.2f, 68f).y,
            q(50.4f, 59f).x, q(50.4f, 59f).y,
        )
    }
    drawPath(
        stem,
        color = lit(palette.leafDeep),
        style = Stroke(width = 2.2f * unit, cap = StrokeCap.Round),
    )
    // Two true leaves, uneven, and the next one still furled.
    drawLeaf(
        q(50.2f, 60f), 15f * unit, 6.4f * unit, -46f,
        lit(palette.leaf), lit(palette.leafDeep).copy(alpha = 0.45f),
    )
    drawLeaf(
        q(50.4f, 58.4f), 17.5f * unit, 7f * unit, 38f,
        lit(palette.leafLight), lit(palette.leafDeep).copy(alpha = 0.45f),
    )
    drawLeaf(q(50.4f, 57.6f), 9f * unit, 3.6f * unit, -6f, lit(palette.leaf))
}

private fun DrawScope.drawTrunk(
    q: (Float, Float) -> Offset,
    unit: Float,
    topX: Float,
    topY: Float,
    maturity: Float,
    palette: CanopyPalette,
) {
    val half = 1.5f + 0.5f * maturity
    // Tapered, leaning, root-flared. The two sides curve differently;
    // a symmetric trunk is what made v3 read as a lollipop stick.
    val trunk = Path().apply {
        moveTo(q(50f - half - 2.2f, 88f).x, q(50f - half - 2.2f, 88f).y)
        cubicTo(
            q(50f - half - 0.4f, 80f).x, q(50f - half - 0.4f, 80f).y,
            q(topX - half * 0.72f, topY + 12f).x, q(topX - half * 0.72f, topY + 12f).y,
            q(topX - half * 0.42f, topY).x, q(topX - half * 0.42f, topY).y,
        )
        lineTo(q(topX + half * 0.42f, topY).x, q(topX + half * 0.42f, topY).y)
        cubicTo(
            q(topX + half * 0.85f, topY + 14f).x, q(topX + half * 0.85f, topY + 14f).y,
            q(50f + half + 0.2f, 79f).x, q(50f + half + 0.2f, 79f).y,
            q(50f + half + 1.8f, 88f).x, q(50f + half + 1.8f, 88f).y,
        )
        close()
    }
    drawPath(trunk, color = palette.trunk)
    // Root toes gripping the mound.
    listOf(-3.4f, 3.1f).forEach { toeX ->
        drawLine(
            palette.trunk,
            q(50f + toeX * 0.4f, 86.4f),
            q(50f + toeX, 88.3f),
            strokeWidth = 1.5f * unit,
            cap = StrokeCap.Round,
        )
    }
    // Bark lines follow the lean, in the hero ground at low alpha.
    listOf(-0.42f, 0.30f).forEach { offset ->
        val bark = Path().apply {
            moveTo(q(50f + half * offset, 86f).x, q(50f + half * offset, 86f).y)
            cubicTo(
                q(50f + half * offset * 0.9f, 78f).x, q(50f + half * offset * 0.9f, 78f).y,
                q(topX + half * offset * 0.7f, topY + 10f).x,
                q(topX + half * offset * 0.7f, topY + 10f).y,
                q(topX + half * offset * 0.45f, topY + 3f).x,
                q(topX + half * offset * 0.45f, topY + 3f).y,
            )
        }
        drawPath(
            bark,
            color = palette.hero.copy(alpha = 0.28f),
            style = Stroke(width = 0.65f * unit, cap = StrokeCap.Round),
        )
    }
}

/** One tapered limb segment, thick at [start], thin at [end], bowed. */
private fun DrawScope.drawLimb(
    start: Offset,
    end: Offset,
    width: Float,
    bow: Float,
    color: Color,
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val px = -dy / length
    val py = dx / length
    val mid = Offset(
        start.x + dx * 0.52f + px * bow,
        start.y + dy * 0.52f + py * bow,
    )
    val limb = Path().apply {
        moveTo(start.x + px * width / 2f, start.y + py * width / 2f)
        quadraticBezierTo(
            mid.x + px * width * 0.30f, mid.y + py * width * 0.30f,
            end.x, end.y,
        )
        quadraticBezierTo(
            mid.x - px * width * 0.30f, mid.y - py * width * 0.30f,
            start.x - px * width / 2f, start.y - py * width / 2f,
        )
        close()
    }
    drawPath(limb, color)
}

private fun DrawScope.drawBranches(
    clusters: List<Cluster>,
    stage: Int,
    trunkTopX: Float,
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
    val baseWidth = (2.6f + 0.45f * maturity) * unit
    limbIndices.forEachIndexed { i, clusterIndex ->
        val cluster = clusters.getOrNull(clusterIndex) ?: return@forEachIndexed
        val start = q(trunkTopX, trunkTopY + 9f - (i % 3) * 3.5f)
        val end = point(cluster.x, cluster.y)
        val joint = Offset(
            start.x + (end.x - start.x) * (0.48f + jitter(cluster.seed) * 0.14f),
            start.y + (end.y - start.y) * 0.52f - 1.6f * unit,
        )
        val bow = (jitter(cluster.seed + 1) - 0.5f) * 3f * unit
        drawLimb(start, joint, baseWidth, bow, palette.trunk)
        drawLimb(joint, end, baseWidth * 0.52f, bow * 0.6f, palette.trunk)
        // A twig forks off the joint toward the neighbouring foliage.
        val twigEnd = Offset(
            joint.x + (end.x - joint.x) * 0.55f + (jitter(cluster.seed + 2) - 0.5f) * 7f * unit,
            joint.y + (end.y - joint.y) * 0.55f - 2.4f * unit,
        )
        drawLimb(joint, twigEnd, baseWidth * 0.30f, bow * 0.4f, palette.trunk)
    }
}

/**
 * One leaf: base at [base], tip up, rotated by [angleDeg]. Asymmetric
 * — one shoulder fuller than the other, tip off-axis — so a fan of
 * them never reads as stamped clip-art.
 */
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
            cubicTo(
                base.x - width * 0.58f, base.y - length * 0.30f,
                base.x - width * 0.34f, base.y - length * 0.72f,
                base.x + width * 0.07f, base.y - length,
            )
            cubicTo(
                base.x + width * 0.42f, base.y - length * 0.68f,
                base.x + width * 0.40f, base.y - length * 0.28f,
                base.x, base.y,
            )
            close()
        }
        drawPath(leaf, color)
        if (vein != null) {
            drawLine(
                vein,
                Offset(base.x, base.y - length * 0.08f),
                Offset(base.x + width * 0.05f, base.y - length * 0.84f),
                strokeWidth = length * 0.04f,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawCluster(
    centre: Offset,
    cluster: Cluster,
    leafLength: Float,
    front: Boolean,
    sunSide: Float,
    palette: CanopyPalette,
    light: Light,
) {
    // How much sun this cluster catches: the side facing the sun and
    // the top of the canopy take the light, the far side sits in shade.
    val facing = ((cluster.x - 49f) / 24f * sunSide).coerceIn(-1f, 1f)
    val height = ((40f - cluster.y) / 30f).coerceIn(-0.4f, 1f)
    val sunlit = (0.5f + facing * 0.34f + height * 0.22f).coerceIn(0f, 1f)
    fun shade(base: Color): Color {
        val bySun = lerp(
            lerp(base, palette.leafDeep, (1f - sunlit) * 0.45f),
            palette.leafLight,
            sunlit * if (front) 0.38f else 0.14f,
        )
        return lerp(bySun, light.color, light.fraction)
    }
    if (!front) {
        // Under-canopy mass: a rotated, uneven ellipse so gaps between
        // leaves read as depth, not as holes in a lollipop.
        val massW = leafLength * (1.55f + jitter(cluster.seed) * 0.35f)
        val massH = leafLength * (1.05f + jitter(cluster.seed + 4) * 0.30f)
        withTransform({
            rotate((jitter(cluster.seed + 8) - 0.5f) * 36f, centre)
        }) {
            drawOval(
                color = shade(palette.leafDeep).copy(alpha = 0.92f),
                topLeft = Offset(centre.x - massW / 2f, centre.y - massH / 2f),
                size = Size(massW, massH),
            )
        }
    }
    // Leaves reach outward from the canopy heart, each at its own
    // angle and length. No equal fan, no stamped rosette.
    val outward = (atan2(cluster.x - 49f, -(cluster.y - 34f)) * 180.0 / PI).toFloat()
    val leafCount = if (front) 5 else 8
    for (j in 0 until leafCount) {
        val spread = (j.toFloat() / (leafCount - 1) - 0.5f) *
            if (front) 96f else 132f
        val angle = outward + spread +
            (jitter(cluster.seed + j * 3) - 0.5f) * 26f
        val length = leafLength *
            (0.72f + jitter(cluster.seed + j * 5 + 1) * 0.5f) *
            (1f - abs(spread) / 320f)
        val baseColor = when ((cluster.seed + j) % 3) {
            0 -> if (front) palette.leafLight else palette.leaf
            1 -> palette.leaf
            else -> if (front) palette.leaf else palette.leafDeep
        }
        // Leaf bases scatter inside the cluster instead of sharing
        // one stamped centre point.
        val base = Offset(
            centre.x + (jitter(cluster.seed + j * 7 + 2) - 0.5f) * leafLength * 0.36f,
            centre.y + (jitter(cluster.seed + j * 11 + 3) - 0.5f) * leafLength * 0.30f,
        )
        drawLeaf(
            base = base,
            length = length,
            width = length * if (front) 0.38f else 0.42f,
            angleDeg = angle,
            color = shade(baseColor),
            vein = if (front && j % 2 == 0) {
                shade(palette.leafDeep).copy(alpha = 0.40f)
            } else {
                null
            },
        )
    }
}

/**
 * A persimmon, not a glossy dot: squat fruit, a four-lobed calyx on
 * top, a short stem. No specular highlight.
 */
private fun DrawScope.drawFruit(
    centre: Offset,
    unit: Float,
    seed: Int,
    palette: CanopyPalette,
    light: Light,
) {
    val r = (2.3f + jitter(seed) * 0.5f) * unit
    val body = lerp(palette.fruit, light.color, light.fraction * 0.5f)
    drawOval(
        color = body,
        topLeft = Offset(centre.x - r, centre.y - r * 0.88f),
        size = Size(r * 2f, r * 1.76f),
    )
    // Shade crescent on the side away from the light.
    drawArc(
        color = lerp(body, palette.hero, 0.22f).copy(alpha = 0.55f),
        startAngle = 55f,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = Offset(centre.x - r * 0.82f, centre.y - r * 0.72f),
        size = Size(r * 1.64f, r * 1.44f),
        style = Stroke(width = r * 0.34f, cap = StrokeCap.Round),
    )
    // Calyx: four small lobes and a stem, in leaf-deep.
    val calyx = lerp(palette.leafDeep, light.color, light.fraction)
    for (k in 0 until 4) {
        val angle = (k * 90f + 24f + jitter(seed + k) * 18f) * PI / 180.0
        drawLine(
            calyx,
            Offset(centre.x, centre.y - r * 0.82f),
            Offset(
                centre.x + (r * 0.62f * cos(angle)).toFloat(),
                centre.y - r * 0.82f + (r * 0.30f * sin(angle)).toFloat(),
            ),
            strokeWidth = r * 0.30f,
            cap = StrokeCap.Round,
        )
    }
    drawLine(
        palette.trunk,
        Offset(centre.x, centre.y - r * 0.85f),
        Offset(centre.x + r * 0.22f, centre.y - r * 1.45f),
        strokeWidth = r * 0.26f,
        cap = StrokeCap.Round,
    )
}
