package com.krish.canopy

import com.krish.canopy.data.Affirmation
import com.krish.canopy.data.AppState
import com.krish.canopy.data.BlockerItem
import com.krish.canopy.data.CheckIn
import com.krish.canopy.data.ContentPack
import com.krish.canopy.data.Course
import com.krish.canopy.data.CourseSession
import com.krish.canopy.data.Exercise
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.Lesson
import com.krish.canopy.data.Profile
import com.krish.canopy.data.SosSession
import com.krish.canopy.data.Worksheet
import com.krish.canopy.data.defaultAppState

/**
 * Minimal hand-built fixtures for pure-logic tests. Fixed epoch day so
 * every assertion is deterministic on any machine/date.
 * TODAY = epoch day 20000 (2024-10-04).
 */
object TestFixtures {

    const val TODAY: Long = 20_000L

    fun content(): ContentPack = ContentPack(
        exercises = listOf(
            Exercise("ex-breathe", "Breathing reset", "mindfulness", 3, false, "Breathe.", "test"),
            Exercise("ex-walk", "Walk 10 minutes", "movement", 10, false, "Walk.", "test"),
            Exercise("ex-journal", "Journal prompt", "reflection", 5, false, "Write.", "test"),
            Exercise("ex-gratitude", "Gratitude note", "reflection", 2, false, "Thank.", "test"),
            Exercise("ex-pushups", "20 push-ups", "movement", 2, false, "Move.", "test"),
            Exercise("ex-read", "Read a lesson", "learning", 6, true, "Read.", "test")
        ),
        affirmations = listOf(
            Affirmation("af-1", "An urge is a wave.", "calm", false, "test"),
            Affirmation("af-2", "Just this evening.", "calm", false, "test"),
            Affirmation("af-3", "Breathe first. Decide after.", "focus", false, "test"),
            Affirmation("af-4", "Small honest days add up.", "confidence", false, "test")
        ),
        lessons = listOf(
            Lesson("ls-urge", "Why urges feel physical", "understand", 6, false, "Body.", "test"),
            Lesson("ls-evening", "Rewiring your evening", "habits", 9, true, "Body.", "test")
        ),
        worksheets = listOf(
            Worksheet(
                "ws-trigger", "Trigger to choice", "cbt", 5, false,
                listOf("What triggered it?", "What did you choose?"), "test"
            )
        ),
        courses = listOf(
            Course(
                "course-control", "Self-Control", "21 days", true, "test",
                listOf(
                    CourseSession("cs-1", "The pause muscle", 8, "Script."),
                    CourseSession("cs-2", "Naming the urge", 8, "Script.")
                )
            )
        ),
        ebookChapters = listOf(
            Lesson("eb-1", "Break the Loop — Ch 1", "ebook", 10, true, "Chapter.", "test")
        )
    )

    /** Fresh install: not onboarded, empty history. */
    fun freshState(): AppState = defaultAppState(content())

    private fun sos(
        id: String,
        daysAgo: Long,
        trigger: String,
        before: Int,
        after: Int,
        outcome: String
    ): SosSession = SosSession(
        id = id,
        timestampMillis = (TODAY - daysAgo) * 86_400_000L,
        trigger = trigger,
        intensityBefore = before,
        intensityAfter = after,
        outcome = outcome,
        durationSec = 240
    )

    /** 3 wins ("rode", per Models/Logic) + 1 slip; top trigger Boredom; avg before 7.5, after 3.5. */
    fun sosSessions(): List<SosSession> = listOf(
        sos("sos-1", 9, "Boredom", 8, 3, "rode"),
        sos("sos-2", 6, "Stress", 7, 4, "rode"),
        sos("sos-3", 3, "Boredom", 9, 5, "rode"),
        sos("sos-4", 1, "Loneliness", 6, 2, "slipped")
    )

    /** ~24-day streak with check-ins, SOS wins, lessons, journal, blocker on. */
    fun richState(): AppState = freshState().copy(
        profile = Profile(
            name = "Alex",
            startDateEpochDay = TODAY - 23,
            reasons = listOf("Mornings back", "Be present"),
            letter = "Dear future me…",
            quizScore = 55,
            pattern = "Evenings + boredom",
            mindPoints = 420
        ),
        checkIns = (1L..10L).map { daysAgo ->
            CheckIn(
                dateEpochDay = TODAY - daysAgo,
                mood = 4,
                emotions = listOf("Calm", "Proud"),
                tempted = daysAgo % 3L == 0L,
                whenLabel = "Evening",
                whyLabel = "Boredom",
                note = "Walk helped."
            )
        },
        sosSessions = sosSessions(),
        journal = listOf(
            JournalEntry("j-1", (TODAY - 7) * 86_400_000L, "One week", "Clear-headed.", "journal"),
            JournalEntry("j-2", (TODAY - 4) * 86_400_000L, "Hard day", "Rode it out.", "journal"),
            JournalEntry("j-3", (TODAY - 12) * 86_400_000L, "Letter", "Future me…", "letter")
        ),
        completedExercises = setOf(
            "2024-10-01:ex-breathe", "2024-10-02:ex-walk", "2024-10-03:ex-journal"
        ),
        completedLessons = setOf("ls-urge"),
        worksheetAnswers = mapOf("ws-trigger:0" to "Boredom", "ws-trigger:1" to "Walk"),
        completedSessions = setOf("cs-1"),
        blockerItems = listOf(
            BlockerItem("bl-1", "casino", "keyword", allowed = false, enabled = true),
            BlockerItem("bl-2", "banking", "app", allowed = true, enabled = true)
        ),
        onboarded = true
    )
}
