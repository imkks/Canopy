package com.krish.canopy.ui.screens

/*
 * Lane C — Onboarding + Today (native Kotlin / Jetpack Compose, Canopy).
 *
 * Aligned to CONTRACT.md (Lane A authoritative) + Lane B Models/Logic as
 * landed: AppState.premiumUnlocked, profile.mindPoints,
 * completedExercises keys "yyyy-MM-dd:id", CheckIn.dateEpochDay,
 * Exercise.body, Logic.streakDays(start,today)/treeStage(streak,wins)/
 * treeGrowth(streak,wins)/rewiredOverall(state,today):Int 0..100/
 * affirmationOfDay(content,today)/exercisesForToday(content,today),
 * quizScore 0..100, quizPattern short label. LifeTree(stage, modifier,
 * growth) called with named args. No other shared component is relied on;
 * cards/buttons/chips are private helpers in this file.
 * SOS win outcome: counted as "rode" OR "rode_out" (see SosCheckIn.kt note).
 *
 * Copy is original (seed copy from app-v1, written for this app). No shame,
 * no red-alert, no medical claims. Everything important is free.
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.data.AppState
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import java.time.LocalDate
import kotlin.math.roundToInt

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
// State adapters — the ONLY places AppState field names are touched.
// ---------------------------------------------------------------------------

private fun AppState.premiumFlag(): Boolean = premiumUnlocked
private fun AppState.points(): Int = profile.mindPoints
private fun AppState.displayName(): String = profile.name.trim()
private fun AppState.wins(): Int =
    sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }

/** completedExercises keys are "yyyy-MM-dd:id" (CONTRACT.md). */
private fun AppState.doneTodayIds(): Set<String> {
    val prefix = "${LocalDate.now()}:"
    return completedExercises
        .filter { it.startsWith(prefix) }
        .map { it.removePrefix(prefix) }
        .toSet()
}

private fun AppState.todayCheckIn(): Pair<Int, Boolean>? =
    checkIns.firstOrNull { it.dateEpochDay == Logic.todayEpochDay() }
        ?.let { it.mood to it.tempted }

private val TreeStageNames =
    listOf("Seedling", "Sprout", "Sapling", "Young tree", "Flourishing", "Canopy")

private fun treeStageName(stage: Int): String =
    TreeStageNames[stage.coerceIn(0, TreeStageNames.lastIndex)]

// ---------------------------------------------------------------------------
// Private building blocks (48dp+ targets, explicit content descriptions)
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
private fun SectionHead(title: String, trailing: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (trailing != null) {
            Text(trailing, fontSize = 13.sp, color = InkMuted)
        }
    }
}

@Composable
private fun Badge(text: String, filled: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) Amber else Leaf.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) ForestDeep else Leaf,
        )
    }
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

@Composable
private fun CanopyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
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
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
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

@Composable
private fun RewiredRing(fraction: Float, label: String, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 900),
        label = "rewiredRing",
    )
    Box(
        modifier = modifier
            .size(96.dp)
            .semantics {
                contentDescription =
                    "Rewired ${(fraction * 100).roundToInt()} percent. $label"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Cream.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (animated > 0f) {
                drawArc(
                    color = Amber,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${(fraction * 100).roundToInt()}%",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Cream,
            )
            Text(label, fontSize = 11.sp, color = CreamMuted)
        }
    }
}

// ---------------------------------------------------------------------------
// Onboarding: welcome → 8-question quiz → reasons + letter → plan result
// ---------------------------------------------------------------------------

private data class QuizQuestion(val prompt: String, val options: List<String>)

