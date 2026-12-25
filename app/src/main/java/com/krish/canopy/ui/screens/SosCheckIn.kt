package com.krish.canopy.ui.screens

/*
 * Lane Onboarding/Today/SOS — Canopy v2.
 *
 * SOS "Ride the Urge": 6 steps + celebration, works standalone (widget /
 * QS tile / notification deep-link land here; entry points are the shell's).
 * Upgrades: ambient placeholder tone toggle, post-SOS reflection saved to
 * journal via upsertJournal, intensity trend from past sessions.
 * Check-in: danger-window when/why/where + urge strength. Notification
 * permission timing is the shell's job (ask after first check-in); this
 * screen only points at Profile reminders after saving.
 *
 * Persistence notes (no schema change available to this lane):
 *  - SosSession has no note/action/reflection fields, so the reflection is
 *    saved as a JournalEntry carrying trigger, intensities, outcome,
 *    chosen action and the in-flow note.
 *  - CheckIn has no urge-strength/where fields, so they are encoded as a
 *    "[Urge 7/10 · In bed]" prefix on note and parsed back on edit.
 *    Coordinator: real fields would replace both encodings.
 *  - Outcome strings: "rode_out" | "struggling" | "slipped" (Logic.isWin
 *    and AppViewModel both recognise "rode_out"; wins also count "rode").
 *  - Ambient sound is a generated placeholder tone, labelled as such.
 *    The audio lane's player should replace AmbientTonePlayer.
 */

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentNeutral
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.SosSession
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.CanopyCard
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.components.SecondaryButton
import com.krish.canopy.ui.theme.Amber
import com.krish.canopy.ui.theme.BorderWarm
import com.krish.canopy.ui.theme.Cream
import com.krish.canopy.ui.theme.CreamDeep
import com.krish.canopy.ui.theme.Forest
import com.krish.canopy.ui.theme.Ink
import com.krish.canopy.ui.theme.Muted
import com.krish.canopy.ui.theme.OnDark
import com.krish.canopy.ui.theme.OnDarkMuted
import com.krish.canopy.ui.theme.SurfaceWarm
import com.krish.canopy.ui.theme.Teal700
import com.krish.canopy.ui.theme.Teal850
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Adapters — the only places model constructors are touched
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
    profile.reasons
        .filterNot { it.startsWith("Plan:") }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty {
            listOf(
                "Be present for the people I love",
                "Reclaim my mornings and focus",
                "Prove to myself I can finish hard things",
            )
        }

private fun AppState.sosWins(): Int =
    sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }

private fun AppState.streak(): Int =
    Logic.streakDays(profile.startDateEpochDay, Logic.todayEpochDay())

// ---------------------------------------------------------------------------
// Ambient placeholder tone (dummy content, labelled in UI)
// ---------------------------------------------------------------------------

/**
 * Looping soft generated tone (196 Hz + 294 Hz, low volume) standing in
 * for real ambient audio. Placeholder only — the audio lane replaces this.
 */
private class AmbientTonePlayer {
    private var track: AudioTrack? = null

    fun start() {
        if (track != null) {
            runCatching { track?.play() }
            return
        }
        runCatching {
            val sampleRate = 44_100
            val seconds = 2
            val frames = sampleRate * seconds
            val buffer = ShortArray(frames)
            for (i in 0 until frames) {
                val t = i.toDouble() / sampleRate
                // Whole cycles in 2s (392 + 588) so the loop is seamless.
                val sample = 0.10 * sin(2.0 * PI * 196.0 * t) +
                    0.05 * sin(2.0 * PI * 294.0 * t)
                buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            audioTrack.write(buffer, 0, buffer.size)
            audioTrack.setLoopPoints(0, frames, -1)
            audioTrack.play()
            track = audioTrack
        }
    }

    fun pause() {
        runCatching { track?.pause() }
    }

    fun release() {
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
    }
}

@Composable
private fun AmbientToggle(on: Boolean, onToggle: (Boolean) -> Unit, onDark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (on) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            contentDescription = null,
            tint = if (onDark) Amber else Teal700,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Ambient sound",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (onDark) OnDark else Ink,
            )
            Text(
                "Placeholder soft tone in this build — real ambient tracks come with the audio pack.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (onDark) OnDarkMuted else Muted,
            )
        }
        Switch(
            checked = on,
            onCheckedChange = onToggle,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics {
                    contentDescription =
                        "Ambient placeholder tone, " + if (on) "on" else "off"
                },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Forest,
                checkedTrackColor = Amber,
                uncheckedThumbColor = SurfaceWarm,
                uncheckedTrackColor = if (onDark) Teal850 else CreamDeep,
            ),
        )
    }
}

