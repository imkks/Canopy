package com.krish.canopy.ui.screens

/*
 * Lane B — Canopy v4 unslop, second cycle: SOS + Check-in hero flows.
 * Audit: kotlin-app/UNSLOP-V4-lane-b.md
 * Method: unslop skill by Damir Sokolovsky (@heydamir), CC BY 4.0.
 *
 * SOS is a single-breath gesture flow: one decision per stage, minimal
 * words, primary action pinned in the thumb zone, content directly on the
 * ground with hairlines — no cards in this file. The signature is the
 * breath ring: one ring that expands/contracts with the phase, tap to
 * pause, haptics marking inhale/hold/exhale. The same ring recurs as the
 * intensity-scale thumb and the radio mark, so the whole flow is one motif.
 *
 * Check-in is a 10-second ritual: mood word-scale, emotion chips, tempted
 * as two tap words; when/why/where + urge scale only if tempted; saved
 * state ends on a concrete tomorrow hook built from the answers.
 *
 * All colour comes from MaterialTheme.colorScheme roles and all type from
 * MaterialTheme.typography, so the theme retune and dark mode reach these
 * screens. SOS night stages sit on inverseSurface; day stages and
 * check-in on background.
 *
 * Persistence notes (unchanged from v2, no schema change in this lane):
 *  - Reflection is saved as a JournalEntry (SosSession has no note fields).
 *  - Check-in urge/where are encoded as a "[Urge 7/10 · In bed]" note
 *    prefix and parsed back on edit.
 *  - Outcome strings: "rode_out" | "struggling" | "slipped".
 *  - Ambient sound is a generated placeholder tone, labelled as such.
 */

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.krish.canopy.audio.AudioTrackInfo
import com.krish.canopy.audio.CanopyAudioPlayer
import com.krish.canopy.data.MediaPackStore
import com.krish.canopy.ui.components.CanopyCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.CheckIn
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.SosSession
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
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

/** The user's own reasons only — never invented defaults (UNSLOP rule 3). */
private fun AppState.ownReasons(): List<String> =
    profile.reasons
        .filterNot { it.startsWith("Plan:") }
        .map { it.trim() }
        .filter { it.isNotEmpty() }

private fun AppState.sosWins(): Int =
    sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }

private fun AppState.streak(): Int =
    Logic.streakDays(profile.startDateEpochDay, Logic.todayEpochDay())

// ---------------------------------------------------------------------------
// Ambient placeholder tone (dummy content, labelled in UI)
// ---------------------------------------------------------------------------

/**
 * Looping soft generated tone (196 Hz + 294 Hz, low volume) standing in
 * for real ambient audio. Placeholder only.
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

// ---------------------------------------------------------------------------
// Ground: every colour is a colorScheme role, resolved for night/day stages
// ---------------------------------------------------------------------------

private data class Ground(
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val hairline: Color,
    val fieldBg: Color,
)

/** Night = SOS stages 1–3 + outcome; day = SOS stages 4–6 + check-in. */
@Composable
private fun ground(night: Boolean): Ground {
    val s = MaterialTheme.colorScheme
    return if (night) {
        Ground(
            bg = s.inverseSurface,
            fg = s.inverseOnSurface,
            muted = s.inverseOnSurface.copy(alpha = 0.72f),
            accent = s.inversePrimary,
            onAccent = s.inverseSurface,
            hairline = s.inverseOnSurface.copy(alpha = 0.18f),
            fieldBg = s.inverseSurface,
        )
    } else {
        Ground(
            bg = s.background,
            fg = s.onBackground,
            muted = s.onSurfaceVariant,
            accent = s.secondary,
            onAccent = s.onSecondary,
            hairline = s.outlineVariant,
            fieldBg = s.surface,
        )
    }
}

/**
 * One stage: quiet top bar, scrolling content on the ground, primary
 * action pinned in the bottom thumb zone. No card anywhere.
 */
@Composable
private fun Stage(
    ground: Ground,
    top: @Composable () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ground.bg),
    ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)) {
            top()
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = bottom,
        )
    }
}

@Composable
private fun Eyebrow(
    text: String,
    ground: Ground,
    accent: Boolean = false,
    centered: Boolean = false,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (accent) ground.accent else ground.muted,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Stage headline: serif display, the words are the design. */
@Composable
private fun Headline(text: String, ground: Ground, centered: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.displayMedium,
        color = ground.fg,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BodyLine(text: String, ground: Ground, centered: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = ground.muted,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Hairline(ground: Ground) {
    HorizontalDivider(color = ground.hairline, thickness = 1.dp)
}

/** Subordinate action: plain words, full-width 52dp target, no container. */
@Composable
private fun QuietAction(text: String, ground: Ground, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { onClick() }
            .semantics { contentDescription = text }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = ground.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/** Outlined action in ground colours (for night stages, where the shared
 *  SecondaryButton's onSurface ink would vanish). */
@Composable
private fun OutlineAction(text: String, ground: Ground, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, ground.hairline, MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { onClick() }
            .semantics { contentDescription = text }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = ground.fg,
            textAlign = TextAlign.Center,
        )
    }
}

/** Top bar: back/exit on the left, step count on the right, hairline
 *  segments below. Replaces v2's pill dots. */
@Composable
private fun SosTopBar(step: Int, ground: Ground, onBack: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { onBack() }
                    .semantics {
                        contentDescription =
                            if (step == 1) "Close SOS" else "Back to previous step"
                    }
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (step == 1) Icons.Filled.Close
                    else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = ground.muted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (step == 1) "Close" else "Back",
                    style = MaterialTheme.typography.labelLarge,
                    color = ground.muted,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (step in 1..6) "$step / 6" else "Done",
            style = MaterialTheme.typography.labelMedium,
            color = ground.muted,
            modifier = Modifier.semantics {
                contentDescription =
                    if (step in 1..6) "SOS step $step of 6" else "SOS complete"
            },
        )
    }
    Spacer(Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (i in 1..6) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(
                        when {
                            step > 6 || i < step -> ground.muted
                            i == step -> ground.accent
                            else -> ground.hairline
                        }
                    ),
            )
        }
    }
}

