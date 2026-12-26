package com.krish.canopy.ui.screens

/*
 * Lane B — Onboarding + Today, Canopy v4 unslop, second cycle.
 *
 * Unslop method by Damir Sokolovsky (@heydamir), CC BY 4.0.
 * Direction: unhurried, exact about hours, plain-spoken. World: a tree
 * on a windowsill, a paper journal, light moving through the day.
 * One bright moment per screen (the Life Tree),
 * quiet neutral chrome, one accent used rarely, sentence case, weights
 * 400-600, ruled rows instead of cards. Signature: the day line — an arc
 * of waking hours with the danger window marked, answered by one clause
 * in the user's own words. Audit: kotlin-app/UNSLOP-V4-lane-b.md.
 *
 * Kept from v2: 18-question quiz and scoring, adaptive Today, streak
 * freeze, tomorrow hook, relapse reset, demo/skip paths, paywall off.
 * SOS is pinned above the tab bar by the shell (CanopyApp), so Today
 * does not duplicate it inside the scroll.
 *
 * Persistence notes (no schema change available to this lane):
 *  - Logic.quizScore/quizPattern only read 8 answers, so the 18 answers
 *    are aggregated into 4 dimension levels (Cue/Impulse/Mood/Routine)
 *    and passed as [cue, impulse, mood, routine, cue, impulse, mood,
 *    routine]. The displayed score/pattern are exactly what
 *    completeOnboarding persists.
 *  - Danger window / trigger setting / preferred rescue have no Profile
 *    fields yet, so they are encoded in one extra reasons entry prefixed
 *    "Plan: " (parsed back by Today and Check-in) and the danger window
 *    is also mapped onto the morning/evening Reminders slots.
 *  - Streak freeze is earned statelessly from SOS wins + mind points;
 *    consumption is a journal entry titled "Streak freeze used".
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.krish.canopy.ui.components.CanopyCard
import com.krish.canopy.ui.theme.canopy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.Reminders
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.components.SecondaryButton
import com.krish.canopy.ui.components.lifeTreeStageName
import com.krish.canopy.ui.theme.CanopyMotion
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Type: theme styles only (Lane A owns the scale). These aliases exist so
// call sites read by role; every value resolves through MaterialTheme, so
// Editorial / Midnight / Dawn and font scaling reach every line. Weights
// stay 400/500; hierarchy comes from size and colour.
// ---------------------------------------------------------------------------

private val MetaStyle @Composable get() = MaterialTheme.typography.labelMedium
private val MonoMetaStyle @Composable get() = MaterialTheme.typography.labelMedium
private val SecondaryStyle @Composable get() = MaterialTheme.typography.bodySmall
private val BodyStyle @Composable get() = MaterialTheme.typography.bodyMedium
private val BodyMediumStyle @Composable get() = MaterialTheme.typography.titleMedium
private val SectionStyle @Composable get() = MaterialTheme.typography.titleMedium
private val SubheadStyle @Composable get() = MaterialTheme.typography.bodyLarge
private val QuoteStyle @Composable get() = MaterialTheme.typography.headlineSmall
private val TitleSerifStyle @Composable get() = MaterialTheme.typography.headlineLarge
private val HeadlineSerifStyle @Composable get() = MaterialTheme.typography.displayMedium
private val NumeralStyle @Composable get() = MaterialTheme.typography.displayLarge

/** One easing curve for everything that moves on these screens. */
private val EaseOut = CanopyMotion.easing

// ---------------------------------------------------------------------------
// Small building blocks: hairlines, meta, text actions, ruled rows
// ---------------------------------------------------------------------------

@Composable
private fun Hairline(modifier: Modifier = Modifier, insetStart: Int = 0) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = insetStart.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun Meta(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MetaStyle, color = color)
}

@Composable
private fun MonoMeta(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MonoMetaStyle, color = color)
}

@Composable
private fun TextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    showArrow: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { onClick() }
            .semantics { contentDescription = label }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = BodyMediumStyle,
            color = if (accent) scheme.primary else scheme.onBackground,
        )
        if (showArrow) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (accent) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun BackRow(label: String, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { onBack() }
            .semantics { contentDescription = "Back, $label" }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = BodyMediumStyle, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionHead(title: String, meta: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = SectionStyle, color = MaterialTheme.colorScheme.onBackground)
        if (meta != null) MonoMeta(meta)
    }
}

/** Numbered ruled row: mono number in one column, title, quiet detail. */
@Composable
private fun NumberedRow(
    number: String,
    title: String,
    detail: String,
    meta: String? = null,
    actionLabel: String? = null,
    onClick: (() -> Unit)? = null,
    emphasis: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button) { onClick() }
                            .semantics {
                                contentDescription =
                                    "$title. $detail" +
                                        if (actionLabel != null) ". Tap to $actionLabel" else ""
                            }
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = 56.dp)
                .padding(vertical = 12.dp),
        ) {
            Box(modifier = Modifier.width(32.dp)) { MonoMeta(number) }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = if (emphasis) BodyMediumStyle else BodyStyle,
                        color = scheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    if (meta != null) {
                        Spacer(Modifier.width(12.dp))
                        MonoMeta(meta)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(detail, style = SecondaryStyle, color = scheme.onSurfaceVariant)
                if (actionLabel != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(actionLabel, style = BodyMediumStyle, color = scheme.onBackground)
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Hairline(insetStart = 32)
    }
}

@Composable
private fun LedgerRow(label: String, value: String, note: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = SecondaryStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (note != null) {
                Text(note, style = SecondaryStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            style = BodyMediumStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** Contract timetable row: the hour in one mono column, then the promise.
 *  The danger row is the only accent on the page. */
@Composable
private fun TimetableRow(time: String, label: String, danger: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(64.dp)) {
            MonoMeta(time, color = if (danger) scheme.primary else scheme.onSurfaceVariant)
        }
        Text(
            label,
            style = if (danger) BodyMediumStyle else BodyStyle,
            color = scheme.onBackground,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CanopyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    helper: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val scheme = MaterialTheme.colorScheme
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, style = SecondaryStyle) },
            placeholder = { Text(placeholder, style = BodyStyle) },
            textStyle = BodyStyle,
            singleLine = singleLine,
            minLines = minLines,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outlineVariant,
                focusedLabelColor = scheme.onSurfaceVariant,
                unfocusedLabelColor = scheme.onSurfaceVariant,
                focusedPlaceholderColor = scheme.onSurfaceVariant,
                unfocusedPlaceholderColor = scheme.onSurfaceVariant,
                cursorColor = scheme.primary,
                focusedContainerColor = scheme.surface,
                unfocusedContainerColor = scheme.surface,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(helper, style = SecondaryStyle, color = scheme.onSurfaceVariant)
    }
}

/** Sticky bottom bar for onboarding: hairline, one primary, quiet exits. */
@Composable
private fun BottomBar(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Hairline()
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { content() }
    }
}

// ---------------------------------------------------------------------------
// Quiz model: 18 questions, 4 scored dimensions + 4 profile questions
// ---------------------------------------------------------------------------

private enum class Dim { Cue, Impulse, Mood, Routine, Profile }

private data class QuizOption(val label: String, val score: Int)
private data class QuizQuestion(
    val section: String,
    val dim: Dim,
    val prompt: String,
    val options: List<QuizOption>,
)

private fun q(section: String, dim: Dim, prompt: String, vararg options: Pair<String, Int>) =
    QuizQuestion(section, dim, prompt, options.map { QuizOption(it.first, it.second) })

