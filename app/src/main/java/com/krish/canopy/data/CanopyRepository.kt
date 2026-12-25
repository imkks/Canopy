package com.krish.canopy.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single source of truth for Canopy state: Room tables + bundled content,
 * exposed as one [StateFlow] of [AppState]. Everything is local-only; there
 * is no account, no network, and no analytics.
 *
 * Writes: [update] reads a fresh snapshot from Room (so it never acts on a
 * stale [state] value), applies the transform, then rewrites all tables in
 * a single transaction. The data set is one user's check-ins/journal — tiny
 * — so a full rewrite is simpler and safer than diffing, at negligible cost.
 * The content pack is never persisted; it always comes from assets.
 */
class CanopyRepository(
    private val db: CanopyDatabase,
    private val content: ContentPack,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class CoreRows(
        val profile: ProfileEntity?,
        val checkIns: List<CheckInEntity>,
        val sosSessions: List<SosSessionEntity>,
        val journal: List<JournalEntity>,
        val completions: List<CompletionEntity>,
    )

    val state: StateFlow<AppState> = combine(
        combine(
            db.profileDao().observe(),
            db.checkInDao().observeAll(),
            db.sosSessionDao().observeAll(),
            db.journalDao().observeAll(),
            db.completionDao().observeAll(),
        ) { profile, checkIns, sos, journal, completions ->
            CoreRows(profile, checkIns, sos, journal, completions)
        },
        db.worksheetAnswerDao().observeAll(),
        db.blockerItemDao().observeAll(),
        db.settingDao().observeAll(),
    ) { core, worksheetAnswers, blockerItems, settings ->
        assemble(core, worksheetAnswers, blockerItems, settings)
    }.stateIn(scope, SharingStarted.Eagerly, defaultAppState(content))

    /**
     * Applies [transform] to the current persisted state and writes the
     * result back in one transaction. The returned state's content is
     * ignored — the bundled pack always wins.
     */
    suspend fun update(transform: (AppState) -> AppState) {
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val current = snapshotLocked()
                writeLocked(transform(current).copy(content = content))
            }
        }
    }

    /** Seeds the Day-12 demo state (see [demoState]); sets onboarded = true. */
    suspend fun seedDemo() {
        update { demoState() }
    }

    /** Deletes everything, returning to the fresh-install default state. */
    suspend fun deleteAll() {
        update { defaultAppState(content) }
    }

    /**
     * Serialises [state] to a versioned JSON export. Content is excluded
     * (it ships with the app); the PIN hash is included so a restore keeps
     * the app lock — it is a salted SHA-256 hash, never the raw PIN.
     */
    fun exportJson(state: AppState): String {
        val root = JSONObject()
        root.put("app", "canopy")
        root.put("kind", "state-export")
        root.put("version", EXPORT_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("profile", JSONObject().apply {
            put("name", state.profile.name)
            put("startDateEpochDay", state.profile.startDateEpochDay)
            put("reasons", JSONArray(state.profile.reasons))
            put("letter", state.profile.letter)
            put("quizScore", state.profile.quizScore)
            put("pattern", state.profile.pattern)
            put("mindPoints", state.profile.mindPoints)
        })
        root.put("checkIns", JSONArray().apply {
            state.checkIns.forEach { c ->
                put(JSONObject().apply {
                    put("dateEpochDay", c.dateEpochDay)
                    put("mood", c.mood)
                    put("emotions", JSONArray(c.emotions))
                    put("tempted", c.tempted)
                    put("whenLabel", c.whenLabel)
                    put("whyLabel", c.whyLabel)
                    put("note", c.note)
                })
            }
        })
        root.put("sosSessions", JSONArray().apply {
            state.sosSessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("timestampMillis", s.timestampMillis)
                    put("trigger", s.trigger)
                    put("intensityBefore", s.intensityBefore)
                    put("intensityAfter", s.intensityAfter)
                    put("outcome", s.outcome)
                    put("durationSec", s.durationSec)
                })
            }
        })
        root.put("journal", JSONArray().apply {
            state.journal.forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("timestampMillis", j.timestampMillis)
                    put("title", j.title)
                    put("body", j.body)
                    put("kind", j.kind)
                })
            }
        })
        root.put("completedExercises", JSONArray(state.completedExercises.sorted()))
        root.put("completedLessons", JSONArray(state.completedLessons.sorted()))
        root.put("worksheetAnswers", JSONObject().apply {
            state.worksheetAnswers.forEach { (key, value) -> put(key, value) }
        })
        root.put("completedSessions", JSONArray(state.completedSessions.sorted()))
        root.put("downloadedCourses", JSONArray(state.downloadedCourses.sorted()))
        root.put("favouriteAffirmations", JSONArray(state.favouriteAffirmations.sorted()))
        root.put("blockerItems", JSONArray().apply {
            state.blockerItems.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("label", b.label)
                    put("kind", b.kind)
                    put("allowed", b.allowed)
                    put("enabled", b.enabled)
                })
            }
        })
        root.put("premiumUnlocked", state.premiumUnlocked)
        root.put("pinHash", state.pinHash ?: JSONObject.NULL)
        root.put("reminders", JSONObject().apply {
            put("morningEnabled", state.reminders.morningEnabled)
            put("morningHour", state.reminders.morningHour)
            put("morningMinute", state.reminders.morningMinute)
            put("eveningEnabled", state.reminders.eveningEnabled)
            put("eveningHour", state.reminders.eveningHour)
            put("eveningMinute", state.reminders.eveningMinute)
        })
        root.put("onboarded", state.onboarded)
        return root.toString(2)
    }

    /**
     * Validates and imports an [exportJson] payload, replacing all state.
     * Returns false (changing nothing) when the JSON is malformed, is not a
     * Canopy export, or carries an unsupported version.
     */
    suspend fun importJson(json: String): Boolean {
        val parsed = parseImport(json) ?: return false
        update { parsed }
        return true
    }

    // ------------------------------------------------------------------
    // Persistence internals
    // ------------------------------------------------------------------

    private suspend fun snapshotLocked(): AppState = assemble(
        CoreRows(
            profile = db.profileDao().get(),
            checkIns = db.checkInDao().getAll(),
            sosSessions = db.sosSessionDao().getAll(),
            journal = db.journalDao().getAll(),
            completions = db.completionDao().getAll(),
        ),
        worksheetAnswers = db.worksheetAnswerDao().getAll(),
        blockerItems = db.blockerItemDao().getAll(),
        settings = db.settingDao().getAll(),
    )

    /** Rewrites every table from [state]. Caller must hold a transaction. */
    private suspend fun writeLocked(state: AppState) {
        db.profileDao().deleteAll()
        db.checkInDao().deleteAll()
        db.sosSessionDao().deleteAll()
        db.journalDao().deleteAll()
        db.completionDao().deleteAll()
        db.worksheetAnswerDao().deleteAll()
        db.blockerItemDao().deleteAll()
        db.settingDao().deleteAll()

        db.profileDao().insert(
            ProfileEntity(
                name = state.profile.name,
                startDateEpochDay = state.profile.startDateEpochDay,
                reasons = state.profile.reasons,
                letter = state.profile.letter,
                quizScore = state.profile.quizScore,
                pattern = state.profile.pattern,
                mindPoints = state.profile.mindPoints,
            ),
        )
        db.checkInDao().insertAll(state.checkIns.map { c ->
            CheckInEntity(
                dateEpochDay = c.dateEpochDay,
                mood = c.mood.coerceIn(1, 5),
                emotions = c.emotions,
                tempted = c.tempted,
                whenLabel = c.whenLabel,
                whyLabel = c.whyLabel,
                note = c.note,
            )
        })
        db.sosSessionDao().insertAll(state.sosSessions.map { s ->
            SosSessionEntity(
                id = s.id,
                timestampMillis = s.timestampMillis,
                trigger = s.trigger,
                intensityBefore = s.intensityBefore.coerceIn(0, 10),
                intensityAfter = s.intensityAfter.coerceIn(0, 10),
                outcome = s.outcome,
                durationSec = s.durationSec.coerceAtLeast(0),
            )
        })
        db.journalDao().insertAll(state.journal.map { j ->
            JournalEntity(j.id, j.timestampMillis, j.title, j.body, j.kind)
        })
        db.completionDao().insertAll(
            buildList {
                state.completedExercises.forEach { add(CompletionEntity(KIND_EXERCISE, it)) }
                state.completedLessons.forEach { add(CompletionEntity(KIND_LESSON, it)) }
                state.completedSessions.forEach { add(CompletionEntity(KIND_SESSION, it)) }
                state.downloadedCourses.forEach { add(CompletionEntity(KIND_COURSE_DOWNLOAD, it)) }
                state.favouriteAffirmations.forEach {
                    add(CompletionEntity(KIND_FAVOURITE_AFFIRMATION, it))
                }
            },
        )
        db.worksheetAnswerDao().insertAll(
            state.worksheetAnswers.map { (key, value) -> WorksheetAnswerEntity(key, value) },
        )
        db.blockerItemDao().insertAll(state.blockerItems.mapIndexed { index, b ->
            BlockerItemEntity(b.id, b.label, b.kind, b.allowed, b.enabled, sortOrder = index)
        })
        db.settingDao().insertAll(
            buildList {
                add(SettingEntity(KEY_PREMIUM, state.premiumUnlocked.toString()))
                add(SettingEntity(KEY_ONBOARDED, state.onboarded.toString()))
                state.pinHash?.let { add(SettingEntity(KEY_PIN_HASH, it)) }
                add(SettingEntity(KEY_MORNING_ENABLED, state.reminders.morningEnabled.toString()))
                add(SettingEntity(KEY_MORNING_HOUR, state.reminders.morningHour.toString()))
                add(SettingEntity(KEY_MORNING_MINUTE, state.reminders.morningMinute.toString()))
                add(SettingEntity(KEY_EVENING_ENABLED, state.reminders.eveningEnabled.toString()))
                add(SettingEntity(KEY_EVENING_HOUR, state.reminders.eveningHour.toString()))
                add(SettingEntity(KEY_EVENING_MINUTE, state.reminders.eveningMinute.toString()))
            },
        )
    }

    private fun assemble(
        core: CoreRows,
        worksheetAnswers: List<WorksheetAnswerEntity>,
        blockerItems: List<BlockerItemEntity>,
        settings: List<SettingEntity>,
    ): AppState {
        val defaults = defaultAppState(content)
        val settingMap = settings.associate { it.key to it.value }
        fun settingBoolean(key: String, fallback: Boolean): Boolean =
            settingMap[key]?.toBooleanStrictOrNull() ?: fallback
        fun settingInt(key: String, fallback: Int): Int =
            settingMap[key]?.toIntOrNull() ?: fallback

        fun completionsOf(kind: String): Set<String> =
            core.completions.filter { it.kind == kind }.map { it.itemId }.toSet()

        return AppState(
            profile = core.profile?.let { p ->
                Profile(
                    name = p.name,
                    startDateEpochDay = p.startDateEpochDay,
                    reasons = p.reasons,
                    letter = p.letter,
                    quizScore = p.quizScore,
                    pattern = p.pattern,
                    mindPoints = p.mindPoints,
                )
            } ?: defaults.profile,
            checkIns = core.checkIns.map { c ->
                CheckIn(
                    dateEpochDay = c.dateEpochDay,
                    mood = c.mood.coerceIn(1, 5),
                    emotions = c.emotions,
                    tempted = c.tempted,
                    whenLabel = c.whenLabel,
                    whyLabel = c.whyLabel,
                    note = c.note,
                )
            },
            sosSessions = core.sosSessions.map { s ->
                SosSession(
                    id = s.id,
                    timestampMillis = s.timestampMillis,
                    trigger = s.trigger,
                    intensityBefore = s.intensityBefore.coerceIn(0, 10),
                    intensityAfter = s.intensityAfter.coerceIn(0, 10),
                    outcome = s.outcome,
                    durationSec = s.durationSec.coerceAtLeast(0),
                )
            },
            journal = core.journal.map { j ->
                JournalEntry(j.id, j.timestampMillis, j.title, j.body, j.kind)
            },
            completedExercises = completionsOf(KIND_EXERCISE),
            completedLessons = completionsOf(KIND_LESSON),
            worksheetAnswers = worksheetAnswers.associate { it.key to it.value },
            completedSessions = completionsOf(KIND_SESSION),
            downloadedCourses = completionsOf(KIND_COURSE_DOWNLOAD),
            favouriteAffirmations = completionsOf(KIND_FAVOURITE_AFFIRMATION),
            blockerItems = blockerItems.map { b ->
                BlockerItem(b.id, b.label, b.kind, b.allowed, b.enabled)
            },
            premiumUnlocked = settingBoolean(KEY_PREMIUM, defaults.premiumUnlocked),
            pinHash = settingMap[KEY_PIN_HASH]?.takeIf { it.isNotEmpty() },
            reminders = Reminders(
                morningEnabled = settingBoolean(KEY_MORNING_ENABLED, defaults.reminders.morningEnabled),
                morningHour = settingInt(KEY_MORNING_HOUR, defaults.reminders.morningHour)
                    .coerceIn(0, 23),
                morningMinute = settingInt(KEY_MORNING_MINUTE, defaults.reminders.morningMinute)
                    .coerceIn(0, 59),
                eveningEnabled = settingBoolean(KEY_EVENING_ENABLED, defaults.reminders.eveningEnabled),
                eveningHour = settingInt(KEY_EVENING_HOUR, defaults.reminders.eveningHour)
                    .coerceIn(0, 23),
                eveningMinute = settingInt(KEY_EVENING_MINUTE, defaults.reminders.eveningMinute)
                    .coerceIn(0, 59),
            ),
            content = content,
            onboarded = settingBoolean(KEY_ONBOARDED, defaults.onboarded),
        )
    }

    // ------------------------------------------------------------------
    // Import parsing (validating; returns null on anything unrecognisable)
    // ------------------------------------------------------------------

    private fun parseImport(json: String): AppState? {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            return null
        }
        if (root.has("version") && root.optInt("version", -1) != EXPORT_VERSION) return null
        // Accept both our flat export and a {"state": {...}} wrapper.
        val stateObj = root.optJSONObject("state") ?: root
        val profileObj = stateObj.optJSONObject("profile") ?: return null

        fun JSONArray?.strings(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { i ->
                optString(i).takeIf { it.isNotEmpty() }
            }
        }
        fun JSONArray?.objects(): List<JSONObject> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { i -> optJSONObject(i) }
        }

        val defaults = defaultAppState(content)
        val remindersObj = stateObj.optJSONObject("reminders")
        val worksheetObj = stateObj.optJSONObject("worksheetAnswers")
        val pinHash = stateObj.optString("pinHash")
            .takeIf { it.isNotEmpty() && it != "null" }

        return AppState(
            profile = Profile(
                name = profileObj.optString("name"),
                startDateEpochDay = profileObj.optLong(
                    "startDateEpochDay",
                    defaults.profile.startDateEpochDay,
                ),
                reasons = profileObj.optJSONArray("reasons").strings(),
                letter = profileObj.optString("letter"),
                quizScore = profileObj.optInt("quizScore").coerceIn(0, 100),
                pattern = profileObj.optString("pattern"),
                mindPoints = profileObj.optInt("mindPoints").coerceAtLeast(0),
            ),
            checkIns = stateObj.optJSONArray("checkIns").objects().map { c ->
                CheckIn(
                    dateEpochDay = c.optLong("dateEpochDay"),
                    mood = c.optInt("mood", 3).coerceIn(1, 5),
                    emotions = c.optJSONArray("emotions").strings(),
                    tempted = c.optBoolean("tempted"),
                    whenLabel = c.optString("whenLabel"),
                    whyLabel = c.optString("whyLabel"),
                    note = c.optString("note"),
                )
            }.filter { it.dateEpochDay > 0L },
            sosSessions = stateObj.optJSONArray("sosSessions").objects().map { s ->
                SosSession(
                    id = s.optString("id"),
                    timestampMillis = s.optLong("timestampMillis"),
                    trigger = s.optString("trigger"),
                    intensityBefore = s.optInt("intensityBefore").coerceIn(0, 10),
                    intensityAfter = s.optInt("intensityAfter").coerceIn(0, 10),
                    outcome = s.optString("outcome", "rode_out"),
                    durationSec = s.optInt("durationSec").coerceAtLeast(0),
                )
            }.filter { it.id.isNotEmpty() },
            journal = stateObj.optJSONArray("journal").objects().map { j ->
                JournalEntry(
                    id = j.optString("id"),
                    timestampMillis = j.optLong("timestampMillis"),
                    title = j.optString("title"),
                    body = j.optString("body"),
                    kind = j.optString("kind", "journal"),
                )
            }.filter { it.id.isNotEmpty() },
            completedExercises = stateObj.optJSONArray("completedExercises").strings().toSet(),
            completedLessons = stateObj.optJSONArray("completedLessons").strings().toSet(),
            worksheetAnswers = if (worksheetObj == null) {
                emptyMap()
            } else {
                worksheetObj.keys().asSequence()
                    .associateWith { key -> worksheetObj.optString(key) }
            },
            completedSessions = stateObj.optJSONArray("completedSessions").strings().toSet(),
            downloadedCourses = stateObj.optJSONArray("downloadedCourses").strings().toSet(),
            favouriteAffirmations = stateObj.optJSONArray("favouriteAffirmations").strings().toSet(),
            blockerItems = stateObj.optJSONArray("blockerItems").objects().map { b ->
                BlockerItem(
                    id = b.optString("id"),
                    label = b.optString("label"),
                    kind = b.optString("kind", "keyword"),
                    allowed = b.optBoolean("allowed"),
                    enabled = b.optBoolean("enabled", true),
                )
            }.filter { it.id.isNotEmpty() && it.label.isNotEmpty() },
            premiumUnlocked = stateObj.optBoolean("premiumUnlocked"),
            pinHash = pinHash,
            reminders = Reminders(
                morningEnabled = remindersObj?.optBoolean(
                    "morningEnabled", defaults.reminders.morningEnabled,
                ) ?: defaults.reminders.morningEnabled,
                morningHour = (remindersObj?.optInt(
                    "morningHour", defaults.reminders.morningHour,
                ) ?: defaults.reminders.morningHour).coerceIn(0, 23),
                morningMinute = (remindersObj?.optInt(
                    "morningMinute", defaults.reminders.morningMinute,
                ) ?: defaults.reminders.morningMinute).coerceIn(0, 59),
                eveningEnabled = remindersObj?.optBoolean(
                    "eveningEnabled", defaults.reminders.eveningEnabled,
                ) ?: defaults.reminders.eveningEnabled,
                eveningHour = (remindersObj?.optInt(
                    "eveningHour", defaults.reminders.eveningHour,
                ) ?: defaults.reminders.eveningHour).coerceIn(0, 23),
                eveningMinute = (remindersObj?.optInt(
                    "eveningMinute", defaults.reminders.eveningMinute,
                ) ?: defaults.reminders.eveningMinute).coerceIn(0, 59),
            ),
            content = content,
            onboarded = stateObj.optBoolean("onboarded"),
        )
    }

    // ------------------------------------------------------------------
    // Demo seed: Day 12, ported from app-v1/logic.js demoState()
    // (start = today-11 so the inclusive streak reads Day 12; 4 SOS wins
    // + 1 struggling; 11 check-ins with today left open; premium OFF so
    // gating is visible).
    // ------------------------------------------------------------------

    private fun demoState(): AppState {
        val today = LocalDate.now().toEpochDay()
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val moods = listOf(3, 3, 4, 2, 4, 3, 4, 4, 3, 5, 4)
        val checkIns = (11 downTo 1).map { daysAgo ->
            val tempted = daysAgo % 3 == 0
            CheckIn(
                dateEpochDay = today - daysAgo,
                mood = moods[11 - daysAgo],
                emotions = if (tempted) listOf("Stressed") else listOf("Calm", "Hopeful"),
                tempted = tempted,
                whenLabel = if (tempted) "Evening" else "",
                whyLabel = if (tempted) "Boredom" else "",
                note = when (daysAgo) {
                    7 -> "Woke up clear-headed. Walk after dinner helped."
                    1 -> "Urges are shorter now. Phone in another room."
                    else -> ""
                },
            )
        }

        return AppState(
            profile = Profile(
                name = "Alex",
                startDateEpochDay = today - 11,
                reasons = listOf(
                    "I want my mornings and my focus back",
                    "To be fully present with the people I love",
                    "To prove to myself that I can trust my own word",
                ),
                letter = "Dear future me,\n\nYou planted this tree because you were " +
                    "tired of feeling controlled. The urge will feel urgent, but it " +
                    "is only a wave — you have ridden it before and you can ride it " +
                    "again. Breathe first. Decide after.\n\nYou are already becoming " +
                    "who you wanted to be.",
                quizScore = 58,
                pattern = "Cue-driven",
                // 8 exercises x10 + 5 lessons x15 + 4 SOS wins x20 + 11 check-ins x5.
                mindPoints = 290,
            ),
            checkIns = checkIns,
            sosSessions = listOf(
                SosSession("demo-sos-1", now - 10 * dayMs, "Habit / routine", 8, 6, "struggling", 260),
                SosSession("demo-sos-2", now - 9 * dayMs, "Boredom", 8, 3, "rode_out", 240),
                SosSession("demo-sos-3", now - 6 * dayMs, "Stress", 7, 4, "rode_out", 210),
                SosSession("demo-sos-4", now - 3 * dayMs, "Loneliness", 9, 5, "rode_out", 300),
                SosSession("demo-sos-5", now - 1 * dayMs, "Social media", 6, 2, "rode_out", 180),
            ),
            journal = listOf(
                JournalEntry(
                    "demo-j1", now - 10 * dayMs, "Day 2",
                    "Evenings are the hardest. Tea helped.", "journal",
                ),
                JournalEntry(
                    "demo-j2", now - 7 * dayMs, "One week",
                    "Woke up clear-headed for the first time in months. " +
                        "The tree has a new leaf and so do I.", "journal",
                ),
                JournalEntry(
                    "demo-j3", now - 4 * dayMs, "Stressful day, still here",
                    "Work was rough. Rode the wave instead of feeding it.", "journal",
                ),
                JournalEntry(
                    "demo-j4", now - 1 * dayMs, "Almost two weeks",
                    "Urges are shorter now. Boredom is the one to watch.", "journal",
                ),
            ),
            // Dated keys "yyyy-MM-dd:<exerciseId>", spread over the streak.
            completedExercises = listOf(
                10 to "ex-01", 9 to "ex-03", 8 to "ex-02", 6 to "ex-05",
                5 to "ex-06", 3 to "ex-08", 2 to "ex-11", 1 to "ex-14",
            ).map { (daysAgo, id) ->
                "${LocalDate.ofEpochDay(today - daysAgo)}:$id"
            }.toSet(),
            completedLessons = setOf(
                "lesson-01", "lesson-02", "lesson-03", "lesson-04", "lesson-05",
            ),
            worksheetAnswers = mapOf(
                "ws-01" to "Before: in bed late, scrolling after a long day.\n" +
                    "Feeling underneath: boredom.\n" +
                    "If-then: if it is after 10 pm, then I will charge my phone " +
                    "outside the bedroom and make tea.",
                "ws-02" to "Mornings and focus back.",
            ),
            completedSessions = setOf("course-control-01", "course-control-02"),
            downloadedCourses = emptySet(),
            favouriteAffirmations = setOf("aff-01", "aff-05"),
            blockerItems = listOf(
                BlockerItem("demo-block-1", "casino", "keyword", allowed = false, enabled = true),
                BlockerItem("demo-block-2", "gambling", "keyword", allowed = false, enabled = true),
                BlockerItem("demo-block-3", "betting", "keyword", allowed = false, enabled = true),
                BlockerItem(
                    "demo-block-4", "Short-video feed apps", "app",
                    allowed = false, enabled = true,
                ),
                BlockerItem("demo-allow-1", "wikipedia.org", "site", allowed = true, enabled = true),
            ),
            premiumUnlocked = false,
            pinHash = null,
            reminders = Reminders(),
            content = content,
            onboarded = true,
        )
    }

    companion object {
        private const val EXPORT_VERSION = 1

        private const val KIND_EXERCISE = "exercise"
        private const val KIND_LESSON = "lesson"
        private const val KIND_SESSION = "session"
        private const val KIND_COURSE_DOWNLOAD = "courseDownload"
        private const val KIND_FAVOURITE_AFFIRMATION = "favouriteAffirmation"

        private const val KEY_PREMIUM = "premiumUnlocked"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_PIN_HASH = "pinHash"
        private const val KEY_MORNING_ENABLED = "morningEnabled"
        private const val KEY_MORNING_HOUR = "morningHour"
        private const val KEY_MORNING_MINUTE = "morningMinute"
        private const val KEY_EVENING_ENABLED = "eveningEnabled"
        private const val KEY_EVENING_HOUR = "eveningHour"
        private const val KEY_EVENING_MINUTE = "eveningMinute"

        fun create(context: Context): CanopyRepository {
            val appContext = context.applicationContext
            val db = Room.databaseBuilder(appContext, CanopyDatabase::class.java, "canopy.db")
                .build()
            return CanopyRepository(db, ContentLoader.load(appContext))
        }
    }
}
