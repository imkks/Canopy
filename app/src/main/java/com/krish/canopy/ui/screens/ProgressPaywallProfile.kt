package com.krish.canopy.ui.screens

/*
 * Lane D — Progress / Paywall / Profile screens.
 * Logic contract: streakDays(start,today), treeStage/treeGrowth(streak,wins),
 * rewiredDims/rewiredOverall(state,today), sosWinRate/avgIntensityDrop/
 * topTrigger(sessions), milestones(streak), todayEpochDay().
 * LifeTree(stage, modifier, growth) from ui.components (named args used).
 */

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.data.Reminders
import com.krish.canopy.domain.Logic
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import com.krish.canopy.ui.components.LifeTree
import com.krish.canopy.ui.components.lifeTreeStageName
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Forest = Color(0xFF0B2E2A)
private val Amber = Color(0xFFE8A33D)
private val Cream = Color(0xFFFAF6EE)
private val Leaf = Color(0xFF1E5B4F)
private val Ink = Color(0xFF17302B)
private val Muted = Color(0xFF5C6E68)
private val CardWhite = Color(0xFFFFFFFF)
private val SoftLeaf = Color(0xFFE3EFE8)
private val SoftAmber = Color(0xFFFBEED3)
private val OnDarkMuted = Color(0xFFC9DCD4)

@Composable
private fun PColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) { content(); Spacer(Modifier.height(28.dp)) }
}

@Composable
private fun PHeader(title: String, sub: String, back: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (back != null) {
            Text(
                "←  Back", color = Leaf, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { back() }
                    .padding(horizontal = 4.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Back" }
            )
        }
        Text(title, color = Ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        if (sub.isNotEmpty()) Text(sub, color = Muted, fontSize = 15.sp)
    }
}

@Composable
private fun PCard(
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var m = modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(if (dark) Forest else CardWhite)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(18.dp)) { content() }
}

@Composable
private fun PAmberButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
private fun PGhostButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(16.dp)
    ) { Text(text, color = Leaf, fontWeight = FontWeight.Bold) }
}

@Composable
private fun PSection(text: String) =
    Text(text, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)

private fun sosWins(outcomes: List<String>): Int =
    outcomes.count { it == "rode" || it == "rode_out" || it == "win" || it == "won" }

private fun epochDayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