/** Original seed questions (app-v1 content pack). Option index = score 0..3. */
private val QuizQuestions: List<QuizQuestion> = listOf(
    QuizQuestion(
        "How often does an urge show up after a familiar cue, like being alone, in bed, or scrolling late at night?",
        listOf(
            "Rarely — cues do not pull me much",
            "Sometimes, mostly in one or two situations",
            "Often — several everyday cues can start it",
            "Almost daily — cues feel hard to avoid",
        ),
    ),
    QuizQuestion(
        "When an urge is strong, how often can you pause and choose what to do next?",
        listOf(
            "Usually — I can ride it out",
            "Often, if I catch it early",
            "Sometimes — it depends on the day",
            "Rarely — it tends to take over quickly",
        ),
    ),
    QuizQuestion(
        "How much do stress, boredom, or low mood push you toward the habit?",
        listOf(
            "Very little — my mood and the habit feel separate",
            "A little — hard days make it more likely",
            "Quite a lot — it is one of my main coping tools",
            "A great deal — it is my first response to feelings",
        ),
    ),
    QuizQuestion(
        "How automatic does the habit feel, as if your hands start before you decide?",
        listOf(
            "Not automatic — it takes a deliberate choice",
            "Slightly automatic in familiar routines",
            "Fairly automatic — I often notice halfway in",
            "Very automatic — it runs on autopilot",
        ),
    ),
    QuizQuestion(
        "How easy is it to access the content or behaviour you want to cut back on?",
        listOf(
            "Hard — I have added real friction",
            "Moderate — a few steps stand in the way",
            "Easy — it is one or two taps away",
            "Instant — it is always within reach",
        ),
    ),
    QuizQuestion(
        "After a slip, how quickly do you usually get back on track?",
        listOf(
            "Same day — I treat it as information",
            "Within a day or two",
            "After several days of drifting",
            "It often turns into a long stretch",
        ),
    ),
    QuizQuestion(
        "How often do you use the habit to help you fall asleep, relax, or switch off?",
        listOf(
            "Never or almost never",
            "Now and then, on restless nights",
            "Most nights or most evenings",
            "It feels necessary to wind down",
        ),
    ),
    QuizQuestion(
        "How much time does the habit take from sleep, work, study, or people you care about?",
        listOf(
            "Hardly any — it fits around my life",
            "Some — I notice the cost afterwards",
            "A noticeable amount most weeks",
            "A lot — it regularly displaces what matters",
        ),
    ),
)

private enum class OnboardingPhase { Welcome, Quiz, Reasons, Plan }