/** Original seed questions written for Canopy. Score 0 = least support needed. */
private val QuizQuestions: List<QuizQuestion> = listOf(
    // --- Section 1: your pattern (Q1-8) ---
    q(
        "Your pattern", Dim.Cue,
        "How often does an urge show up after a familiar cue — being alone, in bed, scrolling late?",
        "Rarely — cues do not pull me much" to 0,
        "Sometimes, in one or two situations" to 1,
        "Often — several everyday cues can start it" to 2,
        "Almost daily — cues feel hard to avoid" to 3,
    ),
    q(
        "Your pattern", Dim.Impulse,
        "When an urge is strong, how often can you pause and choose what to do next?",
        "Usually — I can ride it out" to 0,
        "Often, if I catch it early" to 1,
        "Sometimes — it depends on the day" to 2,
        "Rarely — it takes over quickly" to 3,
    ),
    q(
        "Your pattern", Dim.Mood,
        "How much do stress, boredom or low mood push you toward the habit?",
        "Very little — mood and habit feel separate" to 0,
        "A little — hard days make it more likely" to 1,
        "Quite a lot — it is a main coping tool" to 2,
        "A great deal — it is my first response to feelings" to 3,
    ),
    q(
        "Your pattern", Dim.Routine,
        "How automatic does it feel, as if your hands start before you decide?",
        "Not automatic — it takes a deliberate choice" to 0,
        "Slightly automatic in familiar routines" to 1,
        "Fairly automatic — I notice halfway in" to 2,
        "Very automatic — it runs on autopilot" to 3,
    ),
    q(
        "Your pattern", Dim.Cue,
        "How easy is it to reach the content or behaviour you want to cut back on?",
        "Hard — I have added real friction" to 0,
        "Moderate — a few steps stand in the way" to 1,
        "Easy — one or two taps away" to 2,
        "Instant — always within reach" to 3,
    ),
    q(
        "Your pattern", Dim.Impulse,
        "After a slip, how quickly do you usually get back on track?",
        "Same day — I treat it as information" to 0,
        "Within a day or two" to 1,
        "After several days of drifting" to 2,
        "It often turns into a long stretch" to 3,
    ),
    q(
        "Your pattern", Dim.Mood,
        "How often do you use the habit to fall asleep, relax or switch off?",
        "Never or almost never" to 0,
        "Now and then, on restless nights" to 1,
        "Most evenings or most nights" to 2,
        "It feels necessary to wind down" to 3,
    ),
    q(
        "Your pattern", Dim.Routine,
        "How much time does it take from sleep, work, study or people you care about?",
        "Hardly any — it fits around my life" to 0,
        "Some — I notice the cost afterwards" to 1,
        "A noticeable amount most weeks" to 2,
        "A lot — it regularly displaces what matters" to 3,
    ),
    // --- Section 2: your day (Q9-14) ---
    q(
        "Your day", Dim.Profile,
        "When is your danger window — the time urges hit hardest?",
        "Morning, before the day starts" to 0,
        "Afternoon slump" to 1,
        "Evening, after work or study" to 2,
        "Late night, in bed" to 3,
    ),
    q(
        "Your day", Dim.Profile,
        "Where does it usually start?",
        "Alone at home" to 0,
        "In bed with my phone" to 1,
        "Scrolling social media or feeds" to 2,
        "Right after a stressful day" to 3,
    ),
    q(
        "Your day", Dim.Profile,
        "What feeling is usually there just before an urge?",
        "Boredom" to 0,
        "Stress" to 1,
        "Loneliness" to 2,
        "Tiredness" to 3,
    ),
    q(
        "Your day", Dim.Impulse,
        "Once an urge peaks, how long does the worst of it usually last?",
        "A few minutes, then it fades" to 0,
        "Around 15-20 minutes" to 1,
        "An hour or more of on-off pull" to 2,
        "It can run the whole evening" to 3,
    ),
    q(
        "Your day", Dim.Mood,
        "How has your sleep been over the last two weeks?",
        "Solid — I wake up rested" to 0,
        "Mostly fine, some rough nights" to 1,
        "Broken or too short, often" to 2,
        "Poor most nights" to 3,
    ),
    q(
        "Your day", Dim.Routine,
        "Is the habit tied to a fixed routine?",
        "No fixed time or place" to 0,
        "Same place, most days" to 1,
        "Same time every day" to 2,
        "Chained to my bedtime routine" to 3,
    ),
    // --- Section 3: your support (Q15-18) ---
    q(
        "Your support", Dim.Cue,
        "What friction stands between you and the habit right now?",
        "Blocker on, phone charges outside the bedroom" to 0,
        "Some friction — apps removed or logged out" to 1,
        "None yet, but I am willing to add some" to 2,
        "None — it is one tap away, day and night" to 3,
    ),
    q(
        "Your support", Dim.Impulse,
        "How confident are you about the next 7 days?",
        "Confident — I have a plan I trust" to 0,
        "Fairly confident, with support" to 1,
        "Shaky — I expect hard moments" to 2,
        "Not confident — I need help at the hard moments" to 3,
    ),
    q(
        "Your support", Dim.Routine,
        "Does your phone sleep in bed with you?",
        "Never — it charges in another room" to 0,
        "Sometimes" to 1,
        "Most nights" to 2,
        "Every night — it is the last thing I touch" to 3,
    ),
    q(
        "Your support", Dim.Profile,
        "When an urge hits, what rescue sounds most doable?",
        "Guided breathing for 3 minutes" to 0,
        "A walk or movement reset" to 1,
        "A blocker that stops me first" to 2,
        "Reading my reasons and writing it out" to 3,
    ),
)

private val DangerWindows = listOf(
    DangerWindow("Morning", "07:00–09:00", startHour = 7, reminderHour = 6, reminderMinute = 45, slot = "morning"),
    DangerWindow("Afternoon", "14:00–16:00", startHour = 14, reminderHour = 13, reminderMinute = 45, slot = "none"),
    DangerWindow("Evening", "19:00–22:00", startHour = 19, reminderHour = 18, reminderMinute = 45, slot = "evening"),
    DangerWindow("Late night", "22:00–00:00", startHour = 22, reminderHour = 21, reminderMinute = 30, slot = "evening"),
)

internal data class DangerWindow(
    val label: String,
    val range: String,
    val startHour: Int,
    val reminderHour: Int,
    val reminderMinute: Int,
    /** Which Reminders slot can carry this window today: morning/evening/none. */
    val slot: String,
)

/** End hour on the 06:00-24:00 day line; late night ends at 24:00. */
private fun DangerWindow.endHour(): Int =
    if (label == "Late night") 24 else startHour + 2

private val TriggerSettings = listOf(
    "Alone at home", "In bed with my phone", "Scrolling feeds", "After a stressful day",
)
private val TriggerFeelings = listOf("Boredom", "Stress", "Loneliness", "Tiredness")
private val RescuePrefs = listOf(
    "Guided breathing", "Walk or movement", "Blocker first", "Reasons and journal",
)

/** Dimension levels 0..3 from the scored questions the user has answered. */
private fun dimensionLevels(answers: List<Int>): Map<Dim, Int> =
    listOf(Dim.Cue, Dim.Impulse, Dim.Mood, Dim.Routine).associateWith { dim ->
        val scores = QuizQuestions.indices
            .filter { QuizQuestions[it].dim == dim && it < answers.size }
            .map { QuizQuestions[it].options[answers[it].coerceIn(0, 3)].score }
        if (scores.isEmpty()) 0 else scores.average().roundToInt().coerceIn(0, 3)
    }

