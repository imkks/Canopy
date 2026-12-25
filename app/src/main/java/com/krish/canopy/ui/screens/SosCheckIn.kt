package com.krish.canopy.ui.screens

/*
 * Lane C — SOS "Ride the Urge" (6 steps) + Evening Check-in.
 *
 * Aligned to CONTRACT.md (Lane A authoritative) + Lane B Models/Logic as
 * landed. CheckIn(dateEpochDay, mood, emotions, tempted, whenLabel,
 * whyLabel, note); SosSession(id, timestampMillis, trigger,
 * intensityBefore, intensityAfter, outcome, durationSec) — the model has
 * no note/action/rounds fields, so the SOS note, chosen action and round
 * count are used in-flow (celebration summary) but not persisted.
 * Logic.streakDays(start,today)/treeStage(streak,wins)/treeGrowth(streak,wins).
 * LifeTree(stage, modifier, growth) called with named args; no other
 * shared component is relied on.
 *
 * OUTCOME STRING — integrator please note: CONTRACT.md + AppViewModel
 * (+25 pts) use "rode_out", but Lane B Models/Logic/demo-seed/tests use
 * "rode" (Logic.isWin does not recognise "rode_out", so wins/tree/rewired
 * would not count it). This file emits "rode" so wins count everywhere,
 * and counts both spellings when reading. One-line fix in AppViewModel
 * (award check "rode_out" -> "rode", or teach Logic.isWin "rode_out")
 * makes the +25 mind points fire too.
 *
 * Tone: no shame, no red-alert, supportive reset language everywhere.
 * SOS is free forever and fully offline.
 */

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.CheckIn
import com.krish.canopy.data.SosSession
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Canopy palette (explicit, per lane contract)
// ---------------------------------------------------------------------------

private val Forest = Color(0xFF0B2E2A)
private val ForestDeep = Color(0xFF071F1C)
private val Leaf = Color(0xFF1E5B4F)
private val Amber = Color(0xFFE8A33D)
private val Cream = Color(0xFFFAF6EE)
private val Ink = Color(0xFF16302B)
private val InkMuted = Color(0xFF5C7268)
private val CardWhite = Color(0xFFFFFFFF)
private val Hairline = Color(0xFFE7DFCE)
private val CreamMuted = Color(0xFFB9CFC4)

// ---------------------------------------------------------------------------
// Adapters — the ONLY places model constructors / AppState fields are touched.
// ---------------------------------------------------------------------------

private fun buildCheckIn(
    mood: Int,
    emotions: List<String>,
    tempted: Boolean,
    whenLabel: String,
    why: String,
    note: String,
): CheckIn = CheckIn(
    dateEpochDay = Logic.todayEpochDay(),
    mood = mood,
    emotions = emotions,
    tempted = tempted,
    whenLabel = whenLabel,
    whyLabel = why,
    note = note,
)

private fun buildSosSession(
    trigger: String,
    intensityBefore: Int,
    intensityAfter: Int,
    outcome: String,
    durationSec: Int,
): SosSession = SosSession(
    id = UUID.randomUUID().toString(),
    timestampMillis = System.currentTimeMillis(),
    trigger = trigger,
    intensityBefore = intensityBefore,
    intensityAfter = intensityAfter,
    outcome = outcome,
    durationSec = durationSec,
)

private fun AppState.reasonsOrDefault(): List<String> =
    profile.reasons.map { it.trim() }.filter { it.isNotEmpty() }
        .ifEmpty {
            listOf(
                "Be present for the people I love",
                "Reclaim my mornings and focus",
                "Prove to myself I can finish hard things",
            )
        }

private fun AppState.letterText(): String = profile.letter.trim()
private fun AppState.wins(): Int =
    sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }

private fun AppState.streak(): Int =
    Logic.streakDays(profile.startDateEpochDay, Logic.todayEpochDay())

private data class ExistingCheckIn(
    val mood: Int,
    val emotions: List<String>,
    val tempted: Boolean,
    val whenLabel: String,
    val why: String,
    val note: String,
)

private fun AppState.existingTodayCheckIn(): ExistingCheckIn? =
    checkIns.firstOrNull { it.dateEpochDay == Logic.todayEpochDay() }?.let {
        ExistingCheckIn(
            mood = it.mood,
            emotions = it.emotions,
            tempted = it.tempted,
            whenLabel = it.whenLabel,
            why = it.whyLabel,
            note = it.note,
        )
    }

// ---------------------------------------------------------------------------
// Private building blocks
// ---------------------------------------------------------------------------