// ================================================================= PROGRESS
@Composable
fun ProgressScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = sosWins(state.sosSessions.map { it.outcome })
    val stage = Logic.treeStage(streak, wins)
    val growth = Logic.treeGrowth(streak, wins)
    val dims = Logic.rewiredDims(state, today)
    val overall = Logic.rewiredOverall(state, today)
    val winRate = Logic.sosWinRate(state.sosSessions)
    val (avgBefore, avgAfter) = Logic.avgIntensityDrop(state.sosSessions)
    val topTrigger = Logic.topTrigger(state.sosSessions)
    val milestones = Logic.milestones(streak)
    val nextMilestone = milestones.firstOrNull { !it.second }?.first

    PColumn {
        // Hero tree
        PCard(dark = true) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("PROGRESS", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LifeTree(stage = stage, growth = growth, modifier = Modifier.size(190.dp))
                Text("${lifeTreeStageName(stage)} · Stage ${stage + 1} of 6",
                    color = Cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center)
                Text(
                    "Day $streak · $wins urges ridden out · ${state.profile.mindPoints} mind points" +
                        (nextMilestone?.let { " · next milestone $it days" } ?: " · all milestones earned 🏅"),
                    color = OnDarkMuted, fontSize = 14.sp, textAlign = TextAlign.Center
                )
            }
        }

        // Rewired ring + dimension bars
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 11.dp.toPx()
                            val inset = stroke / 2
                            drawArc(
                                color = SoftLeaf, startAngle = -90f, sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Amber, startAngle = -90f,
                                sweepAngle = 360f * (overall.coerceIn(0, 100) / 100f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$overall%", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("rewired", color = Muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PSection("Rewiring, visibly")
                        Text("Built from your streak, check-ins, SOS wins, lessons and journal — " +
                            "all computed on this phone.", color = Muted, fontSize = 13.sp)
                    }
                }
                dims.forEach { (label, value) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(label, color = Ink, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f))
                            Text("$value%", color = Muted, fontSize = 13.sp)
                        }
                        LinearProgressIndicator(
                            progress = { value.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .semantics { contentDescription = "$label $value percent" },
                            color = Leaf, trackColor = SoftLeaf
                        )
                    }
                }
            }
        }

        // 30-day calendar
        val checkInDays = state.checkIns.map { it.dateEpochDay }.toSet()
        val sosDays = state.sosSessions.map { epochDayOf(it.timestampMillis) }.toSet()
        val slipDays = state.sosSessions.filter { it.outcome == "slipped" }
            .map { epochDayOf(it.timestampMillis) }.toSet()
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PSection("Last 30 days")
                ((today - 29)..today).chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { day ->
                            val slipped = day in slipDays
                            val clean = day >= state.profile.startDateEpochDay && !slipped
                            val bg = when {
                                slipped -> SoftAmber
                                day in checkInDays || day in sosDays -> SoftLeaf
                                clean -> Color(0xFFF1EAD8)
                                else -> Color(0xFFF5F1E6)
                            }
                            val glyph = when {
                                slipped -> "↺"
                                day in sosDays -> "🌿"
                                day in checkInDays -> "✓"
                                clean -> "·"
                                else -> " "
                            }
                            val label = LocalDate.ofEpochDay(day).toString() + when {
                                slipped -> ", supportive reset day"
                                day in sosDays -> ", urge ridden out"
                                day in checkInDays -> ", checked in"
                                clean -> ", clean day"
                                else -> ""
                            } + if (day == today) ", today" else ""
                            Box(
                                Modifier.weight(1f).height(42.dp)
                                    .clip(RoundedCornerShape(12.dp)).background(bg)
                                    .then(
                                        if (day == today)
                                            Modifier.border(2.dp, Amber, RoundedCornerShape(12.dp))
                                        else Modifier
                                    )
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(glyph, fontSize = 13.sp, color = Leaf)
                                    Text("${LocalDate.ofEpochDay(day).dayOfMonth}",
                                        fontSize = 10.sp, color = Muted)
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Text("🌿 SOS win · ✓ check-in · ↺ supportive reset — history is kept, never erased.",
                    color = Muted, fontSize = 12.sp)
            }
        }

        // Milestones
        PSection("Milestones")
        milestones.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (days, earned) ->
                    Box(Modifier.weight(1f)) {
                        PCard {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                                    .semantics {
                                        contentDescription = "$days day milestone" +
                                            if (earned) ", earned" else ", $streak of $days days"
                                    }
                            ) {
                                Text(if (earned) "🏅" else "○", fontSize = 24.sp)
                                Text("$days days", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (earned) "Earned" else "$streak/$days",
                                    color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // Insights
        PSection("Insights")
        val insights = listOf(
            Triple("SOS win rate",
                if (state.sosSessions.isEmpty()) "—" else "$winRate%",
                if (state.sosSessions.isEmpty()) "Your first SOS session starts this"
                else "$wins of ${state.sosSessions.size} sessions ridden out"),
            Triple("Average urge drop",
                if (state.sosSessions.isEmpty()) "—"
                else "${"%.1f".format(avgBefore)} → ${"%.1f".format(avgAfter)}",
                "Intensity before → after SOS"),
            Triple("Top trigger", topTrigger ?: "—",
                if (topTrigger == null) "Patterns appear as you log urges"
                else "Plan support around this one first"),
            Triple("Check-ins", "${state.checkIns.size}",
                if (state.checkIns.isEmpty()) "Evening check-ins build your pattern"
                else "Days you've checked in with yourself")
        )
        insights.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, value, sub) ->
                    Box(Modifier.weight(1f)) {
                        PCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label.uppercase(), color = Muted, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold)
                                Text(value, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text(sub, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // History
        PSection("History")
        val history = buildList {
            state.sosSessions.forEach { s ->
                add(epochDayOf(s.timestampMillis) to
                    "🌿 SOS · ${s.trigger.ifBlank { "Urge" }} · ${s.intensityBefore}→${s.intensityAfter} · " +
                        when (s.outcome) {
                            "slipped" -> "supportive reset"
                            "struggling" -> "still standing"
                            else -> "rode it out"
                        })
            }
            state.checkIns.forEach { c ->
                add(c.dateEpochDay to
                    "✓ Check-in · mood ${c.mood}/5" +
                        if (c.tempted) " · tempted (${c.whyLabel.ifBlank { "noted" }})" else "")
            }
        }.sortedByDescending { it.first }.take(30)
        if (history.isEmpty()) {
            PCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nothing logged yet", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("SOS sessions and check-ins will appear here — your pattern, on-device.",
                        color = Muted)
                    PGhostButton("Do today's check-in") { nav(Route.CheckIn) }
                }
            }
        } else {
            PCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    history.forEach { item ->
                        Row {
                            Text(item.second, color = Ink, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            Text(LocalDate.ofEpochDay(item.first)
                                .format(DateTimeFormatter.ofPattern("d MMM")),
                                color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        if (!state.premiumUnlocked) {
            PGhostButton("Advanced insights are premium depth — see what's included") { nav(Route.Paywall) }
        }
    }
}

// ================================================================== PAYWALL
@Composable
fun PaywallScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = sosWins(state.sosSessions.map { it.outcome })
    var plan by remember { mutableStateOf("annual") }

    val free = listOf(
        "SOS Ride the Urge — never paywalled",
        "Streak + Life Tree",
        "Daily check-in + mood",
        "Blocker basics + lock",
        "Journal, letters & reasons",
        "Starter Learn + CBT worksheets",
        "Breathing + affirmations",
        "Export / delete your data"
    )
    val premium = listOf(
        "3 guided courses (Anxiety, Self-Esteem, Self-Control)",
        "Full Learn library + ebook",
        "Premium worksheets & affirmation packs",
        "Advanced insights",
        "Emotion video packs (content packs)",
        "Life Tree cosmetics (later)"
    )

    PColumn {
        PHeader("", "", back)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LifeTree(
                stage = Logic.treeStage(streak, wins),
                growth = Logic.treeGrowth(streak, wins),
                modifier = Modifier.size(150.dp)
            )
            Text("Everything important is free.\nPremium is depth.",
                color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center, lineHeight = 34.sp)
            Text("No account · works offline · safety features are never paywalled",
                color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        // Centered Canopy split: free vs premium
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) {
                PCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Free forever", color = Leaf, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        free.forEach { Text("✓  $it", color = Ink, fontSize = 13.sp, lineHeight = 18.sp) }
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                PCard(dark = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Premium depth ✦", color = Amber, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        premium.forEach { Text("✦  $it", color = Cream, fontSize = 13.sp, lineHeight = 18.sp) }
                    }
                }
            }
        }

        // Plan shapes — no invented prices
        listOf(
            Triple("annual", "Annual", "Best value · 7-day free trial"),
            Triple("monthly", "Monthly", "Flexible, month to month")
        ).forEach { (id, name, note) ->
            val selected = plan == id
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(if (selected) SoftAmber else CardWhite)
                    .border(if (selected) 2.dp else 1.dp,
                        if (selected) Amber else SoftLeaf, RoundedCornerShape(20.dp))
                    .clickable { plan = id }.padding(16.dp)
                    .semantics { contentDescription = "$name plan${if (selected) ", selected" else ""}" }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(name, color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text(note, color = Muted, fontSize = 13.sp)
                        Text("Price shown from Play at purchase", color = Muted, fontSize = 12.sp)
                    }
                    Text(if (selected) "●" else "○", color = if (selected) Amber else Muted, fontSize = 22.sp)
                }
            }
        }

        if (state.premiumUnlocked) {
            PCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("✦ Premium active (demo)", color = Leaf,
                        fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Text("Premium depth is unlocked on this device for evaluation.",
                        color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    PGhostButton("Turn off demo premium") { vm.setPremiumDemo(false) }
                }
            }
        } else {
            PAmberButton("Demo unlock (evaluation only)") {
                vm.setPremiumDemo(true); back()
            }
            Text("Demo unlock for evaluation only. Real billing arrives via Play Billing — " +
                "no prices are invented here.", color = Muted, fontSize = 12.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        // Continue free — equally prominent
        Button(
            onClick = back,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = Color.White)
        ) { Text("Continue free", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        Text("Cancel anytime in Play · No account · Works offline",
            color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ReminderRow(
    label: String, enabled: Boolean, hour: Int, minute: Int,
    onToggle: (Boolean) -> Unit, onHour: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Ink, fontWeight = FontWeight.SemiBold)
            Text("%02d:%02d".format(hour, minute), color = Muted, fontSize = 13.sp)
        }
        OutlinedButton(onClick = { onHour((hour + 23) % 24) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.semantics { contentDescription = "$label hour minus" }
        ) { Text("−", color = Leaf, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(6.dp))
        OutlinedButton(onClick = { onHour((hour + 1) % 24) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.semantics { contentDescription = "$label hour plus" }
        ) { Text("+", color = Leaf, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(6.dp))
        Switch(checked = enabled, onCheckedChange = onToggle,
            modifier = Modifier.semantics { contentDescription = label })
    }
}

// ================================================================== PROFILE
@Composable
fun ProfileScreen(vm: AppViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val today = Logic.todayEpochDay()
    val streak = Logic.streakDays(state.profile.startDateEpochDay, today)
    val wins = sosWins(state.sosSessions.map { it.outcome })
    val stage = Logic.treeStage(streak, wins)

    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var reasons by remember(state.profile.reasons) {
        mutableStateOf(state.profile.reasons.joinToString("\n"))
    }
    var letter by remember(state.profile.letter) { mutableStateOf(state.profile.letter) }
    var startDay by remember(state.profile.startDateEpochDay) {
        mutableLongStateOf(state.profile.startDateEpochDay)
    }
    var profileSaved by remember { mutableStateOf(false) }

    var reminders by remember(state.reminders) { mutableStateOf(state.reminders) }
    var pin by remember { mutableStateOf("") }
    var pinMsg by remember { mutableStateOf<String?>(null) }
    var dataMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDemo by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        dataMsg = if (uri == null) null else try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(vm.exportJson().toByteArray(Charsets.UTF_8))
            }
            "Exported ✓ — your data, your file."
        } catch (e: Exception) {
            "Export failed: ${e.message ?: "could not write file"}"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = try {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } catch (e: Exception) { null }
            if (json.isNullOrBlank()) {
                dataMsg = "Import failed: could not read that file."
            } else {
                vm.importJson(json) { ok ->
                    dataMsg = if (ok) "Imported ✓ — welcome back."
                    else "Import failed: that file doesn't look like a Canopy export."
                    Toast.makeText(context, dataMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    PColumn {
        PHeader("Profile", "Day $streak · ${lifeTreeStageName(stage)} · ${state.profile.mindPoints} mind points", back)

        // Tree avatar
        PCard(dark = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(92.dp).clip(CircleShape).background(Cream)
                        .border(3.dp, Amber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LifeTree(stage = stage, growth = Logic.treeGrowth(streak, wins),
                        modifier = Modifier.size(80.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.profile.name.ifBlank { "Your canopy" }, color = Cream,
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        (if (state.profile.pattern.isNotBlank()) "${state.profile.pattern} · " else "") +
                            "Day $streak · ${lifeTreeStageName(stage)}",
                        color = OnDarkMuted, fontSize = 14.sp
                    )
                    Text(if (state.premiumUnlocked) "✦ Premium (demo)" else "Free plan",
                        color = Amber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Premium row
        PCard(onClick = { nav(Route.Paywall) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (state.premiumUnlocked) "Premium active (demo)" else "Free plan",
                        color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Everything important is free; premium is depth.", color = Muted, fontSize = 13.sp)
                }
                Text("See premium depth  ›", color = Leaf, fontWeight = FontWeight.Bold)
            }
        }

        // Edit profile
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PSection("You")
                OutlinedTextField(value = name, onValueChange = { name = it; profileSaved = false },
                    singleLine = true, label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Clean start date: ${LocalDate.ofEpochDay(startDay)}" +
                        "  (Day ${Logic.streakDays(startDay, today)})",
                        color = Ink, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-7L to "−7d", -1L to "−1d", 1L to "+1d", 7L to "+7d").forEach { (off, label) ->
                            OutlinedButton(
                                onClick = { startDay = (startDay + off).coerceAtMost(today); profileSaved = false },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                            ) { Text(label, color = Leaf, fontWeight = FontWeight.Bold) }
                        }
                    }
                    PGhostButton("Start date = today") { startDay = today; profileSaved = false }
                }
                OutlinedTextField(value = reasons, onValueChange = { reasons = it; profileSaved = false },
                    label = { Text("Reasons (one per line) — they resurface during SOS") },
                    modifier = Modifier.fillMaxWidth().height(104.dp), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = letter, onValueChange = { letter = it; profileSaved = false },
                    label = { Text("Letter to future you") },
                    modifier = Modifier.fillMaxWidth().height(120.dp), shape = RoundedCornerShape(14.dp))
                PAmberButton("Save profile") {
                    vm.updateProfile(
                        name.trim(),
                        reasons.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        letter.trim(), startDay
                    )
                    profileSaved = true
                }
                if (profileSaved) Text("Saved on this phone only ✓", color = Leaf,
                    fontWeight = FontWeight.SemiBold)
            }
        }

        // Reminders
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PSection("Reminders")
                ReminderRow("Morning check-in", reminders.morningEnabled,
                    reminders.morningHour, reminders.morningMinute,
                    onToggle = { reminders = reminders.copy(morningEnabled = it) },
                    onHour = { reminders = reminders.copy(morningHour = it) })
                ReminderRow("Evening check-in", reminders.eveningEnabled,
                    reminders.eveningHour, reminders.eveningMinute,
                    onToggle = { reminders = reminders.copy(eveningEnabled = it) },
                    onHour = { reminders = reminders.copy(eveningHour = it) })
                PAmberButton("Save reminders") {
                    vm.setReminders(
                        Reminders(
                            morningEnabled = reminders.morningEnabled,
                            morningHour = reminders.morningHour,
                            morningMinute = reminders.morningMinute,
                            eveningEnabled = reminders.eveningEnabled,
                            eveningHour = reminders.eveningHour,
                            eveningMinute = reminders.eveningMinute
                        )
                    )
                    Toast.makeText(context, "Reminders saved", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // PIN + language
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PSection("App lock & language")
                Text(
                    if (state.pinHash != null) "🔐 PIN lock is on. SOS is never locked."
                    else "PIN lock is off. It keeps casual eyes out; SOS is never locked.",
                    color = Muted
                )
                OutlinedTextField(
                    value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                    singleLine = true, label = { Text("New PIN (4–8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        PAmberButton("Set PIN", enabled = pin.length in 4..8) {
                            vm.setPin(pin); pin = ""; pinMsg = "PIN set ✓"
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        PGhostButton("Remove PIN") {
                            vm.setPin(null); pin = ""; pinMsg = "PIN removed"
                        }
                    }
                }
                pinMsg?.let { Text(it, color = Leaf, fontWeight = FontWeight.SemiBold) }
                Text("Language: English", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("More languages arrive with content packs (Türkçe, Español, Italiano and more).",
                    color = Muted, fontSize = 13.sp)
            }
        }

        // Your data
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PSection("Your data")
                Text("🔒 Local-only: no account, no analytics, no data leaves this phone.",
                    color = Leaf, fontWeight = FontWeight.SemiBold)
                PGhostButton("Export my data (JSON)") {
                    exportLauncher.launch("canopy-export.json")
                }
                PGhostButton("Import data") {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
                PGhostButton("Load demo data") { confirmDemo = true }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Delete everything", color = Color(0xFF9A4A2F), fontWeight = FontWeight.Bold) }
                dataMsg?.let { Text(it, color = Leaf, fontWeight = FontWeight.SemiBold) }
            }
        }

        // Privacy
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PSection("Privacy")
                Text("Canopy works fully offline. Your streak, journal, check-ins and blocker " +
                    "list live only on this phone — there is no account and nothing to leak. " +
                    "Export creates a file you control; delete removes everything here.",
                    color = Muted)
            }
        }

        // Crisis resources
        PCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PSection("Help & crisis resources")
                Text("Canopy is a self-help companion, not medical treatment, and makes no cure " +
                    "claims. If urges feel unmanageable, or you are in crisis or thinking of " +
                    "harming yourself, please contact a trusted person, a clinician, or your " +
                    "local emergency services right away. You deserve support from people, " +
                    "not just an app.", color = Muted)
                Text("Reaching out is a strong move, not a failure. 🌿",
                    color = Leaf, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete everything?") },
            text = {
                Text("Your streak, journal, check-ins, SOS history and settings will be removed " +
                    "from this phone. Export first if you might want them back. This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteAll(); confirmDelete = false }) { Text("Delete everything") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep my data") } }
        )
    }
    if (confirmDemo) {
        AlertDialog(
            onDismissRequest = { confirmDemo = false },
            title = { Text("Load demo data?") },
            text = { Text("This replaces your current local data with a demo journey (Day 12).") },
            confirmButton = {
                TextButton(onClick = { vm.seedDemo(); confirmDemo = false }) { Text("Load demo") }
            },
            dismissButton = { TextButton(onClick = { confirmDemo = false }) { Text("Cancel") } }
        )
    }
}