/** Selectable word chips — only where the options are concrete. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(
    options: List<String>,
    isSelected: (String) -> Boolean,
    onToggle: (String) -> Unit,
    ground: Ground,
    groupDescription: String,
    multiSelect: Boolean = false,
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
                    .clip(MaterialTheme.shapes.small)
                    .background(if (selected) ground.accent else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) ground.accent else ground.hairline,
                        MaterialTheme.shapes.small,
                    )
                    .clickable(
                        role = if (multiSelect) Role.Checkbox else Role.RadioButton,
                    ) { onToggle(option) }
                    .semantics {
                        this.selected = selected
                        contentDescription =
                            option + if (selected) ", selected" else ""
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = ground.onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        option,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ground.onAccent else ground.fg,
                    )
                }
            }
        }
    }
}

/** The ring mark: radio/selected indicator echoing the breath ring. */
@Composable
private fun RingMark(selected: Boolean, ground: Ground) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ground.accent else ground.hairline,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(ground.accent),
            )
        }
    }
}

private fun intensityWords(value: Int): String = when (value) {
    0 -> "Gone, for now"
    1, 2 -> "A whisper"
    3, 4 -> "There, manageable"
    5, 6 -> "Strong"
    7, 8 -> "Very strong"
    else -> "Overwhelming"
}

/**
 * Intensity as a simple scale: big serif numeral, tap/drag tick line,
 * ring thumb, one haptic tick per integer. Full slider semantics for
 * TalkBack (setProgress), 64dp tall target.
 */
