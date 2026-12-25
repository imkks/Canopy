package com.krish.canopy.ui.screens

/*
 * Lane Onboarding/Today/SOS — Canopy v2.
 *
 * Onboarding: 18-question quiz -> plan that visibly reflects the answers
 * (trigger profile, danger window, reasons, victory letter, tree planted).
 * Today: adaptive plan from quiz pattern + yesterday's check-in + danger
 * window, tomorrow hook, earned streak freeze, supportive relapse reset.
 *
 * Persistence notes (no schema change available to this lane):
 *  - Logic.quizScore/quizPattern only read 8 answers, so the 18 answers are
 *    aggregated into 4 dimension levels (Cue/Impulse/Mood/Routine) and
 *    passed as [cue, impulse, mood, routine, cue, impulse, mood, routine],
 *    matching Logic's dimension pairing. The displayed score/pattern are
 *    therefore exactly what completeOnboarding persists.
 *  - Danger window / trigger setting / preferred rescue have no Profile
 *    fields yet, so they are encoded in one extra reasons entry prefixed
 *    "Plan: " (parsed back by Today and Check-in) and the danger window is
 *    also mapped onto the morning/evening Reminders slots via setReminders.
 *    Coordinator: proper Profile fields would replace both encodings.
 *  - Streak freeze: earned statelessly from SOS wins + mind points;
 *    consumption is recorded as a journal entry ("Streak freeze used")
 *    via upsertJournal, so the balance survives without a schema change.
 *  - Everything is open in this build: no gates of any kind in this file.
 */

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.Reminders
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.CanopyCard
import com.krish.canopy.ui.components.EmptyState
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.components.ProgressRing
import com.krish.canopy.ui.components.SecondaryButton
import com.krish.canopy.ui.components.SectionTitle
import com.krish.canopy.ui.components.lifeTreeStageName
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
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Small private building blocks (48dp+ targets, explicit labels)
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
private fun GhostBtn(text: String, onDark: Boolean = false, onClick: () -> Unit) {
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

@Composable
private fun IconLine(icon: ImageVector, text: String, color: Color = Ink, tint: Color = Teal700) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 15.sp, lineHeight = 21.sp, color = color)
    }
}

@Composable
private fun CanopyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = minLines,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Ink,
            unfocusedTextColor = Ink,
            focusedBorderColor = Teal700,
            unfocusedBorderColor = BorderWarm,
            focusedLabelColor = Teal700,
            unfocusedLabelColor = Muted,
            focusedPlaceholderColor = Muted,
            unfocusedPlaceholderColor = Muted,
            cursorColor = Teal700,
            focusedContainerColor = SurfaceWarm,
            unfocusedContainerColor = SurfaceWarm,
        ),
    )
}

@Composable
private fun DimensionBar(label: String, level: Int, note: String) {
    // level 0..3 -> bar + plain words, never a diagnosis.
    val words = listOf("Low", "Some", "Strong", "Very strong")[level.coerceIn(0, 3)]
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(words, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Teal700)
        }
        LinearProgressIndicator(
            progress = { (level.coerceIn(0, 3) + 1) / 4f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .semantics { contentDescription = "$label pull: $words. $note" },
            color = Amber,
            trackColor = CreamDeep,
        )
        Text(note, fontSize = 13.sp, lineHeight = 18.sp, color = Muted)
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
    DangerWindow("Morning", "07:00-09:00", startHour = 7, reminderHour = 6, reminderMinute = 45, slot = "morning"),
    DangerWindow("Afternoon", "14:00-16:00", startHour = 14, reminderHour = 13, reminderMinute = 45, slot = "none"),
    DangerWindow("Evening", "19:00-22:00", startHour = 19, reminderHour = 18, reminderMinute = 45, slot = "evening"),
    DangerWindow("Late night", "22:00-00:00", startHour = 22, reminderHour = 21, reminderMinute = 30, slot = "evening"),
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
    // standard check-ins and say so honestly in the plan copy.
    else -> Reminders()
}

