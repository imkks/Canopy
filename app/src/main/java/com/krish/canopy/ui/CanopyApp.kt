package com.krish.canopy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krish.canopy.audio.CanopyAudioPlayer
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.screens.AffirmationsScreen
import com.krish.canopy.ui.screens.BlockerScreen
import com.krish.canopy.ui.screens.BreathingScreen
import com.krish.canopy.ui.screens.CheckInScreen
import com.krish.canopy.ui.screens.CourseDetailScreen
import com.krish.canopy.ui.screens.EbookScreen
import com.krish.canopy.ui.screens.FitnessScreen
import com.krish.canopy.ui.screens.JournalScreen
import com.krish.canopy.ui.screens.LearnScreen
import com.krish.canopy.ui.screens.LessonDetailScreen
import com.krish.canopy.ui.screens.OnboardingScreen
import com.krish.canopy.ui.screens.PaywallScreen
import com.krish.canopy.ui.screens.ProfileScreen
import com.krish.canopy.ui.screens.ProgressScreen
import com.krish.canopy.ui.screens.SessionPlayerScreen
import com.krish.canopy.ui.screens.SosScreen
import com.krish.canopy.ui.screens.TodayScreen
import com.krish.canopy.ui.screens.ToolsScreen
import com.krish.canopy.ui.screens.WorksheetScreen
import com.krish.canopy.ui.theme.CanopyMotion
import com.krish.canopy.ui.theme.canopy
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * App shell: manual route stack, 5 bottom tabs with the SOS decision pinned
 * above them on tab routes, onboarding gate, PIN
 * lock gate (SOS is never locked), and "route"="sos" deep links from the
 * widget / Quick Settings tile via [deepLink] (route name + nonce).
 */
@Composable
fun CanopyApp(
    vm: AppViewModel,
    deepLink: Pair<String, Int>? = null,
) {
    val state by vm.state.collectAsState()
    val stack = remember { mutableStateListOf<Route>(Route.Today) }
    val current: Route = stack.lastOrNull() ?: Route.Today

    var unlocked by rememberSaveable { mutableStateOf(false) }
    // Re-arm the PIN gate whenever the PIN is cleared or data is wiped, so a
    // PIN set later in the same session still locks.
    LaunchedEffect(state.pinHash) { if (state.pinHash == null) unlocked = false }
    LaunchedEffect(state.onboarded) { if (!state.onboarded) unlocked = false }

    val nav: (Route) -> Unit = remember {
        { route ->
            when {
                route.isTabRoute -> {
                    stack.clear()
                    stack.add(route)
                }
                stack.lastOrNull() != route -> stack.add(route)
            }
        }
    }
    val back: () -> Unit = remember {
        {
            if (stack.size > 1) {
                stack.removeAt(stack.lastIndex)
            } else if (stack.lastOrNull() != Route.Today) {
                stack.clear()
                stack.add(Route.Today)
            }
        }
    }

    LaunchedEffect(deepLink) {
        // "sos" from widget/tile, "checkin" from reminder notifications.
        val target = when (deepLink?.first) {
            "sos" -> Route.Sos
            "checkin" -> Route.CheckIn
            else -> null
        }
        if (target != null && stack.lastOrNull() != target) {
            stack.add(target)
        }
    }

    BackHandler(enabled = stack.size > 1) { back() }

    val pinLocked = state.onboarded && state.pinHash != null && !unlocked
    val showChrome = state.onboarded && !pinLocked && current.isTabRoute

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showChrome) {
                CanopyBottomBar(
                    currentTab = current.tabOrNull ?: Tab.Today,
                    onTab = { nav(it.route) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            val activeKey: Any = when {
                current == Route.Sos -> Route.Sos
                !state.onboarded && (current.isTabRoute || current == Route.Onboarding) ->
                    Route.Onboarding
                pinLocked -> "pin_lock"
                else -> current
            }
            AnimatedContent(
                targetState = activeKey,
                transitionSpec = {
                    val dur = if (targetState == Route.Sos || initialState == Route.Sos) 360 else 220
                    fadeIn(tween(dur, easing = CanopyMotion.easing)) togetherWith
                        fadeOut(tween(dur, easing = CanopyMotion.easing))
                },
                label = "canopyRouteTransition",
            ) { target ->
                when (target) {
                    // SOS bypasses onboarding and PIN gates — safety first.
                    Route.Sos -> SosScreen(vm, nav, back)

                    "pin_lock" -> PinLockGate(
                        vm = vm,
                        onUnlocked = { unlocked = true },
                        onSos = { nav(Route.Sos) },
                    )

                    Route.Onboarding -> OnboardingScreen(vm, nav)
                    Route.Today -> TodayScreen(vm, nav)
                    Route.Learn -> LearnScreen(vm, nav)
                    Route.Tools -> ToolsScreen(vm, nav)
                    Route.Progress -> ProgressScreen(vm, nav)
                    Route.Profile -> ProfileScreen(vm, nav, back)
                    Route.CheckIn -> CheckInScreen(vm, nav, back)
                    Route.Paywall -> PaywallScreen(vm, back)
                    Route.Blocker -> BlockerScreen(vm, back)
                    Route.Journal -> JournalScreen(vm, back)
                    Route.Breathing -> BreathingScreen(vm, back)
                    Route.Affirmations -> AffirmationsScreen(vm, back)
                    Route.Fitness -> FitnessScreen(vm, back)
                    Route.Ebook -> EbookScreen(vm, back)
                    is Route.LessonDetail -> LessonDetailScreen(vm, target.id, nav, back)
                    is Route.WorksheetDetail -> WorksheetScreen(vm, target.id, back)
                    is Route.CourseDetail -> CourseDetailScreen(vm, target.id, nav, back)
                    is Route.SessionPlayer ->
                        SessionPlayerScreen(vm, target.courseId, target.sessionId, back)
                }
            }
        }
    }
}

