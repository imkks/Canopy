package com.krish.canopy.domain

import com.krish.canopy.data.Affirmation
import com.krish.canopy.data.AppState
import com.krish.canopy.data.ContentPack
import com.krish.canopy.data.Exercise
import com.krish.canopy.data.SosSession
import java.security.MessageDigest
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure Kotlin logic for Canopy — no Android imports, unit-testable on the JVM.
 * Ported faithfully from app-v1/logic.js where the contract matches it
 * (tree thresholds 0/5/14/30/60/120 growth points, saturating "rewired"
 * dimensions, deterministic daily picks, SOS insights), adapted where the
 * native contract differs (inclusive Day-1 streak, rewired labels
 * Cravings/Focus/Mood/Sleep/Confidence, SHA-256 PIN hash).
 */
object Logic {

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    /**
     * Inclusive streak: the start day itself is Day 1, so a start of
     * today-11 is Day 12 (matching the demo seed). Future start -> 0.
     */
    fun streakDays(startEpochDay: Long, todayEpochDay: Long): Int {
        if (startEpochDay > todayEpochDay) return 0
        return (todayEpochDay - startEpochDay + 1).toInt().coerceAtLeast(0)
    }

    // Growth points, as in app-v1: streak + SOS wins x 3.
    private fun growthPoints(streak: Int, sosWins: Int): Int =
        max(0, streak) + max(0, sosWins) * 3

    private val stageThresholds = intArrayOf(0, 5, 14, 30, 60, 120)

    /** Life Tree stage 0..5 (Seedling, Sprout, Sapling, Young tree, Flourishing, Canopy). */
    fun treeStage(streak: Int, sosWins: Int): Int {
        val points = growthPoints(streak, sosWins)
        var stage = 0
        for (i in stageThresholds.indices) {
            if (points >= stageThresholds[i]) stage = i
        }
        return stage
    }

    /**
     * Overall tree growth 0f..1f: growth points normalised against the
     * Canopy threshold (120). Linear; the UI may ease/scale for drawing.
     */
    fun treeGrowth(streak: Int, sosWins: Int): Float =
        (growthPoints(streak, sosWins) / 120f).coerceIn(0f, 1f)