// ---------------------------------------------------------------------------
// Private building blocks
// ---------------------------------------------------------------------------

@Composable
private fun Eyebrow(text: String, color: Color = Teal700) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        color = color,
    )
}

@Composable
private fun SosGhostBtn(text: String, onDark: Boolean = false, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { contentDescription = text },
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) OnDark else Teal700,
        )
    }
}

@Composable
private fun DarkCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Teal850)
            .border(1.dp, OnDarkMuted.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun BackRow(label: String, onBack: () -> Unit) {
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
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = Teal700,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Muted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(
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
                            onDark -> Forest
                            else -> Cream
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            selected -> Amber
                            onDark -> OnDarkMuted.copy(alpha = 0.4f)
                            else -> BorderWarm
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = Forest,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        option,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            selected -> Forest
                            onDark -> OnDark
                            else -> Ink
                        },
                    )
                }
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
                color = if (onDark) OnDark else Ink,
            )
            Text("$value/10", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Amber)
        }
        Text(
            intensityWords(value),
            fontSize = 14.sp,
            color = if (onDark) OnDarkMuted else Muted,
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
                inactiveTrackColor = if (onDark) Teal850 else CreamDeep,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Barely there", fontSize = 12.sp, color = if (onDark) OnDarkMuted else Muted)
            Text("Overwhelming", fontSize = 12.sp, color = if (onDark) OnDarkMuted else Muted)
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

@Composable
private fun SosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    onDark: Boolean,
    minLines: Int = 2,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = false,
        minLines = minLines,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = if (onDark) OnDark else Ink,
            unfocusedTextColor = if (onDark) OnDark else Ink,
            focusedBorderColor = if (onDark) Amber else Teal700,
            unfocusedBorderColor = if (onDark) OnDarkMuted.copy(alpha = 0.5f) else BorderWarm,
            focusedLabelColor = if (onDark) Amber else Teal700,
            unfocusedLabelColor = if (onDark) OnDarkMuted else Muted,
            focusedPlaceholderColor = if (onDark) OnDarkMuted else Muted,
            unfocusedPlaceholderColor = if (onDark) OnDarkMuted else Muted,
            cursorColor = if (onDark) Amber else Teal700,
            focusedContainerColor = if (onDark) Forest else SurfaceWarm,
            unfocusedContainerColor = if (onDark) Forest else SurfaceWarm,
        ),
    )
}

// ---------------------------------------------------------------------------
// SOS — Ride the Urge, 6 steps + celebration with reflection and trend
// ---------------------------------------------------------------------------

private val SosTriggers = listOf(
    "Boredom", "Stress", "Loneliness", "Tired", "Social media", "Habit", "Other",
)