@Composable
private fun IntensityScale(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    ground: Ground,
) {
    val haptics = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)

    fun updateFromX(x: Float, widthPx: Int, padPx: Float) {
        val usable = widthPx - padPx * 2
        if (usable <= 0f) return
        val next = (((x - padPx) / usable) * 10f).roundToInt().coerceIn(0, 10)
        if (next != currentValue) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnChange(next)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                "$value",
                style = MaterialTheme.typography.displayMedium,
                color = ground.fg,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = ground.fg,
                )
                Text(
                    intensityWords(value),
                    style = MaterialTheme.typography.bodySmall,
                    color = ground.muted,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                "/ 10",
                style = MaterialTheme.typography.labelMedium,
                color = ground.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics {
                    contentDescription =
                        "$label, $value out of 10, ${intensityWords(value)}. " +
                            "Swipe up or down to change."
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(value.toFloat(), 0f..10f)
                    setProgress { target ->
                        val next = target.roundToInt().coerceIn(0, 10)
                        if (next != currentValue) {
                            haptics.performHapticFeedback(
                                HapticFeedbackType.TextHandleMove
                            )
                            currentOnChange(next)
                        }
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        updateFromX(offset.x, size.width, 16.dp.toPx())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        updateFromX(change.position.x, size.width, 16.dp.toPx())
                        change.consume()
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 16.dp.toPx()
                val usable = size.width - pad * 2
                val midY = size.height / 2f
                fun xFor(v: Int) = pad + usable * (v / 10f)
                // Track + ticks.
                drawLine(
                    color = ground.hairline,
                    start = Offset(pad, midY),
                    end = Offset(size.width - pad, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                for (v in 0..10) {
                    val tickH = if (v % 5 == 0) 12.dp.toPx() else 8.dp.toPx()
                    drawLine(
                        color = if (v <= value) ground.accent else ground.hairline,
                        start = Offset(xFor(v), midY - tickH / 2f),
                        end = Offset(xFor(v), midY + tickH / 2f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Filled portion.
                if (value > 0) {
                    drawLine(
                        color = ground.accent,
                        start = Offset(pad, midY),
                        end = Offset(xFor(value), midY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Ring thumb — the breath ring, small.
                drawCircle(
                    color = ground.bg,
                    radius = 12.dp.toPx(),
                    center = Offset(xFor(value), midY),
                )
                drawCircle(
                    color = ground.accent,
                    radius = 12.dp.toPx(),
                    center = Offset(xFor(value), midY),
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawCircle(
                    color = ground.accent,
                    radius = 4.dp.toPx(),
                    center = Offset(xFor(value), midY),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Barely there",
                style = MaterialTheme.typography.labelSmall,
                color = ground.muted,
            )
            Text(
                "Overwhelming",
                style = MaterialTheme.typography.labelSmall,
                color = ground.muted,
            )
        }
    }
}

@Composable
private fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    ground: Ground,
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
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ground.fg,
            unfocusedTextColor = ground.fg,
            focusedBorderColor = ground.accent,
            unfocusedBorderColor = ground.hairline,
            focusedLabelColor = ground.accent,
            unfocusedLabelColor = ground.muted,
            focusedPlaceholderColor = ground.muted,
            unfocusedPlaceholderColor = ground.muted,
            cursorColor = ground.accent,
            focusedContainerColor = ground.fieldBg,
            unfocusedContainerColor = ground.fieldBg,
        ),
    )
}

/** Ambient sound toggle backed by bundled gong / cached nature audio. */
@Composable
private fun AmbientRow(on: Boolean, onToggle: (Boolean) -> Unit, ground: Ground) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Switch) { onToggle(!on) }
            .semantics {
                selected = on
                contentDescription =
                    "Calming sound, " + if (on) "on" else "off"
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (on) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            contentDescription = null,
            tint = if (on) ground.accent else ground.muted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Calming sound",
                style = MaterialTheme.typography.titleSmall,
                color = ground.fg,
            )
            Text(
                "Offline gong & nature audio",
                style = MaterialTheme.typography.bodySmall,
                color = ground.muted,
            )
        }
        Text(
            if (on) "On" else "Off",
            style = MaterialTheme.typography.labelLarge,
            color = if (on) ground.accent else ground.muted,
        )
    }
}

private fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

// ---------------------------------------------------------------------------
// SOS — six stages, one decision each, plus the outcome screen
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
    "Shower and change clothes",
    "Put the phone in another room for 10 minutes",
)

/** One suggested action for this trigger; the rest stay subordinate. */
private fun suggestedAction(trigger: String): String = when (trigger) {
    "Boredom" -> SosActions[0]
    "Stress" -> SosActions[4]
    "Loneliness" -> SosActions[5]
    "Tired" -> SosActions[1]
    "Social media" -> SosActions[7]
    "Habit" -> SosActions[6]
    else -> SosActions[3]
}

private enum class BreathKind { In, HoldIn, Out, HoldOut }

private data class BreathPhase(val label: String, val seconds: Int, val kind: BreathKind)

private data class BreathPattern(val title: String, val phases: List<BreathPhase>) {
    val cycleSeconds: Int get() = phases.sumOf { it.seconds }
}

private val BreathPatterns = listOf(
    BreathPattern(
        "Calm 4-4-6",
        listOf(
            BreathPhase("Breathe in", 4, BreathKind.In),
            BreathPhase("Hold", 4, BreathKind.HoldIn),
            BreathPhase("Breathe out", 6, BreathKind.Out),
        ),
    ),
    BreathPattern(
        "Box 4-4-4-4",
        listOf(
            BreathPhase("Breathe in", 4, BreathKind.In),
            BreathPhase("Hold", 4, BreathKind.HoldIn),
            BreathPhase("Breathe out", 4, BreathKind.Out),
            BreathPhase("Hold", 4, BreathKind.HoldOut),
        ),
    ),
    BreathPattern(
        "Slow 4-7-8",
        listOf(
            BreathPhase("Breathe in", 4, BreathKind.In),
            BreathPhase("Hold", 7, BreathKind.HoldIn),
            BreathPhase("Breathe out", 8, BreathKind.Out),
        ),
    ),
)

private val WavePrompts = listOf(
    "Notice where the urge sits in your body. Nothing to fix.",
    "It is rising. That is what urges do before they fall.",
    "The peak is not permanent. Breathe out longer than you breathe in.",
    "Picture the wave cresting, then starting to fall.",
    "You have come through every urge so far, including this kind.",
    "Nearly through. Name one thing you can hear, see and feel.",
)

@Composable
fun SosScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()

    var step by rememberSaveable { mutableIntStateOf(1) } // 1..6, 7 = outcome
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

    val context = LocalContext.current
    val sosAmbientTrack = remember(state.content.ambientTracks, context) {
        val cachedRain = state.content.ambientTracks
            .firstNotNullOfOrNull { item ->
                MediaPackStore.resolveDownloadedFile(context, item.audioKey)?.let { file ->
                    AudioTrackInfo(
                        id = "sos:ambient:${item.id}",
                        title = item.title,
                        subtitle = "Offline nature soundscape",
                        durationMs = 120_000L,
                        filePath = file.absolutePath,
                        looping = true,
                    )
                }
            }
        cachedRain ?: AudioTrackInfo(
            id = "sos:gong:calm",
            title = "SOS Breathing Gong",
            subtitle = "Bundled offline gong cue",
            durationMs = 60_000L,
            assetPath = "audio/gongs/gong-478.mp3",
            looping = true,
        )
    }
    LaunchedEffect(ambientOn) {
        if (ambientOn) {
            CanopyAudioPlayer.play(context, sosAmbientTrack)
        } else if (CanopyAudioPlayer.state.value.track?.id?.startsWith("sos:") == true) {
            CanopyAudioPlayer.pause()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (CanopyAudioPlayer.state.value.track?.id?.startsWith("sos:") == true) {
                CanopyAudioPlayer.stop()
            }
        }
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
                vm.slipReset()
            }
        }
        step = 7
    }

    val night = step in 1..3 || step == 7
    val g = ground(night)
    val plan = remember(state.profile.reasons) { parsePlanProfile(state.profile.reasons) }
    val danger = dangerWindowFor(plan.dangerLabel)
    val nowTime = remember(step) { java.time.LocalTime.now() }
    val clockNow = "%02d:%02d".format(nowTime.hour, nowTime.minute)
    val inDangerWindow = danger?.let {
        nowTime.hour in it.startHour until if (it.label == "Late night") 24 else it.startHour + 2
    } ?: false
    val topBar: @Composable () -> Unit = {
        SosTopBar(
            step = step,
            ground = g,
            onBack = when (step) {
                1 -> back
                in 2..6 -> ({ step -= 1 })
                else -> null
            },
        )
    }

    key(step) {
        when (step) {
            // 1 — name it: intensity, trigger, optional note, ambient.
            1 -> Stage(
                ground = g,
                top = topBar,
                bottom = {
                    PrimaryButton(
                        text = "Start breathing",
                        accent = true,
                        onClick = { step = 2 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            ) {
                Eyebrow("SOS · nothing leaves this phone", g)
                Headline("It is $clockNow. How strong is it", g)
                BodyLine(
                    when {
                        danger != null && inDangerWindow ->
                            "Inside your ${danger.range} window — the hours " +
                                "your contract was written for. Six stages, " +
                                "about three minutes, then you log the number again"
                        danger != null ->
                            "Outside your ${danger.range} window, and it " +
                                "still counts. Urges peak, then pass, usually " +
                                "inside 20 minutes"
                        else ->
                            "Urges peak, then pass — usually inside 20 " +
                                "minutes. Six short stages, about three minutes"
                    },
                    g,
                )
                IntensityScale(
                    label = "Intensity",
                    value = intensityBefore,
                    onValueChange = { intensityBefore = it },
                    ground = g,
                )
                Hairline(g)
                Text(
                    "What set it off, at $clockNow",
                    style = MaterialTheme.typography.titleSmall,
                    color = g.fg,
                )
                ChipFlow(
                    options = SosTriggers,
                    isSelected = { it == trigger },
                    onToggle = { trigger = it },
                    ground = g,
                    groupDescription = "Trigger. Choose what set this urge off",
                )
                Hairline(g)
                Eyebrow("Optional, only if it helps", g)
                NoteField(
                    value = note,
                    onValueChange = { note = it },
                    label = "One line on where you are",
                    placeholder = "In bed, phone in hand, lights off",
                    ground = g,
                    minLines = 1,
                )
                AmbientRow(
                    on = ambientOn,
                    onToggle = { ambientOn = it },
                    ground = g,
                )
            }

            // 2 — breathe with the ring.
            2 -> BreathingStage(
                top = topBar,
                ground = g,
                patternIndex = patternIndex,
                onPatternChange = { patternIndex = it },
                roundKey = rounds,
                ambientOn = ambientOn,
                onAmbientToggle = { ambientOn = it },
                onNext = { step = 3 },
            )

            // 3 — ride the wave, 90 seconds.
            3 -> WaveStage(
                top = topBar,
                ground = g,
                onNext = { step = 4 },
            )

            // 4 — reasons and letter, editorial moment.
            4 -> Stage(
                ground = g,
                top = topBar,
                bottom = {
                    PrimaryButton(
                        text = "One small action",
                        accent = true,
                        onClick = { step = 5 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            ) {
                Eyebrow("Your clauses, word for word", g)
                Headline("Why you started", g)
                val reasons = state.ownReasons()
                if (reasons.isEmpty()) {
                    BodyLine(
                        "No reasons saved yet. One line in your own words " +
                            "is what this stage shows next time.",
                        g,
                    )
                    OutlineAction("Write one in Journal", g) { nav(Route.Journal) }
                } else {
                    reasons.forEachIndexed { index, reason ->
                        if (index > 0) Hairline(g)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = g.muted,
                                modifier = Modifier.width(32.dp),
                            )
                            Text(
                                reason,
                                style = MaterialTheme.typography.headlineSmall,
                                color = g.fg,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Hairline(g)
                val letter = state.profile.letter.trim()
                if (letter.isNotEmpty()) {
                    Eyebrow("Your letter", g)
                    Text(
                        letter,
                        style = MaterialTheme.typography.headlineMedium,
                        color = g.fg,
                    )
                    Text(
                        "— you, in a calm hour, for exactly this one",
                        style = MaterialTheme.typography.bodySmall,
                        color = g.muted,
                    )
                } else {
                    Eyebrow("No letter yet", g)
                    BodyLine(
                        "This is where a letter from a calm hour gets read " +
                            "back at $clockNow on a hard one. Two lines is enough",
                        g,
                    )
                    OutlineAction("Write it in Journal", g) { nav(Route.Journal) }
                }
                Hairline(g)
                Text(
                    "Day ${state.streak()} · ${state.sosWins()} urges ridden " +
                        "out · tree stage " +
                        "${Logic.treeStage(state.streak(), state.sosWins()) + 1} of 6",
                    style = MaterialTheme.typography.bodyMedium,
                    color = g.muted,
                )
            }

            // 5 — one small action, suggested for this trigger.
            5 -> Stage(
                ground = g,
                top = topBar,
                bottom = {
                    PrimaryButton(
                        text = "How is it now",
                        accent = true,
                        onClick = { step = 6 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    QuietAction("Fitness resets instead", g) { nav(Route.Fitness) }
                },
            ) {
                Eyebrow("Change the scene · two minutes", g)
                Headline("Do one thing", g)
                BodyLine(
                    "For ${trigger.lowercase()} at $clockNow, start with " +
                        "the first. The rest are there if the first is " +
                        "impossible where you are",
                    g,
                )
                val suggested = suggestedAction(trigger)
                val ordered = listOf(suggested) + SosActions.filter { it != suggested }
                ordered.forEachIndexed { index, action ->
                    if (index > 0) Hairline(g)
                    val selected = chosenAction == action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (index == 0) 64.dp else 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.RadioButton) {
                                chosenAction = action
                            }
                            .semantics {
                                this.selected = selected
                                contentDescription = action +
                                    (if (index == 0) ". Suggested for $trigger" else "") +
                                    (if (selected) ". Selected" else "")
                            }
                            .padding(vertical = if (index == 0) 12.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RingMark(selected = selected, ground = g)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (index == 0) {
                                Eyebrow("Start here, for ${trigger.lowercase()}", g)
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                action,
                                style = if (index == 0) {
                                    MaterialTheme.typography.headlineSmall
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                color = if (index == 0 || selected) g.fg else g.muted,
                            )
                        }
                    }
                }
                Hairline(g)
                ActionTimerRow(ground = g, actionChosen = chosenAction.isNotEmpty())
            }

            // 6 — how is it now, one decision.
            6 -> Stage(
                ground = g,
                top = topBar,
                bottom = {
                    PrimaryButton(
                        text = "I rode it out",
                        accent = true,
                        onClick = { finish("rode_out") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    QuietAction("Not yet — another breathing round", g) {
                        rounds += 1
                        step = 2
                    }
                    QuietAction("Not yet — log it and finish", g) {
                        finish("struggling")
                    }
                    QuietAction("I slipped — log it, keep the tree", g) {
                        finish("slipped")
                    }
                },
            ) {
                Eyebrow("Check the wave", g)
                Headline("How is it now", g)
                IntensityScale(
                    label = "Intensity now",
                    value = intensityAfter,
                    onValueChange = { intensityAfter = it },
                    ground = g,
                )
                BodyLine(
                    when {
                        intensityAfter < intensityBefore ->
                            "Down ${intensityBefore - intensityAfter} from " +
                                "$intensityBefore when you opened SOS. Log it as it is"
                        intensityAfter > intensityBefore ->
                            "Up ${intensityAfter - intensityBefore} from " +
                                "$intensityBefore. That happens; log it as it is"
                        else ->
                            "Same as the $intensityBefore you started with. " +
                                "Holding is also riding it out"
                    },
                    g,
                )
                Hairline(g)
                Text(
                    "A slip resets the day counter only. Your tree, wins " +
                        "and history stay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.muted,
                )
            }

            // 7 — outcome: tree moment, reflection, trend.
            else -> Stage(
                ground = g,
                top = topBar,
                bottom = {
                    PrimaryButton(
                        text = "Back to Today",
                        onClick = back,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    QuietAction("Open Journal", g) { nav(Route.Journal) }
                },
            ) {
                LifeTree(
                    stage = Logic.treeStage(state.streak(), state.sosWins()),
                    growth = Logic.treeGrowth(state.streak(), state.sosWins()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .semantics {
                            contentDescription =
                                "Your Life Tree, still growing after this urge"
                        },
                )
                val (headline, body) = when (outcome) {
                    "rode_out", "rode" -> "You rode it out" to
                        "Intensity $intensityBefore to $intensityAfter, " +
                            "trigger $trigger. That is evidence, not luck."
                    "slipped" -> "Logged, without a verdict" to
                        "A slip is information about the setup, not about " +
                            "you. Tree, wins and history are still yours. " +
                            "Day 1 again, with more knowledge than last time."
                    else -> "Logged. Still here" to
                        "Still struggling and still logging it. Eat, rest, " +
                            "and use SOS again when the next wave comes."
                }
                Headline(headline, g)
                BodyLine(body, g)
                Hairline(g)
                Text(
                    "$intensityBefore → $intensityAfter · $trigger · " +
                        "$rounds ${if (rounds == 1) "round" else "rounds"} · " +
                        "day ${state.streak()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = g.muted,
                )
                Hairline(g)
                Eyebrow("One line for next time", g)
                if (reflectionSaved) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = g.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Saved to Journal",
                            style = MaterialTheme.typography.titleSmall,
                            color = g.fg,
                        )
                    }
                } else {
                    NoteField(
                        value = reflection,
                        onValueChange = { reflection = it },
                        label = "What helped (optional)",
                        placeholder = "Cold water worked. Next time, phone out first",
                        ground = g,
                        minLines = 3,
                    )
                    OutlineAction("Save reflection to Journal", g) {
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
                    }
                }
                Hairline(g)
                TrendBlock(sessions = state.sosSessions, ground = g)
            }
        }
    }
}

// --- Stage 2: the breath ring ----------------------------------------------

/**
 * The signature. One ring expands on the inhale and contracts on the
 * exhale, radius computed continuously from elapsed time (sine ease, no
 * restart jumps). Tap the ring to pause. Haptics mark the choreography:
 * long pulse on inhale, tick on hold and exhale, long pulse at the end.
 * Finite 60-second exercise — motion with a job, not a loop.
 */
@Composable
private fun BreathingStage(
    top: @Composable () -> Unit,
    ground: Ground,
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
            delay(50L)
            elapsedMs = (elapsedMs + 50L).coerceAtMost(totalMs)
        }
    }

    val elapsedSec = elapsedMs / 1000f
    val inCycle = elapsedSec % pattern.cycleSeconds
    var phaseStart = 0f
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
    val phaseFraction =
        ((inCycle - phaseStart) / phase.seconds).coerceIn(0f, 1f)
    val phaseRemaining =
        (phase.seconds - (inCycle - phaseStart)).toInt().coerceAtLeast(1)
    val cycleNumber = (elapsedSec / pattern.cycleSeconds).toInt()
    val secondsLeft = ((totalMs - elapsedMs) / 1000L).toInt()

    // Radius fraction: 0.60 at rest, 1.0 at full inhale, sine-eased.
    val ease = ((1.0 - cos(PI * phaseFraction)) / 2.0).toFloat()
    val radiusFraction = when {
        finished -> 0.80f
        phase.kind == BreathKind.In -> 0.60f + 0.40f * ease
        phase.kind == BreathKind.HoldIn -> 1.0f
        phase.kind == BreathKind.Out -> 1.0f - 0.40f * ease
        else -> 0.60f
    }

    LaunchedEffect(phaseIndex, cycleNumber, patternIndex, roundKey) {
        if (!paused && !finished && elapsedMs > 0L) {
            haptics.performHapticFeedback(
                if (phase.kind == BreathKind.In) HapticFeedbackType.LongPress
                else HapticFeedbackType.TextHandleMove
            )
        }
    }
    LaunchedEffect(finished) {
        if (finished) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Stage(
        ground = ground,
        top = top,
        bottom = {
            PrimaryButton(
                text = if (finished) "I feel steadier — Continue" else "I feel steadier — Continue",
                accent = true,
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Shoulders down. Jaw loose. You are safe.",
                style = MaterialTheme.typography.bodySmall,
                color = ground.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        },
    ) {
        Eyebrow("Breathe · 60 seconds · tap the ring to pause", ground, centered = true)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(272.dp)
                .clickable(role = Role.Button) { if (!finished) paused = !paused }
                .semantics {
                    contentDescription = when {
                        finished -> "Breathing complete"
                        paused -> "Breathing paused, ${formatClock(secondsLeft)} " +
                            "left. Tap to resume"
                        else -> "Breathing pacer. ${phase.label}, " +
                            "$phaseRemaining seconds. " +
                            "${formatClock(secondsLeft)} left. Tap to pause"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(256.dp)) {
                val maxR = size.minDimension / 2f - 8.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                // Concentric outer shore rings for calm depth.
                drawCircle(
                    color = ground.hairline,
                    radius = maxR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = ground.hairline.copy(alpha = 0.5f),
                    radius = maxR * 0.84f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
                // The breath ring itself; stroke thickens as it fills.
                drawCircle(
                    color = ground.accent,
                    radius = maxR * radiusFraction,
                    center = center,
                    style = Stroke(
                        width = (2.5f + 3f * radiusFraction).dp.toPx(),
                        cap = StrokeCap.Round,
                    ),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when {
                        finished -> "Complete"
                        paused -> "Paused"
                        else -> phase.label
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = ground.fg,
                )
                if (!finished) {
                    Text(
                        "$phaseRemaining",
                        style = MaterialTheme.typography.displayMedium,
                        color = ground.accent,
                    )
                }
            }
        }
        Text(
            "Rest your thumb on the ring to feel the exhale",
            style = MaterialTheme.typography.bodySmall,
            color = ground.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        // Row 1: Evenly-spaced cadence selector chips (matching Stitch).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Breathing pattern" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BreathPatterns.forEachIndexed { index, option ->
                val selected = index == patternIndex
                Surface(
                    onClick = { onPatternChange(index) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) ground.accent.copy(alpha = 0.14f) else Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) ground.accent else ground.hairline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .semantics {
                            this.selected = selected
                            contentDescription = option.title + if (selected) ", selected" else ""
                        },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        Text(
                            option.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) ground.accent else ground.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        // Row 2: Uncluttered session transport bar (timer | pause | sound).
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ground.fg.copy(alpha = 0.04f),
            border = androidx.compose.foundation.BorderStroke(1.dp, ground.hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "${formatClock((elapsedMs / 1000L).toInt())} / 1:00",
                    style = MaterialTheme.typography.titleSmall,
                    color = ground.fg,
                )
                Surface(
                    onClick = { if (!finished) paused = !paused },
                    shape = CircleShape,
                    color = ground.fg.copy(alpha = 0.12f),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (paused || finished) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            contentDescription = if (paused) "Resume breathing" else "Pause breathing",
                            tint = ground.fg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Surface(
                    onClick = { onAmbientToggle(!ambientOn) },
                    shape = RoundedCornerShape(50),
                    color = if (ambientOn) ground.accent.copy(alpha = 0.14f) else Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (ambientOn) ground.accent else ground.hairline,
                    ),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            if (ambientOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (ambientOn) ground.accent else ground.muted,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            if (ambientOn) "Sound · On" else "Sound · Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ambientOn) ground.accent else ground.muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// --- Stage 3: ride the wave -------------------------------------------------

@Composable
private fun WaveStage(
    top: @Composable () -> Unit,
    ground: Ground,
    onNext: () -> Unit,
) {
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

    Stage(
        ground = ground,
        top = top,
        bottom = {
            PrimaryButton(
                text = if (finished) "Remember why" else "Skip — remember why",
                accent = true,
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!finished) {
                QuietAction(if (paused) "Resume" else "Pause", ground) {
                    paused = !paused
                }
            }
        },
    ) {
        Eyebrow("Urge surfing · 90 seconds", ground)
        Headline("Peak near halfway, then it falls", ground)
        BodyLine(
            "Your only job is to stay on this screen until the line " +
                "comes back down",
            ground,
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clickable(role = Role.Button) { if (!finished) paused = !paused }
                .semantics {
                    contentDescription =
                        "Urge wave. ${formatClock(totalSec - elapsedSec)} left. " +
                            "$prompt Tap to ${if (paused) "resume" else "pause"}"
                },
        ) {
            val width = size.width
            val height = size.height
            val midY = height * 0.55f
            val envelope = sin(PI * progress.coerceIn(0f, 1f)).toFloat()
            val amplitude = height * (0.08f + 0.32f * envelope)
            fun waveY(t: Float): Float = midY - amplitude *
                sin((t * 2.2f * PI + elapsedSec * 0.9f)).toFloat() *
                sin(PI * t).toFloat().coerceAtLeast(0.15f)
            drawLine(
                color = ground.hairline,
                start = Offset(0f, midY),
                end = Offset(width, midY),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val path = Path()
            val steps = 72
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = width * t
                val y = waveY(t)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = ground.accent,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
            val markerT = progress.coerceIn(0f, 1f)
            drawCircle(
                color = ground.bg,
                radius = 8.dp.toPx(),
                center = Offset(width * markerT, waveY(markerT)),
            )
            drawCircle(
                color = ground.fg,
                radius = 8.dp.toPx(),
                center = Offset(width * markerT, waveY(markerT)),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("0:00", style = MaterialTheme.typography.labelMedium, color = ground.muted)
            Text("peak ≈ 0:45", style = MaterialTheme.typography.labelMedium, color = ground.muted)
            Text("1:30", style = MaterialTheme.typography.labelMedium, color = ground.muted)
        }
        Text(
            if (finished) "Wave ridden" else formatClock(totalSec - elapsedSec),
            style = MaterialTheme.typography.displayMedium,
            color = ground.fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            prompt,
            style = MaterialTheme.typography.bodyLarge,
            color = ground.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// --- Stage 5: optional two-minute timer, one quiet row ----------------------

@Composable
private fun ActionTimerRow(ground: Ground, actionChosen: Boolean) {
    var secondsLeft by rememberSaveable { mutableIntStateOf(120) }
    var running by rememberSaveable { mutableStateOf(false) }
    val done = secondsLeft <= 0
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            if (secondsLeft == 0) {
                running = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Two-minute timer",
                style = MaterialTheme.typography.titleSmall,
                color = ground.fg,
            )
            Text(
                when {
                    done -> "Done. Notice how the urge feels now"
                    actionChosen -> "Optional. Do the action, let this hold time"
                    else -> "Optional. Pick an action above first"
                },
                style = MaterialTheme.typography.bodySmall,
                color = ground.muted,
            )
        }
        Text(
            formatClock(secondsLeft),
            style = MaterialTheme.typography.headlineMedium,
            color = ground.fg,
            modifier = Modifier.semantics {
                contentDescription = "Action timer, ${formatClock(secondsLeft)} left"
            },
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button) {
                    if (done) {
                        secondsLeft = 120
                        running = true
                    } else {
                        running = !running
                    }
                }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when {
                    done -> "Restart"
                    running -> "Pause timer"
                    secondsLeft < 120 -> "Resume timer"
                    else -> "Start timer"
                },
                style = MaterialTheme.typography.labelLarge,
                color = ground.accent,
            )
        }
        if (secondsLeft < 120 && !done) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) {
                        running = false
                        secondsLeft = 120
                    }
                    .semantics { contentDescription = "Reset the two minute timer" }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Reset",
                    style = MaterialTheme.typography.labelLarge,
                    color = ground.muted,
                )
            }
        }
    }
}

// --- Outcome: intensity ledger, numbers with references -------------------

@Composable
private fun TrendBlock(sessions: List<SosSession>, ground: Ground) {
    val recent = remember(sessions) {
        sessions.sortedBy { it.timestampMillis }.takeLast(8)
    }
    Eyebrow("Your urges, on record", ground)
    if (recent.size < 2) {
        BodyLine(
            "First session on record. The second one turns this into a " +
                "comparison: do urges start lower, and end lower, than " +
                "they used to",
            ground,
        )
        return
    }
    val (avgBefore, avgAfter) = Logic.avgIntensityDrop(sessions)
    val winRate = Logic.sosWinRate(sessions)
    val topTrigger = Logic.topTrigger(sessions)
    val weekMillis = 7L * 24 * 60 * 60 * 1000
    val nowMillis = System.currentTimeMillis()
    val thisWeek = sessions.count { it.timestampMillis > nowMillis - weekMillis }
    val lastWeek = sessions.count {
        it.timestampMillis in (nowMillis - 2 * weekMillis)..(nowMillis - weekMillis)
    }
    val last = recent.last()
    val earlier = recent.dropLast(1)
    val earlierDrop = earlier.map { it.intensityBefore - it.intensityAfter }.average()
    val lastDrop = last.intensityBefore - last.intensityAfter

    @Composable
    fun LedgerLine(label: String, value: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = ground.muted,
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = ground.fg,
            )
        }
        Hairline(ground)
    }

    Hairline(ground)
    LedgerLine(
        "Average start → end, ${sessions.size} sessions",
        "${"%.1f".format(avgBefore)} → ${"%.1f".format(avgAfter)}",
    )
    LedgerLine(
        "This session's drop vs your usual",
        when {
            lastDrop > earlierDrop -> "$lastDrop, more than the usual ${"%.1f".format(earlierDrop)}"
            lastDrop < earlierDrop -> "$lastDrop, less than the usual ${"%.1f".format(earlierDrop)}"
            else -> "$lastDrop, same as usual"
        },
    )
    LedgerLine("Ridden out", "$winRate% of ${sessions.size}")
    LedgerLine(
        "Sessions this week",
        when {
            lastWeek == 0 -> "$thisWeek, none the week before"
            thisWeek == lastWeek -> "$thisWeek, same as last week"
            thisWeek > lastWeek -> "$thisWeek, ${thisWeek - lastWeek} more than last week"
            else -> "$thisWeek, ${lastWeek - thisWeek} fewer than last week"
        },
    )
    if (topTrigger != null) {
        LedgerLine("Most common trigger", topTrigger.lowercase())
    }
}

// ---------------------------------------------------------------------------
// Check-in — a 10-second ritual: mood, emotions, tempted; detail only if
// tempted; saved state ends on a concrete tomorrow hook.
// ---------------------------------------------------------------------------

private val MoodWords = listOf("Rough", "Low", "Okay", "Good", "Great")

private val EmotionOptions = listOf(
    "Calm", "Relaxed", "Proud", "Grateful", "Motivated", "Focused",
    "Tired", "Exhausted", "Anxious", "Stressed", "Bored", "Frustrated",
    "Lonely", "Sad",
)

/** Same labels as the onboarding danger windows, so plans line up. */
private val WhenOptions = listOf("Morning", "Afternoon", "Evening", "Late night")
private val WhyOptions = listOf(
    "Boredom", "Stress", "Loneliness", "Tired", "Habit", "Social media",
    "Celebration", "Other",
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

    val g = ground(night = false)

    Stage(
        ground = g,
        top = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { back() }
                        .semantics { contentDescription = "Back" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = g.fg,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Evening check-in",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = g.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        "Day ${state.streak()}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = g.fg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        },
        bottom = {
            if (saved) {
                PrimaryButton(
                    text = "Done",
                    onClick = back,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                PrimaryButton(
                    text = if (existing != null) "Save updated check-in"
                    else "Save check-in",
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
                )
                QuietAction("Urge right now — open SOS", g) { nav(Route.Sos) }
            }
        },
    ) {
        Eyebrow("Check-in · ten seconds · stays on this phone", g)
        Headline("Tonight, day ${state.streak()}", g)
        val context = buildString {
            if (yesterday != null) {
                append("Yesterday: mood ${yesterday.mood} of 5")
                append(
                    if (yesterday.tempted) {
                        ", tempted " +
                            yesterday.whenLabel.ifBlank { "during the day" }
                                .lowercase() +
                            if (yesterday.whyLabel.isNotBlank()) {
                                " (${yesterday.whyLabel.lowercase()})"
                            } else {
                                ""
                            }
                    } else {
                        ", not tempted"
                    }
                )
                append(". ")
            }
            if (danger != null) {
                append(
                    "Today's danger window was ${danger.range}" +
                        (plan.feeling?.let { ", usually ${it.lowercase()}" } ?: "") +
                        ". Did it bite"
                )
            }
        }
        if (context.isNotBlank()) BodyLine(context, g)

        // Mood card (matching Stitch Evening Check-in).
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (yesterday != null) {
                    "How are you feeling? (Yesterday: ${yesterday.mood}/5)"
                } else {
                    "How are you feeling?"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = g.fg,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Mood, 1 to 5" },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MoodWords.forEachIndexed { index, word ->
                    val value = index + 1
                    val selected = mood == value
                    Surface(
                        onClick = { mood = value },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) g.accent.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, g.accent) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .semantics {
                                this.selected = selected
                                contentDescription =
                                    "Mood $value of 5, $word" +
                                        if (selected) ". Selected" else ""
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RingMark(selected = selected, ground = g)
                            Text(
                                word,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) g.fg else g.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Emotions card with unified dark primary selected chips.
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "What's present right now?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = g.fg,
            )
            Spacer(Modifier.height(12.dp))
            ChipFlow(
                options = EmotionOptions,
                isSelected = { it in emotions },
                onToggle = { emotion ->
                    val updated = emotions.toMutableList()
                    if (emotion in updated) updated.remove(emotion) else updated.add(emotion)
                    emotionsCsv = updated.joinToString(",")
                },
                ground = g,
                groupDescription = "Emotions. Choose any that fit today",
                multiSelect = true,
            )
        }

        // Tempted + triggers card.
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (danger != null) {
                    "Tempted in ${danger.range}, or outside it?"
                } else {
                    "Tempted today?"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = g.fg,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(false to "Passed clean", true to "Tempted").forEach { (value, label) ->
                    val selected = tempted == value
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (selected) g.accent else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) g.accent else g.hairline,
                                MaterialTheme.shapes.small,
                            )
                            .clickable(role = Role.RadioButton) { tempted = value }
                            .semantics {
                                this.selected = selected
                                contentDescription = label + if (selected) ", selected" else ""
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) g.onAccent else g.fg,
                        )
                    }
                }
            }

            if (tempted) {
                Spacer(Modifier.height(16.dp))
                Text("When?", style = MaterialTheme.typography.titleSmall, color = g.fg)
                Spacer(Modifier.height(8.dp))
                ChipFlow(
                    options = WhenOptions,
                    isSelected = { it == whenLabel },
                    onToggle = { whenLabel = if (whenLabel == it) "" else it },
                    ground = g,
                    groupDescription = "When were you tempted today",
                )
                Spacer(Modifier.height(14.dp))
                Text("Why?", style = MaterialTheme.typography.titleSmall, color = g.fg)
                Spacer(Modifier.height(8.dp))
                ChipFlow(
                    options = WhyOptions,
                    isSelected = { it == why },
                    onToggle = { why = if (why == it) "" else it },
                    ground = g,
                    groupDescription = "Why were you tempted today",
                )
                Spacer(Modifier.height(14.dp))
                Text("Where?", style = MaterialTheme.typography.titleSmall, color = g.fg)
                Spacer(Modifier.height(8.dp))
                ChipFlow(
                    options = WhereOptions,
                    isSelected = { it == where },
                    onToggle = { where = if (where == it) "" else it },
                    ground = g,
                    groupDescription = "Where were you when tempted today",
                )
                Spacer(Modifier.height(14.dp))
                IntensityScale(
                    label = "Strongest urge today",
                    value = urgeStrength,
                    onValueChange = { urgeStrength = it },
                    ground = g,
                )
            }
        }

        // Reflection card with generous untruncated multi-line text area.
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            NoteField(
                value = note,
                onValueChange = { note = it },
                label = "What helped today? (optional)",
                placeholder = "Walk after dinner, phone charged in another room.",
                ground = g,
                minLines = 3,
            )
        }

        if (saved) {
            Hairline(g)
            Eyebrow("Tomorrow, by the clock", g)
            Text(
                tomorrowHook(
                    tempted = tempted,
                    whenLabel = whenLabel,
                    why = why,
                    dangerRange = danger?.range,
                    mood = mood,
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = g.fg,
            )
            BodyLine(
                "Saved. Mood $mood of 5, ${MoodWords[(mood - 1).coerceIn(0, 4)]}" +
                    if (tempted) {
                        ", tempted" +
                            (if (whenLabel.isNotEmpty()) " ${whenLabel.lowercase()}" else "") +
                            (if (why.isNotEmpty()) ", ${why.lowercase()}" else "") +
                            ", strongest urge $urgeStrength of 10."
                    } else {
                        ", not tempted today."
                    },
                g,
            )
            OutlineAction(
                "Reminder before " +
                    (danger?.let { "your ${it.range} window" } ?: "your danger window"),
                g,
            ) { nav(Route.Profile) }
            Text(
                "Reminder times live in Profile",
                style = MaterialTheme.typography.bodySmall,
                color = g.muted,
            )
        } else {
            Text(
                "Tomorrow's plan is timed from these answers",
                style = MaterialTheme.typography.bodySmall,
                color = g.muted,
            )
        }
    }
}

/** Concrete tomorrow hook from today's answers — never generic motivation. */
private fun tomorrowHook(
    tempted: Boolean,
    whenLabel: String,
    why: String,
    dangerRange: String?,
    mood: Int,
): String {
    val base = when {
        tempted && whenLabel.isNotEmpty() ->
            "The urge came ${whenLabel.lowercase()}" +
                (if (why.isNotEmpty()) ", out of ${why.lowercase()}" else "") +
                ". Tomorrow, set up before that window: phone out of " +
                "reach, SOS one tap away."
        tempted ->
            "Tempted today, and you logged it. Tomorrow, keep the phone " +
                "out of the room you were in."
        dangerRange != null ->
            "Window passed clean. Tomorrow it opens again at " +
                "${dangerRange.substringBefore("–")} — same setup, " +
                "friction on before it"
        else ->
            "Not tempted today. Same setup tomorrow, check in again " +
                "tomorrow night at 21:00"
    }
    return if (mood <= 2) {
        "$base Mood was low today, so sleep is the plan tonight."
    } else {
        base
    }
}
