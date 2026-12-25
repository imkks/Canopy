package com.krish.canopy

import com.krish.canopy.TestFixtures.TODAY
import com.krish.canopy.data.ContentPack
import com.krish.canopy.data.SosSession
import com.krish.canopy.domain.Logic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Pure-logic tests against the Lane B contract in CONTRACT.md:
 * streakDays / treeStage / treeGrowth / quizScore / quizPattern /
 * rewiredDims / rewiredOverall / sosWinRate / avgIntensityDrop /
 * topTrigger / milestones / hashPin / verifyPin / affirmationOfDay /
 * exercisesForToday. No Android, no clock, no randomness: fixed epoch day.
 */
class LogicTest {

    // ---------- streak ----------

    @Test
    fun streakDays_sameDayIsDayOne() {
        assertEquals(1, Logic.streakDays(TODAY, TODAY))
    }

    @Test
    fun streakDays_countsInclusiveDays() {
        assertEquals(24, Logic.streakDays(TODAY - 23, TODAY))
        assertEquals(7, Logic.streakDays(TODAY - 6, TODAY))
    }

    @Test
    fun streakDays_futureStartNeverNegative() {
        assertTrue(Logic.streakDays(TODAY + 5, TODAY) in 0..1)
    }

    // ---------- Life Tree ----------

    @Test
    fun treeStage_withinBounds() {
        for (streak in listOf(0, 1, 7, 30, 90, 365, 10_000)) {
            for (wins in listOf(0, 1, 10, 100)) {
                assertTrue(
                    "stage($streak,$wins)",
                    Logic.treeStage(streak, wins) in 0..5
                )
            }
        }
    }

    @Test
    fun treeStage_longStreakReachesFullBloom() {
        assertEquals(5, Logic.treeStage(365, 50))
    }

    @Test
    fun treeStage_monotonicInStreakAndWins() {
        var previous = -1
        for (streak in 0..200 step 5) {
            val stage = Logic.treeStage(streak, 0)
            assertTrue(stage >= previous)
            previous = stage
        }
        assertTrue(Logic.treeStage(14, 10) >= Logic.treeStage(14, 0))
    }

    @Test
    fun treeGrowth_withinUnitBounds() {
        for (streak in listOf(0, 1, 7, 30, 365, 10_000)) {
            for (wins in listOf(0, 5, 100)) {
                val growth = Logic.treeGrowth(streak, wins)
                assertTrue("growth($streak,$wins)=$growth", growth in 0f..1f)
            }
        }
    }

    @Test
    fun treeGrowth_growsWithStreakAndWins() {
        assertTrue(Logic.treeGrowth(30, 0) > Logic.treeGrowth(1, 0))
        assertTrue(Logic.treeGrowth(30, 10) >= Logic.treeGrowth(30, 0))
        assertTrue(Logic.treeGrowth(365, 50) > Logic.treeGrowth(7, 1))
    }

    // ---------- quiz ----------

    @Test
    fun quizScore_emptyAndAllZeroAreZero() {
        assertEquals(0, Logic.quizScore(emptyList()))
        assertEquals(0, Logic.quizScore(List(8) { 0 }))
    }

    @Test
    fun quizScore_boundedAndMonotonic() {
        val low = Logic.quizScore(List(8) { 0 })
        val mid = Logic.quizScore(List(8) { 1 })
        val high = Logic.quizScore(List(8) { 3 })
        assertTrue(low in 0..100 && mid in 0..100 && high in 0..100)
        assertTrue(low < mid)
        assertTrue(mid < high)
        assertTrue("all-max should need strong support, was $high", high >= 90)
    }

    @Test
    fun quizPattern_nonBlankAndDeterministic() {
        val answers = listOf(3, 1, 3, 0, 2, 1, 3, 0)
        val pattern = Logic.quizPattern(answers)
        assertTrue(pattern.isNotBlank())
        assertEquals(pattern, Logic.quizPattern(answers))
        assertTrue(Logic.quizPattern(emptyList()).isNotBlank())
    }

    // ---------- rewired % ----------

    @Test
    fun rewiredDims_fiveNamedDimsInBounds() {
        val dims = Logic.rewiredDims(TestFixtures.richState(), TODAY)
        assertEquals(5, dims.size)
        assertEquals(5, dims.map { it.first }.distinct().size)
        for ((name, value) in dims) {
            assertTrue(name.isNotBlank())
            assertTrue("$name=$value", value in 0..100)
        }
    }

    @Test
    fun rewiredDims_freshStateInBounds() {
        val dims = Logic.rewiredDims(TestFixtures.freshState(), TODAY)
        assertEquals(5, dims.size)
        assertTrue(dims.all { it.second in 0..100 })
    }

    @Test
    fun rewiredOverall_inBoundsAndTracksDims() {
        val state = TestFixtures.richState()
        val overall = Logic.rewiredOverall(state, TODAY)
        assertTrue(overall in 0..100)
        val dimsAverage = Logic.rewiredDims(state, TODAY)
            .map { it.second }.average()
        assertTrue(
            "overall $overall vs dims average $dimsAverage",
            abs(overall - dimsAverage) <= 2.0
        )
    }

    @Test
    fun rewired_richStateBeatsFreshState() {
        val rich = Logic.rewiredOverall(TestFixtures.richState(), TODAY)
        val fresh = Logic.rewiredOverall(TestFixtures.freshState(), TODAY)
        assertTrue("rich $rich should beat fresh $fresh", rich > fresh)
    }

    // ---------- SOS insights ----------

    @Test
    fun sosWinRate_emptyIsZero() {
        assertEquals(0, Logic.sosWinRate(emptyList()))
    }

