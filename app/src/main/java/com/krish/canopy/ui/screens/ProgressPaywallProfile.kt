package com.krish.canopy.ui.screens

/*
 * Lane C, Canopy v4 unslop second cycle: Progress / open-info / Profile.
 * Direction, signs and per-pass report: UNSLOP-V4-lane-c.md (unslop by
 * Damir Sokolovsky, CC BY 4.0).
 *
 * Everything is derived from AppState on-device: no fake stats, no
 * locked insights, no prices, no navigation to the old paywall route.
 * PaywallScreen is kept only so the existing route still compiles; it is
 * an "everything is open" info screen and nothing links to it.
 *
 * Weekly-checkup adaptation is a stateless derivation: there is no
 * persisted checkup record in AppState, so the suggestion is recomputed
 * from the last 7 days each time and "applied" is detected from the
 * resulting reminder / reason state.
 *
 * Colours come from MaterialTheme.colorScheme roles only, so the screens
 * follow whatever scheme the theme provides.
 */

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.krish.canopy.ui.components.CanopyCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.CloudflarePackConfig
import com.krish.canopy.data.MediaPackDownloader
import com.krish.canopy.data.MediaPackStore
import com.krish.canopy.data.Reminders
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import kotlinx.coroutines.launch
import com.krish.canopy.ui.theme.CanopyThemeChoice
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.components.QuietButton
import com.krish.canopy.ui.components.SecondaryButton
import com.krish.canopy.ui.theme.CanopyIcon
import com.krish.canopy.ui.theme.canopy
import com.krish.canopy.ui.components.lifeTreeStageName
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// ------------------------------------------------------------------ helpers

private fun isWin(outcome: String): Boolean =
    outcome == "rode_out" || outcome == "rode" || outcome == "win" || outcome == "won"

private fun epochDayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

private fun hourOf(millis: Long): Int =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).hour

private fun dayLabel(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM", Locale.US))

private fun fmt1(value: Double): String = String.format(Locale.US, "%.1f", value)

private fun timeLabel(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

/** Time-of-day bucket used for danger-time derivation. */
private fun bucketOfHour(hour: Int): String = when (hour) {
    in 5..11 -> "Morning"
    in 12..16 -> "Afternoon"
    in 17..20 -> "Evening"
    else -> "Night"
}

/** Reminder hour that lands just before each danger bucket. */
private fun reminderHourFor(bucket: String): Int = when (bucket) {
    "Morning" -> 7
    "Afternoon" -> 12
    "Evening" -> 17
    else -> 21
}

private fun topCounts(labels: List<String>, limit: Int = 5): List<Pair<String, Int>> =
    labels.map { it.trim() }.filter { it.isNotEmpty() }
        .groupingBy { it }.eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(limit).map { it.key to it.value }

@Composable
private fun PColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content(); Spacer(Modifier.height(32.dp)) }
}