@Composable
private fun PrimaryBtn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String = text,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Amber,
            contentColor = ForestDeep,
            disabledContainerColor = Amber.copy(alpha = 0.4f),
            disabledContentColor = ForestDeep.copy(alpha = 0.5f),
        ),
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LeafBtn(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = text,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Leaf,
            contentColor = Cream,
        ),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GhostBtn(
    text: String,
    onClick: () -> Unit,
    onDark: Boolean = false,
    description: String = text,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(18.dp),
    ) {
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) Cream else Leaf,
        )
    }
}

@Composable
private fun CreamCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardWhite)
            .border(1.dp, Hairline, RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Cream.copy(alpha = 0.08f))
            .border(1.dp, Cream.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun Eyebrow(text: String, color: Color = Leaf) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        color = color,
    )
}

@Composable
private fun BackRow(label: String, onBack: () -> Unit, onDark: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { onBack() }
            .semantics { contentDescription = "Back. $label" }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "←",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (onDark) Cream else Leaf,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) CreamMuted else InkMuted,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(
    options: List<String>,
    isSelected: (String) -> Boolean,
    onToggle: (String) -> Unit,
    onDark: Boolean = false,
    groupDescription: String,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = groupDescription },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val selected = isSelected(option)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            selected -> Amber
                            onDark -> Cream.copy(alpha = 0.10f)
                            else -> Leaf.copy(alpha = 0.08f)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            selected -> Amber
                            onDark -> Cream.copy(alpha = 0.25f)
                            else -> Hairline
                        },
                        shape = RoundedCornerShape(50),
                    )
                    .clickable(role = Role.Checkbox) { onToggle(option) }
                    .semantics {
                        this.selected = selected
                        contentDescription =
                            option + if (selected) ", selected" else ", not selected"
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (selected) "$option ✓" else option,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        selected -> ForestDeep
                        onDark -> Cream
                        else -> Ink
                    },
                )
            }
        }
    }
}

@Composable
private fun IntensitySlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    onDark: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (onDark) Cream else Ink,
            )
            Text(
                "$value/10",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Amber,
            )
        }
        Text(
            intensityWords(value),
            fontSize = 14.sp,
            color = if (onDark) CreamMuted else InkMuted,
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 10)) },
            valueRange = 0f..10f,
            steps = 9,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics {
                    contentDescription =
                        "$label, $value out of 10, ${intensityWords(value)}"
                },
            colors = SliderDefaults.colors(
                thumbColor = Amber,
                activeTrackColor = Amber,
                inactiveTrackColor = if (onDark) {
                    Cream.copy(alpha = 0.25f)
                } else {
                    Leaf.copy(alpha = 0.20f)
                },
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Barely there",
                fontSize = 12.sp,
                color = if (onDark) CreamMuted else InkMuted,
            )
            Text(
                "Overwhelming",
                fontSize = 12.sp,
                color = if (onDark) CreamMuted else InkMuted,
            )
        }
    }
}