private val SosActions = listOf(
    "Walk around the block, phone in pocket",
    "Cold water on face and wrists",
    "20 squats or push-ups, any pace",
    "Make tea or drink water, slowly",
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
        "Calm 4-4-6",
        listOf(
            BreathPhase("Breathe in", 4, 1.18f),
            BreathPhase("Hold", 4, 1.18f),
            BreathPhase("Breathe out", 6, 0.82f),
        ),
    ),
    BreathPattern(
        "Box 4-4-4-4",
        listOf(
            BreathPhase("Breathe in", 4, 1.18f),
            BreathPhase("Hold", 4, 1.18f),
            BreathPhase("Breathe out", 4, 0.82f),
            BreathPhase("Hold", 4, 0.82f),
        ),
    ),
    BreathPattern(
        "Slow 4-7-8",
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
    "Picture the wave cresting, and beginning to fall.",
    "You have survived every urge so far. This one is no different.",
    "Almost through. Notice one thing you can hear, see and feel.",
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
    var reflection by rememberSaveable { mutableStateOf("") }
    var reflectionSaved by rememberSaveable { mutableStateOf(false) }
    var ambientOn by rememberSaveable { mutableStateOf(false) }
    val startedAtMillis = remember { System.currentTimeMillis() }

    val ambientPlayer = remember { AmbientTonePlayer() }
    LaunchedEffect(ambientOn) {
        if (ambientOn) ambientPlayer.start() else ambientPlayer.pause()
    }
    DisposableEffect(Unit) {
        onDispose { ambientPlayer.release() }
    }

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
                // Supportive reset: counter restarts, tree/wins/history kept.
                // (Freeze choice lives on Today; SOS keeps the exit simple.)
                vm.slipReset()
            }
        }
        step = 7
    }

    val onDark = step in 1..3 || step == 7
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (onDark) Forest else Cream)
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
                Eyebrow("SOS · ride the urge", Amber)
                Text(
                    "Name it to tame it.",
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnDark,
                )
                Text(
                    "Urges peak and pass — usually within 20 minutes. " +
                        "We will ride this one together, step by step.",
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = OnDarkMuted,
                )
                DarkCard {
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
                        color = OnDark,
                    )
                    ChipGroup(
                        options = SosTriggers,
                        isSelected = { it == trigger },
                        onToggle = { trigger = it },
                        onDark = true,
                        groupDescription = "Trigger picker. Choose what set this urge off",
                    )
                    SosTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = "Anything else going on? (optional)",
                        placeholder = "Alone, tired, just got home…",
                        onDark = true,
                    )
                    AmbientToggle(
                        on = ambientOn,
                        onToggle = { ambientOn = it },
                        onDark = true,
                    )
                }
                PrimaryButton(
                    text = "Start breathing",
                    onClick = { step = 2 },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Bolt,
                )
                Text(
                    "Works offline · Nothing leaves your phone",
                    fontSize = 13.sp,
                    color = OnDarkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                SosGhostBtn("Not now", onDark = true, onClick = back)
            }

            // ---------------------------------------------------------- 2
            2 -> BreathingStep(
                patternIndex = patternIndex,
                onPatternChange = { patternIndex = it },
                roundKey = rounds,
                ambientOn = ambientOn,
                onAmbientToggle = { ambientOn = it },
                onNext = { step = 3 },
            )

            // ---------------------------------------------------------- 3
            3 -> WaveStep(
                onNext = { step = 4 },
                onBackToBreathing = { step = 2 },
            )

            // ---------------------------------------------------------- 4
            4 -> {
                BackRow("Step 4 of 6") { step = 3 }
                Text(
                    "Remember why you started.",
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                state.reasonsOrDefault().forEach { reason ->
                    CanopyCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Teal700,
                                modifier = Modifier.size(22.dp),
                            )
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
                val letter = state.profile.letter.trim()
                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    Eyebrow(if (letter.isNotEmpty()) "Victory letter" else "A note from Day 1 you")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (letter.isNotEmpty()) "“$letter”"
                        else "“Future me — you already survived harder nights than " +
                            "this one. Do not trade tomorrow morning for ten " +
                            "minutes tonight.”",
                        fontSize = 18.sp,
                        lineHeight = 27.sp,
                        color = Ink,
                    )
                    if (letter.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Placeholder letter. Write your own in Journal and it " +
                                "will resurface here instead.",
                            fontSize = 13.sp,
                            color = Muted,
                        )
                    }
                }
                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell("Day ${state.streak()}", "streak")
                        StatCell("${state.sosWins()}", "urges ridden out")
                        StatCell(
                            "Stage ${Logic.treeStage(state.streak(), state.sosWins()) + 1} of 6",
                            "your tree",
                        )
                    }
                }
                PrimaryButton(
                    text = "Choose one small action",
                    onClick = { step = 5 },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // ---------------------------------------------------------- 5
            5 -> {
                BackRow("Step 5 of 6") { step = 4 }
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
                    color = Muted,
                )
                SosActions.forEach { action ->
                    val selected = chosenAction == action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) CreamDeep else SurfaceWarm)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Amber else BorderWarm,
                                shape = RoundedCornerShape(16.dp),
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
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Teal700,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
                ActionTimerCard(actionChosen = chosenAction.isNotEmpty())
                PrimaryButton(
                    text = "How is the urge now?",
                    onClick = { step = 6 },
                    modifier = Modifier.fillMaxWidth(),
                )
                SosGhostBtn("Open fitness resets instead") { nav(Route.Fitness) }
            }

            // ---------------------------------------------------------- 6
            6 -> {
                BackRow("Step 6 of 6") { step = 5 }
                Text(
                    "How is the urge now?",
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    IntensitySlider(
                        label = "Intensity now",
                        value = intensityAfter,
                        onValueChange = { intensityAfter = it },
                        onDark = false,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Started at $intensityBefore/10. Whatever the number, you " +
                            "showed up — that counts.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted,
                    )
                }
                PrimaryButton(
                    text = "I rode it out",
                    onClick = { finish("rode_out") },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Check,
                )
                SecondaryButton(
                    text = "Still struggling — another breathing round",
                    onClick = {
                        rounds += 1
                        step = 2
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SosGhostBtn("Still struggling — log it and finish") { finish("struggling") }
                TextButton(
                    onClick = { finish("slipped") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .semantics {
                            contentDescription =
                                "I slipped. Log it kindly and restart the streak counter"
                        },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        "I slipped",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Muted,
                    )
                }
                Text(
                    "Slipping resets the streak counter, never your tree, wins or " +
                        "history. We log it, learn the pattern, and start again.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // -------------------------------------------------- celebration
            else -> {
                val (headline, body) = when (outcome) {
                    "rode_out", "rode" -> "You rode it out." to
                        "Intensity $intensityBefore to $intensityAfter. That is not " +
                        "luck — that is evidence you can do this. Your tree just grew."
                    "slipped" -> "Logged with kindness." to
                        "A slip is information, not a verdict. Your tree, wins and " +
                        "history are still yours. We start again today — Day 1, " +
                        "with more knowledge than last time."
                    else -> "Logged. Still here." to
                        "Still struggling and still showing up — that counts more " +
                        "than you think. Rest, eat, sleep if you can, and use SOS " +
                        "again whenever the next wave comes."
                }
                LifeTree(
                    stage = Logic.treeStage(state.streak(), state.sosWins()),
                    growth = Logic.treeGrowth(state.streak(), state.sosWins()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .semantics {
                            contentDescription = "Your Life Tree, still growing after this urge"
                        },
                )
                Text(
                    headline,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    body,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = OnDarkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                DarkCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatCell("$intensityBefore to $intensityAfter", "intensity", onDark = true)
                        StatCell(trigger, "trigger", onDark = true)
                        StatCell(
                            "$rounds",
                            if (rounds == 1) "round" else "rounds",
                            onDark = true,
                        )
                    }
                }

                // Post-SOS reflection -> journal.
                DarkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = Amber,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "One line for next time",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnDark,
                        )
                    }
                    Text(
                        "What helped, or what will you do first next time? Saved " +
                            "to your journal with this session's details.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = OnDarkMuted,
                    )
                    SosTextField(
                        value = reflection,
                        onValueChange = { reflection = it },
                        label = "Reflection (optional)",
                        placeholder = "Cold water worked. Next time: phone out of the room first.",
                        onDark = true,
                        minLines = 3,
                    )
                    if (reflectionSaved) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Amber,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Saved to Journal.",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnDark,
                            )
                        }
                    } else {
                        PrimaryButton(
                            text = "Save reflection to journal",
                            onClick = {
                                vm.upsertJournal(
                                    JournalEntry(
                                        id = UUID.randomUUID().toString(),
                                        timestampMillis = System.currentTimeMillis(),
                                        title = "SOS reflection — $trigger",
                                        body = buildString {
                                            append("Outcome: $outcome. ")
                                            append("Intensity $intensityBefore to $intensityAfter. ")
                                            append("Rounds: $rounds. ")
                                            if (chosenAction.isNotBlank()) {
                                                append("Action: $chosenAction. ")
                                            }
                                            if (note.isNotBlank()) {
                                                append("Going on: ${note.trim()}. ")
                                            }
                                            if (reflection.isNotBlank()) {
                                                append("\n\n${reflection.trim()}")
                                            }
                                        },
                                        kind = "journal",
                                    )
                                )
                                reflectionSaved = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Filled.EditNote,
                        )
                    }
                }

                IntensityTrendCard(sessions = state.sosSessions)

                PrimaryButton(
                    text = "Back to Today",
                    onClick = back,
                    modifier = Modifier.fillMaxWidth(),
                )
                SosGhostBtn("Open journal", onDark = true) { nav(Route.Journal) }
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
                            isDone -> Teal700
                            onDark -> Teal850
                            else -> CreamDeep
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
            color = if (onDark) OnDarkMuted else Muted,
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
            color = if (onDark) OnDark else Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            label,
            fontSize = 12.sp,
            color = if (onDark) OnDarkMuted else Muted,
            textAlign = TextAlign.Center,
        )
    }
}

