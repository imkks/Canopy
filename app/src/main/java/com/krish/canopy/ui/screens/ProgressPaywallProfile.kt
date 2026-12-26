package com.krish.canopy.ui.screens

/*
 * Lane D: Progress / open-info / Profile, unslop rebuild.
 * Direction, audit and per-pass report: UNSLOP-AUDIT-lane-d.md (unslop by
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.krish.canopy.data.Reminders
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.theme.CanopyThemeChoice
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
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
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content(); Spacer(Modifier.height(40.dp)) }
}

@Composable
private fun PHeader(title: String, sub: String, back: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            IconButton(onClick = back, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp))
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

/** Plain group on the background. Grouping is space and hairlines. */
@Composable
private fun PCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        content()
    }
}

/** Section label: hairline, sentence-case title close to its items. */
@Composable
private fun PSection(title: String, sub: String? = null) {
    Column {
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground)
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PPrimaryButton(
    text: String,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(10.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PSecondaryButton(text: String, icon: ImageVector? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(10.dp),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EmptyNote(icon: ImageVector, title: String, body: String) {
    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp).padding(top = 2.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground)
            Text(body, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (sub != null) {
                    Text(sub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(value, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/**
 * Thin count bar. Neutral steps, with the accent only on the leading
 * item, so one thing per chart leads.
 */
@Composable
private fun CountBar(
    label: String,
    count: Int,
    max: Int,
    total: Int,
    accent: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(label, Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground)
            Text(
                if (total > 0) "$count of $total" else "$count",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { if (max <= 0) 0f else count.toFloat() / max.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50.dp))
                .semantics { contentDescription = "$label logged $count times" },
            color = if (accent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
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
                    style = MaterialTheme.typography.labelSmall,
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
                drawLine(axis, Offset(0f, 0f), Offset(0f, size.height), 2f)
                drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), 2f)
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
                                drawLine(s.color, it, p, strokeWidth = 3f, cap = StrokeCap.Round)
                            }
                            drawCircle(s.color, radius = 5f, center = p)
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
                    Box(Modifier.size(12.dp).clip(CircleShape).background(s.color))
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
    val accent = MaterialTheme.colorScheme.primary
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
            val gap = 5.dp.toPx()
            dims.forEachIndexed { index, (label, value) ->
                val inset = stroke / 2 + index * (stroke + gap)
                val ringSize = androidx.compose.ui.geometry.Size(
                    size.width - inset * 2, size.height - inset * 2,
                )
                if (ringSize.width <= 0f) return@forEachIndexed
                drawArc(track, -90f, 360f, false,
                    topLeft = Offset(inset, inset), size = ringSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke, cap = StrokeCap.Round))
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
                fontWeight = FontWeight.SemiBold,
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
                        "before that window opens, instead of after it.",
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
                        "evening check-in is where when/why gets logged.",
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
                        "\"$line\" to your reasons makes it resurface on the SOS screen.",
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
                        "keeps your reasons visible at the start of the day.",
                    actionLabel = if (already) "Already in place" else "Enable morning reminder",
                    alreadyInPlace = already,
                ) {
                    vm.setReminders(reminders.copy(morningEnabled = true))
                }
            }
        }
    }
    var adaptationApplied by remember(adaptation.title) { mutableStateOf(false) }

    PColumn {
        PHeader("Progress", "From your own logs, on this phone")

        // The moment: day numeral and the Life Tree. Everything else on
        // this screen is quiet chrome around them.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Day", style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$streak", style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics {
                        contentDescription = "Day $streak"
                    })
                Text(
                    "${lifeTreeStageName(stage)}, stage ${stage + 1} of 6",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "$wins urges ridden out, ${state.profile.mindPoints} mind points" +
                        (nextMilestone?.let {
                            ", next milestone at $it days, ${it - streak} to go"
                        } ?: ", every milestone earned"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(16.dp))
            LifeTree(stage = stage, growth = growth, modifier = Modifier.size(128.dp))
        }

        if (reachedToday != null) {
            Row(Modifier.padding(vertical = 8.dp),
                verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp).padding(top = 2.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Milestone reached today, $reachedToday days",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (state.profile.letter.isNotBlank())
                            "Your letter to future you is in Profile. Today is a good day to reread it."
                        else "Write a short letter to future you in Profile, so a hard day has something concrete to reread.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { nav(Route.Profile) }) {
                        Text("Open Profile")
                    }
                }
            }
        }

        // -------------------------------------------------- growth rings
        PSection("Growth rings",
            "Five dimensions from what you log. The accent ring is the weakest")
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
                                    FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onBackground)
                            Text("$value%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"),
                                color = if (label == weakest)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
        Text(
            "Honest note: \"rewired\" is a metaphor, not a brain measurement. " +
                "These percentages are an activity score from your streak, " +
                "check-ins, SOS wins, lessons, exercises, worksheets, journal " +
                "and blocker use. A low number early on just means few logs so far.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ------------------------------------------------ weekly checkup
        // The decision comes first; the evidence sits under it.
        PSection("Weekly checkup", "${dayLabel(weekStart)} to ${dayLabel(today)}")
        PCard {
            if (weekCheckIns.isEmpty() && weekSos.isEmpty()) {
                EmptyNote(
                    Icons.Filled.CalendarMonth,
                    "Nothing logged in the last 7 days",
                    "One check-in starts the review: it records mood, and " +
                        "whether you were tempted, when, and why. SOS " +
                        "sessions count here too.",
                )
                PPrimaryButton("Do today's check-in") { nav(Route.CheckIn) }
            } else {
                Text(
                    "${weekCheckIns.size} of 7 check-ins, tempted $temptedDays " +
                        "days, ${weekSos.size} SOS sessions " +
                        "($weekWins ridden out, $weekSlips supportive resets)" +
                        (weekWhy.firstOrNull()?.let {
                            ". Most urges were ${it.first}"
                        } ?: "") +
                        (weekWhen.firstOrNull()?.let {
                            ", clustered in the ${it.first}"
                        } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("One change for next week",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(adaptation.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground)
                Text(adaptation.body, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                PPrimaryButton(
                    text = if (adaptationApplied) "Applied" else adaptation.actionLabel,
                    enabled = !adaptation.alreadyInPlace && !adaptationApplied,
                    icon = if (adaptationApplied || adaptation.alreadyInPlace)
                        Icons.Filled.Check else Icons.Filled.Notifications,
                ) {
                    adaptation.apply()
                    adaptationApplied = true
                }
                Text(
                    "Derived from the last 7 days each time you open this " +
                        "screen, so it updates as your logs change",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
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
                Text("Why urges showed up", fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (weekWhy.isEmpty()) {
                    Text("No why logged yet. Marking tempted in a check-in, " +
                        "or naming a trigger in SOS, fills this in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val total = weekWhy.sumOf { it.second }
                    weekWhy.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, weekWhy.first().second, total,
                            accent = index == 0)
                    }
                }
                Text("When they showed up", fontWeight = FontWeight.SemiBold,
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
        PSection("Last 35 days", "Darker means more logged activity that day")
        PCard {
            val checkInDays = state.checkIns.map { it.dateEpochDay }.toSet()
            val sosByDay = state.sosSessions.groupBy { epochDayOf(it.timestampMillis) }
            val slipDays = state.sosSessions.filter { it.outcome == "slipped" }
                .map { epochDayOf(it.timestampMillis) }.toSet()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(d, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    .clip(RoundedCornerShape(6.dp)).background(bg)
                                    .then(
                                        if (day == today) Modifier.border(
                                            2.dp, MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(6.dp),
                                        ) else Modifier,
                                    )
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${LocalDate.ofEpochDay(day).dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium, color = fg,
                                    fontWeight = if (day == today) FontWeight.SemiBold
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
                Text("Pale cell is a clean day with nothing logged. " +
                    "The outlined cell is today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ------------------------------------------------ charts
        PSection("Mood, last 14 days", "From check-ins, scale 1 to 5, gaps are days with no check-in")
        PCard {
            val moodByDay = state.checkIns.associate { it.dateEpochDay to it.mood.coerceIn(1, 5) }
            val moodPoints = ((today - 13)..today).map { moodByDay[it]?.toFloat() }
            if (moodPoints.all { it == null }) {
                EmptyNote(Icons.Filled.BarChart, "No mood data yet",
                    "Check in this evening and your mood line starts here.")
                PSecondaryButton("Do today's check-in") { nav(Route.CheckIn) }
            } else {
                LineChart(
                    series = listOf(ChartSeries("Mood", moodPoints,
                        MaterialTheme.colorScheme.primary)),
                    minY = 1f, maxY = 5f, yTicks = listOf(1f, 2f, 3f, 4f, 5f),
                    xStart = dayLabel(today - 13), xEnd = dayLabel(today),
                    description = "Mood chart, last 14 days, " +
                        "${moodPoints.count { it != null }} check-ins plotted",
                )
            }
        }

        PSection("SOS intensity", "Urge strength before and after SOS, scale 0 to 10")
        PCard {
            val recent = state.sosSessions.sortedBy { it.timestampMillis }.takeLast(10)
            if (recent.isEmpty()) {
                EmptyNote(Icons.Filled.Bolt, "No SOS sessions yet",
                    "When you ride out an urge with SOS, the before and after " +
                        "intensity lands here so you can see the drop.")
            } else {
                LineChart(
                    series = listOf(
                        ChartSeries("Before", recent.map { it.intensityBefore.toFloat() },
                            MaterialTheme.colorScheme.onSurfaceVariant),
                        ChartSeries("After", recent.map { it.intensityAfter.toFloat() },
                            MaterialTheme.colorScheme.primary),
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
                EmptyNote(Icons.Filled.Schedule, "No patterns yet",
                    "Patterns need a few logged urges. Naming the trigger in SOS " +
                        "and marking tempted in check-ins is all it takes.")
            } else {
                if (allWhy.isNotEmpty()) {
                    Text("Why", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    val total = allWhy.sumOf { it.second }
                    allWhy.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, allWhy.first().second, total,
                            accent = index == 0)
                    }
                    Text("Plan support around ${allWhy.first().first} first, it is " +
                        "your most-logged trigger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (allWhen.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("When", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    val total = allWhen.sumOf { it.second }
                    allWhen.forEachIndexed { index, (label, count) ->
                        CountBar(label, count, allWhen.first().second, total,
                            accent = index == 0)
                    }
                    Text("Danger window is the ${allWhen.first().first}. A reminder just " +
                        "before it is set from the weekly checkup above, or in Profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // ------------------------------------------------ milestones ladder
        PSection("Milestones", "Earned by streak days, a reset restarts the streak, not your history")
        PCard {
            milestones.forEachIndexed { index, (days, earned) ->
                Row(
                    Modifier.fillMaxWidth().semantics {
                        contentDescription = "$days day milestone" +
                            if (earned) ", earned" else ", $streak of $days days"
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (earned) Icons.Filled.EmojiEvents else Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text("$days days", Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                when {
                                    earned && days == streak -> "Reached today"
                                    earned -> "Earned"
                                    else -> "$streak of $days"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (earned) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (earned) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                        if (!earned) {
                            LinearProgressIndicator(
                                progress = { (streak.toFloat() / days).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                                    .clip(RoundedCornerShape(50.dp)),
                                color = if (days == nextMilestone)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
                if (index < milestones.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        // ------------------------------------------------ local metrics
        PSection("Local metrics", "Counters from this phone only, nothing is uploaded")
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
            MetricRow("Journal entries", "${state.journal.size}")
            MetricRow("Lessons completed", "${state.completedLessons.size}")
            MetricRow("Exercises completed", "${state.completedExercises.size}")
            MetricRow("Worksheets answered", "${state.worksheetAnswers.size}")
            MetricRow("Blocker entries on",
                "${state.blockerItems.count { it.enabled && !it.allowed }}")
            MetricRow("Mind points", "${state.profile.mindPoints}")
            }
            PSecondaryButton("Share metrics summary", Icons.Filled.Share) {
                shareText(context, "Canopy metrics", metricsSummary(state, today))
            }
            PSecondaryButton("Share full data export (JSON)", Icons.Filled.Share) {
                shareText(context, "Canopy data export", vm.exportJson())
            }
            Text("Sharing sends the text to an app you pick. The full export " +
                "contains your journal and check-ins, so pick the destination carefully. " +
                "Saving to a file instead is in Profile.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // ------------------------------------------------ history
        PSection("History", "Most recent 30 entries")
        val history = buildList {
            state.sosSessions.forEach { s ->
                add(epochDayOf(s.timestampMillis) to Triple(
                    Icons.Filled.Bolt,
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
                    Icons.Filled.CheckCircle,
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
                EmptyNote(Icons.Filled.CalendarMonth, "Nothing logged yet",
                    "SOS sessions and check-ins will appear here, newest first.")
                PPrimaryButton("Do today's check-in") { nav(Route.CheckIn) }
            } else {
                history.forEachIndexed { index, (day, entry) ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(entry.first, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(entry.second, color = MaterialTheme.colorScheme.onSurface)
                            Text(entry.third, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(dayLabel(day), style = MaterialTheme.typography.bodySmall,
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
            Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp)),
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

    PColumn {
        PHeader("Everything is open", "Day $streak in this build", back)
        PCard {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.LockOpen, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Everything is open in this build",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold)
                    Text(
                        "Every lesson, course, exercise, worksheet and insight is " +
                            "open. There is no paid tier in this build, nothing to " +
                            "buy, and no account. SOS and the blocker are never " +
                            "behind a gate.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        PCard {
            Text("Open in this build", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            listOf(
                "SOS Ride the Urge, with intensity tracking",
                "Streak, Life Tree, milestones and weekly checkup",
                "Daily check-in, mood and trigger patterns",
                "All lessons, courses, exercises and worksheets",
                "Journal, letters and reasons",
                "Blocker, reminders and PIN lock",
                "Export, import and delete your data",
            ).forEach { item ->
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Check, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(item, Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground)
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        PPrimaryButton("Back") { back() }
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
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(label, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(explanation, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enabled, onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = label })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Schedule, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(timeLabel(hour, minute), fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { onTime((hour + 23) % 24, minute) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, one hour earlier" },
            ) { Icon(Icons.Filled.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
            Text("hour", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { onTime((hour + 1) % 24, minute) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, one hour later" },
            ) { Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
            IconButton(
                onClick = { onTime(hour, (minute + 45) % 60) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, 15 minutes earlier" },
            ) { Icon(Icons.Filled.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
            Text("min", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { onTime(hour, (minute + 15) % 60) },
                modifier = Modifier.size(48.dp)
                    .semantics { contentDescription = "$label, 15 minutes later" },
            ) { Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
        }
    }
}

/**
 * ANCHOR for the coordinator: theme picker UI integration goes here.
 * Lane D deliberately does not implement theme persistence. Until the
 * picker lands, this row states the current truth: the theme follows
 * the phone. Replace the body, keep the call site in Profile.
 */
@Composable
private fun ThemePicker(vm: AppViewModel) {
    val current by vm.themeChoice.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        CanopyThemeChoice.entries.forEach { choice ->
            val selected = choice == current
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { vm.setThemeChoice(choice) }
                    .heightIn(min = 56.dp).padding(vertical = 12.dp)
                    .semantics { contentDescription = "${choice.label} theme" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(choice.label, style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(choice.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp))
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
                .clip(RoundedCornerShape(10.dp))
                .clickable { onClick() }
                .heightIn(min = 56.dp).padding(vertical = 12.dp)
                .semantics { contentDescription = title },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (danger) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onBackground)
                if (sub.isNotEmpty()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                if (danger) Icons.Filled.Delete else Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = if (danger) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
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
                dataMsg = "Import failed: could not read that file."
            } else {
                vm.importJson(json) { ok ->
                    dataMsg = if (ok) "Imported"
                    else "Import failed: that file does not look like a Canopy export."
                    Toast.makeText(context, dataMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    PColumn {
        PHeader("Profile",
            "Day $streak, ${lifeTreeStageName(stage)}, ${state.profile.mindPoints} mind points",
            back)

        // Identity, flat. The only tree visual on this screen.
        PCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LifeTree(stage = stage, growth = Logic.treeGrowth(streak, wins),
                    modifier = Modifier.size(72.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.profile.name.ifBlank { "Your canopy" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold)
                    Text(
                        (if (state.profile.pattern.isNotBlank())
                            "${state.profile.pattern}, " else "") +
                            "day $streak, ${lifeTreeStageName(stage)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.profile.reasons.isEmpty()) {
                        Text("No reasons saved yet. Add them below and they resurface during SOS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Open-build note. One quiet line, not a link, nothing to buy.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LockOpen, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Everything is open in this build, no account, works offline",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Appearance: three switchable themes, persisted in prefs.
        PSection("Appearance")
        ThemePicker(vm)

        // Edit profile
        PSection("You")
        PCard {
            OutlinedTextField(
                value = name, onValueChange = { name = it; profileSaved = false },
                singleLine = true, label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Clean start date: ${LocalDate.ofEpochDay(startDay)} " +
                    "(Day ${Logic.streakDays(startDay, today)})",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-7L to "-7d", -1L to "-1d", 1L to "+1d", 7L to "+7d")
                        .forEach { (off, label) ->
                            OutlinedButton(
                                onClick = {
                                    startDay = (startDay + off).coerceAtMost(today)
                                    profileSaved = false
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) { Text(label, fontWeight = FontWeight.SemiBold) }
                        }
                }
                PSecondaryButton("Start date is today") {
                    startDay = today; profileSaved = false
                }
                Text("Changing the start date changes the streak and milestones. " +
                    "Check-ins, SOS history and journal are not touched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = reasons, onValueChange = { reasons = it; profileSaved = false },
                label = { Text("Reasons, one per line") },
                supportingText = {
                    Text(if (reasons.isBlank())
                        "Empty for now. One concrete reason beats a slogan; these resurface during SOS."
                    else "These resurface during SOS.")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
                shape = RoundedCornerShape(10.dp),
            )
            OutlinedTextField(
                value = letter, onValueChange = { letter = it; profileSaved = false },
                label = { Text("Letter to future you") },
                supportingText = {
                    Text(if (letter.isBlank())
                        "Empty for now. Write what you want to read on a hard day; it resurfaces at milestones."
                    else "Saved on this phone only.")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                shape = RoundedCornerShape(10.dp),
            )
            PPrimaryButton("Save profile", icon = Icons.Filled.Check) {
                vm.updateProfile(
                    name.trim(),
                    reasons.lines().map { it.trim() }.filter { it.isNotEmpty() },
                    letter.trim(), startDay,
                )
                profileSaved = true
            }
            if (profileSaved) {
                Text("Saved on this phone only", fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Slipped? A supportive reset restarts the streak at today and " +
                "keeps your points, history and journal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            PSecondaryButton("Supportive reset, restart streak today") { confirmSlip = true }
        }

        // Reminders
        PSection("Reminders")
        PCard {
            Text(
                if (dangerWhen != null)
                    "Danger-time idea: your logs cluster in the ${dangerWhen.first} " +
                        "(${dangerWhen.second} logged urges). A reminder just before " +
                        "that window, around ${timeLabel(reminderHourFor(dangerWhen.first), 0)}, " +
                        "puts your reasons in front of you before the urge, not after it. " +
                        "The weekly checkup on Progress can set this in one tap."
                else
                    "Danger-time idea: once you log a few urges, Canopy can see which " +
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
            PPrimaryButton("Save reminders", icon = Icons.Filled.Notifications) {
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
                Text("Reminders saved", fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
            Text("Reminders are scheduled on this phone. If Android asks for " +
                "notification permission, allowing it is what lets them appear.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // PIN and language
        PSection("App lock and language")
        PCard {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Lock, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.pinHash != null)
                        "PIN lock is on. It keeps casual eyes out of your journal and " +
                            "history. SOS is never locked."
                    else
                        "PIN lock is off. Turning it on keeps casual eyes out of your " +
                            "journal and history. SOS is never locked.",
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.pinHash != null) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(8) },
                    singleLine = true, label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                )
            }
            OutlinedTextField(
                value = newPin,
                onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(8) },
                singleLine = true, label = { Text("New PIN, 4 to 8 digits") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    PPrimaryButton("Set PIN", enabled = newPin.length in 4..8) {
                        if (state.pinHash != null && !vm.verifyPin(currentPin)) {
                            pinError = true
                            pinMsg = "Current PIN does not match. PIN unchanged."
                        } else {
                            vm.setPin(newPin)
                            currentPin = ""; newPin = ""
                            pinError = false; pinMsg = "PIN set."
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    PSecondaryButton("Remove PIN") {
                        if (state.pinHash == null) {
                            pinError = false; pinMsg = "No PIN is set."
                        } else if (!vm.verifyPin(currentPin)) {
                            pinError = true
                            pinMsg = "Enter your current PIN first. PIN unchanged."
                        } else {
                            vm.setPin(null)
                            currentPin = ""; newPin = ""
                            pinError = false; pinMsg = "PIN removed."
                        }
                    }
                }
            }
            pinMsg?.let {
                Text(it, fontWeight = FontWeight.SemiBold,
                    color = if (pinError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MetricRow("Language", "English",
                "Interface language in this build")
        }

        // Your data
        PSection("Your data")
        PCard {
            Text("Local only: no account, no analytics, nothing leaves this phone " +
                "unless you export or share it yourself.",
                fontWeight = FontWeight.SemiBold,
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
                Text(it, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
        }

        // Privacy and crisis
        PSection("Privacy")
        PCard {
            Text("Canopy works fully offline. Your streak, journal, check-ins and " +
                "blocker list live only on this phone. There is no account and " +
                "nothing to leak. Export creates a file you control; delete " +
                "removes everything here.",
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
            Text("Reaching out is a strong move, not a failure",
                fontWeight = FontWeight.SemiBold,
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
                    "back. This cannot be undone.")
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
                    "demo (Day 12) so every screen has something to show.")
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