private fun intensityWords(value: Int): String = when (value) {
    0 -> "Gone, for now"
    1, 2 -> "A whisper"
    3, 4 -> "Present, but manageable"
    5, 6 -> "Strong — and still survivable"
    7, 8 -> "Very strong. Stay with me."
    else -> "Overwhelming. One breath at a time."
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

// ---------------------------------------------------------------------------
// SOS — Ride the Urge, 6 steps + celebration
// ---------------------------------------------------------------------------

private val SosTriggers =
    listOf("Boredom", "Stress", "Loneliness", "Tired", "Social media", "Habit", "Other")

private val SosActions = listOf(
    "Walk around the block, phone in pocket",
    "Cold water on face and wrists",
    "20 squats or push-ups, any pace",
    "Make tea or a glass of water, slowly",
    "Step outside and name five things you can see",
    "Message a person, not a feed",
    "Shower and change clothes — change the scene",
    "Put the phone in another room for 10 minutes",
)

private data class BreathPhase(val label: String, val seconds: Int, val scale: Float)

private data class BreathPattern(val title: String, val phases: List<BreathPhase>) {
    val cycleSeconds: Int get() = phases.sumOf { it.seconds }
}

private val BreathPatterns = listOf(
    BreathPattern(
        "Calm 4·4·6",
        listOf(
            BreathPhase("Breathe in", 4, 1.18f),
            BreathPhase("Hold", 4, 1.18f),
            BreathPhase("Breathe out", 6, 0.82f),
        ),
    ),
    BreathPattern(
        "Box 4·4·4·4",
        listOf(
            BreathPhase("Breathe in", 4, 1.18f),
            BreathPhase("Hold", 4, 1.18f),
            BreathPhase("Breathe out", 4, 0.82f),
            BreathPhase("Hold", 4, 0.82f),
        ),
    ),
    BreathPattern(
        "Slow 4·7·8",
        listOf(
            BreathPhase("Breathe in", 4, 1.18f),
            BreathPhase("Hold", 7, 1.18f),
            BreathPhase("Breathe out", 8, 0.82f),
        ),
    ),
)

private val WavePrompts = listOf(
    "Notice where the urge lives in your body. No fixing, just noticing.",
    "It is rising. That is the wave doing its job — yours is only to stay.",
    "Peak is not permanent. Breathe out slowly, longer than you breathe in.",
    "Picture the wave cresting… and beginning to fall.",
    "You have survived every urge so far. This one is no different.",
    "Almost through. Notice one thing you can hear, see, and feel.",
)

@Composable
fun SosScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()

    var step by rememberSaveable { mutableIntStateOf(1) } // 1..6, 7 = celebration
    var intensityBefore by rememberSaveable { mutableIntStateOf(7) }
    var intensityAfter by rememberSaveable { mutableIntStateOf(4) }
    var trigger by rememberSaveable { mutableStateOf("Boredom") }
    var note by rememberSaveable { mutableStateOf("") }
    var patternIndex by rememberSaveable { mutableIntStateOf(0) }
    var chosenAction by rememberSaveable { mutableStateOf("") }
    var rounds by rememberSaveable { mutableIntStateOf(1) }
    var outcome by rememberSaveable { mutableStateOf("") }
    var recorded by rememberSaveable { mutableStateOf(false) }
    val startedAtMillis = remember { System.currentTimeMillis() }

    fun finish(result: String) {
        if (!recorded) {
            recorded = true
            outcome = result
            val durationSec =
                ((System.currentTimeMillis() - startedAtMillis) / 1000L)
                    .toInt().coerceAtLeast(0)
            vm.recordSos(
                buildSosSession(
                    trigger = trigger,
                    intensityBefore = intensityBefore,
                    intensityAfter = intensityAfter,
                    outcome = result,
                    durationSec = durationSec,
                )
            )
            if (result == "slipped") {
                // Supportive reset: streak counter restarts, tree/wins/worth kept.
                vm.slipReset()
            }
        }
        step = 7
    }

    val onDark = step in 1..3 || step == 7
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (onDark) {
                    Brush.verticalGradient(listOf(Leaf, Forest, ForestDeep))
                } else {
                    Brush.verticalGradient(listOf(Cream, Cream))
                }
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (step in 1..6) {
            SosDots(step = step, onDark = onDark)
        }

        when (step) {
            // ---------------------------------------------------------- 1
            1 -> {
                Text(
                    "Name it to tame it.",
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Cream,
                )
                Text(
                    "Urges peak and pass — usually within 20 minutes. " +
                        "We will ride this one together.",
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = CreamMuted,
                )
                GlassCard {
                    IntensitySlider(
                        label = "Intensity",
                        value = intensityBefore,
                        onValueChange = { intensityBefore = it },
                        onDark = true,
                    )
                    Text(
                        "What set it off?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Cream,
                    )
                    ChipRow(
                        options = SosTriggers,
                        isSelected = { it == trigger },
                        onToggle = { trigger = it },
                        onDark = true,
                        groupDescription = "Trigger picker. Choose what set this urge off",
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Anything else going on? (optional)") },
                        placeholder = { Text("Alone, tired, just got home…") },
                        singleLine = false,
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "Anything else going on, optional note"
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Cream,
                            unfocusedTextColor = Cream,
                            focusedBorderColor = Amber,
                            unfocusedBorderColor = Cream.copy(alpha = 0.35f),
                            focusedLabelColor = Amber,
                            unfocusedLabelColor = CreamMuted,
                            focusedPlaceholderColor = CreamMuted.copy(alpha = 0.7f),
                            unfocusedPlaceholderColor = CreamMuted.copy(alpha = 0.7f),
                            cursorColor = Amber,
                        ),
                    )
                }
                PrimaryBtn(
                    text = "Start breathing",
                    onClick = { step = 2 },
                    description = "Start breathing, step 2 of 6",
                )
                Text(
                    "Free forever · Works offline · Nothing leaves your phone",
                    fontSize = 13.sp,
                    color = CreamMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn(text = "Not now", onClick = back, onDark = true)
            }

            // ---------------------------------------------------------- 2
            2 -> BreathingStep(
                patternIndex = patternIndex,
                onPatternChange = { patternIndex = it },
                roundKey = rounds,
                onNext = { step = 3 },
                onSkip = { step = 3 },
            )

            // ---------------------------------------------------------- 3
            3 -> WaveStep(
                onNext = { step = 4 },
                onBackToBreathing = { step = 2 },
            )

            // ---------------------------------------------------------- 4
            4 -> {
                BackRow(label = "Step 4 of 6", onBack = { step = 3 })
                Text(
                    "Remember why you started.",
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                state.reasonsOrDefault().forEach { reason ->
                    CreamCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🌿", fontSize = 22.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                reason,
                                fontSize = 18.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                            )
                        }
                    }
                }
                val letter = state.letterText()
                if (letter.isNotEmpty()) {
                    CreamCard {
                        Eyebrow("Letter to future you")
                        Text(
                            "“$letter”",
                            fontSize = 18.sp,
                            lineHeight = 27.sp,
                            color = Ink,
                        )
                    }
                } else {
                    CreamCard {
                        Eyebrow("A note from Day 1 you")
                        Text(
                            "“Future me — you already survived harder nights than this " +
                                "one. Do not trade tomorrow morning for ten minutes " +
                                "tonight.”",
                            fontSize = 18.sp,
                            lineHeight = 27.sp,
                            color = Ink,
                        )
                        Text(
                            "Add your own letter in Journal — it will resurface here.",
                            fontSize = 13.sp,
                            color = InkMuted,
                        )
                    }
                }
                CreamCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell("Day ${state.streak()}", "streak")
                        StatCell("${state.wins()}", "urges ridden out")
                        StatCell(
                            "Stage ${Logic.treeStage(state.streak(), state.wins()) + 1} of 6",
                            "your tree",
                        )
                    }
                }
                PrimaryBtn(
                    text = "Choose one small action",
                    onClick = { step = 5 },
                    description = "Choose one small action, step 5 of 6",
                )
            }

            // ---------------------------------------------------------- 5
            5 -> {
                BackRow(label = "Step 5 of 6", onBack = { step = 4 })
                Text(
                    "One small action.",
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    "Change the scene, change the state. Pick one — two minutes is enough.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMuted,
                )
                SosActions.forEach { action ->
                    val selected = chosenAction == action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) Amber.copy(alpha = 0.16f) else CardWhite)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Amber else Hairline,
                                shape = RoundedCornerShape(20.dp),
                            )
                            .clickable(role = Role.RadioButton) { chosenAction = action }
                            .semantics {
                                this.selected = selected
                                contentDescription =
                                    action + if (selected) ". Selected" else ""
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            action,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "✓",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Leaf,
                            )
                        }
                    }
                }
                ActionTimerCard(actionChosen = chosenAction.isNotEmpty())
                PrimaryBtn(
                    text = "How is the urge now?",
                    onClick = { step = 6 },
                    description = "How is the urge now, step 6 of 6",
                )
                GhostBtn(
                    text = "Open fitness resets instead",
                    onClick = { nav(Route.Fitness) },
                )
            }

            // ---------------------------------------------------------- 6
            6 -> {
                BackRow(label = "Step 6 of 6", onBack = { step = 5 })
                Text(
                    "How is the urge now?",
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                CreamCard {
                    IntensitySlider(
                        label = "Intensity now",
                        value = intensityAfter,
                        onValueChange = { intensityAfter = it },
                        onDark = false,
                    )
                    Text(
                        "Started at $intensityBefore/10. Whatever the number, you " +
                            "showed up — that counts.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = InkMuted,
                    )
                }
                PrimaryBtn(
                    text = "I rode it out 🌿",
                    onClick = { finish("rode") },
                    description = "I rode it out. Log this win and finish",
                )
                LeafBtn(
                    text = "Still struggling — another breathing round",
                    onClick = {
                        rounds += 1
                        step = 2
                    },
                    description = "Still struggling. Loop back to breathing for another round",
                )
                GhostBtn(
                    text = "Still struggling — log it and finish",
                    onClick = { finish("struggling") },
                )
                TextButton(
                    onClick = { finish("slipped") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .semantics {
                            contentDescription =
                                "I slipped. Log it kindly and restart the streak counter"
                        },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        "I slipped",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMuted,
                    )
                }
                Text(
                    "Slipping resets the streak counter, never your tree, wins, or " +
                        "worth. We log it, learn the pattern, and start again.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // -------------------------------------------------- celebration
            else -> {
                val (headline, body) = when (outcome) {
                    "rode" -> "You rode it out. 🌿" to
                        "Intensity $intensityBefore → $intensityAfter. That is not luck — " +
                        "that is evidence you can do this. Your tree just grew."
                    "slipped" -> "Logged with kindness." to
                        "A slip is information, not a verdict. Your tree, your wins and " +
                        "everything you have learned are still yours. We start again " +
                        "today — Day 1, with more knowledge than last time."
                    else -> "Logged. Still here." to
                        "Still struggling and still showing up — that counts more than " +
                        "you think. Rest, eat, sleep if you can, and use SOS again " +
                        "whenever the next wave comes."
                }
                Spacer(Modifier.height(12.dp))
                LifeTree(
                    stage = Logic.treeStage(state.streak(), state.wins()),
                    growth = Logic.treeGrowth(state.streak(), state.wins())
                        .coerceIn(0f, 1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .semantics {
                            contentDescription =
                                "Your Life Tree, still growing after this urge"
                        },
                )
                Text(
                    headline,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Cream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    body,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = CreamMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell("$intensityBefore → $intensityAfter", "intensity", onDark = true)
                        StatCell(trigger, "trigger", onDark = true)
                        StatCell("$rounds", if (rounds == 1) "round" else "rounds", onDark = true)
                    }
                }
                PrimaryBtn(
                    text = "Back to Today",
                    onClick = back,
                    description = "Finish and go back to Today",
                )
                GhostBtn(
                    text = "Write it down in Journal",
                    onClick = { nav(Route.Journal) },
                    onDark = true,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SosDots(step: Int, onDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "SOS step $step of 6" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..6) {
            val isCurrent = i == step
            val isDone = i < step
            Box(
                modifier = Modifier
                    .height(10.dp)
                    .width(if (isCurrent) 30.dp else 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            isCurrent -> Amber
                            isDone -> Leaf
                            onDark -> Cream.copy(alpha = 0.30f)
                            else -> Leaf.copy(alpha = 0.20f)
                        }
                    ),
            )
            if (i < 6) Spacer(Modifier.width(8.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            "Step $step of 6",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) CreamMuted else InkMuted,
        )
    }
}

@Composable
private fun StatCell(value: String, label: String, onDark: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (onDark) Cream else Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            label,
            fontSize = 12.sp,
            color = if (onDark) CreamMuted else InkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

// --- SOS step 2: breathing pacer -------------------------------------------

@Composable
private fun BreathingStep(
    patternIndex: Int,
    onPatternChange: (Int) -> Unit,
    roundKey: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val pattern = BreathPatterns[patternIndex.coerceIn(0, BreathPatterns.lastIndex)]
    var elapsedMs by rememberSaveable(patternIndex, roundKey) { mutableLongStateOf(0L) }
    var paused by rememberSaveable(patternIndex, roundKey) { mutableStateOf(false) }
    val totalMs = 60_000L
    val finished = elapsedMs >= totalMs
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(patternIndex, roundKey, paused) {
        while (!paused && elapsedMs < totalMs) {
            delay(200L)
            elapsedMs = (elapsedMs + 200L).coerceAtMost(totalMs)
        }
    }

    // Phase maths from elapsed time within the pattern cycle.
    val elapsedSec = (elapsedMs / 1000L).toInt()
    val inCycle = if (pattern.cycleSeconds == 0) 0 else elapsedSec % pattern.cycleSeconds
    var phaseStart = 0
    var phase = pattern.phases.first()
    var phaseIndex = 0
    for ((index, candidate) in pattern.phases.withIndex()) {
        if (inCycle < phaseStart + candidate.seconds) {
            phase = candidate
            phaseIndex = index
            break
        }
        phaseStart += candidate.seconds
        phase = candidate
        phaseIndex = index
    }
    val phaseElapsed = inCycle - phaseStart
    val phaseRemaining = (phase.seconds - phaseElapsed).coerceAtLeast(1)
    val cycleNumber =
        if (pattern.cycleSeconds == 0) 0 else elapsedSec / pattern.cycleSeconds

    // Gentle haptic pulse on every phase change (not while paused/finished).
    LaunchedEffect(phaseIndex, cycleNumber, patternIndex, roundKey) {
        if (!paused && !finished && elapsedMs > 0L) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val circleScale by animateFloatAsState(
        targetValue = if (finished) 1f else phase.scale,
        animationSpec = tween(
            durationMillis = if (paused || finished) 400 else phase.seconds * 1000,
        ),
        label = "breathCircle",
    )
    val secondsLeft = ((totalMs - elapsedMs) / 1000L).toInt()

    Text(
        "Breathe with the circle.",
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Cream,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    ChipRow(
        options = BreathPatterns.map { it.title },
        isSelected = { it == pattern.title },
        onToggle = { title ->
            val index = BreathPatterns.indexOfFirst { it.title == title }
            if (index >= 0) onPatternChange(index)
        },
        onDark = true,
        groupDescription = "Breathing pattern picker",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .semantics {
                contentDescription = if (finished) {
                    "Breathing complete. Notice the difference."
                } else {
                    "Breathing pacer. ${phase.label}, $phaseRemaining seconds. " +
                        "$secondsLeft seconds left of 60."
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Concentric grounding rings.
        Box(
            modifier = Modifier
                .size(300.dp)
                .clip(CircleShape)
                .border(1.dp, Cream.copy(alpha = 0.14f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(248.dp)
                .clip(CircleShape)
                .border(1.dp, Cream.copy(alpha = 0.20f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(190.dp)
                .scale(circleScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Amber.copy(alpha = 0.95f), Leaf, Forest)
                    )
                )
                .border(2.dp, Amber.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (finished) "Complete" else phase.label,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Cream,
                    textAlign = TextAlign.Center,
                )
                if (!finished) {
                    Text(
                        "$phaseRemaining",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Amber,
                    )
                }
            }
        }
    }

    Text(
        when {
            finished -> "Complete — notice the difference. Continue when ready."
            paused -> "Paused at ${formatClock(secondsLeft)} left. Take your time."
            else -> "${formatClock(secondsLeft)} left · shoulders down, jaw loose. You are safe."
        },
        fontSize = 15.sp,
        color = CreamMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    LinearProgressIndicator(
        progress = { (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .semantics {
                contentDescription = "Breathing progress, $secondsLeft seconds left"
            },
        color = Amber,
        trackColor = Cream.copy(alpha = 0.20f),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!finished) {
            Button(
                onClick = { paused = !paused },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .semantics {
                        contentDescription =
                            if (paused) "Resume breathing" else "Pause breathing"
                    },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cream.copy(alpha = 0.14f),
                    contentColor = Cream,
                ),
            ) {
                Text(
                    if (paused) "Resume" else "Pause",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        PrimaryBtn(
            text = if (finished) "Next: ride the wave" else "Skip to the wave",
            onClick = if (finished) onNext else onSkip,
            modifier = Modifier.weight(1.4f),
            description = "Continue to ride the wave, step 3 of 6",
        )
    }
}

// --- SOS step 3: urge-surfing wave ------------------------------------------

@Composable
private fun WaveStep(onNext: () -> Unit, onBackToBreathing: () -> Unit) {
    var elapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var paused by rememberSaveable { mutableStateOf(false) }
    val totalSec = 90
    val finished = elapsedSec >= totalSec

    LaunchedEffect(paused) {
        while (!paused && elapsedSec < totalSec) {
            delay(1000L)
            elapsedSec = (elapsedSec + 1).coerceAtMost(totalSec)
        }
    }

    val progress = elapsedSec.toFloat() / totalSec.toFloat()
    val prompt = WavePrompts[
        (elapsedSec / 15).coerceIn(0, WavePrompts.lastIndex)
    ]
    // Smooth wave motion between the 1-second ticks.
    val wavePhase by animateFloatAsState(
        targetValue = elapsedSec.toFloat(),
        animationSpec = tween(durationMillis = 1000),
        label = "wavePhase",
    )

    Text(
        "Ride the wave.",
        fontSize = 36.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Cream,
    )
    Text(
        "90 seconds. The urge rises, peaks, and falls. You only have to stay " +
            "on the board.",
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = CreamMuted,
    )

    GlassCard {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .semantics {
                    contentDescription =
                        "Urge wave visualisation. ${formatClock(totalSec - elapsedSec)} " +
                            "left. $prompt"
                },
        ) {
            val width = size.width
            val height = size.height
            val midY = height * 0.55f
            // Amplitude envelope: swells to the peak mid-way, then settles.
            val envelope = sin(PI * progress.coerceIn(0f, 1f)).toFloat()
            val amplitude = height * (0.10f + 0.30f * envelope)
            val path = Path()
            val steps = 72
            for (i in 0..steps) {
                val x = width * i / steps
                val t = i.toFloat() / steps
                val y = midY - amplitude *
                    sin((t * 2.2f * PI + wavePhase * 0.9f)).toFloat() *
                    sin(PI * t).toFloat().coerceAtLeast(0.15f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = Amber,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
            )
            // Baseline (calm water) and the "you are here" marker.
            drawLine(
                color = Cream.copy(alpha = 0.35f),
                start = Offset(0f, midY),
                end = Offset(width, midY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val markerX = width * progress.coerceIn(0f, 1f)
            val markerY = midY - amplitude *
                sin((progress * 2.2f * PI + wavePhase * 0.9f)).toFloat() *
                sin(PI * progress).toFloat().coerceAtLeast(0.15f)
            drawCircle(color = Cream, radius = 9.dp.toPx(), center = Offset(markerX, markerY))
            drawCircle(color = Leaf, radius = 5.dp.toPx(), center = Offset(markerX, markerY))
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .semantics {
                    contentDescription =
                        "Wave progress, ${formatClock(totalSec - elapsedSec)} left"
                },
            color = Amber,
            trackColor = Cream.copy(alpha = 0.20f),
        )
        Text(
            if (finished) "Wave ridden 🌊" else formatClock(totalSec - elapsedSec),
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Cream,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            prompt,
            fontSize = 17.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.SemiBold,
            color = Cream,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!finished) {
            Button(
                onClick = { paused = !paused },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .semantics {
                        contentDescription = if (paused) "Resume wave timer" else "Pause wave timer"
                    },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Cream.copy(alpha = 0.14f),
                    contentColor = Cream,
                ),
            ) {
                Text(
                    if (paused) "Resume" else "Pause",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        PrimaryBtn(
            text = if (finished) "Next: remember why" else "Skip — remember why",
            onClick = onNext,
            modifier = Modifier.weight(1.4f),
            description = "Continue to remember why you started, step 4 of 6",
        )
    }
    GhostBtn(text = "Back to breathing", onClick = onBackToBreathing, onDark = true)
}

// --- SOS step 5: optional 2-minute action timer ------------------------------

@Composable
private fun ActionTimerCard(actionChosen: Boolean) {
    var secondsLeft by rememberSaveable { mutableIntStateOf(120) }
    var running by rememberSaveable { mutableStateOf(false) }
    val done = secondsLeft <= 0

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            if (secondsLeft == 0) running = false
        }
    }

    CreamCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "2-minute timer",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(
                    when {
                        done -> "Done. Notice how the urge feels now."
                        actionChosen -> "Optional — do the action, let the timer hold time."
                        else -> "Optional — pick an action above, then start."
                    },
                    fontSize = 13.sp,
                    color = InkMuted,
                )
            }
            Text(
                formatClock(secondsLeft),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Leaf,
                modifier = Modifier.semantics {
                    contentDescription = "Action timer, ${formatClock(secondsLeft)} left"
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LeafBtn(
                text = when {
                    done -> "Restart 2:00"
                    running -> "Pause timer"
                    secondsLeft < 120 -> "Resume timer"
                    else -> "Start 2-minute timer"
                },
                onClick = {
                    if (done) {
                        secondsLeft = 120
                        running = true
                    } else {
                        running = !running
                    }
                },
                modifier = Modifier.weight(1f),
            )
            if (secondsLeft < 120 && !done) {
                Button(
                    onClick = {
                        running = false
                        secondsLeft = 120
                    },
                    modifier = Modifier
                        .weight(0.7f)
                        .heightIn(min = 52.dp)
                        .semantics { contentDescription = "Reset the 2 minute timer" },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Leaf.copy(alpha = 0.10f),
                        contentColor = Leaf,
                    ),
                ) {
                    Text("Reset", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Evening check-in
// ---------------------------------------------------------------------------

private val MoodFaces = listOf(
    "😖" to "Rough",
    "😕" to "Low",
    "😐" to "Okay",
    "🙂" to "Good",
    "😄" to "Great",
)

private val EmotionOptions =
    listOf("Calm", "Proud", "Tired", "Anxious", "Bored", "Grateful", "Lonely", "Focused")

private val WhenOptions = listOf("Morning", "Afternoon", "Evening", "Night")

private val WhyOptions =
    listOf("Boredom", "Stress", "Loneliness", "Tired", "Habit", "Social media")

@Composable
fun CheckInScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    // Capture today's existing check-in once, so edits are never overwritten
    // by recomposition while the user is typing.
    val existing = remember { state.existingTodayCheckIn() }

    var mood by rememberSaveable { mutableIntStateOf(existing?.mood ?: 3) }
    var emotionsCsv by rememberSaveable {
        mutableStateOf(existing?.emotions?.joinToString(",") ?: "")
    }
    val emotions: List<String> = remember(emotionsCsv) {
        if (emotionsCsv.isEmpty()) emptyList() else emotionsCsv.split(",")
    }
    var tempted by rememberSaveable { mutableStateOf(existing?.tempted ?: false) }
    var whenLabel by rememberSaveable { mutableStateOf(existing?.whenLabel ?: "") }
    var why by rememberSaveable { mutableStateOf(existing?.why ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var saved by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackRow(
            label = "Evening check-in · Day ${state.streak()} · saved on this phone only",
            onBack = back,
        )
        Text(
            "How is today landing?",
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
        Text(
            "Two honest minutes. No judgement, no streaks at stake — just patterns " +
                "you can learn from.",
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = InkMuted,
        )

        CreamCard {
            Text(
                "Mood",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Mood picker, 1 to 5" },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MoodFaces.forEachIndexed { index, (face, label) ->
                    val value = index + 1
                    val selected = mood == value
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) Amber.copy(alpha = 0.20f)
                                else Leaf.copy(alpha = 0.05f)
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Amber else Hairline,
                                shape = RoundedCornerShape(18.dp),
                            )
                            .clickable(role = Role.RadioButton) { mood = value }
                            .semantics {
                                this.selected = selected
                                contentDescription =
                                    "Mood $value of 5, $label" +
                                        if (selected) ". Selected" else ""
                            }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(face, fontSize = 28.sp)
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = Ink,
                        )
                    }
                    if (index < MoodFaces.lastIndex) Spacer(Modifier.width(8.dp))
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "Emotions",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
            )
            Text(
                "Pick any that fit — mixed days are normal days.",
                fontSize = 13.sp,
                color = InkMuted,
            )
            ChipRow(
                options = EmotionOptions,
                isSelected = { it in emotions },
                onToggle = { emotion ->
                    val updated = emotions.toMutableList()
                    if (emotion in updated) updated.remove(emotion) else updated.add(emotion)
                    emotionsCsv = updated.joinToString(",")
                },
                groupDescription = "Emotions, choose any that fit today",
            )

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tempted today?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Text(
                        "Noting it is a win. It teaches your plan where to help.",
                        fontSize = 13.sp,
                        color = InkMuted,
                    )
                }
                Switch(
                    checked = tempted,
                    onCheckedChange = { tempted = it },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription =
                                "Tempted today, " + if (tempted) "yes" else "no"
                        },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ForestDeep,
                        checkedTrackColor = Amber,
                        uncheckedThumbColor = CardWhite,
                        uncheckedTrackColor = Leaf.copy(alpha = 0.30f),
                    ),
                )
            }

            if (tempted) {
                Text(
                    "When?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                ChipRow(
                    options = WhenOptions,
                    isSelected = { it == whenLabel },
                    onToggle = { whenLabel = if (whenLabel == it) "" else it },
                    groupDescription = "When were you tempted today",
                )
                Text(
                    "Why?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                ChipRow(
                    options = WhyOptions,
                    isSelected = { it == why },
                    onToggle = { why = if (why == it) "" else it },
                    groupDescription = "Why were you tempted today",
                )
            }

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("What helped today?") },
                placeholder = { Text("Walk after dinner, phone in another room…") },
                singleLine = false,
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "What helped today, note" },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    focusedBorderColor = Leaf,
                    unfocusedBorderColor = Hairline,
                    focusedLabelColor = Leaf,
                    unfocusedLabelColor = InkMuted,
                    focusedPlaceholderColor = InkMuted.copy(alpha = 0.7f),
                    unfocusedPlaceholderColor = InkMuted.copy(alpha = 0.7f),
                    cursorColor = Leaf,
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                ),
            )
        }

        if (saved) {
            CreamCard {
                Text(
                    "Check-in saved 🌿",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Leaf,
                )
                Text(
                    "Mood $mood/5 · ${MoodFaces[(mood - 1).coerceIn(0, 4)].second}" +
                        if (tempted) {
                            " · tempted" +
                                (if (whenLabel.isNotEmpty()) " ($whenLabel" else "") +
                                (if (why.isNotEmpty()) {
                                    (if (whenLabel.isNotEmpty()) ", " else " (") + why
                                } else {
                                    ""
                                }) +
                                (if (whenLabel.isNotEmpty() || why.isNotEmpty()) ")" else "")
                        } else {
                            " · not tempted today"
                        },
                    fontSize = 14.sp,
                    color = InkMuted,
                )
            }
        }

        PrimaryBtn(
            text = if (existing != null) "Save updated check-in" else "Save check-in",
            onClick = {
                vm.saveCheckIn(
                    buildCheckIn(
                        mood = mood,
                        emotions = emotions,
                        tempted = tempted,
                        whenLabel = if (tempted) whenLabel else "",
                        why = if (tempted) why else "",
                        note = note.trim(),
                    )
                )
                saved = true
                back()
            },
            description = "Save today's check-in and go back",
        )
        GhostBtn(
            text = "Urge right now? Open SOS instead",
            onClick = { nav(Route.Sos) },
        )
        Text(
            "Saved on this phone only. Nothing leaves your device.",
            fontSize = 13.sp,
            color = InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
    }
}