    /**
     * Quiz score 0..100 from 8 answers, each 0..3 (higher = more support
     * would help). Extra answers are ignored, missing ones score 0,
     * out-of-range answers are clamped.
     */
    fun quizScore(answers: List<Int>): Int {
        val total = answers.take(8).sumOf { it.coerceIn(0, 3) }
        return (total * 100.0 / 24.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Short pattern label from the quiz dimensions. Question order in the
     * seed quiz is triggers, control, mood, habits, triggers, control, mood,
     * habits; the strongest dimension names the pattern. This is guidance
     * wording only, never a diagnosis.
     */
    fun quizPattern(answers: List<Int>): String {
        val a = (0 until 8).map { answers.getOrElse(it) { 0 }.coerceIn(0, 3) }
        if (a.sum() <= 2) return "Steady ground"
        val dimensions = listOf(
            "Cue-driven" to a[0] + a[4],
            "Impulse-led" to a[1] + a[5],
            "Mood-led" to a[2] + a[6],
            "Routine-led" to a[3] + a[7],
        )
        return dimensions.maxByOrNull { it.second }?.first ?: "Steady ground"
    }

    // Saturating term from app-v1: approaches max as value grows,
    // half of max at value == scale.
    private fun sat(value: Int, scale: Double, cap: Double): Double {
        val v = max(0, value).toDouble()
        return if (v == 0.0) 0.0 else cap * v / (v + scale)
    }

    private fun isWin(session: SosSession): Boolean =
        session.outcome == "rode_out" || session.outcome == "rode" ||
            session.outcome == "win" || session.outcome == "won"

    /**
     * Five "rewired" dimensions, each 0..100, in display order:
     * Cravings, Focus, Mood, Sleep, Confidence. Formula ported from
     * app-v1/logic.js rewired() (Control->Cravings, Energy->Sleep):
     * bounded saturating activity terms, so an empty state scores ~10-12
     * per dimension and sustained activity is required to approach 100.
     */
    fun rewiredDims(state: AppState, todayEpochDay: Long): List<Pair<String, Int>> {
        val streak = streakDays(state.profile.startDateEpochDay, todayEpochDay)
        val wins = state.sosSessions.count { isWin(it) }
        val winRateTerm = if (state.sosSessions.isEmpty()) 0.0
            else wins.toDouble() / state.sosSessions.size * 15.0
        val checkIns = state.checkIns.size
        val moodTerm = if (checkIns == 0) 0.0
            else (state.checkIns.map { it.mood.coerceIn(1, 5) }.average() - 1.0) / 4.0
        val tasks = state.completedExercises.size
        val lessons = state.completedLessons.size
        val journal = state.journal.size + if (state.profile.letter.isNotBlank()) 1 else 0
        val worksheets = state.worksheetAnswers.keys
            .map { it.substringBefore(':') }.toSet().size
        val blockerOn = state.blockerItems.any { it.enabled && !it.allowed }
        val achievedMilestones = milestones(streak).count { it.second }

        val dims = listOf(
            "Cravings" to 10.0 + sat(streak, 21.0, 35.0) + sat(wins, 5.0, 25.0) +
                winRateTerm + sat(tasks, 20.0, 10.0) + if (blockerOn) 5.0 else 0.0,
            "Focus" to 10.0 + sat(lessons, 12.0, 30.0) + sat(tasks, 20.0, 25.0) +
                sat(streak, 21.0, 20.0) + sat(worksheets, 6.0, 15.0),
            "Mood" to 10.0 + moodTerm * 40.0 + sat(checkIns, 14.0, 20.0) +
                sat(journal, 10.0, 15.0) + sat(wins, 5.0, 15.0),
            "Sleep" to 12.0 + sat(streak, 30.0, 25.0) + moodTerm * 25.0 +
                sat(checkIns, 14.0, 15.0) + sat(tasks, 25.0, 20.0),
            "Confidence" to 10.0 + sat(streak, 21.0, 25.0) + sat(wins, 5.0, 25.0) +
                sat(achievedMilestones, 8.0, 20.0) + sat(journal, 10.0, 10.0) +
                sat(lessons, 15.0, 10.0),
        )
        return dims.map { (label, value) -> label to value.roundToInt().coerceIn(0, 100) }
    }

    /** Mean of [rewiredDims], 0..100. */
    fun rewiredOverall(state: AppState, todayEpochDay: Long): Int =
        rewiredDims(state, todayEpochDay).map { it.second }.average()
            .roundToInt().coerceIn(0, 100)

    /** SOS win rate as a percent 0..100; 0 when there are no sessions. */
    fun sosWinRate(sessions: List<SosSession>): Int {
        if (sessions.isEmpty()) return 0
        val wins = sessions.count { isWin(it) }
        return (wins * 100.0 / sessions.size).roundToInt().coerceIn(0, 100)
    }

    /**
     * (average intensity before, average intensity after) across sessions,
     * e.g. (7.2, 3.1) for the "average urge drop" insight. (0.0, 0.0) when empty.
     */
    fun avgIntensityDrop(sessions: List<SosSession>): Pair<Double, Double> {
        if (sessions.isEmpty()) return 0.0 to 0.0
        val before = sessions.map { it.intensityBefore.coerceIn(0, 10) }.average()
        val after = sessions.map { it.intensityAfter.coerceIn(0, 10) }.average()
        return before to after
    }

    /** Most frequent non-blank trigger; ties go to the earliest-seen. Null when none. */
    fun topTrigger(sessions: List<SosSession>): String? {
        val counts = LinkedHashMap<String, Int>()
        for (session in sessions) {
            val trigger = session.trigger.trim()
            if (trigger.isNotEmpty()) counts[trigger] = (counts[trigger] ?: 0) + 1
        }
        return counts.maxByOrNull { it.value }?.key
    }

    /** Streak milestones: (target days, achieved) for 1, 3, 7, 14, 21, 30, 60, 90. */
    fun milestones(streak: Int): List<Pair<Int, Boolean>> =
        listOf(1, 3, 7, 14, 21, 30, 60, 90).map { target -> target to (streak >= target) }

    /**
     * SHA-256 hex of "canopy:<pin>". The raw PIN is never stored. Note a
     * short PIN is inherently brute-forceable offline; this only keeps it
     * out of plain sight — real protection is the OS lock/keystore.
     */
    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("canopy:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    /** Constant-time-ish comparison; false for blank PIN or missing hash. */
    fun verifyPin(pin: String, hash: String?): Boolean {
        if (pin.isEmpty() || hash.isNullOrEmpty()) return false
        val candidate = hashPin(pin)
        if (candidate.length != hash.length) return false
        var diff = 0
        for (i in candidate.indices) {
            diff = diff or (candidate[i].code xor hash[i].code)
        }
        return diff == 0
    }

    /** Deterministic affirmation for the day; null when the pack has none. */
    fun affirmationOfDay(content: ContentPack, todayEpochDay: Long): Affirmation? {
        if (content.affirmations.isEmpty()) return null
        val index = Math.floorMod(todayEpochDay, content.affirmations.size.toLong()).toInt()
        return content.affirmations[index]
    }

    /**
     * Deterministic 3 exercises for the day: same date + same catalogue ->
     * same picks on every device, no storage needed. Prefers distinct
     * categories, then fills from the shuffled rest (app-v1 parity).
     */
    fun exercisesForToday(content: ContentPack, todayEpochDay: Long): List<Exercise> {
        val list = content.exercises
        if (list.isEmpty()) return emptyList()
        val shuffled = list.shuffled(Random(todayEpochDay * 1_000_003L + 17L))
        val picked = ArrayList<Exercise>(3)
        val usedCategories = HashSet<String>()
        for (exercise in shuffled) {
            if (picked.size >= 3) break
            if (exercise.category.isNotEmpty() && !usedCategories.add(exercise.category)) {
                continue
            }
            picked.add(exercise)
        }
        if (picked.size < 3) {
            for (exercise in shuffled) {
                if (picked.size >= 3) break
                if (exercise !in picked) picked.add(exercise)
            }
        }
        return picked
    }
}