/** Before/after intensity bars for the last 8 SOS sessions. */
@Composable
private fun IntensityTrendCard(sessions: List<SosSession>) {
    val recent = remember(sessions) {
        sessions.sortedBy { it.timestampMillis }.takeLast(8)
    }
    DarkCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.TrendingDown,
                contentDescription = null,
                tint = Amber,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "Your intensity trend",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = OnDark,
            )
        }
        if (recent.size < 2) {
            Text(
                "This was session ${recent.size} of your trend. After a few SOS " +
                    "sessions, this chart shows whether urges are starting " +
                    "lower and ending lower.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = OnDarkMuted,
            )
        } else {
            val (avgBefore, avgAfter) = Logic.avgIntensityDrop(sessions)
            val winRate = Logic.sosWinRate(sessions)
            val topTrigger = Logic.topTrigger(sessions)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .semantics {
                        contentDescription =
                            "Intensity trend for the last ${recent.size} SOS sessions. " +
                                "Average start ${"%.1f".format(avgBefore)} of 10, " +
                                "average end ${"%.1f".format(avgAfter)} of 10. " +
                                "Win rate $winRate percent"
                    },
            ) {
                val groupWidth = size.width / recent.size
                val barWidth = groupWidth * 0.28f
                recent.forEachIndexed { index, session ->
                    val x = index * groupWidth + groupWidth * 0.18f
                    val beforeH = size.height * (session.intensityBefore.coerceIn(0, 10) / 10f)
                    val afterH = size.height * (session.intensityAfter.coerceIn(0, 10) / 10f)
                    drawRoundRect(
                        color = Amber,
                        topLeft = Offset(x, size.height - beforeH),
                        size = Size(barWidth, beforeH.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    drawRoundRect(
                        color = OnDark,
                        topLeft = Offset(x + barWidth + 4f, size.height - afterH),
                        size = Size(barWidth, afterH.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Amber: start", fontSize = 12.sp, color = OnDarkMuted)
                Text("Cream: end", fontSize = 12.sp, color = OnDarkMuted)
                Text("Oldest to newest", fontSize = 12.sp, color = OnDarkMuted)
            }
            Text(
                "Average urge: ${"%.1f".format(avgBefore)} to ${"%.1f".format(avgAfter)} " +
                    "across ${sessions.size} sessions · $winRate% ridden out" +
                    (topTrigger?.let { " · top trigger: $it" } ?: "") + ".",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = OnDarkMuted,
            )
        }
    }
}

// --- SOS step 2: breathing pacer -------------------------------------------

@Composable
private fun BreathingStep(
    patternIndex: Int,
    onPatternChange: (Int) -> Unit,
    roundKey: Int,
    ambientOn: Boolean,
    onAmbientToggle: (Boolean) -> Unit,
    onNext: () -> Unit,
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
        color = OnDark,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    ChipGroup(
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
        Box(
            modifier = Modifier
                .size(300.dp)
                .clip(CircleShape)
                .border(1.dp, OnDarkMuted.copy(alpha = 0.35f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(248.dp)
                .clip(CircleShape)
                .border(1.dp, OnDarkMuted.copy(alpha = 0.5f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(190.dp)
                .scale(circleScale)
                .clip(CircleShape)
                .background(Teal850)
                .border(2.dp, Amber, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (finished) "Complete" else phase.label,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnDark,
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
            else -> "${formatClock(secondsLeft)} left · shoulders down, jaw loose."
        },
        fontSize = 15.sp,
        color = OnDarkMuted,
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
        trackColor = Teal850,
    )
    AmbientToggle(on = ambientOn, onToggle = onAmbientToggle, onDark = true)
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
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal850,
                    contentColor = OnDark,
                ),
            ) {
                Icon(
                    if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (paused) "Resume" else "Pause",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        PrimaryButton(
            text = if (finished) "Next: ride the wave" else "Skip to the wave",
            onClick = onNext,
            modifier = Modifier.weight(1.4f),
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
    val prompt = WavePrompts[(elapsedSec / 15).coerceIn(0, WavePrompts.lastIndex)]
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
        color = OnDark,
    )
    Text(
        "90 seconds. The urge rises, peaks and falls. You only have to stay on the board.",
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = OnDarkMuted,
    )

    DarkCard {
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
            drawLine(
                color = OnDarkMuted,
                start = Offset(0f, midY),
                end = Offset(width, midY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val markerX = width * progress.coerceIn(0f, 1f)
            val markerY = midY - amplitude *
                sin((progress * 2.2f * PI + wavePhase * 0.9f)).toFloat() *
                sin(PI * progress).toFloat().coerceAtLeast(0.15f)
            drawCircle(color = OnDark, radius = 9.dp.toPx(), center = Offset(markerX, markerY))
            drawCircle(color = Teal700, radius = 5.dp.toPx(), center = Offset(markerX, markerY))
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
            trackColor = Forest,
        )
        Text(
            if (finished) "Wave ridden" else formatClock(totalSec - elapsedSec),
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = OnDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            prompt,
            fontSize = 17.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.SemiBold,
            color = OnDark,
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
                        contentDescription =
                            if (paused) "Resume wave timer" else "Pause wave timer"
                    },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal850,
                    contentColor = OnDark,
                ),
            ) {
                Icon(
                    if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (paused) "Resume" else "Pause",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        PrimaryButton(
            text = if (finished) "Next: remember why" else "Skip — remember why",
            onClick = onNext,
            modifier = Modifier.weight(1.4f),
        )
    }
    SosGhostBtn("Back to breathing", onDark = true, onClick = onBackToBreathing)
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

    CanopyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
                    lineHeight = 18.sp,
                    color = Muted,
                )
            }
            Text(
                formatClock(secondsLeft),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Teal700,
                modifier = Modifier.semantics {
                    contentDescription = "Action timer, ${formatClock(secondsLeft)} left"
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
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
                TextButton(
                    onClick = {
                        running = false
                        secondsLeft = 120
                    },
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .semantics { contentDescription = "Reset the 2 minute timer" },
                ) {
                    Text("Reset", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal700)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Evening check-in: mood, emotions, tempted when/why/where + urge strength
// ---------------------------------------------------------------------------

private val MoodOptions: List<Pair<ImageVector, String>> = listOf(
    Icons.Filled.SentimentVeryDissatisfied to "Rough",
    Icons.Filled.SentimentDissatisfied to "Low",
    Icons.Filled.SentimentNeutral to "Okay",
    Icons.Filled.SentimentSatisfied to "Good",
    Icons.Filled.SentimentVerySatisfied to "Great",
)

private val EmotionOptions = listOf(
    "Calm", "Proud", "Tired", "Anxious", "Bored", "Grateful", "Lonely", "Focused",
)

/** Same labels as the onboarding danger windows, so plans line up. */
private val WhenOptions = listOf("Morning", "Afternoon", "Evening", "Late night")
private val WhyOptions = listOf(
    "Boredom", "Stress", "Loneliness", "Tired", "Habit", "Social media", "Celebration", "Other",
)
private val WhereOptions = listOf(
    "Alone at home", "In bed", "At work or study", "Outside", "Scrolling feeds",
)

private val UrgePrefix = Regex("""^\[Urge (\d+)/10(?: · ([^\]]+))?]\s*""")

private data class ParsedNote(val urge: Int?, val where: String, val text: String)

private fun parseNote(note: String): ParsedNote {
    val match = UrgePrefix.find(note) ?: return ParsedNote(null, "", note)
    return ParsedNote(
        urge = match.groupValues[1].toIntOrNull(),
        where = match.groupValues[2].trim(),
        text = note.removePrefix(match.value),
    )
}

@Composable
fun CheckInScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    // Capture today's existing check-in once, so edits are never overwritten
    // by recomposition while the user is typing.
    val existing = remember { state.checkIns.firstOrNull { it.dateEpochDay == today } }
    val yesterday = remember {
        state.checkIns.firstOrNull { it.dateEpochDay == today - 1 }
    }
    val parsedExisting = remember { parseNote(existing?.note ?: "") }
    val plan = remember(state.profile.reasons) { parsePlanProfile(state.profile.reasons) }
    val danger = dangerWindowFor(plan.dangerLabel)

    var mood by rememberSaveable { mutableIntStateOf(existing?.mood ?: 3) }
    var emotionsCsv by rememberSaveable {
        mutableStateOf(existing?.emotions?.joinToString(",") ?: "")
    }
    val emotions: List<String> = remember(emotionsCsv) {
        if (emotionsCsv.isEmpty()) emptyList() else emotionsCsv.split(",")
    }
    var tempted by rememberSaveable { mutableStateOf(existing?.tempted ?: false) }
    var whenLabel by rememberSaveable {
        // Older builds stored "Night"; map it onto the danger-window label.
        mutableStateOf(
            when (existing?.whenLabel) {
                "Night" -> "Late night"
                else -> existing?.whenLabel ?: ""
            }
        )
    }
    var why by rememberSaveable { mutableStateOf(existing?.whyLabel ?: "") }
    var where by rememberSaveable { mutableStateOf(parsedExisting.where) }
    var urgeStrength by rememberSaveable { mutableIntStateOf(parsedExisting.urge ?: 5) }
    var note by rememberSaveable { mutableStateOf(parsedExisting.text) }
    var saved by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackRow("Evening check-in · Day ${state.streak()} · saved on this phone only", back)
        Text(
            "How is today landing?",
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
        )
        Text(
            "Two honest minutes. Mood and emotions always; if tempted, the " +
                "when, why and where are what teach tomorrow's plan where to help.",
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = Muted,
        )
        if (yesterday != null || danger != null) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (yesterday != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = Teal700,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Yesterday: mood ${yesterday.mood}/5" +
                                    if (yesterday.tempted) {
                                        ", tempted ${yesterday.whenLabel.ifBlank { "during the day" }}" +
                                            (if (yesterday.whyLabel.isNotBlank()) {
                                                " (${yesterday.whyLabel.lowercase()})"
                                            } else {
                                                ""
                                            })
                                    } else {
                                        ", not tempted"
                                    } + ". Same setup today?",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = Ink,
                            )
                        }
                    }
                    if (danger != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = Teal700,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Your danger window is ${danger.label.lowercase()} " +
                                    "(${danger.range})" +
                                    (plan.feeling?.let { ", usually ${it.lowercase()}" } ?: "") +
                                    ". Did today match that?",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = Ink,
                            )
                        }
                    }
                }
            }
        }

        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Text("Mood", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Mood picker, 1 to 5" },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MoodOptions.forEachIndexed { index, (icon, label) ->
                    val value = index + 1
                    val selected = mood == value
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CreamDeep else Cream)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Amber else BorderWarm,
                                shape = RoundedCornerShape(14.dp),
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
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (selected) Teal700 else Muted,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = Ink,
                        )
                    }
                    if (index < MoodOptions.lastIndex) Spacer(Modifier.width(8.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Emotions", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "Pick any that fit — mixed days are normal days.",
                fontSize = 13.sp,
                color = Muted,
            )
            Spacer(Modifier.height(10.dp))
            ChipGroup(
                options = EmotionOptions,
                isSelected = { it in emotions },
                onToggle = { emotion ->
                    val updated = emotions.toMutableList()
                    if (emotion in updated) updated.remove(emotion) else updated.add(emotion)
                    emotionsCsv = updated.joinToString(",")
                },
                groupDescription = "Emotions, choose any that fit today",
            )

            Spacer(Modifier.height(16.dp))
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
                        "Noting it is a win. It is the data your plan adapts from.",
                        fontSize = 13.sp,
                        color = Muted,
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
                        checkedThumbColor = Forest,
                        checkedTrackColor = Amber,
                        uncheckedThumbColor = SurfaceWarm,
                        uncheckedTrackColor = CreamDeep,
                    ),
                )
            }

            if (tempted) {
                Spacer(Modifier.height(14.dp))
                Text(
                    "When — which window?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Spacer(Modifier.height(8.dp))
                ChipGroup(
                    options = WhenOptions,
                    isSelected = { it == whenLabel },
                    onToggle = { whenLabel = if (whenLabel == it) "" else it },
                    groupDescription = "When were you tempted today",
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Why — what was underneath?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Spacer(Modifier.height(8.dp))
                ChipGroup(
                    options = WhyOptions,
                    isSelected = { it == why },
                    onToggle = { why = if (why == it) "" else it },
                    groupDescription = "Why were you tempted today",
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Where — what was the setup?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Spacer(Modifier.height(8.dp))
                ChipGroup(
                    options = WhereOptions,
                    isSelected = { it == where },
                    onToggle = { where = if (where == it) "" else it },
                    groupDescription = "Where were you when tempted today",
                )
                Spacer(Modifier.height(14.dp))
                IntensitySlider(
                    label = "Strongest urge today",
                    value = urgeStrength,
                    onValueChange = { urgeStrength = it },
                    onDark = false,
                )
                if (whenLabel.isEmpty() || why.isEmpty()) {
                    Text(
                        "When and why are the two answers tomorrow's plan needs " +
                            "most — add them if you can.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = Muted,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SosTextField(
                value = note,
                onValueChange = { note = it },
                label = "What helped today?",
                placeholder = "Walk after dinner, phone in another room…",
                onDark = false,
                minLines = 3,
            )
        }

        if (saved) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Teal700,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Check-in saved",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Mood $mood/5 · ${MoodOptions[(mood - 1).coerceIn(0, 4)].second}" +
                        if (tempted) {
                            " · tempted" +
                                (if (whenLabel.isNotEmpty()) " $whenLabel" else "") +
                                (if (why.isNotEmpty()) ", ${why.lowercase()}" else "") +
                                (if (where.isNotEmpty()) ", ${where.lowercase()}" else "") +
                                " · strongest urge $urgeStrength/10"
                        } else {
                            " · not tempted today"
                        } +
                        ". Tomorrow's plan will use this.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Muted,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = Teal700,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Want a nudge before " +
                            (danger?.let { "your ${it.range} danger window" }
                                ?: "your danger window") +
                            "? Reminder times live in Profile.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = "Open Profile reminders",
                    onClick = { nav(Route.Profile) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PrimaryButton(
                text = "Done",
                onClick = back,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Check,
            )
        } else {
            PrimaryButton(
                text = if (existing != null) "Save updated check-in" else "Save check-in",
                onClick = {
                    val encodedNote = if (tempted) {
                        "[Urge $urgeStrength/10" +
                            (if (where.isNotEmpty()) " · $where" else "") +
                            "] " + note.trim()
                    } else {
                        note.trim()
                    }
                    vm.saveCheckIn(
                        buildCheckIn(
                            mood = mood,
                            emotions = emotions,
                            tempted = tempted,
                            whenLabel = if (tempted) whenLabel else "",
                            why = if (tempted) why else "",
                            note = encodedNote.trim(),
                        )
                    )
                    saved = true
                },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.EditNote,
            )
        }
        SosGhostBtn("Urge right now? Open SOS instead") { nav(Route.Sos) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Saved on this phone only. Nothing leaves your device.",
                fontSize = 13.sp,
                color = Muted,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