@Composable
fun OnboardingScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    var phaseName by rememberSaveable { androidx.compose.runtime.mutableStateOf(OnboardingPhase.Welcome.name) }
    val phase = OnboardingPhase.valueOf(phaseName)
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    // Answers encoded as CSV so they survive process death via rememberSaveable.
    var answersCsv by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    val answers: List<Int> = remember(answersCsv) {
        if (answersCsv.isEmpty()) emptyList()
        else answersCsv.split(",").mapNotNull { it.toIntOrNull() }
    }
    var name by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var reason1 by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var reason2 by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var reason3 by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var letter by rememberSaveable { androidx.compose.runtime.mutableStateOf("") }

    fun reasons(): List<String> =
        listOf(reason1, reason2, reason3).map { it.trim() }.filter { it.isNotEmpty() }

    fun startFree() {
        vm.completeOnboarding(name.trim(), reasons(), letter.trim(), answers)
        nav(Route.Today)
    }

    fun skip() {
        vm.completeOnboarding(name.trim(), reasons(), letter.trim(), answers)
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
                // Dark cinematic hero — the tree is the selling point.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(listOf(Leaf, Forest, ForestDeep))
                        )
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Eyebrow("Canopy · Offline power pack", Amber)
                    Text(
                        "Everything important is free. Premium is depth.",
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Cream,
                    )
                    Text(
                        "SOS for hard moments, a Life Tree that grows with you, " +
                            "courses, worksheets, blocker and journal — private, " +
                            "offline, no account, no AI, no community.",
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        color = CreamMuted,
                    )
                    LifeTree(
                        stage = 1,
                        growth = 0.25f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .semantics {
                                contentDescription =
                                    "Your Life Tree, a young sapling with green leaves and amber fruit"
                            },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HeroStat("3 min", "SOS rescue")
                        HeroStat("0", "accounts")
                        HeroStat("100%", "on-device")
                    }
                }
                PrimaryBtn(
                    text = "Plant my tree — 8 questions",
                    onClick = { phaseName = OnboardingPhase.Quiz.name },
                    description = "Plant my tree. Start the 8 question quiz",
                )
                LeafBtn(
                    text = "Explore with demo data",
                    onClick = {
                        vm.seedDemo()
                        nav(Route.Today)
                    },
                    description = "Explore the app with demo data instead of answering questions",
                )
                GhostBtn(
                    text = "Skip — start free now",
                    onClick = { skip() },
                    description = "Skip onboarding and start free now",
                )
                Text(
                    "🔒 Private by design. Nothing leaves this phone. Works in airplane mode.",
                    fontSize = 14.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Canopy is a self-help companion, not medical treatment. If you are " +
                        "in crisis, contact local emergency services or a trusted person right away.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OnboardingPhase.Quiz -> {
                val index = questionIndex.coerceIn(0, QuizQuestions.lastIndex)
                val question = QuizQuestions[index]
                BackRow(
                    label = "Question ${index + 1} of ${QuizQuestions.size}",
                    onBack = {
                        if (index == 0) phaseName = OnboardingPhase.Welcome.name
                        else questionIndex = index - 1
                    },
                )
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
                    trackColor = Leaf.copy(alpha = 0.15f),
                )
                Eyebrow("Your pattern")
                Text(
                    question.prompt,
                    fontSize = 26.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    "Your plan adapts to your pattern — everything stays on your phone.",
                    fontSize = 15.sp,
                    color = InkMuted,
                )
                question.options.forEachIndexed { optionIndex, label ->
                    val isSelected = answers.getOrNull(index) == optionIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) Amber.copy(alpha = 0.16f) else CardWhite)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Amber else Hairline,
                                shape = RoundedCornerShape(20.dp),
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
                                    "Answer ${optionIndex + 1}: $label" +
                                        if (isSelected) ". Selected" else ""
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Amber),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "✓",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ForestDeep,
                                )
                            }
                        }
                    }
                }
                Text(
                    "Tap an answer to continue. You can go back and change it any time.",
                    fontSize = 13.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                GhostBtn(
                    text = "Skip the rest — start free",
                    onClick = { skip() },
                )
            }

            OnboardingPhase.Reasons -> {
                BackRow(
                    label = "Make it personal",
                    onBack = {
                        questionIndex = QuizQuestions.lastIndex
                        phaseName = OnboardingPhase.Quiz.name
                    },
                )
                Eyebrow("Your reasons")
                Text(
                    "Why are you doing this?",
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Text(
                    "These resurface during SOS, in the exact moment you need them. " +
                        "Write them for the hardest evening, not for today.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMuted,
                )
                CanopyTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Your name (optional)",
                    placeholder = "What should your tree call you?",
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
                    label = "Letter to future you",
                    placeholder = "Future me — you already survived harder nights than this one…",
                    singleLine = false,
                    minLines = 4,
                )
                PrimaryBtn(
                    text = "See my plan",
                    onClick = { phaseName = OnboardingPhase.Plan.name },
                    description = "See my personal plan and planted tree",
                )
                GhostBtn(
                    text = "Skip for now — add these later",
                    onClick = { phaseName = OnboardingPhase.Plan.name },
                )
            }

            OnboardingPhase.Plan -> {
                val score = remember(answersCsv) { Logic.quizScore(answers) }
                val pattern = remember(answersCsv) { Logic.quizPattern(answers) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(listOf(Leaf, Forest, ForestDeep))
                        )
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Eyebrow("Your plan", Amber)
                    Text(
                        "Your tree is planted.",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Cream,
                        textAlign = TextAlign.Center,
                    )
                    LifeTree(
                        stage = 0,
                        growth = 0.08f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .semantics {
                                contentDescription =
                                    "Your Life Tree sapling, freshly planted in soil with its first leaves"
                            },
                    )
                    Text(
                        "Pattern spotted: $pattern",
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Cream,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge("Pattern score $score / 100", filled = true)
                        Badge("Day 1", filled = false)
                    }
                    Text(
                        "Your plan front-loads support at your hardest moments. " +
                            "This score is guidance for shaping that plan — never a " +
                            "label, never a diagnosis.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = CreamMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                CreamCard {
                    SectionHead("Your daily loop", "Free forever")
                    PlanLoopRow("Morning affirmation + today's exercises")
                    PlanLoopRow("SOS one tap away — breathe, surf, remember, act")
                    PlanLoopRow("Evening check-in: mood, tempted, why and when")
                    PlanLoopRow("Learn + worksheets, fully offline")
                    PlanLoopRow("Your reasons and letter resurface mid-urge")
                }
                if (reasons().isNotEmpty() || letter.isNotBlank()) {
                    CreamCard {
                        Eyebrow("Kept safe for hard moments")
                        reasons().forEach { reason ->
                            Text(
                                "🌿  $reason",
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                            )
                        }
                        if (letter.isNotBlank()) {
                            Text(
                                "“${letter.trim()}”",
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = InkMuted,
                            )
                        }
                    }
                }
                PrimaryBtn(
                    text = "Start Day 1 — free",
                    onClick = { startFree() },
                    description = "Start Day 1 free with this plan",
                )
                LeafBtn(
                    text = "Explore with demo data instead",
                    onClick = {
                        vm.seedDemo()
                        nav(Route.Today)
                    },
                )
                GhostBtn(
                    text = "Skip — just take me in",
                    onClick = { skip() },
                )
                Text(
                    "Core plan is free forever. No account, works offline.",
                    fontSize = 13.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HeroStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Amber)
        Text(label, fontSize = 12.sp, color = CreamMuted)
    }
}