    @Test
    fun sosWinRate_threeOfFourIs75() {
        assertEquals(75, Logic.sosWinRate(TestFixtures.sosSessions()))
    }

    @Test
    fun sosWinRate_allWinAndAllSlip() {
        val win = SosSession("a", 0L, "Stress", 8, 3, "rode", 60)
        val slip = SosSession("b", 0L, "Stress", 8, 8, "slipped", 60)
        assertEquals(100, Logic.sosWinRate(listOf(win, win.copy(id = "a2"))))
        assertEquals(0, Logic.sosWinRate(listOf(slip)))
    }

    @Test
    fun avgIntensityDrop_averagesBeforeAndAfter() {
        val (before, after) = Logic.avgIntensityDrop(TestFixtures.sosSessions())
        assertEquals(7.5, before, 0.001)
        assertEquals(3.5, after, 0.001)
        assertTrue(before > after)
    }

    @Test
    fun avgIntensityDrop_emptyIsZeroPair() {
        val (before, after) = Logic.avgIntensityDrop(emptyList())
        assertEquals(0.0, before, 0.001)
        assertEquals(0.0, after, 0.001)
    }

    @Test
    fun topTrigger_mostFrequentWins() {
        assertEquals("Boredom", Logic.topTrigger(TestFixtures.sosSessions()))
    }

    @Test
    fun topTrigger_emptyIsNull() {
        assertNull(Logic.topTrigger(emptyList()))
    }

    // ---------- milestones ----------

    @Test
    fun milestones_sortedWithKnownTargets() {
        val milestones = Logic.milestones(24)
        assertTrue(milestones.isNotEmpty())
        assertEquals(milestones.map { it.first }.sorted(), milestones.map { it.first })
        assertTrue(milestones.any { it.first == 7 })
        assertTrue(milestones.any { it.first == 30 })
    }

    @Test
    fun milestones_earnedFlagsMatchStreak() {
        for ((day, earned) in Logic.milestones(24)) {
            assertEquals("day $day at streak 24", day <= 24, earned)
        }
        assertTrue(Logic.milestones(365).all { it.second })
        assertTrue(Logic.milestones(0).none { it.second && it.first > 0 })
    }

    @Test
    fun milestones_moreEarnedWithLongerStreak() {
        val earnedAt7 = Logic.milestones(7).count { it.second }
        val earnedAt90 = Logic.milestones(90).count { it.second }
        assertTrue(earnedAt90 > earnedAt7)
    }

    // ---------- PIN ----------

    @Test
    fun hashPin_deterministicAndNotThePin() {
        val hash = Logic.hashPin("1234")
        assertEquals(hash, Logic.hashPin("1234"))
        assertNotEquals("1234", hash)
        assertTrue(hash.length >= 16)
        assertNotEquals(hash, Logic.hashPin("1235"))
    }

    @Test
    fun verifyPin_acceptsCorrectRejectsWrong() {
        val hash = Logic.hashPin("9876")
        assertTrue(Logic.verifyPin("9876", hash))
        assertFalse(Logic.verifyPin("9875", hash))
        assertFalse(Logic.verifyPin("", hash))
    }

    // ---------- daily picks ----------

    @Test
    fun affirmationOfDay_deterministicAndFromPack() {
        val content = TestFixtures.content()
        val first = Logic.affirmationOfDay(content, TODAY)
        assertEquals(first, Logic.affirmationOfDay(content, TODAY))
        assertTrue(first != null && content.affirmations.any { it.id == first.id })
    }

    @Test
    fun affirmationOfDay_emptyPackIsNull() {
        assertNull(Logic.affirmationOfDay(ContentPack(), TODAY))
    }

    @Test
    fun affirmationOfDay_variesAcrossDays() {
        val content = TestFixtures.content()
        val seen = (0L until 30L)
            .mapNotNull { Logic.affirmationOfDay(content, TODAY + it)?.id }
            .distinct()
        assertTrue("expected variety over 30 days, saw $seen", seen.size > 1)
    }

    @Test
    fun exercisesForToday_deterministicDistinctSubset() {
        val content = TestFixtures.content()
        val picks = Logic.exercisesForToday(content, TODAY)
        assertEquals(picks, Logic.exercisesForToday(content, TODAY))
        assertEquals(3, picks.size)
        assertEquals(3, picks.map { it.id }.distinct().size)
        assertTrue(picks.all { pick -> content.exercises.any { it.id == pick.id } })
    }

    @Test
    fun exercisesForToday_emptyPackIsEmpty() {
        assertTrue(Logic.exercisesForToday(ContentPack(), TODAY).isEmpty())
    }

    @Test
    fun exercisesForToday_variesAcrossDays() {
        val content = TestFixtures.content()
        val seen = (0L until 14L)
            .map { day -> Logic.exercisesForToday(content, TODAY + day).map { it.id } }
            .distinct()
        assertTrue("expected variety over 14 days", seen.size > 1)
    }

    @Test
    fun todayEpochDay_matchesLocalDate() {
        val expected = java.time.LocalDate.now().toEpochDay()
        assertTrue(abs(Logic.todayEpochDay() - expected) <= 1)
    }

    // ---------- fixtures / defaults sanity ----------

    @Test
    fun defaultAppState_isFreshAndCarriesContent() {
        val content = TestFixtures.content()
        val state = com.krish.canopy.data.defaultAppState(content)
        assertFalse(state.onboarded)
        assertEquals(content, state.content)
        assertTrue(state.checkIns.isEmpty())
        assertTrue(state.sosSessions.isEmpty())
        assertEquals(8, state.reminders.morningHour)
        assertEquals(21, state.reminders.eveningHour)
    }
}
