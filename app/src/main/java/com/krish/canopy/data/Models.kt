package com.krish.canopy.data

import java.time.LocalDate

/**
 * Domain/state models for Canopy (offline, local-only).
 *
 * Conventions shared with the UI lane:
 *  - Dates are epoch-days ([LocalDate.toEpochDay]); timestamps are epoch millis.
 *  - [CheckIn.mood] is 1..5, SOS intensities are 0..10.
 *  - [SosSession.outcome] is "rode_out" | "struggling" | "slipped".
 *  - [JournalEntry.kind] is "journal" | "letter".
 *  - [BlockerItem.kind] is "keyword" | "app" | "site"; [BlockerItem.allowed]
 *    true means allow-list entry, false means blocked entry.
 *  - [AppState.completedExercises] keys are "yyyy-MM-dd:<exerciseId>" (dated completions).
 *  - [AppState.worksheetAnswers] is keyed by worksheet id; the value holds
 *    that worksheet's answers as one string.
 *  - [AppState.content] is the bundled seed pack, loaded from assets; it is
 *    never persisted to Room and never included in exports.
 *  - [Profile.quizScore] is 0..100 (higher = more support would help);
 *    [Profile.pattern] is a short human label such as "Cue-driven".
 */

data class Profile(
    val name: String = "",
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val reasons: List<String> = emptyList(),
    val letter: String = "",
    val quizScore: Int = 0,
    val pattern: String = "",
    val mindPoints: Int = 0,
)

data class CheckIn(
    val dateEpochDay: Long,
    val mood: Int = 3,
    val emotions: List<String> = emptyList(),
    val tempted: Boolean = false,
    val whenLabel: String = "",
    val whyLabel: String = "",
    val note: String = "",
)

data class SosSession(
    val id: String,
    val timestampMillis: Long,
    val trigger: String = "",
    val intensityBefore: Int = 0,
    val intensityAfter: Int = 0,
    val outcome: String = "rode_out",
    val durationSec: Int = 0,
)

data class JournalEntry(
    val id: String,
    val timestampMillis: Long,
    val title: String = "",
    val body: String = "",
    val kind: String = "journal",
)

data class BlockerItem(
    val id: String,
    val label: String,
    val kind: String = "keyword",
    val allowed: Boolean = false,
    val enabled: Boolean = true,
)

data class Reminders(
    val morningEnabled: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val eveningEnabled: Boolean = true,
    val eveningHour: Int = 21,
    val eveningMinute: Int = 0,
)

data class Exercise(
    val id: String,
    val title: String,
    val category: String = "",
    val minutes: Int = 0,
    val premium: Boolean = false,
    val body: String = "",
    val provenance: String = "seed-original",
)

data class Affirmation(
    val id: String,
    val text: String,
    val category: String = "",
    val premium: Boolean = false,
    val provenance: String = "seed-original",
)

data class Lesson(
    val id: String,
    val title: String,
    val category: String = "",
    val minutes: Int = 0,
    val premium: Boolean = false,
    val body: String = "",
    val provenance: String = "seed-original",
)

data class Worksheet(
    val id: String,
    val title: String,
    val category: String = "",
    val minutes: Int = 0,
    val premium: Boolean = false,
    val prompts: List<String> = emptyList(),
    val provenance: String = "seed-original",
)

data class CourseSession(
    val id: String,
    val title: String,
    val minutes: Int = 0,
    val body: String = "",
)

data class Course(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val premium: Boolean = false,
    val provenance: String = "seed-original",
    val sessions: List<CourseSession> = emptyList(),
)

data class FitnessExercise(
    val id: String,
    val name: String,
    val description: String = "",
    val reps: Int = 12,
    val videoKey: String? = null,
    val imageKey: String? = null,
    val previewImageKey: String? = null,
)

data class FitnessProgram(
    val id: String,
    val title: String,
    val minutes: Int = 3,
    val durationSec: Int = 180,
    val provenance: String = "seed-original",
    val exercises: List<FitnessExercise> = emptyList(),
)

data class BreathingPhase(
    val label: String,
    val subtitle: String = "",
    val seconds: Int = 4,
)

data class BreathingTechnique(
    val id: String,
    val name: String,
    val description: String = "",
    val recommendedSets: Int = 5,
    val gongAsset: String? = null,
    val voiceKey: String? = null,
    val imageKey: String? = null,
    val provenance: String = "seed-original",
    val phases: List<BreathingPhase> = emptyList(),
)

data class AmbientTrack(
    val id: String,
    val title: String,
    val audioKey: String,
    val imageKey: String? = null,
    val fallbackTone: String = "ambient",
    val provenance: String = "seed-original",
)

data class ContentPack(
    val exercises: List<Exercise> = emptyList(),
    val affirmations: List<Affirmation> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val worksheets: List<Worksheet> = emptyList(),
    val courses: List<Course> = emptyList(),
    val ebookChapters: List<Lesson> = emptyList(),
    val starterBlockedSites: List<String> = emptyList(),
    val fitnessPrograms: List<FitnessProgram> = emptyList(),
    val breathingTechniques: List<BreathingTechnique> = emptyList(),
    val ambientTracks: List<AmbientTrack> = emptyList(),
)

data class AppState(
    val profile: Profile = Profile(),
    val checkIns: List<CheckIn> = emptyList(),
    val sosSessions: List<SosSession> = emptyList(),
    val journal: List<JournalEntry> = emptyList(),
    val completedExercises: Set<String> = emptySet(),
    val completedLessons: Set<String> = emptySet(),
    val worksheetAnswers: Map<String, String> = emptyMap(),
    val completedSessions: Set<String> = emptySet(),
    val downloadedCourses: Set<String> = emptySet(),
    val favouriteAffirmations: Set<String> = emptySet(),
    val blockerItems: List<BlockerItem> = emptyList(),
    val premiumUnlocked: Boolean = true, // v2: paywall OFF, everything unlocked
    val pinHash: String? = null,
    val reminders: Reminders = Reminders(),
    val content: ContentPack = ContentPack(),
    val onboarded: Boolean = false,
) {
    companion object {
        /** Fresh-install state: not onboarded, streak starts today, free plan. */
        fun default(content: ContentPack): AppState = AppState(content = content)
    }
}

/** Top-level alias for [AppState.default]. */
fun defaultAppState(content: ContentPack): AppState = AppState.default(content)