private fun clock(hour: Int, minute: Int): String =
    "%02d:%02d".format(hour, minute)

// ---------------------------------------------------------------------------
// Onboarding: welcome -> 18Q quiz -> reasons + letter -> plan result
// ---------------------------------------------------------------------------

private enum class OnboardingPhase { Welcome, Quiz, Reasons, Plan }

@Composable
fun OnboardingScreen(vm: AppViewModel, nav: (Route) -> Unit) {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (phase) {
            OnboardingPhase.Welcome -> {
                // The one hero surface: flat forest, tree, concrete facts.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Forest)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Eyebrow("Canopy · offline, no account", Amber)
                    Text(
                        "Answer 18 questions. Get a plan built around your hardest hour.",
                        fontSize = 30.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnDark,
                    )
                    LifeTree(
                        stage = 1,
                        growth = 0.25f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .semantics {
                                contentDescription =
                                    "Your Life Tree, a young sapling. It grows with clean days and ridden-out urges"
                            },
                    )
                    IconLine(
                        Icons.Filled.Schedule,
                        "About 3 minutes. Your danger window and triggers shape the plan.",
                        color = OnDarkMuted, tint = Amber,
                    )
                    IconLine(
                        Icons.Filled.Bolt,
                        "SOS rescue, blocker, courses and journal are all open in this build.",
                        color = OnDarkMuted, tint = Amber,
                    )
                    IconLine(
                        Icons.Filled.Lock,
                        "Everything stays on this phone. Works in airplane mode.",
                        color = OnDarkMuted, tint = Amber,
                    )
                }
                PrimaryButton(
                    text = "Plant my tree — 18 questions",
                    onClick = { phaseName = OnboardingPhase.Quiz.name },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Eco,
                )
                SecondaryButton(
                    text = "Explore with demo data",
                    onClick = {
                        vm.skipOnboardingDemo()
                        nav(Route.Today)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn("Skip questions — start now") { finish() }
                Text(
                    "Canopy is a self-help companion, not medical treatment. If you are " +
                        "in crisis, contact local emergency services or a trusted person right away.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OnboardingPhase.Quiz -> {
                val index = questionIndex.coerceIn(0, QuizQuestions.lastIndex)
                val question = QuizQuestions[index]
                BackRow("Question ${index + 1} of ${QuizQuestions.size} · ${question.section}") {
                    if (index == 0) phaseName = OnboardingPhase.Welcome.name
                    else questionIndex = index - 1
                }
                val progress by animateFloatAsState(
                    targetValue = (index + 1).toFloat() / QuizQuestions.size,
                    animationSpec = tween(durationMillis = 350),
                    label = "quizProgress",
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .semantics {
                            contentDescription =
                                "Quiz progress, question ${index + 1} of ${QuizQuestions.size}"
                        },
                    color = Amber,
                    trackColor = CreamDeep,
                )
                Eyebrow(question.section)
                Text(
                    question.prompt,
                    fontSize = 26.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    when (question.dim) {
                        Dim.Profile -> "This answer goes straight into your plan — no score, no label."
                        else -> "Honest beats hopeful here. This shapes how much support your plan front-loads."
                    },
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = Muted,
                )
                question.options.forEachIndexed { optionIndex, option ->
                    val isSelected = answers.getOrNull(index) == optionIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) CreamDeep else SurfaceWarm)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Amber else BorderWarm,
                                shape = RoundedCornerShape(16.dp),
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
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            option.label,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Teal700,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
                Text(
                    "Tap an answer to continue. Back lets you change any answer.",
                    fontSize = 13.sp,
                    color = Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn("Skip the rest — start with what I have answered") { finish() }
            }

            OnboardingPhase.Reasons -> {
                BackRow("Make it personal") {
                    questionIndex = QuizQuestions.lastIndex
                    phaseName = OnboardingPhase.Quiz.name
                }
                Eyebrow("Your reasons")
                Text(
                    "Why are you doing this?",
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    "These resurface inside SOS, in the exact moment you need them. " +
                        "Write them for your hardest evening, not for today.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Muted,
                )
                CanopyTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Your name (optional)",
                    placeholder = "What should Today call you?",
                )
                CanopyTextField(
                    value = reason1,
                    onValueChange = { reason1 = it },
                    label = "Reason 1",
                    placeholder = "Be present for my family",
                )
                CanopyTextField(
                    value = reason2,
                    onValueChange = { reason2 = it },
                    label = "Reason 2",
                    placeholder = "Reclaim my mornings and focus",
                )
                CanopyTextField(
                    value = reason3,
                    onValueChange = { reason3 = it },
                    label = "Reason 3",
                    placeholder = "Prove to myself I can finish hard things",
                )
                CanopyTextField(
                    value = letter,
                    onValueChange = { letter = it },
                    label = "Victory letter to future you",
                    placeholder = "Future me — you already survived harder nights than this one…",
                    singleLine = false,
                    minLines = 4,
                )
                PrimaryButton(
                    text = "See my plan",
                    onClick = { phaseName = OnboardingPhase.Plan.name },
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn("Skip for now — add these later") {
                    phaseName = OnboardingPhase.Plan.name
                }
            }

            OnboardingPhase.Plan -> {
                val aggregated = remember(answersCsv) { aggregatedAnswers(answers) }
                val score = Logic.quizScore(aggregated)
                val pattern = Logic.quizPattern(aggregated)
                val levels = dimensionLevels(answers)
                val danger = dangerWindowFor(
                    profileChoice(answers, 8, DangerWindows.map { it.label })
                )
                val setting = profileChoice(answers, 9, TriggerSettings)
                val feeling = profileChoice(answers, 10, TriggerFeelings)
                val rescue = profileChoice(answers, 17, RescuePrefs)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Forest)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Eyebrow("Your plan · Day 1", Amber)
                    Text(
                        if (name.isBlank()) "Your tree is planted."
                        else "${name.trim()}, your tree is planted.",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnDark,
                        textAlign = TextAlign.Center,
                    )
                    LifeTree(
                        stage = 0,
                        growth = 0.08f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .semantics {
                                contentDescription =
                                    "Your Life Tree seedling, freshly planted. Stage 1 of 6"
                            },
                    )
                    Text(
                        "Pattern: $pattern · support score $score/100",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnDark,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "The score only sets how much support your plan front-loads. " +
                            "It is not a label and not a diagnosis.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = OnDarkMuted,
                        textAlign = TextAlign.Center,
                    )
                }

                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    SectionTitle(
                        "What your answers say",
                        subtitle = "From your ${answers.size} answers — change them any time by retaking the quiz",
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DimensionBar(
                            "Cues and access", levels[Dim.Cue] ?: 0,
                            when (levels[Dim.Cue]) {
                                0, 1 -> "Friction is already working. Plan keeps the blocker list short."
                                2 -> "Plan adds friction first: blocker on before your danger window."
                                else -> "Plan starts with friction: blocker, logged-out apps, phone out of bed."
                            },
                        )
                        DimensionBar(
                            "Pause power", levels[Dim.Impulse] ?: 0,
                            when (levels[Dim.Impulse]) {
                                0, 1 -> "You can usually pause. Plan rehearses SOS so it stays that way."
                                2 -> "Plan puts SOS one tap from Today and rehearses the first breath."
                                else -> "Plan front-loads SOS, freeze protection and a same-day reset path."
                            },
                        )
                        DimensionBar(
                            "Mood and sleep", levels[Dim.Mood] ?: 0,
                            when (levels[Dim.Mood]) {
                                0, 1 -> "Mood is not the main driver. Plan keeps evenings light."
                                2 -> "Plan adds a wind-down that is not the habit, plus mood check-ins."
                                else -> "Plan treats sleep and mood as the battleground: wind-down first."
                            },
                        )
                        DimensionBar(
                            "Routine pull", levels[Dim.Routine] ?: 0,
                            when (levels[Dim.Routine]) {
                                0, 1 -> "No strong routine to break. Plan varies your daily exercises."
                                2 -> "Plan replaces the fixed slot with a walk or reset at the same time."
                                else -> "Plan breaks the chain at bedtime: phone charges elsewhere."
                            },
                        )
                    }
                }

                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    SectionTitle("Your trigger profile")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (danger != null) {
                            IconLine(
                                Icons.Filled.Schedule,
                                "Danger window: ${danger.label.lowercase()} (${danger.range}). " +
                                    "Today will warn you before it starts.",
                            )
                        }
                        if (setting != null || feeling != null) {
                            IconLine(
                                Icons.Filled.Psychology,
                                "Usual setup: ${listOfNotNull(setting, feeling?.lowercase()).joinToString(", ")}. " +
                                    "Check-ins will track exactly this.",
                            )
                        }
                        if (rescue != null) {
                            IconLine(
                                Icons.Filled.Bolt,
                                "First rescue: ${rescue.lowercase()}. SOS opens with this in mind.",
                            )
                        }
                        if (danger == null && setting == null && feeling == null && rescue == null) {
                            Text(
                                "You skipped the profile questions, so the plan uses the " +
                                    "standard evening danger window. Retake the quiz from " +
                                    "Profile whenever you want it personal.",
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = Teal700,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Remind me before my danger window",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                            )
                            Text(
                                when {
                                    danger == null ->
                                        "Morning plan at 08:00, evening check-in at 21:00."
                                    danger.slot == "none" ->
                                        "Afternoon has no reminder slot yet, so you get " +
                                            "08:00 and 21:00 check-ins. Today still flags " +
                                            "your ${danger.range} window in the app."
                                    else ->
                                        "Nudge at ${clock(danger.reminderHour, danger.reminderMinute)}, " +
                                            "before ${danger.range}. Android may ask about " +
                                            "notifications after your first check-in."
                                },
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = Muted,
                            )
                        }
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
                                checkedThumbColor = Forest,
                                checkedTrackColor = Amber,
                                uncheckedThumbColor = SurfaceWarm,
                                uncheckedTrackColor = CreamDeep,
                            ),
                        )
                    }
                }

                if (userReasons().isNotEmpty() || letter.isNotBlank()) {
                    CanopyCard(modifier = Modifier.fillMaxWidth()) {
                        Eyebrow("Kept safe for hard moments")
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            userReasons().forEach { reason ->
                                IconLine(Icons.Filled.Favorite, reason)
                            }
                            if (letter.isNotBlank()) {
                                Text(
                                    "“${letter.trim()}”",
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = Muted,
                                )
                            }
                        }
                    }
                }

                CanopyCard(modifier = Modifier.fillMaxWidth()) {
                    SectionTitle("Your daily loop", subtitle = "Everything open, nothing held back")
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconLine(Icons.Filled.Spa, "Morning: affirmation and today's exercises")
                        IconLine(
                            Icons.Filled.Schedule,
                            "Before ${danger?.range ?: "your danger window"}: friction on, phone placed, rescue ready",
                        )
                        IconLine(Icons.Filled.Bolt, "Urge: SOS in one tap — breathe, surf, remember, act")
                        IconLine(Icons.Filled.EditNote, "Evening: check-in — mood, tempted, when and why")
                    }
                }

                PrimaryButton(
                    text = "Start Day 1",
                    onClick = { finish() },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Eco,
                )
                SecondaryButton(
                    text = "Explore with demo data instead",
                    onClick = {
                        vm.skipOnboardingDemo()
                        nav(Route.Today)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn("Back to my reasons") { phaseName = OnboardingPhase.Reasons.name }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------
// Today: 3-second hierarchy (streak / next action / SOS), then adaptive plan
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
        " or $pointsToNext more mind points. You hold at most 3."
}

private data class AdaptiveTask(
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val actionLabel: String,
    val route: Route,
)

private enum class DangerStatus { InWindow, Soon, LaterToday, Passed }

private fun dangerStatus(window: DangerWindow, now: LocalTime): DangerStatus {
    val hour = now.hour
    val endHour = if (window.label == "Late night") 24 else window.startHour + 2
    return when {
        hour in window.startHour until endHour -> DangerStatus.InWindow
        hour == window.startHour - 1 || hour == window.startHour - 2 -> DangerStatus.Soon
        hour < window.startHour -> DangerStatus.LaterToday
        else -> DangerStatus.Passed
    }
}

private val MoodWords = listOf("Rough", "Low", "Okay", "Good", "Great")

@Composable
fun TodayScreen(vm: AppViewModel, nav: (Route) -> Unit) {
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
    val status = danger?.let { dangerStatus(it, LocalTime.now()) }
    val todayCheckIn = state.checkIns.firstOrNull { it.dateEpochDay == today }
    val yesterday = state.checkIns.firstOrNull { it.dateEpochDay == today - 1 }
    val doneIds = state.doneTodayIds()
    val freeze = state.freezeAvailable()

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

    // Next action: the single most useful tap right now.
    val (nextActionLabel, nextActionRoute) = when {
        status == DangerStatus.InWindow ->
            "You are in your danger window — open SOS" to Route.Sos
        status == DangerStatus.Soon ->
            "Danger window soon — set friction now" to Route.Blocker
        todayCheckIn == null && LocalTime.now().hour >= 17 ->
            "Evening check-in is due" to Route.CheckIn
        firstOpenExercise != null ->
            "Next: ${firstOpenExercise.title} (${firstOpenExercise.minutes} min)" to Route.Today
        todayCheckIn == null ->
            "Two-minute check-in" to Route.CheckIn
        else -> "Plan complete — read today's affirmation" to Route.Affirmations
    }

    // Adaptive tasks from quiz pattern + yesterday + danger window.
    val adaptiveTasks = remember(state.profile.pattern, yesterday, plan, status) {
        val tasks = mutableListOf<AdaptiveTask>()
        when (state.profile.pattern) {
            "Cue-driven" -> tasks += AdaptiveTask(
                Icons.Filled.Shield,
                "Friction before ${danger?.range ?: "the evening"}",
                "Your quiz says cues and easy access drive urges" +
                    (plan.setting?.let { " — usually $it" } ?: "") +
                    ". Check the blocker list is on before the window opens.",
                "Open blocker", Route.Blocker,
            )
            "Mood-led" -> tasks += AdaptiveTask(
                Icons.Filled.Spa,
                "Wind-down that is not the habit",
                "Your quiz says mood and sleep drive urges. Ten slow breaths " +
                    "now beats willpower at ${danger?.range ?: "night"}.",
                "Open breathing", Route.Breathing,
            )
            "Impulse-led" -> tasks += AdaptiveTask(
                Icons.Filled.Bolt,
                "Rehearse the first 60 seconds",
                "Your quiz says urges move fast. Walk through SOS once while " +
                    "calm, so the first breath is automatic when it counts.",
                "Open SOS", Route.Sos,
            )
            "Routine-led" -> tasks += AdaptiveTask(
                Icons.Filled.DirectionsWalk,
                "Replace the fixed slot",
                "Your quiz says routine drives urges. Put a walk at the exact " +
                    "time the habit usually starts (${danger?.range ?: "evening"}).",
                "Open fitness resets", Route.Fitness,
            )
            else -> tasks += AdaptiveTask(
                Icons.Filled.MenuBook,
                "One short lesson",
                "Steady ground. A 5-minute lesson keeps the pattern visible " +
                    "before it becomes a problem.",
                "Open Learn", Route.Learn,
            )
        }
        when {
            yesterday == null -> tasks += AdaptiveTask(
                Icons.Filled.EditNote,
                "No check-in yesterday",
                "Today's plan is running on your quiz alone. Tonight's " +
                    "check-in (mood, tempted, when, why) makes tomorrow's plan personal.",
                "Check in tonight", Route.CheckIn,
            )
            yesterday.tempted -> tasks += AdaptiveTask(
                Icons.Filled.Psychology,
                "Yesterday: tempted ${yesterday.whenLabel.ifBlank { "during the day" }}" +
                    (if (yesterday.whyLabel.isNotBlank()) ", ${yesterday.whyLabel.lowercase()}" else ""),
                "Same setup today? Decide the counter-move now, while it is " +
                    "cheap: friction on, rescue picked, phone placed.",
                "Open blocker", Route.Blocker,
            )
            yesterday.mood <= 2 -> tasks += AdaptiveTask(
                Icons.Filled.Bedtime,
                "Yesterday was a ${MoodWords[(yesterday.mood - 1).coerceIn(0, 4)].lowercase()} day",
                "Low mood raises tonight's risk. Keep today gentle: walk, " +
                    "food, earlier wind-down. No heroics required.",
                "Open breathing", Route.Breathing,
            )
            yesterday.mood >= 4 -> tasks += AdaptiveTask(
                Icons.Filled.TrendingUp,
                "Yesterday was a ${MoodWords[(yesterday.mood - 1).coerceIn(0, 4)].lowercase()} day",
                "Bank it: write one line about what worked, so a hard day " +
                    "can borrow it later.",
                "Open journal", Route.Journal,
            )
            else -> tasks += AdaptiveTask(
                Icons.Filled.EditNote,
                "Yesterday logged, mood ${yesterday.mood}/5",
                "Steady. Tonight's check-in keeps the pattern honest.",
                "Update check-in", Route.CheckIn,
            )
        }
        if (danger != null && status != DangerStatus.Passed) {
            tasks += AdaptiveTask(
                Icons.Filled.Schedule,
                when (status) {
                    DangerStatus.InWindow -> "In your danger window now (${danger.range})"
                    DangerStatus.Soon -> "Danger window starts ${danger.range}"
                    else -> "Danger window today: ${danger.range}"
                },
                when (status) {
                    DangerStatus.InWindow ->
                        "This is the hour your plan was built for. SOS first, " +
                            "phone in another room second."
                    DangerStatus.Soon ->
                        "Set up now: blocker on, phone charging spot chosen, " +
                            (plan.rescue?.lowercase() ?: "rescue") + " ready."
                    else ->
                        "Nothing to do yet. Today will flag it again as it gets close."
                },
                if (status == DangerStatus.InWindow) "Open SOS" else "Open blocker",
                if (status == DangerStatus.InWindow) Route.Sos else Route.Blocker,
            )
        }
        tasks
    }

    var showReset by rememberSaveable { mutableStateOf(false) }
    var resetMessage by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Hero: streak, next action, SOS. Answers in 3 seconds. ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Forest)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Eyebrow(if (name.isEmpty()) "Today" else "Today · $name", Amber)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Eco,
                        contentDescription = null,
                        tint = Amber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        lifeTreeStageName(stage),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnDark,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "$streak",
                        fontSize = 76.sp,
                        lineHeight = 78.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = OnDark,
                        modifier = Modifier.semantics {
                            contentDescription = "Day $streak of your streak"
                        },
                    )
                    Text(
                        if (streak == 1) "day clean · Day 1" else "days clean",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnDarkMuted,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "$wins urges ridden out · ${state.profile.mindPoints} mind points" +
                            if (freeze > 0) " · $freeze freeze${if (freeze == 1) "" else "s"} held" else "",
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = OnDarkMuted,
                    )
                }
                ProgressRing(
                    progress = rewired / 100f,
                    label = "$rewired%",
                    sublabel = "rewired",
                    onDark = true,
                    modifier = Modifier.semantics {
                        contentDescription =
                            "Rewired $rewired percent. A metaphor for habit change, not a brain scan"
                    },
                )
            }
            LifeTree(
                stage = stage,
                growth = growth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .semantics {
                        contentDescription =
                            "Your Life Tree, ${lifeTreeStageName(stage)}, stage ${stage + 1} of 6. " +
                                "It grows with clean days and ridden-out urges, and never shrinks"
                    },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { nav(nextActionRoute) }
                    .semantics {
                        contentDescription = "Next action: $nextActionLabel. Tap to open"
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Next: $nextActionLabel",
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnDark,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Amber,
                    modifier = Modifier.size(22.dp),
                )
            }
            PrimaryButton(
                text = "SOS — ride the urge",
                onClick = { nav(Route.Sos) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Bolt,
            )
            Text(
                "3-minute rescue: breathe, surf, remember why, one small action. " +
                    "One tap from here, always.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = OnDarkMuted,
            )
        }

        if (Logic.milestones(streak).any { it.first == streak && streak > 1 }) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                IconLine(
                    Icons.Filled.TrendingUp,
                    "Milestone: $streak days. Your victory letter is in Journal if you want to reread it.",
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = "Open journal",
                    onClick = { nav(Route.Journal) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // --- Adaptive plan ---
        SectionTitle(
            "Today's adaptive plan",
            subtitle = buildString {
                append("From your ${state.profile.pattern.ifBlank { "quiz" }} pattern")
                if (yesterday != null) append(" + yesterday's check-in")
                if (danger != null) append(" + ${danger.label.lowercase()} danger window")
            },
        )
        adaptiveTasks.forEach { task ->
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        task.icon,
                        contentDescription = null,
                        tint = Teal700,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(task.detail, fontSize = 14.sp, lineHeight = 20.sp, color = Muted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = task.actionLabel,
                    onClick = { nav(task.route) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // --- Exercises (all open) ---
        SectionTitle(
            "Exercises",
            subtitle = "${doneIds.intersect(exercises.map { it.id }.toSet()).size} of ${exercises.size} done · +10 mind points each",
        )
        if (exercises.isEmpty()) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                EmptyState(
                    title = "No exercises queued today",
                    message = "The exercise pack is empty in this build. A short lesson " +
                        "still moves the day forward.",
                    icon = Icons.Filled.MenuBook,
                    actionLabel = "Open Learn",
                    onAction = { nav(Route.Learn) },
                )
            }
        } else {
            exercises.forEach { exercise ->
                val done = exercise.id in doneIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceWarm)
                        .border(1.dp, BorderWarm, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (done) Teal700 else Cream)
                            .border(
                                width = 2.dp,
                                color = if (done) Teal700 else BorderWarm,
                                shape = CircleShape,
                            )
                            .clickable(role = Role.Checkbox) { vm.toggleExercise(exercise.id) }
                            .semantics {
                                selected = done
                                contentDescription =
                                    (if (done) "Mark not done: " else "Mark done: ") + exercise.title
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = OnDark,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            exercise.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                        )
                        Text(
                            "${exercise.category} · ${exercise.minutes} min",
                            fontSize = 13.sp,
                            color = Muted,
                        )
                        if (exercise.body.isNotBlank()) {
                            Text(
                                exercise.body,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = Muted,
                            )
                        }
                    }
                }
            }
        }

        // --- Check-in ---
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Daily check-in", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    if (todayCheckIn != null) "Done" else "2 min",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Teal700,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    todayCheckIn == null ->
                        "Mood, emotions, and if tempted: when and why. That is what " +
                            "makes tomorrow's plan adapt."
                    todayCheckIn.tempted ->
                        "Mood ${todayCheckIn.mood}/5 (${MoodWords[(todayCheckIn.mood - 1).coerceIn(0, 4)]}) · " +
                            "tempted ${todayCheckIn.whenLabel.ifBlank { "today" }}" +
                            (if (todayCheckIn.whyLabel.isNotBlank()) ", ${todayCheckIn.whyLabel.lowercase()}" else "") +
                            ". Noted, no judgement."
                    else ->
                        "Mood ${todayCheckIn.mood}/5 (${MoodWords[(todayCheckIn.mood - 1).coerceIn(0, 4)]}) · " +
                            "not tempted today."
                },
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = Muted,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = if (todayCheckIn != null) "Update check-in" else "Check in now",
                onClick = { nav(Route.CheckIn) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // --- Affirmation ---
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Eyebrow("Affirmation of the day")
                TextButton(
                    onClick = { nav(Route.Affirmations) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = "Open all affirmation cards" },
                ) {
                    Text("All cards", fontWeight = FontWeight.Bold, color = Teal700)
                }
            }
            Text(
                "“$affirmation”",
                fontSize = 20.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
        }

        // --- Tomorrow hook ---
        val tomorrowFirst = remember(state.content, today) {
            Logic.exercisesForToday(state.content, today + 1).firstOrNull()
        }
        val nextMilestone = Logic.milestones(streak).firstOrNull { !it.second }?.first
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = Teal700,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tomorrow is Day ${streak + 1}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        buildString {
                            if (tomorrowFirst != null) {
                                append("First exercise: ${tomorrowFirst.title} (${tomorrowFirst.minutes} min). ")
                            }
                            if (danger != null) {
                                append("Danger window ${danger.range} — same plan, one day stronger. ")
                            }
                            if (nextMilestone != null) {
                                val left = nextMilestone - streak
                                append(
                                    "$left ${if (left == 1) "day" else "days"} to your " +
                                        "$nextMilestone-day milestone."
                                )
                            } else {
                                append("Every milestone on the ladder is yours. Keep going.")
                            }
                        },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted,
                    )
                }
            }
        }

        // --- Freeze + relapse reset ---
        CanopyCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.AcUnit,
                    contentDescription = null,
                    tint = Teal700,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Streak freeze: $freeze held",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (freeze > 0) {
                            "If you slip, a freeze keeps the counter running. The slip " +
                                "is still logged honestly in your journal."
                        } else {
                            state.freezeProgressNote()
                        },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Muted,
                    )
                }
            }
            if (resetMessage.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    resetMessage,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Teal700,
                )
            }
            Spacer(Modifier.height(12.dp))
            if (!showReset) {
                SecondaryButton(
                    text = "I slipped — reset options",
                    onClick = { showReset = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    "A slip is information, not a verdict. Your tree, wins, " +
                        "check-ins and journal stay exactly as they are — only the " +
                        "counter is in question.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Ink,
                )
                Spacer(Modifier.height(12.dp))
                if (freeze > 0) {
                    PrimaryButton(
                        text = "Use a freeze — keep Day $streak",
                        onClick = {
                            vm.upsertJournal(
                                JournalEntry(
                                    id = UUID.randomUUID().toString(),
                                    timestampMillis = System.currentTimeMillis(),
                                    title = "Streak freeze used — Day $streak kept",
                                    body = "Slipped and used a streak freeze. Counter kept " +
                                        "at Day $streak; the slip is logged here honestly. " +
                                        "Danger window: ${danger?.label ?: "not set"}. " +
                                        "Next counter-move: friction on before " +
                                        "${danger?.range ?: "the evening"}.",
                                    kind = "journal",
                                )
                            )
                            resetMessage =
                                "Freeze used. Day $streak stands, slip logged in Journal. " +
                                    "Set friction before ${danger?.range ?: "tonight"} and keep going."
                            showReset = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Filled.AcUnit,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                SecondaryButton(
                    text = "Reset counter to Day 1 — keep all history",
                    onClick = {
                        vm.upsertJournal(
                            JournalEntry(
                                id = UUID.randomUUID().toString(),
                                timestampMillis = System.currentTimeMillis(),
                                title = "Reset day — previous streak $streak days",
                                body = "Slipped and reset the counter. Previous streak: " +
                                    "$streak days, $wins urges ridden out. Tree, wins, " +
                                    "check-ins and journal kept. Starting again with " +
                                    "more knowledge than last time.",
                                kind = "journal",
                            )
                        )
                        vm.slipReset()
                        resetMessage =
                            "Counter reset to Day 1. Your $streak-day streak is saved " +
                                "in Journal, and your tree has not lost a leaf."
                        showReset = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                GhostBtn("Not now — I am still on track") { showReset = false }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Either way, SOS stays one tap away for the next wave.",
                        fontSize = 13.sp,
                        color = Muted,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