private fun tabIcon(tab: Tab, selected: Boolean): ImageVector = when (tab) {
    Tab.Today -> if (selected) Icons.Filled.WbSunny else Icons.Outlined.WbSunny
    Tab.Learn -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    Tab.Tools -> if (selected) Icons.Filled.Handyman else Icons.Outlined.Handyman
    Tab.Progress -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
    Tab.Profile -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}

private fun formatMiniDuration(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

/**
 * Global hairline audio mini-player bar docked cleanly above the Material 3
 * NavigationBar whenever soundscapes or course sessions are playing.
 */
@Composable
private fun GlobalNowPlayingBar() {
    val context = LocalContext.current
    val player by CanopyAudioPlayer.state.collectAsState()
    val track = player.track ?: return
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    Column(modifier = Modifier.fillMaxWidth().background(scheme.surface)) {
        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${if (player.isPlaying) "Playing" else "Paused"} · " +
                        "${formatMiniDuration(player.positionMs)} / ${formatMiniDuration(player.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = { CanopyAudioPlayer.toggle(context, track) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    if (player.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (player.isPlaying) "Pause audio" else "Resume audio",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = { CanopyAudioPlayer.stop() },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Stop audio",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Native Material 3 bottom navigation bar synced with the Stitch design:
 * clean hairline divider, sleek warm-amber tinted pill indicator behind the
 * active icon only, filled/outlined icon pairs, and crisp 12sp labels.
 * SOS sits directly in Today's top bar and Tools' hero card so it is always
 * 1 tap away above the fold without crowding every tab's bottom chrome.
 */
@Composable
private fun CanopyBottomBar(
    currentTab: Tab,
    onTab: (Tab) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    Column(modifier = Modifier.background(scheme.surface)) {
        GlobalNowPlayingBar()
        HorizontalDivider(thickness = 1.dp, color = scheme.outlineVariant)
        NavigationBar(
            containerColor = scheme.surface,
            tonalElevation = 0.dp,
        ) {
            Tab.entries.forEach { tab ->
                val selected = tab == currentTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onTab(tab) },
                    icon = {
                        Icon(
                            tabIcon(tab, selected),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = scheme.onSurface,
                        selectedTextColor = scheme.onSurface,
                        indicatorColor = palette.accent.copy(alpha = 0.22f),
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * The day line in miniature: 06:00 to 24:00 on one hairline, the elapsed
 * part in ink, a dot at the current hour in the accent. It belongs on the
 * lock screen because that is a moment in the day, and nowhere else in
 * the shell.
 */
@Composable
private fun DayLine(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    val now = remember { LocalTime.now() }
    val fraction = ((now.hour + now.minute / 60f - 6f) / 18f).coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            val y = size.height / 2f
            drawLine(
                color = scheme.outline,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = scheme.onSurface,
                start = Offset(0f, y),
                end = Offset(size.width * fraction, y),
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(
                color = palette.accent,
                radius = 4.dp.toPx(),
                center = Offset(size.width * fraction, y),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                "06:00",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                now.format(DateTimeFormatter.ofPattern("HH:mm")),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "24:00",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * PIN gate as a journal page, not a dark template slab: the tree without
 * its arc (the day line below carries the hour), the streak as the
 * headline, tabular PIN dots, text-only keys. SOS stays reachable —
 * safety is never locked.
 */
@Composable
private fun PinLockGate(
    vm: AppViewModel,
    onUnlocked: () -> Unit,
    onSos: () -> Unit,
) {
    val state by vm.state.collectAsState()
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme

    val streak = Logic.streakDays(
        state.profile.startDateEpochDay,
        LocalDate.now().toEpochDay(),
    )
    val sosWins = state.sosSessions.count { it.outcome == "rode_out" || it.outcome == "rode" }
    val stage = Logic.treeStage(streak, sosWins)

    fun tryUnlock(candidate: String) {
        if (vm.verifyPin(candidate)) {
            pin = ""
            error = false
            onUnlocked()
        } else {
            error = true
            pin = ""
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
    ) {
        LifeTree(
            stage = stage,
            cleanDays = streak,
            showDayArc = false,
            modifier = Modifier.size(128.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            if (streak >= 1) "Day $streak" else "Your journal",
            style = MaterialTheme.typography.displaySmall,
            color = scheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Enter your PIN to open Canopy",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        DayLine(modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(32.dp))

        // PIN dots: six fixed slots, tabular, filled in ink. An error
        // turns them the semantic colour, not the accent.
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(6) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .then(
                            if (filled) {
                                Modifier.background(
                                    if (error) scheme.error else scheme.onBackground,
                                    CircleShape,
                                )
                            } else {
                                Modifier.border(
                                    1.dp,
                                    if (error) scheme.error else scheme.outline,
                                    CircleShape,
                                )
                            },
                        ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (error) "That PIN did not match" else " ",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.error,
        )
        Spacer(Modifier.height(24.dp))

        // Keypad: digits as text on calm space, no filled circles.
        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "⌫"),
        )
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { key ->
                    when {
                        key.isEmpty() -> Spacer(Modifier.size(64.dp))
                        key == "⌫" -> Surface(
                            onClick = {
                                if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                error = false
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            contentColor = scheme.onSurfaceVariant,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete digit",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        else -> Surface(
                            onClick = {
                                error = false
                                if (pin.length < 6) {
                                    pin += key
                                    if (pin.length == 6) tryUnlock(pin)
                                }
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            contentColor = scheme.onBackground,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    key,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Normal,
                                    color = scheme.onBackground,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = "Open Canopy",
            onClick = { tryUnlock(pin) },
            enabled = pin.length >= 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSos) {
            Text(
                "SOS — no PIN needed",
                color = scheme.secondary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
