package com.krish.canopy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.krish.canopy.ui.theme.Amber
import com.krish.canopy.ui.theme.AmberDeep
import com.krish.canopy.ui.theme.AmberSoft
import com.krish.canopy.ui.theme.Cream
import com.krish.canopy.ui.theme.Forest
import com.krish.canopy.ui.theme.ForestDeep
import com.krish.canopy.ui.theme.GlassBorderOnDark
import com.krish.canopy.ui.theme.GlassOnDark
import com.krish.canopy.ui.theme.Muted
import com.krish.canopy.ui.theme.OnDark
import com.krish.canopy.ui.theme.OnDarkMuted
import com.krish.canopy.ui.theme.SurfaceWarm
import java.time.LocalDate

/**
 * App shell (Lane A, see CONTRACT.md): manual route stack, 5 bottom tabs with
 * the amber SOS button pinned above them on tab routes, onboarding gate, PIN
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
        containerColor = Cream,
        bottomBar = {
            if (showChrome) {
                CanopyBottomBar(
                    currentTab = current.tabOrNull ?: Tab.Today,
                    onTab = { nav(it.route) },
                    onSos = { nav(Route.Sos) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Cream),
        ) {
            when {
                // SOS bypasses onboarding and PIN gates — safety first.
                current == Route.Sos -> SosScreen(vm, nav, back)

                !state.onboarded && (current.isTabRoute || current == Route.Onboarding) ->
                    OnboardingScreen(vm, nav)

                pinLocked -> PinLockGate(
                    vm = vm,
                    onUnlocked = { unlocked = true },
                    onSos = { nav(Route.Sos) },
                )

                else -> when (val route = current) {
                    Route.Onboarding -> OnboardingScreen(vm, nav)
                    Route.Today -> TodayScreen(vm, nav)
                    Route.Learn -> LearnScreen(vm, nav)
                    Route.Tools -> ToolsScreen(vm, nav)
                    Route.Progress -> ProgressScreen(vm, nav)
                    Route.Profile -> ProfileScreen(vm, nav, back)
                    Route.Sos -> SosScreen(vm, nav, back) // unreachable, exhaustive
                    Route.CheckIn -> CheckInScreen(vm, nav, back)
                    Route.Paywall -> PaywallScreen(vm, back)
                    Route.Blocker -> BlockerScreen(vm, back)
                    Route.Journal -> JournalScreen(vm, back)
                    Route.Breathing -> BreathingScreen(vm, back)
                    Route.Affirmations -> AffirmationsScreen(vm, back)
                    Route.Fitness -> FitnessScreen(vm, back)
                    Route.Ebook -> EbookScreen(vm, back)
                    is Route.LessonDetail -> LessonDetailScreen(vm, route.id, nav, back)
                    is Route.WorksheetDetail -> WorksheetScreen(vm, route.id, back)
                    is Route.CourseDetail -> CourseDetailScreen(vm, route.id, nav, back)
                    is Route.SessionPlayer ->
                        SessionPlayerScreen(vm, route.courseId, route.sessionId, back)
                }
            }
        }
    }
}

private fun tabIcon(tab: Tab): ImageVector = when (tab) {
    Tab.Today -> Icons.Filled.WbSunny
    Tab.Learn -> Icons.Filled.MenuBook
    Tab.Tools -> Icons.Filled.Handyman
    Tab.Progress -> Icons.Filled.ShowChart
    Tab.Profile -> Icons.Filled.Person
}

@Composable
private fun CanopyBottomBar(
    currentTab: Tab,
    onTab: (Tab) -> Unit,
    onSos: () -> Unit,
) {
    Column(modifier = Modifier.background(SurfaceWarm)) {
        // SOS pinned above the tabs — always one thumb away, never paywalled.
        PrimaryButton(
            text = "SOS — Ride the urge",
            onClick = onSos,
            icon = Icons.Filled.Eco,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        )
        NavigationBar(containerColor = SurfaceWarm, tonalElevation = 0.dp) {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == currentTab,
                    onClick = { onTab(tab) },
                    icon = {
                        Icon(tabIcon(tab), contentDescription = tab.label)
                    },
                    label = {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (tab == currentTab) {
                                FontWeight.ExtraBold
                            } else {
                                FontWeight.Bold
                            },
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AmberDeep,
                        selectedTextColor = Forest,
                        indicatorColor = AmberSoft,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted,
                    ),
                )
            }
        }
    }
}

/** PIN pad gate. SOS stays reachable — safety is never locked. */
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Forest, ForestDeep)),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LifeTree(stage = stage, modifier = Modifier.size(120.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                "Welcome back",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = OnDark,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Enter your PIN to open Canopy.",
                style = MaterialTheme.typography.bodyMedium,
                color = OnDarkMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            // PIN dots (4–6 digits).
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(6) { index ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(
                                when {
                                    index < pin.length -> Amber
                                    error -> Amber.copy(alpha = 0.35f)
                                    else -> GlassBorderOnDark
                                },
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (error) "That PIN didn't match — try again." else " ",
                style = MaterialTheme.typography.bodySmall,
                color = Amber,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))

            // Keypad.
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "⌫"),
            )
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { key ->
                        when {
                            key.isEmpty() -> Spacer(Modifier.size(68.dp))
                            key == "⌫" -> Surface(
                                onClick = {
                                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                    error = false
                                },
                                shape = CircleShape,
                                color = GlassOnDark,
                                contentColor = OnDark,
                                modifier = Modifier.size(68.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Delete digit",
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
                                color = GlassOnDark,
                                contentColor = OnDark,
                                modifier = Modifier.size(68.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        key,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = OnDark,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            PrimaryButton(
                text = "Unlock",
                onClick = { tryUnlock(pin) },
                enabled = pin.length >= 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSos) {
                Text(
                    "Urge hitting? SOS is never locked",
                    color = Amber,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