/** 8-answer form Logic understands, aggregated from all 18 answers. */
private fun aggregatedAnswers(answers: List<Int>): List<Int> {
    val levels = dimensionLevels(answers)
    val cue = levels[Dim.Cue] ?: 0
    val impulse = levels[Dim.Impulse] ?: 0
    val mood = levels[Dim.Mood] ?: 0
    val routine = levels[Dim.Routine] ?: 0
    return listOf(cue, impulse, mood, routine, cue, impulse, mood, routine)
}

private fun profileChoice(answers: List<Int>, questionIndex: Int, choices: List<String>): String? =
    answers.getOrNull(questionIndex)?.let { choices.getOrNull(it) }

/** Encoded plan line persisted in reasons until Profile gains real fields. */
private fun planReasonLine(answers: List<Int>): String? {
    val danger = profileChoice(answers, 8, DangerWindows.map { it.label })
    val setting = profileChoice(answers, 9, TriggerSettings)
    val feeling = profileChoice(answers, 10, TriggerFeelings)
    val rescue = profileChoice(answers, 17, RescuePrefs)
    if (danger == null && setting == null && feeling == null && rescue == null) return null
    return "Plan: danger=${danger ?: "-"}; setting=${setting ?: "-"}; " +
        "feeling=${feeling ?: "-"}; rescue=${rescue ?: "-"}"
}

internal data class PlanProfile(
    val dangerLabel: String?,
    val setting: String?,
    val feeling: String?,
    val rescue: String?,
)

internal fun parsePlanProfile(reasons: List<String>): PlanProfile {
    val line = reasons.firstOrNull { it.startsWith("Plan:") } ?: return PlanProfile(null, null, null, null)
    fun field(key: String): String? =
        line.substringAfter("$key=", "").substringBefore(";").trim()
            .takeIf { it.isNotEmpty() && it != "-" }
    return PlanProfile(field("danger"), field("setting"), field("feeling"), field("rescue"))
}

internal fun dangerWindowFor(label: String?): DangerWindow? =
    DangerWindows.firstOrNull { it.label == label }

private fun remindersForDanger(window: DangerWindow?): Reminders = when (window?.slot) {
    "morning" -> Reminders(
        morningEnabled = true, morningHour = window.reminderHour, morningMinute = window.reminderMinute,
        eveningEnabled = true, eveningHour = 21, eveningMinute = 0,
    )
    "evening" -> Reminders(
        morningEnabled = true, morningHour = 8, morningMinute = 0,
        eveningEnabled = true, eveningHour = window.reminderHour, eveningMinute = window.reminderMinute,
    )
    // Afternoon has no slot in the current Reminders model; keep the two
    // standard check-ins and say so plainly in the contract copy.
    else -> Reminders()
}

