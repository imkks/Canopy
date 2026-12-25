package com.krish.canopy.ui

/**
 * Manual navigation routes (see CONTRACT.md). The shell keeps a route stack:
 * tab routes reset the stack, everything else pushes, system back pops.
 */
sealed interface Route {
    data object Onboarding : Route
    data object Today : Route
    data object Learn : Route
    data object Tools : Route
    data object Progress : Route
    data object Profile : Route
    data object Sos : Route
    data object CheckIn : Route
    data object Paywall : Route
    data object Blocker : Route
    data object Journal : Route
    data object Breathing : Route
    data object Affirmations : Route
    data object Fitness : Route
    data object Ebook : Route
    data class LessonDetail(val id: String) : Route
    data class WorksheetDetail(val id: String) : Route
    data class CourseDetail(val id: String) : Route
    data class SessionPlayer(val courseId: String, val sessionId: String) : Route
}

enum class Tab(val route: Route, val label: String) {
    Today(Route.Today, "Today"),
    Learn(Route.Learn, "Learn"),
    Tools(Route.Tools, "Tools"),
    Progress(Route.Progress, "Progress"),
    Profile(Route.Profile, "Profile"),
}

val Route.isTabRoute: Boolean
    get() = Tab.entries.any { it.route == this }

val Route.tabOrNull: Tab?
    get() = Tab.entries.firstOrNull { it.route == this }
