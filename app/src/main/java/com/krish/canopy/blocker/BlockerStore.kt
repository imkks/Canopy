package com.krish.canopy.blocker

import android.content.Context
import android.content.SharedPreferences
import com.krish.canopy.data.BlockerItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * On-device mirror of the blocker configuration for [CanopyVpnService].
 *
 * The app's source of truth for list items is Room via AppViewModel, but a
 * VpnService must be able to run (and restart after process death) without
 * the UI/ViewModel, so the UI syncs the effective rules into
 * SharedPreferences whenever the list changes. Schedule and timer-lock
 * live only here (they have no Room model yet); the lock is additionally
 * recorded as a blocker item kind="lock" by the UI for history/visibility.
 */
data class BlockerConfig(
    val blockedDomains: Set<String> = emptySet(),
    val allowedDomains: Set<String> = emptySet(),
    val keywords: Set<String> = emptySet(),
    val scheduleEnabled: Boolean = false,
    val scheduleStartMinute: Int = 22 * 60,
    val scheduleEndMinute: Int = 7 * 60,
    /** Epoch millis until which list changes are locked; 0 = no lock. */
    val lockUntilMs: Long = 0L,
) {
    fun isScheduleActiveNow(minuteOfDay: Int): Boolean = ScheduleRules.isActive(
        scheduleEnabled, scheduleStartMinute, scheduleEndMinute, minuteOfDay,
    )

    fun isLocked(nowMs: Long = System.currentTimeMillis()): Boolean = lockUntilMs > nowMs
}

object BlockerStore {

    private const val PREFS = "canopy_blocker"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): BlockerConfig {
        val p = prefs(context)
        return BlockerConfig(
            blockedDomains = p.getStringSet("blockedDomains", emptySet()) ?: emptySet(),
            allowedDomains = p.getStringSet("allowedDomains", emptySet()) ?: emptySet(),
            keywords = p.getStringSet("keywords", emptySet()) ?: emptySet(),
            scheduleEnabled = p.getBoolean("scheduleEnabled", false),
            scheduleStartMinute = p.getInt("scheduleStartMinute", 22 * 60),
            scheduleEndMinute = p.getInt("scheduleEndMinute", 7 * 60),
            lockUntilMs = p.getLong("lockUntilMs", 0L),
        )
    }

    /**
     * Derive effective DNS rules from the user's blocker items.
     * - kind="site", not allowed, enabled -> blocked domain (normalised;
     *   entries that do not parse as domains are skipped here and flagged
     *   in the UI).
     * - kind="site", allowed, enabled -> allow-list domain (always wins).
     * - kind="keyword", not allowed, enabled -> domain-label keyword.
     * - kind="app" is intentionally NOT enforced: DNS filtering cannot
     *   reliably attribute queries to apps, and the UI says so honestly.
     */
    fun syncFromItems(context: Context, items: List<BlockerItem>) {
        val blocked = items
            .filter { it.enabled && !it.allowed && it.kind == "site" }
            .mapNotNull { DomainRules.normalizeDomain(it.label) }
            .toSet()
        val allowed = items
            .filter { it.enabled && it.allowed && it.kind == "site" }
            .mapNotNull { DomainRules.normalizeDomain(it.label) }
            .toSet()
        val keywords = items
            .filter { it.enabled && !it.allowed && it.kind == "keyword" }
            .map { it.label.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        prefs(context).edit()
            .putStringSet("blockedDomains", blocked)
            .putStringSet("allowedDomains", allowed)
            .putStringSet("keywords", keywords)
            .apply()
    }

    fun setSchedule(context: Context, enabled: Boolean, startMinute: Int, endMinute: Int) {
        prefs(context).edit()
            .putBoolean("scheduleEnabled", enabled)
            .putInt("scheduleStartMinute", startMinute.coerceIn(0, 1439))
            .putInt("scheduleEndMinute", endMinute.coerceIn(0, 1439))
            .apply()
    }

    fun setLockUntil(context: Context, lockUntilMs: Long) {
        prefs(context).edit().putLong("lockUntilMs", lockUntilMs).apply()
    }

    /** Observe config changes (used by the VPN service to hot-reload rules). */
    fun registerListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
    }
}

/** Live blocker status, written by the VPN service, read by the UI. */
data class BlockerStatus(
    val running: Boolean = false,
    val startedAtMs: Long = 0L,
    val blockedQueries: Int = 0,
    val forwardedQueries: Int = 0,
    val failedQueries: Int = 0,
    val lastBlockedDomain: String? = null,
    val lastError: String? = null,
)

object BlockerStatusStore {
    private val _state = MutableStateFlow(BlockerStatus())
    val state: StateFlow<BlockerStatus> = _state.asStateFlow()

    fun update(transform: (BlockerStatus) -> BlockerStatus) = _state.update(transform)

    fun reset() {
        _state.value = BlockerStatus()
    }
}
