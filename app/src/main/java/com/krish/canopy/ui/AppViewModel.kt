package com.krish.canopy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krish.canopy.data.AppState
import com.krish.canopy.data.BlockerItem
import com.krish.canopy.data.CanopyRepository
import com.krish.canopy.data.CheckIn
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.Reminders
import com.krish.canopy.data.SosSession
import com.krish.canopy.domain.Logic
import com.krish.canopy.notify.ReminderScheduler
import com.krish.canopy.ui.components.lifeTreeStageName
import com.krish.canopy.ui.screens.dangerWindowFor
import com.krish.canopy.ui.screens.parsePlanProfile
import com.krish.canopy.widget.CanopyWidgetProvider
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.krish.canopy.ui.theme.CanopyThemeChoice
import kotlinx.coroutines.launch

/**
 * Single ViewModel for the whole app (see CONTRACT.md). Screens collect
 * [state] and call fire-and-forget mutators; persistence lives in the
 * repository (Lane B), pure rules in [Logic] (Lane B).
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CanopyRepository = CanopyRepository.create(application)

    val state: StateFlow<AppState> = repository.state

    // v3 theme choice, persisted in prefs (not Room: it is a device
    // preference, not user data, and survives delete-all by design).
    private val themePrefs = application.getSharedPreferences("canopy_theme", android.content.Context.MODE_PRIVATE)
    private val _themeChoice = MutableStateFlow(
        CanopyThemeChoice.fromStorageKey(themePrefs.getString("theme_key", null))
    )
    val themeChoice: StateFlow<CanopyThemeChoice> = _themeChoice
    fun setThemeChoice(choice: CanopyThemeChoice) {
        _themeChoice.value = choice
        themePrefs.edit().putString("theme_key", choice.storageKey).apply()
    }

    // Privacy screen blur (FLAG_SECURE in Android Recents), persisted in prefs.
    private val _privacyBlurEnabled = MutableStateFlow(
        themePrefs.getBoolean("privacy_blur", false)
    )
    val privacyBlurEnabled: StateFlow<Boolean> = _privacyBlurEnabled
    fun setPrivacyBlurEnabled(enabled: Boolean) {
        _privacyBlurEnabled.value = enabled
        themePrefs.edit().putBoolean("privacy_blur", enabled).apply()
    }

    init {
        // v2 paywall OFF: force-unlock any state persisted by v1.
        update { s -> if (s.premiumUnlocked) s else s.copy(premiumUnlocked = true) }
        // Keep the home-screen widget's streak/stage fresh.
        viewModelScope.launch {
            state.collect { s ->
                val today = todayEpochDay()
                val streak = Logic.streakDays(s.profile.startDateEpochDay, today)
                val wins = s.sosSessions.count { it.outcome == "rode" || it.outcome == "rode_out" }
                // Hard hours from the user's own contract answers, so the
                // widget day arc shows the same danger segment as Today.
                val danger = dangerWindowFor(
                    parsePlanProfile(s.profile.reasons).dangerLabel
                )
                val dangerEnd = danger?.range?.substringAfter("–")
                    ?.substringBefore(":")?.toIntOrNull()
                    ?.let { if (it == 0) 24 else it }
                CanopyWidgetProvider.publish(
                    getApplication(), streak,
                    lifeTreeStageName(Logic.treeStage(streak, wins)),
                    danger?.startHour, dangerEnd,
                )
            }
        }
    }

    private fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    private fun update(transform: (AppState) -> AppState) {
        viewModelScope.launch { repository.update(transform) }
    }

    // ---- Onboarding / demo -------------------------------------------------

    fun completeOnboarding(
        name: String,
        reasons: List<String>,
        letter: String,
        answers: List<Int>,
    ) {
        update { s ->
            s.copy(
                onboarded = true,
                profile = s.profile.copy(
                    name = name,
                    reasons = reasons,
                    letter = letter,
                    quizScore = Logic.quizScore(answers),
                    pattern = Logic.quizPattern(answers),
                    startDateEpochDay = todayEpochDay(),
                ),
            )
        }
    }

    fun skipOnboardingDemo() = seedDemo()

    fun seedDemo() {
        viewModelScope.launch { repository.seedDemo() }
    }

    // ---- Today -------------------------------------------------------------

    /** Completed-exercise key is "yyyy-MM-dd:id" for today. */
    fun toggleExercise(id: String) {
        val key = "${LocalDate.now()}:$id"
        update { s ->
            val done = key in s.completedExercises
            s.copy(
                completedExercises = if (done) {
                    s.completedExercises - key
                } else {
                    s.completedExercises + key
                },
                profile = s.profile.copy(
                    mindPoints = (s.profile.mindPoints + if (done) -10 else 10)
                        .coerceAtLeast(0),
                ),
            )
        }
    }

    fun saveCheckIn(checkIn: CheckIn) {
        update { s ->
            val isNewDate = s.checkIns.none { it.dateEpochDay == checkIn.dateEpochDay }
            s.copy(
                checkIns = s.checkIns
                    .filterNot { it.dateEpochDay == checkIn.dateEpochDay } + checkIn,
                profile = if (isNewDate) {
                    s.profile.copy(mindPoints = s.profile.mindPoints + 10)
                } else {
                    s.profile
                },
            )
        }
    }

    // ---- SOS ---------------------------------------------------------------

    fun recordSos(session: SosSession) {
        update { s ->
            val isNew = s.sosSessions.none { it.id == session.id }
            val isWin = session.outcome == "rode_out" || session.outcome == "rode"
            val award = if (isNew && isWin) 25 else 0
            s.copy(
                sosSessions = s.sosSessions.filterNot { it.id == session.id } + session,
                profile = s.profile.copy(
                    mindPoints = s.profile.mindPoints + award,
                ),
            )
        }
    }

    /** Supportive reset: streak restarts today, points and wins are kept. */
    fun slipReset() {
        update { s ->
            s.copy(profile = s.profile.copy(startDateEpochDay = todayEpochDay()))
        }
    }

    // ---- Learn -------------------------------------------------------------

    fun toggleLesson(id: String) {
        update { s ->
            val done = id in s.completedLessons
            s.copy(
                completedLessons = if (done) s.completedLessons - id else s.completedLessons + id,
                profile = s.profile.copy(
                    mindPoints = (s.profile.mindPoints + if (done) -15 else 15)
                        .coerceAtLeast(0),
                ),
            )
        }
    }

    fun saveWorksheet(id: String, answers: String) {
        update { s -> s.copy(worksheetAnswers = s.worksheetAnswers + (id to answers)) }
    }

    fun toggleCourseDownload(id: String) {
        update { s ->
            s.copy(
                downloadedCourses = if (id in s.downloadedCourses) {
                    s.downloadedCourses - id
                } else {
                    s.downloadedCourses + id
                },
            )
        }
    }

    fun completeSession(id: String) {
        update { s ->
            if (id in s.completedSessions) {
                s
            } else {
                s.copy(
                    completedSessions = s.completedSessions + id,
                    profile = s.profile.copy(mindPoints = s.profile.mindPoints + 15),
                )
            }
        }
    }

    // ---- Tools -------------------------------------------------------------

    fun toggleFavouriteAffirmation(id: String) {
        update { s ->
            s.copy(
                favouriteAffirmations = if (id in s.favouriteAffirmations) {
                    s.favouriteAffirmations - id
                } else {
                    s.favouriteAffirmations + id
                },
            )
        }
    }

    fun upsertJournal(entry: JournalEntry) {
        update { s ->
            s.copy(journal = s.journal.filterNot { it.id == entry.id } + entry)
        }
    }

    fun deleteJournal(id: String) {
        update { s -> s.copy(journal = s.journal.filterNot { it.id == id }) }
    }

    fun addBlocker(label: String, kind: String, allowed: Boolean) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        update { s ->
            s.copy(
                blockerItems = s.blockerItems + BlockerItem(
                    id = UUID.randomUUID().toString(),
                    label = trimmed,
                    kind = kind,
                    allowed = allowed,
                    enabled = true,
                ),
            )
        }
    }

    /**
     * Adds a curated list of domains to the guard list in one atomic write,
     * skipping any domain already present (case-insensitive).
     */
    fun addStarterBlockedSites(domains: List<String>) {
        val normalized = domains.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        if (normalized.isEmpty()) return
        update { s ->
            val existing = s.blockerItems
                .filter { !it.allowed && it.kind == "site" }
                .map { it.label.trim().lowercase() }
                .toSet()
            val toAdd = normalized.filterNot { it in existing }.map { domain ->
                BlockerItem(
                    id = UUID.randomUUID().toString(),
                    label = domain,
                    kind = "site",
                    allowed = false,
                    enabled = true,
                )
            }
            if (toAdd.isEmpty()) s else s.copy(blockerItems = s.blockerItems + toAdd)
        }
    }

    fun removeBlocker(id: String) {
        update { s -> s.copy(blockerItems = s.blockerItems.filterNot { it.id == id }) }
    }

    fun toggleBlocker(id: String) {
        update { s ->
            s.copy(
                blockerItems = s.blockerItems.map {
                    if (it.id == id) it.copy(enabled = !it.enabled) else it
                },
            )
        }
    }

    // ---- Premium / PIN / profile -------------------------------------------

    /** v2: paywall is OFF. Kept for API compatibility; always unlocked. */
    fun setPremiumDemo(unlocked: Boolean) {
        update { s -> s.copy(premiumUnlocked = true) }
    }

    fun setPin(pin: String?) {
        update { s -> s.copy(pinHash = pin?.let { Logic.hashPin(it) }) }
    }

    fun verifyPin(pin: String): Boolean {
        val hash = state.value.pinHash ?: return false
        return Logic.verifyPin(pin, hash)
    }

    fun updateProfile(
        name: String,
        reasons: List<String>,
        letter: String,
        startEpochDay: Long,
    ) {
        update { s ->
            s.copy(
                profile = s.profile.copy(
                    name = name,
                    reasons = reasons,
                    letter = letter,
                    startDateEpochDay = startEpochDay,
                ),
            )
        }
    }

    fun setReminders(reminders: Reminders) {
        update { s -> s.copy(reminders = reminders) }
        ReminderScheduler.schedule(getApplication(), reminders)
    }

    // ---- Data --------------------------------------------------------------

    fun deleteAll() {
        // Blocker schedule/lock live in SharedPreferences, not Room.
        getApplication<Application>()
            .getSharedPreferences("canopy_blocker", android.content.Context.MODE_PRIVATE)
            .edit().clear().apply()
        viewModelScope.launch { repository.deleteAll() }
    }

    fun exportJson(): String = repository.exportJson(state.value)

    fun importJson(json: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(repository.importJson(json)) }
    }
}