private fun clock(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

private fun levelWord(level: Int): String =
    listOf("low", "some", "strong", "very strong")[level.coerceIn(0, 3)]

/** Quiz progress as a stem: 18 tick nodes on a hairline, with a wider
 *  break where a section ends (pattern / your day / your support), so the
 *  line reads as three stretches of the day, not a loading bar. */
@Composable
private fun GrowthStem(current: Int, total: Int) {
    val scheme = MaterialTheme.colorScheme
    // Node positions in stem units; a section break costs one extra unit.
    val positions = remember(total) {
        var unit = 0f
        List(total) { i ->
            val here = unit
            unit += 1f + if (i == 7 || i == 13) 1f else 0f
            here
        }
    }
    val span = positions.last().coerceAtLeast(1f)
    val progress by animateFloatAsState(
        targetValue = positions[current.coerceIn(0, total - 1)] / span,
        animationSpec = tween(durationMillis = CanopyMotion.enterMs, easing = EaseOut),
        label = "quizStem",
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clearAndSetSemantics {
                contentDescription = "Question ${current + 1} of $total"
            },
    ) {
        val y = size.height / 2f
        drawLine(
            color = scheme.outlineVariant,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = scheme.onBackground,
            start = Offset(0f, y),
            end = Offset(size.width * progress.coerceIn(0f, 1f), y),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
        for (i in 0 until total) {
            val x = size.width * positions[i] / span
            val done = i < current
            val here = i == current
            drawCircle(
                color = when {
                    here -> scheme.primary
                    done -> scheme.onBackground
                    else -> scheme.outlineVariant
                },
                radius = if (here) 4.dp.toPx() else 2.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Onboarding: cover -> 18 questions -> your words -> the contract
// ---------------------------------------------------------------------------

private enum class OnboardingPhase { Welcome, Quiz, Reasons, Plan }

@Composable
fun OnboardingScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var phaseName by rememberSaveable { mutableStateOf(OnboardingPhase.Welcome.name) }
    val phase = OnboardingPhase.valueOf(phaseName)
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    // Answers encoded as CSV so they survive process death via rememberSaveable.
    var answersCsv by rememberSaveable { mutableStateOf("") }
    val answers: List<Int> = remember(answersCsv) {
        if (answersCsv.isEmpty()) emptyList()
        else answersCsv.split(",").mapNotNull { it.toIntOrNull() }
    }
    var name by rememberSaveable { mutableStateOf("") }
    var reason1 by rememberSaveable { mutableStateOf("") }
    var reason2 by rememberSaveable { mutableStateOf("") }
    var reason3 by rememberSaveable { mutableStateOf("") }
    var letter by rememberSaveable { mutableStateOf("") }
    var dangerReminderOn by rememberSaveable { mutableStateOf(true) }

    fun userReasons(): List<String> =
        listOf(reason1, reason2, reason3).map { it.trim() }.filter { it.isNotEmpty() }

    fun finish() {
        val planLine = planReasonLine(answers)
        vm.completeOnboarding(
            name.trim(),
            userReasons() + listOfNotNull(planLine),
            letter.trim(),
            aggregatedAnswers(answers),
        )
        if (dangerReminderOn) {
            val window = dangerWindowFor(profileChoice(answers, 8, DangerWindows.map { it.label }))
            vm.setReminders(remindersForDanger(window))
        }
        nav(Route.Today)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 128.dp),
        ) {
            when (phase) {
                OnboardingPhase.Welcome -> {
                    Meta("Canopy · offline · no account · nothing leaves this phone")
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Know your hardest hour, plan around it",
                        style = HeadlineSerifStyle,
                        color = scheme.onBackground,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Urges keep hours. Eighteen questions find yours, " +
                            "then the contract, the tree and SOS are all " +
                            "timed around it",
                        style = SubheadStyle,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Meta("A day on Canopy")
                            Spacer(Modifier.height(8.dp))
                            Hairline()
                            TimetableRow("08:00", "Morning plan, one exercise")
                            Hairline()
                            TimetableRow(
                                "??:??",
                                "Your danger window, named in question 9",
                                danger = true,
                            )
                            Hairline()
                            TimetableRow("21:00", "Check-in: mood, tempted, when, why")
                            Hairline()
                        }
                        Spacer(Modifier.width(16.dp))
                        LifeTree(
                            stage = 1,
                            growth = 0.25f,
                            modifier = Modifier
                                .width(112.dp)
                                .height(128.dp)
                                .semantics {
                                    contentDescription =
                                        "Your Life Tree, a young sprout. It grows with " +
                                            "clean days and urges ridden out"
                                },
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "About 3 minutes. Canopy is a self-help companion, " +
                            "not medical treatment. If you are in crisis, " +
                            "contact local emergency services or a trusted " +
                            "person right away.",
                        style = SecondaryStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }

                OnboardingPhase.Quiz -> {
                    val index = questionIndex.coerceIn(0, QuizQuestions.lastIndex)
                    val question = QuizQuestions[index]
                    BackRow(question.section) {
                        if (index == 0) phaseName = OnboardingPhase.Welcome.name
                        else questionIndex = index - 1
                    }
                    Spacer(Modifier.height(8.dp))
                    GrowthStem(current = index, total = QuizQuestions.size)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MonoMeta("${index + 1} / ${QuizQuestions.size}")
                        Meta(
                            when (question.dim) {
                                Dim.Profile -> "goes into your contract"
                                Dim.Cue -> "sets day 1 friction"
                                Dim.Impulse -> "sets SOS distance"
                                Dim.Mood -> "sets the wind-down"
                                Dim.Routine -> "sets the routine swap"
                            },
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(
                        question.prompt,
                        style = TitleSerifStyle,
                        color = scheme.onBackground,
                    )
                    val sectionNote = when (index) {
                        0 -> "Answer for a typical week, not your best week"
                        8 -> "Now the hours. These answers time the whole contract"
                        14 -> "Last stretch: what support is already in place"
                        else -> null
                    }
                    if (sectionNote != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            sectionNote,
                            style = SecondaryStyle,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Hairline()
                    question.options.forEachIndexed { optionIndex, option ->
                        val isSelected = answers.getOrNull(index) == optionIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (isSelected) scheme.surfaceVariant else Color.Transparent,
                                )
                                .clickable(role = Role.RadioButton) {
                                    val updated = answers.toMutableList()
                                    while (updated.size <= index) updated.add(0)
                                    updated[index] = optionIndex
                                    answersCsv = updated.joinToString(",")
                                    if (index < QuizQuestions.lastIndex) {
                                        questionIndex = index + 1
                                    } else {
                                        phaseName = OnboardingPhase.Reasons.name
                                    }
                                }
                                .semantics {
                                    selected = isSelected
                                    contentDescription =
                                        "Answer ${optionIndex + 1}: ${option.label}" +
                                            if (isSelected) ". Selected" else ""
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Ring mark, same motif as the SOS breath ring.
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) scheme.primary else Color.Transparent,
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) {
                                            scheme.primary
                                        } else {
                                            scheme.outlineVariant
                                        },
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(
                                option.label,
                                style = if (isSelected) BodyMediumStyle else BodyStyle,
                                color = scheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Hairline(insetStart = 44)
                    }
                }

                OnboardingPhase.Reasons -> {
                    BackRow("Your support") {
                        questionIndex = QuizQuestions.lastIndex
                        phaseName = OnboardingPhase.Quiz.name
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Clauses, in your words",
                        style = TitleSerifStyle,
                        color = scheme.onBackground,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "SOS reads these back word for word inside your " +
                            "danger window. Write for that hour, in bed or " +
                            "alone, not for how you feel answering questions.",
                        style = BodyStyle,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    CanopyTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Your name, optional",
                        placeholder = "What the contract should call you",
                        helper = "Sits under the signature line, and on Today",
                    )
                    Spacer(Modifier.height(16.dp))
                    CanopyTextField(
                        value = reason1,
                        onValueChange = { reason1 = it },
                        label = "Clause 1",
                        placeholder = "At 22:00 I want to be asleep, not scrolling",
                        helper = "Read back first in SOS, before the breathing",
                    )
                    Spacer(Modifier.height(16.dp))
                    CanopyTextField(
                        value = reason2,
                        onValueChange = { reason2 = it },
                        label = "Clause 2",
                        placeholder = "Mornings are mine again when the night is clean",
                        helper = "Read back second, while the wave peaks",
                    )
                    Spacer(Modifier.height(16.dp))
                    CanopyTextField(
                        value = reason3,
                        onValueChange = { reason3 = it },
                        label = "Clause 3",
                        placeholder = "One urge ridden out is a ring on the tree",
                        helper = "Read back last, before you pick an action",
                    )
                    Spacer(Modifier.height(16.dp))
                    CanopyTextField(
                        value = letter,
                        onValueChange = { letter = it },
                        label = "Letter to future you",
                        placeholder = "Future me, it is late and this will pass by morning",
                        helper = "Read back in SOS under the clauses, signed with today's date",
                        singleLine = false,
                        minLines = 4,
                    )
                }

                OnboardingPhase.Plan -> {
                    val aggregated = remember(answersCsv) { aggregatedAnswers(answers) }
                    val score = Logic.quizScore(aggregated)
                    val pattern = Logic.quizPattern(aggregated)
                    val levels = dimensionLevels(answers)
                    val danger = dangerWindowFor(
                        profileChoice(answers, 8, DangerWindows.map { it.label }),
                    )
                    val setting = profileChoice(answers, 9, TriggerSettings)
                    val feeling = profileChoice(answers, 10, TriggerFeelings)
                    val rescue = profileChoice(answers, 17, RescuePrefs)
                    val todayLabel = remember {
                        LocalDate.now().format(
                            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
                        )
                    }
                    val statement = buildString {
                        if (danger != null) {
                            append(
                                "I am most at risk between " +
                                    "${clock(danger.startHour, 0)} and " +
                                    "${clock(danger.endHour() % 24, 0)}",
                            )
                        } else {
                            append("I have not named a danger window yet, so the plan watches the evening")
                        }
                        if (setting != null) {
                            append(
                                ", usually " + when (setting) {
                                    "Scrolling feeds" -> "scrolling feeds"
                                    else -> setting.replaceFirstChar { it.lowercase() }
                                },
                            )
                        }
                        if (feeling != null) {
                            append(", when ${feeling.lowercase()} hits")
                        }
                        append(". ")
                        if (rescue != null) {
                            append(
                                "My first move is " +
                                    rescue.replaceFirstChar { it.lowercase() } + ".",
                            )
                        } else {
                            append("My first move is SOS, one tap away.")
                        }
                    }

                    BackRow("Your reasons") {
                        phaseName = OnboardingPhase.Reasons.name
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Meta("Your contract")
                        MonoMeta("$todayLabel · day 1")
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        statement,
                        style = TitleSerifStyle,
                        color = scheme.onBackground,
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LifeTree(
                            stage = 0,
                            growth = 0.08f,
                            modifier = Modifier
                                .width(80.dp)
                                .height(80.dp)
                                .semantics {
                                    contentDescription =
                                        "Your Life Tree seedling, planted today. Stage 1 of 6"
                                },
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                name.trim().ifBlank { "Day 1 you" },
                                style = QuoteStyle,
                                color = scheme.onBackground,
                            )
                            Spacer(Modifier.height(4.dp))
                            Meta("Signed $todayLabel, seedling planted")
                            Spacer(Modifier.height(4.dp))
                            Meta("Pattern from your answers: $pattern")
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Hairline()
                    NumberedRow(
                        number = "1",
                        title = "Before ${danger?.range ?: "the evening"}: friction first",
                        meta = "cues ${levelWord(levels[Dim.Cue] ?: 0)}",
                        detail = when (levels[Dim.Cue]) {
                            0, 1 -> "Friction already works for you, so the blocker list stays short"
                            2 -> "Blocker on before ${danger?.range ?: "the evening"}, every day"
                            else -> "Blocker on, apps logged out, phone charges outside the bedroom"
                        },
                    )
                    NumberedRow(
                        number = "2",
                        title = "Inside the window: pause, then choose",
                        meta = "impulse ${levelWord(levels[Dim.Impulse] ?: 0)}",
                        detail = when (levels[Dim.Impulse]) {
                            0, 1 -> "You can usually pause, so SOS is rehearsed while calm to keep it that way"
                            2 -> "SOS sits one tap from Today, and the first breath is rehearsed"
                            else -> "SOS, freeze protection and a same-day reset path are front-loaded"
                        },
                    )
                    NumberedRow(
                        number = "3",
                        title = "After the window: sleep and mood",
                        meta = "mood ${levelWord(levels[Dim.Mood] ?: 0)}",
                        detail = when (levels[Dim.Mood]) {
                            0, 1 -> "Mood is not the main driver, so evenings stay light"
                            2 -> "A wind-down that is not the habit, plus a mood check-in each night"
                            else -> "Sleep is the battleground, so the wind-down comes before everything else"
                        },
                    )
                    NumberedRow(
                        number = "4",
                        title = "Same time tomorrow: break the routine",
                        meta = "routine ${levelWord(levels[Dim.Routine] ?: 0)}",
                        detail = when (levels[Dim.Routine]) {
                            0, 1 -> "No fixed routine to break, so daily exercises rotate"
                            2 -> "A walk or reset at the exact time the habit usually starts"
                            else -> "The chain breaks at bedtime: the phone charges in another room"
                        },
                    )
                    // Clause 5: the reminder, as a contract row with a switch.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(32.dp)) { MonoMeta("5") }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Remind me before the window",
                                style = BodyMediumStyle,
                                color = scheme.onBackground,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                when {
                                    danger == null ->
                                        "Morning plan at 08:00, evening check-in at 21:00"
                                    danger.slot == "none" ->
                                        "Afternoon has no reminder slot yet, so you get " +
                                            "08:00 and 21:00 check-ins. Today still marks " +
                                            "your ${danger.range} window"
                                    else ->
                                        "A nudge at ${clock(danger.reminderHour, danger.reminderMinute)}, " +
                                            "before ${danger.range}"
                                },
                                style = SecondaryStyle,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = dangerReminderOn,
                            onCheckedChange = { dangerReminderOn = it },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription =
                                        "Danger window reminder, " +
                                            if (dangerReminderOn) "on" else "off"
                                },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary,
                                uncheckedThumbColor = scheme.onSurfaceVariant,
                                uncheckedTrackColor = scheme.surfaceVariant,
                                uncheckedBorderColor = scheme.outlineVariant,
                            ),
                        )
                    }
                    Hairline(insetStart = 32)

                    if (userReasons().isNotEmpty() || letter.isNotBlank()) {
                        Spacer(Modifier.height(32.dp))
                        SectionHead("Your clauses, kept word for word")
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .heightIn(min = 48.dp)
                                    .background(scheme.onSurfaceVariant),
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                userReasons().forEach { reason ->
                                    Text(
                                        reason,
                                        style = QuoteStyle,
                                        color = scheme.onBackground,
                                    )
                                }
                                if (letter.isNotBlank()) {
                                    Text(
                                        letter.trim(),
                                        style = BodyStyle,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                    SectionHead("A normal day, by the clock")
                    Spacer(Modifier.height(8.dp))
                    Hairline()
                    TimetableRow("08:00", "Morning plan and exercises")
                    Hairline()
                    TimetableRow(
                        danger?.let { clock(it.reminderHour, it.reminderMinute) } ?: "18:45",
                        "Friction on, phone placed, rescue ready",
                    )
                    Hairline()
                    TimetableRow(
                        danger?.range ?: "evening",
                        "Danger window: SOS, breathe, surf, act",
                        danger = true,
                    )
                    Hairline()
                    TimetableRow("21:00", "Check-in: mood, tempted, when, why")
                    Hairline()
                    Spacer(Modifier.height(16.dp))
                    Meta(
                        "Support score $score of 100 from ${answers.size} answers · " +
                            "sets how much day 1 front-loads, not a label or a diagnosis",
                    )
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            BottomBar {
                when (phase) {
                    OnboardingPhase.Welcome -> {
                        PrimaryButton(
                            text = "Answer 18 questions",
                            onClick = { phaseName = OnboardingPhase.Quiz.name },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextAction("Explore demo data", onClick = {
                                vm.skipOnboardingDemo()
                                nav(Route.Today)
                            })
                            TextAction("Skip questions", onClick = { finish() })
                        }
                    }
                    OnboardingPhase.Quiz -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextAction("Skip the rest", onClick = { finish() })
                            Meta("Tap an answer to continue")
                        }
                    }
                    OnboardingPhase.Reasons -> {
                        PrimaryButton(
                            text = "See your contract",
                            onClick = { phaseName = OnboardingPhase.Plan.name },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            TextAction("Skip for now", onClick = {
                                phaseName = OnboardingPhase.Plan.name
                            })
                        }
                    }
                    OnboardingPhase.Plan -> {
                        PrimaryButton(
                            text = "Start day 1",
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            TextAction("Use demo data", onClick = {
                                vm.skipOnboardingDemo()
                                nav(Route.Today)
                            })
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Today: the day line, one clause, one next action, then the ledger
// ---------------------------------------------------------------------------

private fun AppState.sosWins(): Int =
    sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }

private fun AppState.doneTodayIds(): Set<String> {
    val prefix = "${LocalDate.now()}:"
    return completedExercises
        .filter { it.startsWith(prefix) }
        .map { it.removePrefix(prefix) }
        .toSet()
}

/**
 * Streak freeze balance, derived statelessly: earn 1 per 3 SOS wins and
 * 1 per 250 mind points, hold at most 3. Consumption is a journal entry
 * titled "Streak freeze used", written by the reset flow below.
 */
private fun AppState.freezeAvailable(): Int {
    val earned = sosWins() / 3 + profile.mindPoints / 250
    val used = journal.count { it.title.startsWith("Streak freeze used") }
    return (earned - used).coerceIn(0, 3)
}

private fun AppState.freezeProgressNote(): String {
    val winsToNext = 3 - (sosWins() % 3)
    val pointsToNext = 250 - (profile.mindPoints % 250)
    return "Earn the next freeze with $winsToNext more SOS " +
        (if (winsToNext == 1) "win" else "wins") +
        ", or $pointsToNext more mind points. You hold at most 3."
}

private data class AdaptiveTask(
    val title: String,
    val detail: String,
    val actionLabel: String,
    val route: Route,
)

private enum class DangerStatus { InWindow, Soon, LaterToday, Passed }

private fun dangerStatus(window: DangerWindow, now: LocalTime): DangerStatus {
    val hour = now.hour
    return when {
        hour in window.startHour until window.endHour() -> DangerStatus.InWindow
        hour == window.startHour - 1 || hour == window.startHour - 2 -> DangerStatus.Soon
        hour < window.startHour -> DangerStatus.LaterToday
        else -> DangerStatus.Passed
    }
}

private fun minutesUntil(window: DangerWindow, now: LocalTime): Int =
    (window.startHour * 60) - (now.hour * 60 + now.minute)

private fun durationLabel(minutes: Int): String = when {
    minutes <= 0 -> "now"
    minutes < 60 -> "in $minutes min"
    minutes % 60 == 0 -> "in ${minutes / 60} h"
    else -> "in ${minutes / 60} h ${minutes % 60} min"
}

/** Exact span for the hero line: "4 h 12 min", "38 min", "2 h". */
private fun exactSpan(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    return when {
        safe < 60 -> "$safe min"
        safe % 60 == 0 -> "${safe / 60} h"
        else -> "${safe / 60} h ${safe % 60} min"
    }
}

private val MoodWords = listOf("rough", "low", "okay", "good", "great")

/**
 * The day line: 06:00 to 24:00 as an arc over the tree. Hairline track,
 * elapsed day in text color, danger window in the one accent, now as a
 * filled dot. Every mark is real: the clock and the user's own window.
 */
@Composable
private fun DangerArc(
    danger: DangerWindow?,
    status: DangerStatus?,
    now: LocalTime,
    description: String,
) {
    val scheme = MaterialTheme.colorScheme
    val nowFraction = ((now.hour + now.minute / 60f) - 6f) / 18f
    val animatedNow by animateFloatAsState(
        targetValue = nowFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = CanopyMotion.enterMs, easing = EaseOut),
        label = "dayLine",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = minOf(size.width / 2f - 16.dp.toPx(), size.height - 24.dp.toPx())
            val center = Offset(size.width / 2f, size.height - 8.dp.toPx())
            val arcSize = Size(radius * 2f, radius * 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            fun fraction(hour: Float): Float = ((hour - 6f) / 18f).coerceIn(0f, 1f)
            // Track: the whole waking day, quiet.
            drawArc(
                color = scheme.outlineVariant,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
            )
            // Elapsed: the part of the day already lived.
            if (animatedNow > 0f) {
                drawArc(
                    color = scheme.onBackground,
                    startAngle = 180f,
                    sweepAngle = 180f * animatedNow,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Danger window: the one accent, thicker, meaning act here.
            if (danger != null) {
                val start = fraction(danger.startHour.toFloat())
                val end = fraction(danger.endHour().toFloat())
                drawArc(
                    color = scheme.primary,
                    startAngle = 180f + 180f * start,
                    sweepAngle = 180f * (end - start),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Now: a filled dot on the line, accent only inside the window.
            val angle = Math.toRadians((180f + 180f * animatedNow).toDouble())
            val dot = Offset(
                center.x + radius * cos(angle).toFloat(),
                center.y + radius * sin(angle).toFloat(),
            )
            drawCircle(
                color = scheme.background,
                radius = 8.dp.toPx(),
                center = dot,
            )
            drawCircle(
                color = if (status == DangerStatus.InWindow) {
                    scheme.primary
                } else {
                    scheme.onBackground
                },
                radius = 4.dp.toPx(),
                center = dot,
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonoMeta("06:00")
        MonoMeta(
            when {
                danger == null -> "no danger window on the line yet"
                status == DangerStatus.InWindow -> "danger ${danger.range} · you are in it"
                status == DangerStatus.Passed -> "danger ${danger.range} · behind you"
                else -> "danger ${danger.range}"
            },
            color = if (status == DangerStatus.InWindow || status == DangerStatus.Soon) {
                scheme.primary
            } else {
                scheme.onSurfaceVariant
            },
        )
        MonoMeta("24:00")
    }
}

@Composable
fun TodayScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = state.sosWins()
    val stage = Logic.treeStage(streak, wins)
    val growth = Logic.treeGrowth(streak, wins)
    val rewired = Logic.rewiredOverall(state, today)
    val name = state.profile.name.trim()
    val plan = remember(state.profile.reasons) { parsePlanProfile(state.profile.reasons) }
    val danger = dangerWindowFor(plan.dangerLabel)
    val now = LocalTime.now()
    val status = danger?.let { dangerStatus(it, now) }
    val todayCheckIn = state.checkIns.firstOrNull { it.dateEpochDay == today }
    val yesterday = state.checkIns.firstOrNull { it.dateEpochDay == today - 1 }
    val doneIds = state.doneTodayIds()
    val freeze = state.freezeAvailable()
    val firstReason = state.profile.reasons
        .firstOrNull { it.isNotBlank() && !it.startsWith("Plan:") }
        ?.trim()
    val dateLabel = remember(today) {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
    }
    // References, computed from the user's own rows — never invented.
    val weekMillis = 7L * 24 * 60 * 60 * 1000
    val nowMillis = System.currentTimeMillis()
    val winsThisWeek = state.sosSessions.count {
        (it.outcome == "rode" || it.outcome == "rode_out") &&
            it.timestampMillis > nowMillis - weekMillis
    }
    val winsLastWeek = state.sosSessions.count {
        (it.outcome == "rode" || it.outcome == "rode_out") &&
            it.timestampMillis in (nowMillis - 2 * weekMillis)..(nowMillis - weekMillis)
    }
    val checkInsThisWeek = state.checkIns.count { it.dateEpochDay > today - 7 }
    val checkInsLastWeek = state.checkIns.count { it.dateEpochDay in (today - 14)..(today - 7) }

    // Exercises: deterministic daily picks + one pattern-matched extra.
    // Every exercise is open and toggleable in this build.
    val exercises = remember(state.content, today, state.profile.pattern) {
        val base = Logic.exercisesForToday(state.content, today)
        val preferred = when (state.profile.pattern) {
            "Cue-driven" -> listOf("environment", "mindfulness")
            "Mood-led" -> listOf("mindfulness", "reflection")
            "Impulse-led" -> listOf("movement", "mindfulness")
            "Routine-led" -> listOf("movement", "environment")
            else -> listOf("mindfulness", "movement")
        }
        val extra = state.content.exercises.firstOrNull {
            it !in base && it.category in preferred
        }
        (base + listOfNotNull(extra)).distinctBy { it.id }.take(4)
    }
    val firstOpenExercise = exercises.firstOrNull { it.id !in doneIds }
    val affirmation = remember(state.content, today) {
        Logic.affirmationOfDay(state.content, today)?.text
            ?: "You do not have to win forever. Just this evening."
    }

    // The hero answers two questions only: how long until the hard
    // hour, and what did I promise myself for it. Everything below the
    // arc is the ledger that backs those two lines up.
    val rescueLabel = plan.rescue?.replaceFirstChar { it.lowercase() }
    val heroLine = when {
        danger == null -> "No danger window on file yet"
        status == DangerStatus.InWindow -> {
            val left = danger.endHour() * 60 - (now.hour * 60 + now.minute)
            "Inside ${danger.range}, ${exactSpan(left)} left"
        }
        status == DangerStatus.Passed -> "${danger.range} is behind you"
        else -> "${exactSpan(minutesUntil(danger, now))} to ${clock(danger.startHour, 0)}"
    }
    val clause = when {
        danger == null ->
            "Today runs on the standard 08:00 and 21:00 check-ins, " +
                "and SOS stays pinned below. Tonight's check-in names " +
                "the hour it bit, if it does"
        status == DangerStatus.InWindow ->
            "This is the window your contract was written for. " +
                "First move: ${rescueLabel ?: "SOS, pinned below"}"
        status == DangerStatus.Soon ->
            "Your contract for ${danger.range}: ${rescueLabel ?: "SOS first"}. " +
                "Set the friction now, while it is cheap"
        status == DangerStatus.LaterToday ->
            "Quiet until then. Your contract for ${danger.range}: " +
                (rescueLabel ?: "SOS first, phone in another room")
        else ->
            "Log tonight at 21:00 and tomorrow's line starts from " +
                "what actually happened in ${danger.range}"
    }

    // Next action: the single most useful tap right now. When it is SOS,
    // the shell's pinned SOS button is the decision and no row is shown.
    val (nextActionLabel, nextActionRoute) = when {
        status == DangerStatus.InWindow ->
            "SOS" to Route.Sos
        status == DangerStatus.Soon ->
            "Set friction before ${clock(danger!!.startHour, 0)}" to Route.Blocker
        todayCheckIn == null && now.hour >= 17 ->
            "Check in for today" to Route.CheckIn
        firstOpenExercise != null ->
            "Next exercise: ${firstOpenExercise.title}, ${firstOpenExercise.minutes} min" to Route.Today
        todayCheckIn == null ->
            "Check in, 2 minutes" to Route.CheckIn
        else -> "Read today's affirmation" to Route.Affirmations
    }

    // Adaptive plan from quiz pattern + yesterday + danger window.
    val adaptiveTasks = remember(state.profile.pattern, yesterday, plan, status) {
        val tasks = mutableListOf<AdaptiveTask>()
        when (state.profile.pattern) {
            "Cue-driven" -> tasks += AdaptiveTask(
                "Friction before ${danger?.range ?: "the evening"}",
                "Your answers say cues and easy access drive urges" +
                    (plan.setting?.let { ", usually ${it.lowercase()}" } ?: "") +
                    ". Check the blocker list is on before the window opens.",
                "Open blocker", Route.Blocker,
            )
            "Mood-led" -> tasks += AdaptiveTask(
                "A wind-down that is not the habit",
                "Your answers say mood and sleep drive urges. Ten slow " +
                    "breaths now beat willpower at ${danger?.range ?: "night"}.",
                "Open breathing", Route.Breathing,
            )
            "Impulse-led" -> tasks += AdaptiveTask(
                "Rehearse the first 60 seconds",
                "Your answers say urges move fast. Walk through SOS once " +
                    "while calm, so the first breath is automatic when it counts.",
                "Open SOS", Route.Sos,
            )
            "Routine-led" -> tasks += AdaptiveTask(
                "Replace the fixed slot",
                "Your answers say routine drives urges. Put a walk at the " +
                    "exact time the habit usually starts, ${danger?.range ?: "evening"}.",
                "Open fitness resets", Route.Fitness,
            )
            else -> tasks += AdaptiveTask(
                "One short lesson",
                "Steady ground. A 5-minute lesson keeps the pattern " +
                    "visible before it becomes a problem.",
                "Open Learn", Route.Learn,
            )
        }
        when {
            yesterday == null -> tasks += AdaptiveTask(
                "No check-in yesterday",
                "Today's plan runs on your answers alone. Tonight's " +
                    "check-in, mood and tempted and when and why, makes " +
                    "tomorrow's plan personal.",
                "Check in tonight", Route.CheckIn,
            )
            yesterday.tempted -> tasks += AdaptiveTask(
                "Yesterday: tempted ${yesterday.whenLabel.ifBlank { "during the day" }}" +
                    if (yesterday.whyLabel.isNotBlank()) {
                        ", ${yesterday.whyLabel.lowercase()}"
                    } else {
                        ""
                    },
                "Same setup today? Decide the counter-move now, while it " +
                    "is cheap: friction on, rescue picked, phone placed.",
                "Open blocker", Route.Blocker,
            )
            yesterday.mood <= 2 -> tasks += AdaptiveTask(
                "Yesterday was a ${MoodWords[(yesterday.mood - 1).coerceIn(0, 4)]} day",
                "Low mood raises tonight's risk. Keep today gentle: " +
                    "walk, food, earlier wind-down. No heroics required.",
                "Open breathing", Route.Breathing,
            )
            yesterday.mood >= 4 -> tasks += AdaptiveTask(
                "Yesterday was a ${MoodWords[(yesterday.mood - 1).coerceIn(0, 4)]} day",
                "Bank it: write one line about what worked, so a hard " +
                    "day can borrow it later.",
                "Open journal", Route.Journal,
            )
            else -> tasks += AdaptiveTask(
                "Yesterday logged, mood ${yesterday.mood} of 5",
                "Steady. Tonight's check-in keeps the pattern honest.",
                "Update check-in", Route.CheckIn,
            )
        }
        if (danger != null && status != DangerStatus.Passed) {
            tasks += AdaptiveTask(
                when (status) {
                    DangerStatus.InWindow -> "In your danger window now, ${danger.range}"
                    DangerStatus.Soon -> "Danger window starts ${clock(danger.startHour, 0)}"
                    else -> "Danger window today, ${danger.range}"
                },
                when (status) {
                    DangerStatus.InWindow ->
                        "This is the hour the contract was written for. " +
                            "SOS first, phone in another room second."
                    DangerStatus.Soon ->
                        "Set up now: blocker on, phone charging spot " +
                            "chosen, ${rescueLabel ?: "rescue"} ready."
                    else ->
                        "Nothing to do yet. Today marks it again as it gets close."
                },
                if (status == DangerStatus.InWindow) "Open SOS" else "Open blocker",
                if (status == DangerStatus.InWindow) Route.Sos else Route.Blocker,
            )
        }
        tasks
    }

    var showReset by rememberSaveable { mutableStateOf(false) }
    var showMoreToday by rememberSaveable { mutableStateOf(false) }
    var resetMessage by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var exercisesY by remember { mutableStateOf(0f) }
    val palette = MaterialTheme.canopy
    val slipCount = remember(state.sosSessions) {
        state.sosSessions.count { it.outcome == "slipped" }
    }
    val dangerIntRange = remember(danger) {
        danger?.let { it.startHour..(it.endHour() - 1).coerceAtLeast(it.startHour) }
    }
    val doneExerciseCount = doneIds.intersect(exercises.map { it.id }.toSet()).size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Top App Bar: Today + above-the-fold SOS pill ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Today",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                )
                Meta(if (name.isEmpty()) dateLabel else "$dateLabel · $name")
            }
            Surface(
                onClick = { nav(Route.Sos) },
                shape = RoundedCornerShape(50),
                color = palette.accent,
                contentColor = palette.onAccent,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .semantics { contentDescription = "SOS, ride the urge" },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Outlined.Spa,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = palette.onAccent,
                    )
                    Text(
                        "SOS",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onAccent,
                    )
                }
            }
        }

        // --- Unified Dark Hero Card: single living LifeTree arc + streak + shield ---
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.hero,
            contentColor = palette.onHero,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.onHero.copy(alpha = 0.08f),
                    ) {
                        Text(
                            "${lifeTreeStageName(stage)} · Stage ${stage + 1}/6",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onHero,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        onClick = { nav(Route.Progress) },
                        shape = RoundedCornerShape(50),
                        color = palette.onHero.copy(alpha = 0.08f),
                    ) {
                        Text(
                            "$rewired% Rewired",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = palette.accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Day $streak",
                            style = NumeralStyle,
                            color = palette.onHero,
                            modifier = Modifier.semantics {
                                contentDescription = "Day $streak of your streak"
                            },
                        )
                        Text(
                            "$streak ${if (streak == 1) "day" else "days"} clean · $wins urges ridden",
                            style = SecondaryStyle,
                            color = palette.onHeroMuted,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            heroLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (status == DangerStatus.InWindow || status == DangerStatus.Soon) {
                                palette.accent
                            } else {
                                palette.onHero.copy(alpha = 0.85f)
                            },
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LifeTree(
                        stage = stage,
                        growth = growth,
                        dangerWindow = dangerIntRange,
                        cleanDays = streak,
                        slipDays = slipCount,
                        showDayArc = true,
                        modifier = Modifier
                            .size(132.dp)
                            .semantics {
                                contentDescription =
                                    "Your Life Tree, ${lifeTreeStageName(stage)}, stage " +
                                        "${stage + 1} of 6. $streak clean days."
                            },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.onHero.copy(alpha = 0.12f)),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) {
                            nav(if (status == DangerStatus.InWindow) Route.Sos else Route.Blocker)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (danger != null) "${danger.label} shield · ${danger.range}"
                        else "Evening shield · 21:00 check-in",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onHero.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        when (status) {
                            DangerStatus.InWindow -> "In window"
                            DangerStatus.Soon -> "Arm now"
                            DangerStatus.Passed -> "Cleared"
                            else -> "Ready"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.accent,
                    )
                }
            }
        }

        // --- Grounding & Clause 1 Card ---
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Meta(if (firstReason != null) "Clause 1 · in your words" else "Evening grounding")
            Spacer(Modifier.height(8.dp))
            Text(
                "“${firstReason ?: affirmation}”",
                style = QuoteStyle,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                clause,
                style = SecondaryStyle,
                color = scheme.onSurfaceVariant,
            )
        }

        // --- Quick Check-in Card ---
        CanopyCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { nav(Route.CheckIn) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "How is today landing?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Meta(
                    if (todayCheckIn != null) "Logged · ${MoodWords[(todayCheckIn.mood - 1).coerceIn(0, 4)]}"
                    else "Evening · Pending",
                    color = if (todayCheckIn != null) palette.accent else scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MoodWords.forEachIndexed { idx, word ->
                    val moodVal = idx + 1
                    val picked = todayCheckIn?.mood == moodVal
                    Surface(
                        onClick = { nav(Route.CheckIn) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (picked) palette.accent.copy(alpha = 0.22f)
                        else scheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                word.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (picked) scheme.onSurface else scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (todayCheckIn != null) "Update check-in, mood, or triggers"
                    else "Log mood & triggers in 10 seconds",
                    style = SecondaryStyle,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (Logic.milestones(streak).any { it.first == streak && streak > 1 }) {
            CanopyCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { nav(Route.Journal) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Day $streak milestone reached. Re-read your Day-1 letter in Journal.",
                        style = BodyStyle,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // --- Today's Plan & Exercises Card ---
        CanopyCard(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { exercisesY = it.positionInParent().y },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Today's plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.surfaceVariant,
                ) {
                    Text(
                        "$doneExerciseCount of ${exercises.size} done",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (exercises.isEmpty()) {
                Text(
                    "No exercises queued yet. Open Learn for a 5-minute reset.",
                    style = BodyStyle,
                    color = scheme.onSurfaceVariant,
                )
                TextAction("Open Learn", onClick = { nav(Route.Learn) }, showArrow = true)
            } else {
                exercises.forEachIndexed { idx, exercise ->
                    val done = exercise.id in doneIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Checkbox) { vm.toggleExercise(exercise.id) }
                            .semantics {
                                selected = done
                                contentDescription =
                                    (if (done) "Mark not done: " else "Mark done: ") +
                                        exercise.title
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (done) scheme.primary else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (done) scheme.primary else scheme.outline,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                exercise.title,
                                style = BodyMediumStyle,
                                fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                                color = if (done) scheme.onSurfaceVariant else scheme.onSurface,
                                textDecoration = if (done) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${exercise.minutes} min · ${exercise.category}" +
                                    if (done) " · Done" else " · +10 pts",
                                style = SecondaryStyle,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    if (idx < exercises.lastIndex) {
                        Hairline(insetStart = 40)
                    }
                }
            }
            if (nextActionRoute != Route.Sos && nextActionRoute != Route.Today) {
                Spacer(Modifier.height(8.dp))
                Hairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button) { nav(nextActionRoute) }
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Next · $nextActionLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // --- Adaptive Focus Card ---
        if (adaptiveTasks.isNotEmpty()) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                SectionHead(
                    "Adapted for today",
                    meta = state.profile.pattern.ifBlank { "Your pattern" },
                )
                Spacer(Modifier.height(8.dp))
                Hairline()
                adaptiveTasks.forEachIndexed { i, task ->
                    NumberedRow(
                        number = "${i + 1}",
                        title = task.title,
                        detail = task.detail,
                        actionLabel = task.actionLabel,
                        onClick = { nav(task.route) },
                        emphasis = i == 0,
                    )
                }
            }
        }

        // --- Quiet Expandable Drawer: Tomorrow, Ledger, Freeze & Slips ---
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { showMoreToday = !showMoreToday },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tomorrow, stats & freeze",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                    )
                    Meta("$freeze freeze held · ${state.profile.mindPoints} mind points · $checkInsThisWeek/7 check-ins")
                }
                Icon(
                    if (showMoreToday) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (showMoreToday) "Collapse details" else "Expand details",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (showMoreToday) {
                Spacer(Modifier.height(12.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                val tomorrowFirst = remember(state.content, today) {
                    Logic.exercisesForToday(state.content, today + 1).firstOrNull()
                }
                val nextMilestone = Logic.milestones(streak).firstOrNull { !it.second }?.first
                LedgerRow(
                    "urges ridden out",
                    "$wins",
                    note = when {
                        wins == 0 -> "first one counts double, in rings"
                        winsLastWeek == 0 && winsThisWeek > 0 -> "$winsThisWeek this week"
                        else -> "$winsThisWeek this week · $winsLastWeek last week"
                    },
                )
                if (tomorrowFirst != null) {
                    LedgerRow("tomorrow's first exercise", "${tomorrowFirst.title} (${tomorrowFirst.minutes} min)")
                }
                if (nextMilestone != null) {
                    val left = nextMilestone - streak
                    LedgerRow("to $nextMilestone-day milestone", "$left ${if (left == 1) "day" else "days"}")
                }
                Spacer(Modifier.height(8.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                Text(
                    if (freeze > 0) {
                        "If you slip, a freeze keeps the counter running while logging honestly in Journal."
                    } else {
                        state.freezeProgressNote()
                    },
                    style = SecondaryStyle,
                    color = scheme.onSurfaceVariant,
                )
                if (resetMessage.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(resetMessage, style = BodyMediumStyle, color = scheme.onSurface)
                }
                if (!showReset) {
                    TextAction("I slipped", onClick = { showReset = true }, showArrow = true)
                } else {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "A slip is information, not a verdict. Your tree, wins, check-ins and journal stay intact.",
                        style = BodyStyle,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (freeze > 0) {
                        PrimaryButton(
                            text = "Use a freeze, keep day $streak",
                            onClick = {
                                vm.upsertJournal(
                                    JournalEntry(
                                        id = UUID.randomUUID().toString(),
                                        timestampMillis = System.currentTimeMillis(),
                                        title = "Streak freeze used — Day $streak kept",
                                        body = "Slipped and used a streak freeze. Counter kept at Day $streak. " +
                                            "Danger window: ${danger?.label ?: "not set"}.",
                                        kind = "journal",
                                    ),
                                )
                                resetMessage = "Freeze used. Day $streak stands, and the slip is logged in Journal."
                                showReset = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    SecondaryButton(
                        text = "Reset to day 1, keep all history",
                        onClick = {
                            vm.upsertJournal(
                                JournalEntry(
                                    id = UUID.randomUUID().toString(),
                                    timestampMillis = System.currentTimeMillis(),
                                    title = "Reset day — previous streak $streak days",
                                    body = "Slipped and reset the counter. Previous streak: $streak days, $wins urges ridden out.",
                                    kind = "journal",
                                ),
                            )
                            vm.slipReset()
                            resetMessage = "Counter reset to day 1. Previous $streak-day streak saved in Journal."
                            showReset = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextAction("Not now, still on track", onClick = { showReset = false })
                }
            }
        }
    }
}