@Composable
private fun PHeader(title: String, sub: String, back: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            IconButton(onClick = back, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
            }
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f).padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground)
            if (sub.isNotEmpty()) {
                Text(sub, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Tonal Material 3 card container matching Stitch surface layering. */
@Composable
private fun PCard(content: @Composable () -> Unit) {
    CanopyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

/** Section label: hairline, sentence-case title close to its items. */
@Composable
private fun PSection(title: String, sub: String? = null) {
    Column {
        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground)
        if (sub != null) {
            Spacer(Modifier.height(4.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PPrimaryButton(
    text: String,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    PrimaryButton(text, onClick, Modifier.fillMaxWidth(), enabled, icon)
}

@Composable
private fun PSecondaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    SecondaryButton(text, onClick, Modifier.fillMaxWidth(), enabled, icon)
}

@Composable
private fun EmptyNote(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    // Icon parameter kept for call sites; empty states are type and,
    // where one exists, the next action.
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground)
        Text(body, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            PPrimaryButton(actionLabel, onClick = onAction)
        }
    }
}

/** Ledger row: label and what it compares to, tabular figure at right. */
@Composable
private fun MetricRow(label: String, value: String, sub: String? = null) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics {
                contentDescription = label + ": " + value + (sub?.let { ", $it" } ?: "")
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (sub != null) {
                    Text(sub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(value, fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * Count as a ledger row: label, then count with its reference. The
 * leading row carries the accent in its figure only. No bar per row.
 */
@Composable
private fun CountBar(
    label: String,
    count: Int,
    max: Int,
    total: Int,
    accent: Boolean = false,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics {
                contentDescription = "$label logged $count times" +
                    if (total > 0) " of $total" else ""
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (accent) FontWeight.Medium else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground)
            Text(
                if (total > 0) "$count of $total" else "$count",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"),
                fontWeight = if (accent) FontWeight.Medium else FontWeight.Normal,
                color = if (accent) MaterialTheme.canopy.accent
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private data class ChartSeries(val label: String, val points: List<Float?>, val color: Color)

/**
 * Flat line chart on Canvas: labelled y axis (left), x start/end labels
 * (below), gridlines at each y tick. Null points break the line, so missing
 * days are shown as gaps rather than invented values.
 */
@Composable
private fun LineChart(
    series: List<ChartSeries>,
    minY: Float,
    maxY: Float,
    yTicks: List<Float>,
    xStart: String,
    xEnd: String,
    description: String,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val axis = MaterialTheme.colorScheme.outline
    Row {
        Column(
            Modifier.height(160.dp).width(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            yTicks.sortedDescending().forEach { tick ->
                Text(
                    if (tick == tick.roundToInt().toFloat()) "${tick.roundToInt()}" else fmt1(tick.toDouble()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Canvas(
                Modifier.fillMaxWidth().height(160.dp)
                    .semantics { contentDescription = description },
            ) {
                val range = (maxY - minY).coerceAtLeast(0.001f)
                fun yFor(v: Float): Float = size.height - (v - minY) / range * size.height
                yTicks.forEach { tick ->
                    drawLine(grid, Offset(0f, yFor(tick)), Offset(size.width, yFor(tick)), 1f)
                }
                drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                series.forEach { s ->
                    val n = s.points.size
                    if (n == 0) return@forEach
                    fun xFor(i: Int): Float =
                        if (n == 1) size.width / 2f else i.toFloat() / (n - 1) * size.width
                    var prev: Offset? = null
                    s.points.forEachIndexed { i, v ->
                        if (v == null) {
                            prev = null
                        } else {
                            val p = Offset(xFor(i), yFor(v.coerceIn(minY, maxY)))
                            prev?.let {
                                drawLine(s.color, it, p, strokeWidth = 2f, cap = StrokeCap.Butt)
                            }
                            if (i == s.points.lastIndex) {
                                drawCircle(s.color, radius = 4f, center = p)
                            }
                            prev = p
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(xStart, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(xEnd, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (series.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            series.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(16.dp).height(2.dp).background(s.color))
                    Spacer(Modifier.width(8.dp))
                    Text(s.label, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ================================================================== PROGRESS

private data class Adaptation(
    val title: String,
    val body: String,
    val actionLabel: String,
    val alreadyInPlace: Boolean,
    val apply: () -> Unit,
)

/**
 * Signature detail: the five rewired dimensions as concentric tree
 * rings. Neutral arcs, accent only on the weakest dimension, overall
 * figure in the middle. Outer ring is the first dimension.
 */
@Composable
private fun GrowthRings(dims: List<Pair<String, Int>>, overall: Int) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.canopy.accent
    val weakest = dims.minByOrNull { it.second }?.first
    Box(
        Modifier.size(152.dp).semantics {
            contentDescription = "Growth rings, $overall percent overall. " +
                dims.joinToString(", ") { "${it.first} ${it.second} percent" }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(152.dp)) {
            val stroke = 8.dp.toPx()
            val gap = 4.dp.toPx()
            dims.forEachIndexed { index, (label, value) ->
                val inset = stroke / 2 + index * (stroke + gap)
                val ringSize = androidx.compose.ui.geometry.Size(
                    size.width - inset * 2, size.height - inset * 2,
                )
                if (ringSize.width <= 0f) return@forEachIndexed
                drawArc(track, -90f, 360f, false,
                    topLeft = Offset(inset, inset), size = ringSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke, cap = StrokeCap.Butt))
                drawArc(
                    if (label == weakest) accent else neutral,
                    -90f, 360f * value.coerceIn(0, 100) / 100f, false,
                    topLeft = Offset(inset, inset), size = ringSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$overall%",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground)
            Text("overall", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProgressScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = state.sosSessions.count { isWin(it.outcome) }
    val stage = Logic.treeStage(streak, wins)
    val growth = Logic.treeGrowth(streak, wins)
    val dims = Logic.rewiredDims(state, today)
    val overall = Logic.rewiredOverall(state, today)
    val winRate = Logic.sosWinRate(state.sosSessions)
    val (avgBefore, avgAfter) = Logic.avgIntensityDrop(state.sosSessions)
    val milestones = Logic.milestones(streak)
    val nextMilestone = milestones.firstOrNull { !it.second }?.first
    val reachedToday = milestones.firstOrNull { it.second && it.first == streak }?.first

    // Last 7 days, inclusive of today.
    val weekStart = today - 6
    val weekCheckIns = state.checkIns.filter { it.dateEpochDay in weekStart..today }
    val weekSos = state.sosSessions.filter { epochDayOf(it.timestampMillis) in weekStart..today }
    val weekWins = weekSos.count { isWin(it.outcome) }
    val weekSlips = weekSos.count { it.outcome == "slipped" }
    val temptedDays = weekCheckIns.count { it.tempted }
    val weekWhy = topCounts(
        weekCheckIns.filter { it.tempted }.map { it.whyLabel } + weekSos.map { it.trigger },
    )
    val weekWhen = topCounts(
        weekCheckIns.filter { it.tempted }.map { it.whenLabel } +
            weekSos.map { bucketOfHour(hourOf(it.timestampMillis)) },
        limit = 4,
    )
    val weekMood = if (weekCheckIns.isEmpty()) null
        else weekCheckIns.map { it.mood.coerceIn(1, 5) }.average()
    val (weekBefore, weekAfter) = Logic.avgIntensityDrop(weekSos)

    // One-tap plan adaptation, derived statelessly from the week above.
    val adaptation: Adaptation = run {
        val peakWhen = weekWhen.firstOrNull()?.first
        val peakWhy = weekWhy.firstOrNull()?.first
        val reminders = state.reminders
        when {
            // Afternoon has no matching reminder slot (only morning/evening
            // exist in Reminders), so it falls through to the next suggestion.
            peakWhen != null && peakWhen != "Afternoon" -> {
                val hour = reminderHourFor(peakWhen)
                val eveningSlot = hour >= 17
                val already = if (eveningSlot) {
                    reminders.eveningEnabled && reminders.eveningHour == hour
                } else {
                    reminders.morningEnabled && reminders.morningHour == hour
                }
                Adaptation(
                    title = "Move a reminder before your $peakWhen window",
                    body = "Most urges this week landed in the $peakWhen. A " +
                        "${timeLabel(hour, 0)} reminder puts your reasons in front of you " +
                        "before that window opens, instead of after it",
                    actionLabel = if (already) "Already in place" else "Set ${timeLabel(hour, 0)} reminder",
                    alreadyInPlace = already,
                ) {
                    vm.setReminders(
                        if (eveningSlot) reminders.copy(
                            eveningEnabled = true, eveningHour = hour, eveningMinute = 0,
                        ) else reminders.copy(
                            morningEnabled = true, morningHour = hour, morningMinute = 0,
                        ),
                    )
                }
            }
            weekCheckIns.size < 4 -> {
                val already = reminders.eveningEnabled
                Adaptation(
                    title = "Turn on the evening check-in reminder",
                    body = "You checked in ${weekCheckIns.size} of the last 7 days. " +
                        "The weekly review only gets sharper with daily entries, and the " +
                        "evening check-in is where when and why get logged",
                    actionLabel = if (already) "Already in place" else "Enable evening reminder",
                    alreadyInPlace = already,
                ) {
                    vm.setReminders(reminders.copy(eveningEnabled = true))
                }
            }
            peakWhy != null -> {
                val line = "When $peakWhy hits, open SOS before anything else"
                val already = state.profile.reasons.any { it.equals(line, ignoreCase = true) }
                Adaptation(
                    title = "Add a $peakWhy plan to your reasons",
                    body = "$peakWhy was your most-logged trigger this week. Adding " +
                        "\"$line\" to your reasons makes it resurface on the SOS screen",
                    actionLabel = if (already) "Already in place" else "Add to my reasons",
                    alreadyInPlace = already,
                ) {
                    vm.updateProfile(
                        state.profile.name,
                        state.profile.reasons + line,
                        state.profile.letter,
                        state.profile.startDateEpochDay,
                    )
                }
            }
            else -> {
                val already = reminders.morningEnabled
                Adaptation(
                    title = "Keep the morning reminder on",
                    body = "Nothing in this week points to one fix. A morning reminder " +
                        "keeps your reasons visible at the start of the day",
                    actionLabel = if (already) "Already in place" else "Enable morning reminder",
                    alreadyInPlace = already,
                ) {
                    vm.setReminders(reminders.copy(morningEnabled = true))
                }
            }
        }
    }
    var adaptationApplied by remember(adaptation.title) { mutableStateOf(false) }

    val palette = MaterialTheme.canopy
    val slipCount = state.sosSessions.count { it.outcome == "slipped" }

    PColumn {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Progress",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "From your own logs on this phone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    "${state.profile.mindPoints} pts",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // Grounded Dark Life Tree Hero Card (matching Stitch Progress).
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.hero,
            contentColor = palette.onHero,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.onHero.copy(alpha = 0.08f),
                ) {
                    Text(
                        "${lifeTreeStageName(stage)} · Stage ${stage + 1} of 6",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onHero,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                LifeTree(
                    stage = stage,
                    growth = growth,
                    cleanDays = streak,
                    slipDays = slipCount,
                    showDayArc = true,
                    modifier = Modifier.size(144.dp),
                )
                Text(
                    "Day $streak",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.onHero,
                    modifier = Modifier.semantics { contentDescription = "Day $streak" },
                )
                Text(
                    "$wins urges ridden" +
                        (nextMilestone?.let { " · next milestone $it days (${it - streak} left)" }
                            ?: " · every milestone earned"),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onHeroMuted,
                )
            }
        }

        if (reachedToday != null) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Milestone reached today, $reachedToday days",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (state.profile.letter.isNotBlank())
                            "Your letter to future you is in Profile, today is a good day to reread it"
                        else "Write a short letter to future you in Profile, so a hard day has something concrete to reread",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    QuietButton("Open Profile", onClick = { nav(Route.Profile) })
                }
            }
        }

        // -------------------------------------------------- growth rings
        PSection("Growth rings",
            "Five dimensions from what you log, weakest ring in the accent")
        Row(verticalAlignment = Alignment.CenterVertically) {
            GrowthRings(dims = dims, overall = overall)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                val weakest = dims.minByOrNull { it.second }?.first
                dims.forEach { (label, value) ->
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                .semantics {
                                    contentDescription = "$label $value percent" +
                                        if (label == weakest) ", weakest" else ""
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (label == weakest)
                                    FontWeight.Medium else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onBackground)
                            Text("$value%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"),
                                color = if (label == weakest)
                                    MaterialTheme.canopy.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
        Text(
            "\"Rewired\" is a metaphor, not a brain measurement. These " +
                "percentages are an activity score from your streak, check-ins, " +
                "SOS wins, lessons, exercises, worksheets, journal and blocker " +
                "use. A low number early on just means few logs so far",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ------------------------------------------------ weekly checkup
        // The decision comes first; the evidence sits under it.
        PSection("Weekly checkup", "${dayLabel(weekStart)} to ${dayLabel(today)}")
        PCard {
            if (weekCheckIns.isEmpty() && weekSos.isEmpty()) {
                EmptyNote(
                    Icons.Outlined.CalendarMonth,
                    "Nothing logged in the last 7 days",
                    "One check-in starts the review, it records mood and " +
                        "whether you were tempted, when, and why. SOS " +
                        "sessions count here too",
                    actionLabel = "Do today's check-in",
                    onAction = { nav(Route.CheckIn) },
                )
            } else {
                Text("One change for next week",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(adaptation.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                Text(adaptation.body, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                PPrimaryButton(
                    text = if (adaptationApplied) "Applied" else adaptation.actionLabel,
                    enabled = !adaptation.alreadyInPlace && !adaptationApplied,
                    icon = if (adaptationApplied || adaptation.alreadyInPlace)
                        Icons.Outlined.Check else Icons.Outlined.Notifications,
                ) {
                    adaptation.apply()
                    adaptationApplied = true
                }
                Text(
                    "From the last 7 days, recomputed each time you open this screen",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${weekCheckIns.size} of 7 check-ins, tempted $temptedDays " +
                        "days, ${weekSos.size} SOS sessions " +
                        "($weekWins ridden out, $weekSlips supportive resets)" +
                        (weekWhy.firstOrNull()?.let {
                            ", most urges were ${it.first}"
                        } ?: "") +
                        (weekWhen.firstOrNull()?.let {
                            ", clustered in the ${it.first.lowercase()}"
                        } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    MetricRow("Check-ins", "${weekCheckIns.size} of 7 days")
                    MetricRow("Days you were tempted", "$temptedDays",
                        "From check-ins where you marked tempted")
                    MetricRow("SOS sessions", "${weekSos.size}",
                        "$weekWins ridden out, $weekSlips supportive resets")
                    if (weekSos.isNotEmpty()) {
                        MetricRow("Average urge intensity",
                            "${fmt1(weekBefore)} to ${fmt1(weekAfter)}",
                            "Before SOS to after SOS, scale 0 to 10")
                    }
                    weekMood?.let {
                        MetricRow("Average mood", "${fmt1(it)} of 5",
                            "Across ${weekCheckIns.size} check-ins this week")
                    }
                }
                Text("Why urges showed up", fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (weekWhy.isEmpty()) {
                    Text("No why logged yet, marking tempted in a check-in or naming a trigger in SOS fills this in",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val total = weekWhy.sumOf { it.second }
                    weekWhy.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, weekWhy.first().second, total,
                            accent = index == 0)
                    }
                }
                Text("When they showed up", fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (weekWhen.isEmpty()) {
                    Text("No time pattern yet this week",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val total = weekWhen.sumOf { it.second }
                    weekWhen.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, weekWhen.first().second, total,
                            accent = index == 0)
                    }
                }
            }
        }

        // ------------------------------------------------ calendar heatmap
        PSection("Last 35 days", "Darker means more logged that day, reset days keep their history")
        PCard {
            val checkInDays = state.checkIns.map { it.dateEpochDay }.toSet()
            val sosByDay = state.sosSessions.groupBy { epochDayOf(it.timestampMillis) }
            val slipDays = state.sosSessions.filter { it.outcome == "slipped" }
                .map { epochDayOf(it.timestampMillis) }.toSet()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                    Text(d, Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            // Align the 35-day window to weeks starting Monday.
            val firstDay = today - 34
            val leadBlanks = LocalDate.ofEpochDay(firstDay).dayOfWeek.value - 1
            val cells: List<Long?> = List(leadBlanks) { null } + (firstDay..today).toList()
            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(Modifier.weight(1f).height(40.dp))
                        } else {
                            val sosCount = sosByDay[day]?.size ?: 0
                            val activity = (if (day in checkInDays) 1 else 0) + sosCount
                            val slipped = day in slipDays
                            val beforeStart = day < state.profile.startDateEpochDay
                            val bg = when {
                                slipped -> MaterialTheme.colorScheme.errorContainer
                                activity >= 2 ->
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                activity == 1 -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surfaceVariant
                                    .copy(alpha = 0.45f)
                            }
                            val fg = when {
                                slipped -> MaterialTheme.colorScheme.onErrorContainer
                                activity >= 2 -> MaterialTheme.colorScheme.background
                                activity == 1 -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val label = LocalDate.ofEpochDay(day).toString() + when {
                                slipped -> ", supportive reset logged"
                                activity > 0 -> ", $activity logged " +
                                    if (activity == 1) "entry" else "entries"
                                beforeStart -> ", before your start date"
                                else -> ", nothing logged"
                            } + if (day == today) ", today" else ""
                            Box(
                                Modifier.weight(1f).height(40.dp)
                                    .clip(MaterialTheme.shapes.small).background(bg)
                                    .then(
                                        if (day == today) Modifier.border(
                                            2.dp, MaterialTheme.canopy.accent,
                                            MaterialTheme.shapes.small,
                                        ) else Modifier,
                                    )
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${LocalDate.ofEpochDay(day).dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium, color = fg,
                                    fontWeight = if (day == today) FontWeight.Medium
                                        else FontWeight.Normal)
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendSwatch(MaterialTheme.colorScheme.surfaceVariant,
                    "One logged entry, check-in or SOS")
                LegendSwatch(MaterialTheme.colorScheme.onSurfaceVariant,
                    "Two or more logged entries")
                LegendSwatch(MaterialTheme.colorScheme.errorContainer,
                    "Supportive reset day, history kept")
                Text("Pale cell is a clean day with nothing logged, outlined cell is today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ------------------------------------------------ mood ledger
        PSection("Mood, last 14 days", "From check-ins, scale 1 to 5")
        PCard {
            val moodNow = state.checkIns.filter { it.dateEpochDay in (today - 13)..today }
            val moodBefore = state.checkIns.filter {
                it.dateEpochDay in (today - 27)..(today - 14)
            }
            if (moodNow.isEmpty()) {
                EmptyNote(Icons.Outlined.BarChart, "No mood logged yet",
                    "Check in tonight and the first mood figure lands here, " +
                        "with the previous 14 days as its reference",
                    actionLabel = "Do today's check-in",
                    onAction = { nav(Route.CheckIn) })
            } else {
                val avgNow = moodNow.map { it.mood.coerceIn(1, 5) }.average()
                Column {
                    MetricRow(
                        "Average mood", "${fmt1(avgNow)} of 5",
                        if (moodBefore.isEmpty()) {
                            "Across ${moodNow.size} check-ins, no earlier 14 days to compare"
                        } else {
                            val avgBefore = moodBefore.map {
                                it.mood.coerceIn(1, 5)
                            }.average()
                            "Across ${moodNow.size} check-ins, " +
                                "${fmt1(avgBefore)} of 5 in the 14 days before"
                        },
                    )
                    MetricRow(
                        "Days checked in", "${moodNow.size} of 14",
                        "Tempted on ${moodNow.count { it.tempted }} of those days",
                    )
                }
            }
        }

        PSection("SOS intensity", "Urge strength before and after SOS, scale 0 to 10")
        PCard {
            val recent = state.sosSessions.sortedBy { it.timestampMillis }.takeLast(10)
            if (recent.isEmpty()) {
                EmptyNote(Icons.Outlined.Bolt, "No SOS sessions yet",
                    "When you ride out an urge with SOS, the before and after " +
                        "intensity lands here so you can see the drop",
                    actionLabel = "Open Tools",
                    onAction = { nav(Route.Tools) })
            } else {
                LineChart(
                    series = listOf(
                        ChartSeries("Before", recent.map { it.intensityBefore.toFloat() },
                            MaterialTheme.colorScheme.onSurfaceVariant),
                        ChartSeries("After", recent.map { it.intensityAfter.toFloat() },
                            MaterialTheme.canopy.accent),
                    ),
                    minY = 0f, maxY = 10f, yTicks = listOf(0f, 5f, 10f),
                    xStart = dayLabel(epochDayOf(recent.first().timestampMillis)),
                    xEnd = dayLabel(epochDayOf(recent.last().timestampMillis)),
                    description = "SOS intensity chart, last ${recent.size} sessions, " +
                        "average ${fmt1(avgBefore)} before and ${fmt1(avgAfter)} after",
                )
                MetricRow("Average drop", "${fmt1(avgBefore)} to ${fmt1(avgAfter)}",
                    "Across all ${state.sosSessions.size} SOS sessions")
            }
        }

        // ------------------------------------------------ trigger patterns
        PSection("Trigger patterns", "All time, from SOS triggers and tempted check-ins")
        PCard {
            val allWhy = topCounts(
                state.checkIns.filter { it.tempted }.map { it.whyLabel } +
                    state.sosSessions.map { it.trigger },
            )
            val allWhen = topCounts(
                state.checkIns.filter { it.tempted }.map { it.whenLabel } +
                    state.sosSessions.map { bucketOfHour(hourOf(it.timestampMillis)) },
                limit = 4,
            )
            if (allWhy.isEmpty() && allWhen.isEmpty()) {
                EmptyNote(Icons.Outlined.Schedule, "No patterns yet",
                    "Patterns need a few logged urges, naming the trigger in " +
                        "SOS and marking tempted in check-ins is all it takes",
                    actionLabel = "Do today's check-in",
                    onAction = { nav(Route.CheckIn) })
            } else {
                if (allWhy.isNotEmpty()) {
                    Text("Why", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    val total = allWhy.sumOf { it.second }
                    allWhy.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, allWhy.first().second, total,
                            accent = index == 0)
                    }
                    Text("Plan support around ${allWhy.first().first} first, " +
                        "your most-logged trigger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (allWhen.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("When", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    val total = allWhen.sumOf { it.second }
                    allWhen.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, allWhen.first().second, total,
                            accent = index == 0)
                    }
                    Text("Danger window is the ${allWhen.first().first.lowercase()}, " +
                        "a reminder just before it is set from the weekly checkup " +
                        "above, or in Profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ------------------------------------------------ milestones ladder
        PSection("Milestones", "Earned by streak days, a reset restarts the streak, not the history")
        PCard {
            milestones.forEachIndexed { index, (days, earned) ->
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics {
                            contentDescription = "$days day milestone" +
                                if (earned) ", earned" else ", $streak of $days days"
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("$days days", Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            when {
                                earned && days == streak -> "Reached today"
                                earned -> "Earned"
                                else -> "$streak of $days"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"),
                            color = if (earned) MaterialTheme.canopy.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    if (!earned && days == nextMilestone) {
                        val track = MaterialTheme.colorScheme.outlineVariant
                        val accent = MaterialTheme.canopy.accent
                        Canvas(
                            Modifier.fillMaxWidth().height(8.dp).semantics {
                                contentDescription =
                                    "$streak of $days days to the next milestone"
                            },
                        ) {
                            val y = size.height / 2f
                            drawLine(
                                track,
                                androidx.compose.ui.geometry.Offset(0f, y),
                                androidx.compose.ui.geometry.Offset(size.width, y), 2f,
                            )
                            drawLine(
                                accent,
                                androidx.compose.ui.geometry.Offset(0f, y),
                                androidx.compose.ui.geometry.Offset(
                                    size.width * (streak.toFloat() / days)
                                        .coerceIn(0f, 1f), y,
                                ), 4f,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (index < milestones.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // ------------------------------------------------ local metrics
        PSection("Local metrics", "Counters from this phone only, nothing uploaded")
        PCard {
            val checkInDayCount = state.checkIns.map { it.dateEpochDay }.distinct().count()
            val checkInPct = if (streak <= 0) 0
                else (checkInDayCount * 100.0 / streak).roundToInt().coerceIn(0, 100)
            Column {
            MetricRow("Streak", "$streak days",
                "Since ${dayLabel(state.profile.startDateEpochDay)}")
            MetricRow("Check-ins", "$checkInDayCount days", "$checkInPct% of streak days")
            MetricRow("SOS sessions", "${state.sosSessions.size}",
                if (state.sosSessions.isEmpty()) "None logged yet"
                else "$wins ridden out, $winRate% win rate")
            MetricRow("Average intensity drop",
                if (state.sosSessions.isEmpty()) "No data"
                else "${fmt1(avgBefore)} to ${fmt1(avgAfter)}")
            MetricRow("Top trigger",
                Logic.topTrigger(state.sosSessions) ?: "No data yet")
            MetricRow("Journal entries", "${state.journal.size}", "On this phone only")
            MetricRow("Lessons completed", "${state.completedLessons.size}", "In the Learn library")
            MetricRow("Exercises completed", "${state.completedExercises.size}", "Logged from Tools")
            MetricRow("Worksheets answered", "${state.worksheetAnswers.size}", "Answers stay on this phone")
            MetricRow("Blocker entries on",
                "${state.blockerItems.count { it.enabled && !it.allowed }}",
                "Guarded sites and keywords")
            MetricRow("Mind points", "${state.profile.mindPoints}",
                "Earned from check-ins, SOS wins and lessons")
            }
            PSecondaryButton("Share metrics summary", Icons.Outlined.Share) {
                shareText(context, "Canopy metrics", metricsSummary(state, today))
            }
            QuietButton("Share full data export as JSON",
                onClick = { shareText(context, "Canopy data export", vm.exportJson()) })
            Text("Sharing sends the text to an app you pick. The full export " +
                "contains your journal and check-ins, so pick the destination " +
                "carefully, saving to a file instead is in Profile",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // ------------------------------------------------ history
        PSection("History", "Most recent 30 entries")
        val history = buildList {
            state.sosSessions.forEach { s ->
                add(epochDayOf(s.timestampMillis) to Triple(
                    Icons.Outlined.Bolt,
                    "SOS, ${s.trigger.ifBlank { "urge" }}",
                    "Intensity ${s.intensityBefore} to ${s.intensityAfter}, " + when (s.outcome) {
                        "slipped" -> "supportive reset"
                        "struggling" -> "still standing"
                        else -> "rode it out"
                    },
                ))
            }
            state.checkIns.forEach { c ->
                add(c.dateEpochDay to Triple(
                    Icons.Outlined.CheckCircle,
                    "Check-in, mood ${c.mood} of 5",
                    if (c.tempted) "Tempted" +
                        (if (c.whenLabel.isNotBlank()) ", ${c.whenLabel}" else "") +
                        (if (c.whyLabel.isNotBlank()) ", ${c.whyLabel}" else "")
                    else "Not tempted",
                ))
            }
        }.sortedByDescending { it.first }.take(30)
        PCard {
            if (history.isEmpty()) {
                EmptyNote(Icons.Outlined.CalendarMonth, "Nothing logged yet",
                    "SOS sessions and check-ins will appear here, newest first",
                    actionLabel = "Do today's check-in",
                    onAction = { nav(Route.CheckIn) })
            } else {
                history.forEachIndexed { index, (day, entry) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(entry.second, color = MaterialTheme.colorScheme.onSurface)
                            Text(entry.third, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(dayLabel(day),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (index < history.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(12.dp).clip(MaterialTheme.shapes.small).background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant,
                    MaterialTheme.shapes.small),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun metricsSummary(state: AppState, today: Long): String {
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = state.sosSessions.count { isWin(it.outcome) }
    val (before, after) = Logic.avgIntensityDrop(state.sosSessions)
    val checkInDays = state.checkIns.map { it.dateEpochDay }.distinct().count()
    val checkInPct = if (streak <= 0) 0
        else (checkInDays * 100.0 / streak).roundToInt().coerceIn(0, 100)
    return listOf(
        "Canopy metrics (on-device, exported ${dayLabel(today)})",
        "Streak: $streak days",
        "Check-ins: $checkInDays days ($checkInPct% of streak days)",
        "SOS sessions: ${state.sosSessions.size}, ridden out: $wins, " +
            "win rate: ${Logic.sosWinRate(state.sosSessions)}%",
        "Average SOS intensity: ${fmt1(before)} before, ${fmt1(after)} after",
        "Top trigger: ${Logic.topTrigger(state.sosSessions) ?: "none logged"}",
        "Rewired estimate (activity metaphor, not a medical measure): " +
            "${Logic.rewiredOverall(state, today)}%",
        "Journal entries: ${state.journal.size}",
        "Lessons completed: ${state.completedLessons.size}",
        "Exercises completed: ${state.completedExercises.size}",
        "Worksheets answered: ${state.worksheetAnswers.size}",
        "Mind points: ${state.profile.mindPoints}",
    ).joinToString("\n")
}

private fun shareText(context: android.content.Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

// ============================================================ UNLOCKED INFO
// Kept for route compatibility only. Nothing in the app navigates here, and
// there is nothing to buy or toggle on this screen.

@Composable
fun PaywallScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val content = state.content

    PColumn {
        PHeader("Everything is open", "Day $streak, no account, works offline", back)
        Text(
            "There is no paid tier in this build and nothing to buy. " +
                "${content.lessons.size} lessons, ${content.courses.size} courses " +
                "and ${content.worksheets.size} worksheets are open, and SOS " +
                "and the blocker are never behind a gate",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        PSection("Open in this build")
        Column {
            listOf(
                "SOS, ride the urge, with intensity tracking",
                "Streak, Life Tree, growth rings and weekly checkup",
                "Daily check-in, mood and trigger patterns",
                "Journal, letters and your contract reasons",
                "Blocker, reminders and PIN lock",
                "Export, import and delete your data",
            ).forEach { item ->
                Column(Modifier.fillMaxWidth()) {
                    Text(item,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(vertical = 12.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        PSecondaryButton("Back") { back() }
    }
}

// ================================================================== PROFILE

@Composable
private fun ReminderRow(
    label: String,
    explanation: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onTime: (Int, Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(explanation, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enabled, onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = label })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(CanopyIcon.size))
            Spacer(Modifier.width(8.dp))
            Text(timeLabel(hour, minute), fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { onTime((hour + 23) % 24, minute) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, one hour earlier" },
            ) { Icon(Icons.Outlined.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size)) }
            Text("hour", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { onTime((hour + 1) % 24, minute) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, one hour later" },
            ) { Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size)) }
            IconButton(
                onClick = { onTime(hour, (minute + 45) % 60) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, 15 minutes earlier" },
            ) { Icon(Icons.Outlined.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size)) }
            Text("min", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { onTime(hour, (minute + 15) % 60) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, 15 minutes later" },
            ) { Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size)) }
        }
    }
}

/**
 * Appearance ledger: Editorial by default, Midnight and Dawn switchable,
 * persisted through the view model. Selected theme carries the accent
 * rule, like the selected day on the day line.
 */
@Composable
private fun ThemePicker(vm: AppViewModel) {
    val current by vm.themeChoice.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        CanopyThemeChoice.entries.forEach { choice ->
            val selected = choice == current
            Row(
                Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { vm.setThemeChoice(choice) }
                    .heightIn(min = 56.dp).padding(vertical = 12.dp)
                    .semantics {
                        contentDescription = "${choice.label} theme" +
                            if (selected) ", selected" else ""
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.width(2.dp).height(40.dp).background(
                        if (selected) MaterialTheme.canopy.accent
                        else Color.Transparent,
                    ),
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(choice.label, style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(choice.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Text("In use", style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.canopy.accent)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Settings action as a ledger row, not a full-width button. */
@Composable
private fun DataActionRow(
    title: String,
    sub: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { onClick() }
                .heightIn(min = 56.dp).padding(vertical = 12.dp)
                .semantics { contentDescription = title },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (danger) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onBackground)
                if (sub.isNotEmpty()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (danger) {
                Text("Delete", style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = state.sosSessions.count { isWin(it.outcome) }
    val stage = Logic.treeStage(streak, wins)

    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var reasons by remember(state.profile.reasons) {
        mutableStateOf(state.profile.reasons.joinToString("\n"))
    }
    var letter by remember(state.profile.letter) { mutableStateOf(state.profile.letter) }
    var startDay by remember(state.profile.startDateEpochDay) {
        mutableLongStateOf(state.profile.startDateEpochDay)
    }
    var profileSaved by remember { mutableStateOf(false) }

    var reminders by remember(state.reminders) { mutableStateOf(state.reminders) }
    var remindersSaved by remember { mutableStateOf(false) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinMsg by remember { mutableStateOf<String?>(null) }
    var pinError by remember { mutableStateOf(false) }
    var dataMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDemo by remember { mutableStateOf(false) }
    var confirmSlip by remember { mutableStateOf(false) }

    // Danger window from real logs, for the reminder explanation.
    val dangerWhen = topCounts(
        state.checkIns.filter { it.tempted }.map { it.whenLabel } +
            state.sosSessions.map { bucketOfHour(hourOf(it.timestampMillis)) },
        limit = 1,
    ).firstOrNull()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        dataMsg = if (uri == null) null else try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(vm.exportJson().toByteArray(Charsets.UTF_8))
            }
            "Exported to your file"
        } catch (e: Exception) {
            "Export failed: ${e.message ?: "could not write file"}"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val json = try {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } catch (e: Exception) {
                null
            }
            if (json.isNullOrBlank()) {
                dataMsg = "Import failed, could not read that file"
            } else {
                vm.importJson(json) { ok ->
                    dataMsg = if (ok) "Imported"
                    else "Import failed, that file does not look like a Canopy export"
                    Toast.makeText(context, dataMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val privacyBlur by vm.privacyBlurEnabled.collectAsState()
    val palette = MaterialTheme.canopy

    PColumn {
        PHeader("Profile", "Your contract, reminders and data, on this phone", back = null)

        // Centered Life Tree circular emblem badge (matching Stitch Profile).
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(palette.hero)
                    .border(2.dp, palette.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                LifeTree(
                    stage = stage,
                    growth = Logic.treeGrowth(streak, wins),
                    cleanDays = streak,
                    showDayArc = false,
                    modifier = Modifier.size(64.dp),
                )
            }
            Text(
                state.profile.name.ifBlank { "Day $streak · ${lifeTreeStageName(stage)}" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    "Day $streak · ${lifeTreeStageName(stage)} · ${state.profile.mindPoints} mind points",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        PCard {
            MetricRow("Day", "$streak",
                "Since ${dayLabel(state.profile.startDateEpochDay)}")
            MetricRow("Stage", "${stage + 1} of 6", lifeTreeStageName(stage))
            MetricRow("Contract reasons", "${state.profile.reasons.count { !it.startsWith("Plan:") }}",
                if (state.profile.reasons.none { !it.startsWith("Plan:") }) {
                    "None saved yet, add them below for SOS"
                } else {
                    "Resurface during SOS, in your words"
                })
            MetricRow("Letter to future you",
                if (state.profile.letter.isBlank()) "Not written" else "Written",
                "Resurfaces at milestones and during SOS")
            Text(
                "Local-only: no account, no analytics, no data leaves this phone",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Appearance: three switchable themes, persisted in prefs.
        PSection("Appearance")
        ThemePicker(vm)

        // Edit profile
        PSection("Your contract", "Reasons and letter, in your words")
        PCard {
            OutlinedTextField(
                value = name, onValueChange = { name = it; profileSaved = false },
                singleLine = true, label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Clean start date ${LocalDate.ofEpochDay(startDay)}, " +
                    "day ${Logic.streakDays(startDay, today)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    listOf(-7L to "-7d", -1L to "-1d", 1L to "+1d", 7L to "+7d")
                        .forEach { (off, label) ->
                            QuietButton(label, onClick = {
                                startDay = (startDay + off).coerceAtMost(today)
                                profileSaved = false
                            })
                        }
                    QuietButton("Today", onClick = {
                        startDay = today; profileSaved = false
                    })
                }
                Text("Changing the start date changes the streak and milestones, " +
                    "check-ins, SOS history and journal are not touched",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = reasons, onValueChange = { reasons = it; profileSaved = false },
                label = { Text("Reasons, one per line") },
                supportingText = {
                    Text(if (reasons.isBlank())
                        "Empty for now, one concrete reason beats a slogan, these resurface during SOS"
                    else "These resurface during SOS")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
                shape = MaterialTheme.shapes.small,
            )
            OutlinedTextField(
                value = letter, onValueChange = { letter = it; profileSaved = false },
                label = { Text("Letter to future you") },
                supportingText = {
                    Text(if (letter.isBlank())
                        "Empty for now, write what you want to read on a hard day, it resurfaces at milestones"
                    else "Saved on this phone only")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                shape = MaterialTheme.shapes.small,
            )
            PPrimaryButton("Save profile", icon = Icons.Outlined.Check) {
                vm.updateProfile(
                    name.trim(),
                    reasons.lines().map { it.trim() }.filter { it.isNotEmpty() },
                    letter.trim(), startDay,
                )
                profileSaved = true
            }
            if (profileSaved) {
                Text("Saved on this phone only",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Slipped? A supportive reset restarts the streak at today and " +
                "keeps your points, history and journal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            PSecondaryButton("Supportive reset, restart streak today") { confirmSlip = true }
        }

        // Reminders
        PSection("Reminders")
        PCard {
            Text(
                if (dangerWhen != null)
                    "Your logs cluster in the ${dangerWhen.first.lowercase()} " +
                        "(${dangerWhen.second} logged urges). A reminder just before " +
                        "that window, around ${timeLabel(reminderHourFor(dangerWhen.first), 0)}, " +
                        "puts your reasons in front of you before the urge, not after it. " +
                        "The weekly checkup on Progress can set this in one tap"
                else
                    "Once you log a few urges, Canopy can see which " +
                        "part of the day they cluster in. A reminder just before that " +
                        "window puts your reasons in front of you before the urge, not after it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReminderRow(
                label = "Morning reminder",
                explanation = "Your reasons and today's plan, at the start of the day",
                enabled = reminders.morningEnabled,
                hour = reminders.morningHour, minute = reminders.morningMinute,
                onToggle = {
                    reminders = reminders.copy(morningEnabled = it); remindersSaved = false
                },
                onTime = { h, m ->
                    reminders = reminders.copy(morningHour = h, morningMinute = m)
                    remindersSaved = false
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ReminderRow(
                label = "Evening check-in reminder",
                explanation = "Mood, tempted or not, when and why, feeds the weekly checkup",
                enabled = reminders.eveningEnabled,
                hour = reminders.eveningHour, minute = reminders.eveningMinute,
                onToggle = {
                    reminders = reminders.copy(eveningEnabled = it); remindersSaved = false
                },
                onTime = { h, m ->
                    reminders = reminders.copy(eveningHour = h, eveningMinute = m)
                    remindersSaved = false
                },
            )
            PPrimaryButton("Save reminders", icon = Icons.Outlined.Notifications) {
                vm.setReminders(
                    Reminders(
                        morningEnabled = reminders.morningEnabled,
                        morningHour = reminders.morningHour,
                        morningMinute = reminders.morningMinute,
                        eveningEnabled = reminders.eveningEnabled,
                        eveningHour = reminders.eveningHour,
                        eveningMinute = reminders.eveningMinute,
                    ),
                )
                remindersSaved = true
                Toast.makeText(context, "Reminders saved", Toast.LENGTH_SHORT).show()
            }
            if (remindersSaved) {
                Text("Reminders saved", style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Reminders are scheduled on this phone, if Android asks for " +
                "notification permission, allowing it is what lets them appear",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Security, privacy & language
        PSection("Security and privacy")
        PCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Privacy screen blur",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Hide Canopy previews in Android Recents and block screenshots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = privacyBlur,
                    onCheckedChange = { vm.setPrivacyBlurEnabled(it) },
                    modifier = Modifier.semantics { contentDescription = "Privacy screen blur" },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                if (state.pinHash != null)
                    "PIN lock is on, it keeps casual eyes out of your journal " +
                        "and history. SOS is never locked"
                else
                    "PIN lock is off, turning it on keeps casual eyes out of " +
                        "your journal and history. SOS is never locked",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.pinHash != null) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(8) },
                    singleLine = true, label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                )
            }
            OutlinedTextField(
                value = newPin,
                onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(8) },
                singleLine = true, label = { Text("New PIN, 4 to 8 digits") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1.4f)) {
                    PPrimaryButton("Set PIN", enabled = newPin.length in 4..8) {
                        if (state.pinHash != null && !vm.verifyPin(currentPin)) {
                            pinError = true
                            pinMsg = "Current PIN does not match, PIN unchanged"
                        } else {
                            vm.setPin(newPin)
                            currentPin = ""; newPin = ""
                            pinError = false; pinMsg = "PIN set"
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    PSecondaryButton("Remove PIN") {
                        if (state.pinHash == null) {
                            pinError = false; pinMsg = "No PIN is set"
                        } else if (!vm.verifyPin(currentPin)) {
                            pinError = true
                            pinMsg = "Enter your current PIN first, PIN unchanged"
                        } else {
                            vm.setPin(null)
                            currentPin = ""; newPin = ""
                            pinError = false; pinMsg = "PIN removed"
                        }
                    }
                }
            }
            pinMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (pinError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MetricRow("Language", "English",
                "Interface language in this build")
        }

        // Your data
        PSection("Your data")
        PCard {
            Text("Local only, no account, no analytics, nothing leaves this " +
                "phone unless you export or share it yourself",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface)
            Text(
                "${state.checkIns.size} check-ins, ${state.sosSessions.size} SOS sessions, " +
                    "${state.journal.size} journal entries stored on this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                DataActionRow("Export my data to a file",
                    "JSON, a file you control") {
                    exportLauncher.launch("canopy-export.json")
                }
                DataActionRow("Share metrics summary",
                    "Streak, check-ins, SOS and rings as text") {
                    shareText(context, "Canopy metrics", metricsSummary(state, today))
                }
                DataActionRow("Import data from a file",
                    "Replaces data on this phone, export first for a backup") {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
                DataActionRow("See progress and local metrics",
                    "Day $streak, rings, history and counters") {
                    nav(Route.Progress)
                }
                DataActionRow("Load demo data",
                    "Replaces your data with a labelled Day 12 demo") {
                    confirmDemo = true
                }
                DataActionRow("Delete everything",
                    "Streak, journal, check-ins and settings, cannot be undone",
                    danger = true) {
                    confirmDelete = true
                }
            }
            dataMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Offline media packs (Cloudflare R2 optional downloads)
        val mediaCatalog = remember(context) { MediaPackStore.loadCatalog(context) }
        val packScope = rememberCoroutineScope()
        var packRefreshTick by remember { mutableIntStateOf(0) }
        var downloadingPackId by remember { mutableStateOf<String?>(null) }
        var packProgressText by remember { mutableStateOf<String?>(null) }
        var packStatusMsg by remember { mutableStateOf<String?>(null) }

        if (mediaCatalog.packs.isNotEmpty()) {
            PSection("Offline media packs")
            PCard {
                Text(
                    if (CloudflarePackConfig.isConfigured) {
                        "Download optional soundscapes, workout videos, voice guides, or the " +
                            "printable detox workbook once and keep them offline on this phone."
                    } else {
                        "Lessons, breathing gongs, worksheets, starter blocker list, and workout " +
                            "guides already live on this phone. Optional heavy media packs stay " +
                            "off-device until Cloudflare R2 hosting is connected."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                mediaCatalog.packs.forEachIndexed { idx, pack ->
                    val status = remember(pack.id, packRefreshTick) {
                        MediaPackStore.packStatus(context, pack)
                    }
                    val isBusy = downloadingPackId == pack.id
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MetricRow(
                            pack.title,
                            when {
                                isBusy -> packProgressText ?: "Downloading…"
                                status.isComplete -> "Saved offline (${MediaPackStore.formatBytes(status.downloadedBytes)})"
                                status.hasAny -> "${status.downloadedFiles}/${status.totalFiles} files cached"
                                else -> "${MediaPackStore.formatBytes(pack.totalBytes)} · ${pack.fileCount} files"
                            },
                            pack.description,
                        )
                        if (CloudflarePackConfig.isConfigured && !status.isComplete) {
                            PSecondaryButton(
                                if (isBusy) "Downloading…" else "Download pack (${MediaPackStore.formatBytes(pack.totalBytes)})",
                                enabled = downloadingPackId == null,
                            ) {
                                downloadingPackId = pack.id
                                packStatusMsg = null
                                packScope.launch {
                                    val res = MediaPackDownloader.downloadPack(context, pack) { done, total ->
                                        packProgressText = "$done / $total files"
                                    }
                                    downloadingPackId = null
                                    packProgressText = null
                                    packRefreshTick++
                                    packStatusMsg = if (res.isSuccess) {
                                        "${pack.title} saved for offline use"
                                    } else {
                                        "Could not download ${pack.title}: ${res.exceptionOrNull()?.message ?: "network error"}"
                                    }
                                }
                            }
                        } else if (status.hasAny) {
                            PSecondaryButton("Remove downloaded files") {
                                MediaPackStore.deletePack(context, pack)
                                packRefreshTick++
                                packStatusMsg = "Removed ${pack.title} files from this phone"
                            }
                        }
                    }
                }
                packStatusMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Privacy and crisis
        PSection("Privacy")
        PCard {
            Text("Canopy works offline with no account and no tracking. Your streak, " +
                "journal, check-ins and blocker list live only on this phone — nothing " +
                "leaves unless you export or share it. Network access is used strictly " +
                "when you tap Download on an optional media pack.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PSection("Help and crisis resources")
        PCard {
            Text("Canopy is a self-help companion, not medical treatment, and makes " +
                "no cure claims. If urges feel unmanageable, or you are in crisis " +
                "or thinking of harming yourself, please contact a trusted person, " +
                "a clinician, or your local emergency services right away. You " +
                "deserve support from people, not just an app.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("People can help in ways an app cannot",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground)
        }
    }

    if (confirmSlip) {
        AlertDialog(
            onDismissRequest = { confirmSlip = false },
            title = { Text("Restart the streak today?") },
            text = {
                Text("Day count restarts at Day 1 today. Mind points, SOS history, " +
                    "check-ins and journal stay exactly as they are.")
            },
            confirmButton = {
                TextButton(onClick = { vm.slipReset(); confirmSlip = false }) {
                    Text("Restart streak")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSlip = false }) { Text("Not now") }
            },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete everything?") },
            text = {
                Text("Your streak, journal, check-ins, SOS history and settings will " +
                    "be removed from this phone. Export first if you might want them " +
                    "back, this cannot be undone")
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteAll(); confirmDelete = false }) {
                    Text("Delete everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Keep my data") }
            },
        )
    }
    if (confirmDemo) {
        AlertDialog(
            onDismissRequest = { confirmDemo = false },
            title = { Text("Load demo data?") },
            text = {
                Text("This replaces your current local data with a labelled " +
                    "demo (Day 12) so every screen has something to show")
            },
            confirmButton = {
                TextButton(onClick = { vm.seedDemo(); confirmDemo = false }) {
                    Text("Load demo")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDemo = false }) { Text("Cancel") }
            },
        )
    }
}