@Composable
private fun PlanLoopRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Leaf.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("✓", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Leaf)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 15.sp, lineHeight = 21.sp, color = Ink)
    }
}

// ---------------------------------------------------------------------------
// Today: hero tree + streak + rewired, affirmation, check-in, plan, SOS
// ---------------------------------------------------------------------------

private val MoodLabels = listOf("Rough", "Low", "Okay", "Good", "Great")

@Composable
fun TodayScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = state.wins()
    val stage = Logic.treeStage(streak, wins)
    val growth = Logic.treeGrowth(streak, wins).coerceIn(0f, 1f)
    val rewired = (Logic.rewiredOverall(state, today) / 100f).coerceIn(0f, 1f)
    val affirmation = remember(state.content, today) {
        Logic.affirmationOfDay(state.content, today)?.text
            ?: "You do not have to win forever. Just this evening."
    }
    val exercises = remember(state.content, today) {
        Logic.exercisesForToday(state.content, today)
    }
    val doneIds = state.doneTodayIds()
    val checkIn = state.todayCheckIn()
    val name = state.displayName()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Hero -----------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Leaf, Forest, ForestDeep)))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Eyebrow(if (name.isEmpty()) "Today" else "Today · $name", Amber)
                Badge("🌿 ${treeStageName(stage)}", filled = false)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Day $streak",
                        fontSize = 52.sp,
                        lineHeight = 56.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Cream,
                        modifier = Modifier.semantics {
                            contentDescription = "Day $streak of your streak"
                        },
                    )
                    Text(
                        "$streak days clean · $wins urges ridden out",
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = CreamMuted,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "✦ ${state.points()} mind points",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Amber,
                    )
                }
                RewiredRing(fraction = rewired, label = "rewired")
            }
            LifeTree(
                stage = stage,
                growth = growth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .semantics {
                        contentDescription =
                            "Your Life Tree at stage ${stage.coerceAtLeast(0) + 1}, " +
                                "growing with every clean day and completed exercise"
                    },
            )
            Text(
                "Complete today's plan and your tree grows. Slips reset the counter — " +
                    "never the tree, never your worth.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = CreamMuted,
            )
        }

        // --- Affirmation ----------------------------------------------------
        CreamCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Eyebrow("Affirmation of the day")
                Text(
                    "All cards →",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Leaf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { nav(Route.Affirmations) }
                        .semantics { contentDescription = "Open all affirmation cards" }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
            Text(
                "“$affirmation”",
                fontSize = 21.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
        }

        // --- Check-in -------------------------------------------------------
        CreamCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Daily check-in",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Badge(if (checkIn != null) "Done ✓" else "2 min", filled = checkIn != null)
            }
            Text(
                when {
                    checkIn == null ->
                        "How is today landing? Mood, emotions, tempted why and when."
                    checkIn.second ->
                        "Mood ${checkIn.first}/5 · ${MoodLabels[(checkIn.first - 1).coerceIn(0, 4)]}. " +
                            "Tempted today — noted, no judgement."
                    else ->
                        "Mood ${checkIn.first}/5 · ${MoodLabels[(checkIn.first - 1).coerceIn(0, 4)]}. " +
                            "Not tempted today. Lovely."
                },
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = InkMuted,
            )
            LeafBtn(
                text = if (checkIn != null) "Update check-in" else "Check in now",
                onClick = { nav(Route.CheckIn) },
                description = if (checkIn != null) {
                    "Update today's check-in"
                } else {
                    "Start today's check-in"
                },
            )
        }

        // --- Today's exercises ---------------------------------------------
        SectionHead("Today's plan", "Complete → tree grows")
        if (exercises.isEmpty()) {
            CreamCard {
                Text(
                    "No exercises queued today. Rest is also training — or open Learn " +
                        "for a short lesson.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMuted,
                )
                LeafBtn(text = "Open Learn", onClick = { nav(Route.Learn) })
            }
        } else {
            exercises.forEach { exercise ->
                val done = exercise.id in doneIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(CardWhite)
                        .border(1.dp, Hairline, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (done) Leaf else Leaf.copy(alpha = 0.10f))
                            .border(
                                width = 2.dp,
                                color = if (done) Leaf else Leaf.copy(alpha = 0.35f),
                                shape = CircleShape,
                            )
                            .clickable(role = Role.Checkbox) {
                                if (exercise.premium && !state.premiumFlag()) {
                                    nav(Route.Paywall)
                                } else {
                                    vm.toggleExercise(exercise.id)
                                }
                            }
                            .semantics {
                                selected = done
                                contentDescription =
                                    if (exercise.premium && !state.premiumFlag()) {
                                        "Premium exercise: ${exercise.title}. " +
                                            "Opens premium depth"
                                    } else {
                                        (if (done) "Mark not done: " else "Mark done: ") +
                                            exercise.title
                                    }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Text(
                                "✓",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Cream,
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            exercise.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                        )
                        Text(
                            "${exercise.category} · ${exercise.minutes} min · +10 mind points",
                            fontSize = 13.sp,
                            color = InkMuted,
                        )
                        if (exercise.body.isNotBlank()) {
                            Text(
                                exercise.body,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = InkMuted,
                            )
                        }
                    }
                    if (exercise.premium && !state.premiumFlag()) {
                        Spacer(Modifier.width(8.dp))
                        Badge("Premium", filled = true)
                    }
                }
            }
        }

        // --- SOS ------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Forest, ForestDeep)))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Urge hitting now?",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Cream,
            )
            Text(
                "3-minute rescue: breathe, surf the wave, remember why, one small action. " +
                    "Free forever, works offline.",
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = CreamMuted,
            )
            PrimaryBtn(
                text = "SOS — Ride the urge",
                onClick = { nav(Route.Sos) },
                description = "SOS. Start the ride the urge rescue flow now",
            )
        }

        // --- Premium teaser -------------------------------------------------
        if (!state.premiumFlag()) {
            CreamCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Eyebrow("Premium is depth")
                    Badge("Free core stays free", filled = false)
                }
                Text(
                    "Courses, the full Learn library, emotion video packs and advanced " +
                        "insights — while SOS, streak, tree, check-in and blocker basics " +
                        "stay free forever.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMuted,
                )
                LeafBtn(
                    text = "See premium depth",
                    onClick = { nav(Route.Paywall) },
                    description = "See what premium adds. The free core stays free",
                )
            }
        } else {
            CreamCard {
                Eyebrow("Premium active")
                Text(
                    "Thank you for supporting Canopy. Everything is unlocked, offline, " +
                        "on this phone.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = InkMuted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
