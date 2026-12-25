package com.krish.canopy.ui.screens

/* Lane D — Learn / Tools screens. Content comes from state.content (bundled
 * seed pack); breathing patterns and fitness resets are local seed content
 * (no content-pack model for them yet). Premium gate: state.premiumUnlocked. */

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.data.AppState
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// ---------------------------------------------------------------- palette
private val Forest = Color(0xFF0B2E2A)
private val Amber = Color(0xFFE8A33D)
private val Cream = Color(0xFFFAF6EE)
private val Leaf = Color(0xFF1E5B4F)
private val Ink = Color(0xFF17302B)
private val Muted = Color(0xFF5C6E68)
private val CardWhite = Color(0xFFFFFFFF)
private val SoftLeaf = Color(0xFFE3EFE8)
private val SoftAmber = Color(0xFFFBEED3)

// ------------------------------------------------------- state accessors
private fun AppState.unlocked(): Boolean = premiumUnlocked

// ---------------------------------------------------------------- helpers
@Composable
private fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) { content(); Spacer(Modifier.height(28.dp)) }
}

@Composable
private fun Header(title: String, sub: String, back: (() -> Unit)? = null) {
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
private fun DCard(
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
private fun AmberButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
private fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(16.dp)
    ) { Text(text, color = Leaf, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50.dp))
            .background(if (selected) Leaf else CardWhite)
            .border(1.dp, if (selected) Leaf else SoftLeaf, RoundedCornerShape(50.dp))
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics { contentDescription = "$label filter${if (selected) ", selected" else ""}" }
    ) {
        Text(label, color = if (selected) Color.White else Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun Badge(premium: Boolean, done: Boolean = false) {
    val (label, bg, fg) = when {
        done -> Triple("Done ✓", SoftLeaf, Leaf)
        premium -> Triple("Premium ✦", SoftAmber, Color(0xFF8A5A12))
        else -> Triple("Free", SoftLeaf, Leaf)
    }
    Box(Modifier.clip(RoundedCornerShape(50.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RowCard(
    icon: String, title: String, sub: String, premium: Boolean,
    done: Boolean = false, locked: Boolean = false, onClick: () -> Unit
) {
    DCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(if (locked) SoftAmber else SoftLeaf),
                contentAlignment = Alignment.Center
            ) { Text(if (locked) "🔒" else icon, fontSize = 19.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(sub, color = Muted, fontSize = 13.sp)
            }
            Badge(premium, done)
            Text("  ›", color = Muted, fontSize = 20.sp)
        }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)

private fun mmss(totalSec: Int): String = "%d:%02d".format(totalSec / 60, totalSec % 60)

// ==================================================================== LEARN
@Composable
fun LearnScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val content = state.content
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("All") }
    val q = query.trim().lowercase()
    fun match(vararg parts: String) = q.isEmpty() || parts.joinToString(" ").lowercase().contains(q)
    val lessons = content.lessons.filter { match(it.title, it.category, it.body) }
    val sheets = content.worksheets.filter { match(it.title, it.category) }
    val courses = content.courses.filter { match(it.title, it.subtitle) }
    fun show(name: String) = cat == "All" || cat == name
    val unlocked = state.unlocked()

    ScreenColumn {
        Header("Learn", "Offline library · available offline, no account")
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text("Search lessons, worksheets, courses") },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search learn library" },
            shape = RoundedCornerShape(16.dp)
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Lessons", "Worksheets", "Courses", "Ebook").forEach {
                Chip(it, cat == it) { cat = it }
            }
        }
        DCard(dark = true, onClick = {
            content.courses.lastOrNull()?.let { nav(Route.CourseDetail(it.id)) }
        }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FEATURED · FREE TO START", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Understand the urge, change the loop.", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${content.lessons.size} lessons · ${content.worksheets.size} CBT worksheets · " +
                        "${content.courses.size} guided courses · ebook — all offline.",
                    color = Color(0xFFC9DCD4), fontSize = 14.sp
                )
            }
        }
        if (content.lessons.isEmpty() && content.courses.isEmpty()) {
            Text("Loading your offline library…", color = Muted)
        }
        if (show("Lessons")) {
            SectionTitle("Lessons")
            if (lessons.isEmpty()) Text("No lessons match — try a different search.", color = Muted)
            lessons.forEach { l ->
                val locked = l.premium && !unlocked
                RowCard("▤", l.title, "${l.category} · ${l.minutes} min", l.premium,
                    done = l.id in state.completedLessons, locked = locked) {
                    if (locked) nav(Route.Paywall) else nav(Route.LessonDetail(l.id))
                }
            }
        }
        if (show("Worksheets")) {
            SectionTitle("CBT worksheets")
            if (sheets.isEmpty()) Text("No worksheets match — try a different search.", color = Muted)
            sheets.forEach { w ->
                val locked = w.premium && !unlocked
                val done = state.worksheetAnswers.keys.any { it == w.id || it.startsWith("${w.id}:") }
                RowCard("✎", w.title, "${w.category} · ${w.minutes} min · ${w.prompts.size} prompts",
                    w.premium, done = done, locked = locked) {
                    if (locked) nav(Route.Paywall) else nav(Route.WorksheetDetail(w.id))
                }
            }
        }
        if (show("Courses")) {
            SectionTitle("Guided courses")
            Text("Guided text + timer sessions now — audio arrives with your content packs.",
                color = Muted, fontSize = 13.sp)
            if (courses.isEmpty()) Text("No courses match — try a different search.", color = Muted)
            courses.forEach { c ->
                val done = c.sessions.count { it.id in state.completedSessions }
                val dl = c.id in state.downloadedCourses
                RowCard("🎧", c.title,
                    "${c.sessions.size} sessions · $done done" + if (dl) " · Downloaded ✓" else "",
                    c.premium) { nav(Route.CourseDetail(c.id)) }
            }
        }
        if (show("Ebook")) {
            SectionTitle("Ebook")
            val chapters = content.ebookChapters
            val locked = chapters.any { it.premium } && !unlocked
            RowCard("📖", "The Quiet Comeback",
                "A short, kind field guide · ${chapters.size} chapters",
                premium = true, locked = locked) {
                if (locked) nav(Route.Paywall) else nav(Route.Ebook)
            }
        }
    }
}

@Composable
fun LessonDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val lesson = state.content.lessons.firstOrNull { it.id == id }
    ScreenColumn {
        Header(lesson?.category ?: "Lesson",
            lesson?.let { "${it.minutes} min · ${if (it.premium) "Premium" else "Free"}" } ?: "", back)
        if (lesson == null) {
            Text("This lesson is not in the current content pack.", color = Muted)
            GhostButton("Back to Learn") { back() }
            return@ScreenColumn
        }
        if (lesson.premium && !state.unlocked()) {
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🔒 Premium depth", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Everything important stays free — this lesson is part of premium depth.", color = Muted)
                    AmberButton("See premium depth") { nav(Route.Paywall) }
                }
            }
            return@ScreenColumn
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(lesson.title, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                lesson.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                    Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                }
            }
        }
        val done = lesson.id in state.completedLessons
        AmberButton(if (done) "Completed ✓ — tap to undo" else "Mark complete · +15 mind points") {
            vm.toggleLesson(lesson.id)
        }
    }
}

@Composable
fun WorksheetScreen(vm: AppViewModel, id: String, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val sheet = state.content.worksheets.firstOrNull { it.id == id }
    // Answers may be stored joined under the worksheet id (this screen) or
    // per-prompt as "<id>:<index>" (Models.kt convention) — read both.
    val savedJoined = state.worksheetAnswers[id]
    var answers by remember(id, savedJoined, sheet?.prompts?.size) {
        mutableStateOf(
            List(sheet?.prompts?.size ?: 0) { i ->
                state.worksheetAnswers["$id:$i"]
                    ?: savedJoined?.split("\n---\n")?.getOrElse(i) { "" }
                    ?: ""
            }
        )
    }
    var savedMsg by remember { mutableStateOf(false) }
    ScreenColumn {
        Header("Worksheet", sheet?.let { "${it.minutes} min · answers stay on this phone" } ?: "", back)
        if (sheet == null) {
            Text("This worksheet is not in the current content pack.", color = Muted)
            return@ScreenColumn
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(sheet.title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(sheet.category, color = Muted)
                sheet.prompts.forEachIndexed { i, prompt ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(prompt, color = Ink, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = answers.getOrElse(i) { "" },
                            onValueChange = { v ->
                                answers = answers.toMutableList().also { it[i] = v }; savedMsg = false
                            },
                            modifier = Modifier.fillMaxWidth().height(96.dp)
                                .semantics { contentDescription = prompt },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }
        }
        AmberButton("Save worksheet") {
            vm.saveWorksheet(sheet.id, answers.joinToString("\n---\n")); savedMsg = true
        }
        if (savedMsg) Text("Saved on this phone only ✓", color = Leaf, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CourseDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == id }
    ScreenColumn {
        Header("Guided course", course?.subtitle ?: "", back)
        if (course == null) {
            Text("This course is not in the current content pack.", color = Muted)
            return@ScreenColumn
        }
        val done = course.sessions.count { it.id in state.completedSessions }
        DCard(dark = true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GUIDED COURSE", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(course.title, color = Cream, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text(course.subtitle, color = Color(0xFFC9DCD4), fontSize = 14.sp)
                LinearProgressIndicator(
                    progress = { if (course.sessions.isEmpty()) 0f else done.toFloat() / course.sessions.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50.dp)),
                    color = Amber, trackColor = Leaf
                )
                Text("$done of ${course.sessions.size} sessions done · first session free · " +
                    "captions included with audio packs", color = Color(0xFFC9DCD4), fontSize = 13.sp)
            }
        }
        val downloaded = course.id in state.downloadedCourses
        DCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Download & keep offline", color = Ink, fontWeight = FontWeight.Bold)
                    Text(if (downloaded) "Kept on this device ✓" else "Mark to keep with your content packs",
                        color = Muted, fontSize = 13.sp)
                }
                Switch(checked = downloaded, onCheckedChange = { vm.toggleCourseDownload(course.id) },
                    modifier = Modifier.semantics { contentDescription = "Download and keep offline" })
            }
        }
        course.sessions.forEachIndexed { i, s ->
            val isDone = s.id in state.completedSessions
            val premiumSession = course.premium && i > 0
            val locked = premiumSession && !state.unlocked()
            RowCard("${i + 1}", "Day ${i + 1}: ${s.title}",
                "${s.minutes} min · guided session", premiumSession,
                done = isDone, locked = locked) {
                if (locked) nav(Route.Paywall) else nav(Route.SessionPlayer(course.id, s.id))
            }
        }
    }
}

@Composable
fun SessionPlayerScreen(vm: AppViewModel, courseId: String, sessionId: String, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == courseId }
    val session = course?.sessions?.firstOrNull { it.id == sessionId }
    val total = (session?.minutes ?: 1).coerceAtLeast(1) * 60
    var remaining by remember(sessionId, total) { mutableIntStateOf(total) }
    var running by remember(sessionId) { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && remaining > 0) { delay(1000); remaining-- }
        if (remaining == 0) running = false
    }
    ScreenColumn {
        Header(course?.title ?: "Session", "Guided session", back)
        if (session == null) {
            Text("This session is not in the current content pack.", color = Muted)
            return@ScreenColumn
        }
        DCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(session.title, color = Ink, fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("${session.minutes} min · guided session", color = Muted, textAlign = TextAlign.Center)
                Text(mmss(remaining), color = Leaf, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.semantics { contentDescription = "Time remaining ${mmss(remaining)}" })
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else 1f - remaining.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50.dp)),
                    color = Amber, trackColor = SoftLeaf
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { if (remaining == 0) remaining = total; running = !running },
                        modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Leaf, contentColor = Color.White)
                    ) {
                        Text(
                            if (running) "Pause"
                            else if (remaining in 1 until total) "Resume"
                            else "Play guided session",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { running = false; remaining = total },
                        modifier = Modifier.height(52.dp), shape = RoundedCornerShape(16.dp)
                    ) { Text("Reset", color = Leaf, fontWeight = FontWeight.Bold) }
                }
                Text("Guided session — read slowly, pause between paragraphs. " +
                    "Audio version arrives with content packs.",
                    color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                session.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                    Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                }
            }
        }
        val done = session.id in state.completedSessions
        AmberButton(if (done) "Session completed ✓" else "Complete session") {
            vm.completeSession(session.id); back()
        }
    }
}

@Composable
fun EbookScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val chapters = state.content.ebookChapters
    ScreenColumn {
        Header("Ebook", "${chapters.sumOf { it.minutes }} min · premium depth", back)
        DCard(dark = true) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("The Quiet Comeback", color = Cream, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("A short, kind field guide to changing a habit that has had too much of your time",
                    color = Color(0xFFC9DCD4))
            }
        }
        if (chapters.any { it.premium } && !state.unlocked()) {
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔒 Premium depth", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("The ebook is part of premium depth. Everything important — SOS, streak, " +
                        "check-in, blocker basics, journal — stays free.", color = Muted)
                    GhostButton("Back") { back() }
                }
            }
            return@ScreenColumn
        }
        if (chapters.isEmpty()) Text("Loading your offline library…", color = Muted)
        chapters.forEach { chapter ->
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(chapter.title, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    chapter.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                        Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                    }
                }
            }
        }
    }
}

// ==================================================================== TOOLS
@Composable
fun ToolsScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val moods = state.checkIns.sortedBy { it.dateEpochDay }.takeLast(7).map { it.mood }
    val avgMood = if (moods.isEmpty()) null else moods.average()
    ScreenColumn {
        Header("Tools", "Everything for hard moments — free core, always offline")
        DCard(dark = true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Urge hitting now?", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("3-minute rescue: breathe, surf, remember, act. Free forever.",
                    color = Color(0xFFC9DCD4), fontSize = 14.sp)
                AmberButton("SOS — Ride the urge") { nav(Route.Sos) }
            }
        }
        val tools = listOf(
            Triple("◉", "Breathing", "3 patterns · free") to Route.Breathing,
            Triple("✎", "Journal & letters", "Private, on-device") to Route.Journal,
            Triple("✿", "Affirmations", "${state.content.affirmations.size} cards · favourites") to Route.Affirmations,
            Triple("⚡", "Fitness resets", "4 mini-workouts") to Route.Fitness,
            Triple("⛨", "Blocker", "Keywords + allow-list + lock") to Route.Blocker,
            Triple("🌿", "Check-in", "Mood, why & when") to Route.CheckIn
        )
        tools.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (t, route) ->
                    Box(Modifier.weight(1f)) {
                        DCard(onClick = { nav(route) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(t.first, fontSize = 26.sp)
                                Text(t.second, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(t.third, color = Muted, fontSize = 13.sp)
                                Badge(premium = false)
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle("Mood summary")
                Text(
                    when {
                        avgMood == null -> "No check-ins yet — your first evening check-in starts the pattern."
                        else -> "Last ${moods.size} check-ins average ${"%.1f".format(avgMood)}/5" +
                            (moods.lastOrNull()?.let { " · most recent $it/5" } ?: "") + "."
                    }, color = Muted
                )
                GhostButton("Open check-in") { nav(Route.CheckIn) }
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle("Your reasons")
                if (state.profile.reasons.isEmpty())
                    Text("Add reasons in Profile — they resurface during SOS.", color = Muted)
                else state.profile.reasons.forEach { Text("🌿  $it", color = Ink) }
            }
        }
    }
}

// --------------------------------------------------------------- breathing
private data class ToolBreathPattern(val name: String, val desc: String, val phases: List<Pair<String, Int>>)

private val breathPatterns = listOf(
    ToolBreathPattern("Calm 4·4·6", "In for 4, hold for 4, out for 6. A gentle everyday pattern for settling down.",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out slowly" to 6)),
    ToolBreathPattern("Box 4·4·4·4", "Equal sides. A steady, structured pattern to refocus before a hard moment.",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out" to 4, "Hold, empty" to 4)),
    ToolBreathPattern("Slow 4·7·8", "In for 4, hold for 7, out for 8. An evening wind-down pattern. Breathe normally if dizzy.",
        listOf("Breathe in" to 4, "Hold" to 7, "Breathe out slowly" to 8))
)

@Composable
fun BreathingScreen(vm: AppViewModel, back: () -> Unit) {
    vm.state.collectAsState()
    var patternIdx by remember { mutableIntStateOf(0) }
    val pattern = breathPatterns[patternIdx]
    var running by remember { mutableStateOf(false) }
    var phaseIdx by remember { mutableIntStateOf(0) }
    var phaseLeft by remember { mutableIntStateOf(pattern.phases[0].second) }
    var cycles by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }

    fun reset(p: ToolBreathPattern) {
        running = false; phaseIdx = 0; phaseLeft = p.phases[0].second; cycles = 0; elapsed = 0
    }
    LaunchedEffect(running, patternIdx) {
        while (running) {
            delay(1000); elapsed++
            if (phaseLeft > 1) phaseLeft-- else {
                val next = (phaseIdx + 1) % pattern.phases.size
                if (next == 0) cycles++
                phaseIdx = next; phaseLeft = pattern.phases[next].second
            }
        }
    }
    val phase = pattern.phases[phaseIdx]
    val targetScale = when {
        !running -> 1f
        phase.first.startsWith("Breathe in") -> 1.35f
        phase.first.startsWith("Breathe out") -> 0.8f
        else -> if (phaseIdx == 1) 1.35f else 0.8f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = if (running) phase.second * 1000 else 400),
        label = "breathScale"
    )

    ScreenColumn {
        Header("Breathing", "Free forever · works offline", back)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            breathPatterns.forEachIndexed { i, p ->
                Chip(p.name, i == patternIdx) { patternIdx = i; reset(p) }
            }
        }
        DCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(pattern.desc, color = Muted, textAlign = TextAlign.Center)
                Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(210.dp).scale(scale).clip(CircleShape).background(SoftLeaf))
                    Box(Modifier.size(160.dp).scale(scale).clip(CircleShape).background(Leaf),
                        contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (running) phase.first else "Ready", color = Cream,
                                fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
                            if (running) Text("$phaseLeft", color = Amber, fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Text("${mmss(elapsed)} elapsed · $cycles full cycles", color = Muted,
                    modifier = Modifier.semantics {
                        contentDescription = "Elapsed ${mmss(elapsed)}, $cycles cycles"
                    })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { running = !running },
                        modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest)
                    ) { Text(if (running) "Pause" else "Start", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { reset(pattern) }, modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(16.dp)) {
                        Text("Reset", color = Leaf, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Shoulders down. Jaw loose. You are safe.", color = Muted, fontSize = 13.sp)
            }
        }
    }
}

// ------------------------------------------------------------ affirmations
@Composable
fun AffirmationsScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val deck = state.content.affirmations.filter { !it.premium || state.unlocked() }
    var idx by remember { mutableIntStateOf(0) }
    ScreenColumn {
        Header("Affirmations", "Step through · favourite the ones that land", back)
        if (deck.isEmpty()) {
            Text("Loading your offline library…", color = Muted)
            return@ScreenColumn
        }
        val aff = deck[((idx % deck.size) + deck.size) % deck.size]
        val fav = aff.id in state.favouriteAffirmations
        DCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 22.dp)
            ) {
                Text("✿", fontSize = 30.sp, color = Amber)
                if (aff.category.isNotBlank())
                    Text(aff.category.uppercase(), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("“${aff.text}”", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, lineHeight = 34.sp)
                Badge(premium = aff.premium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { idx-- }, modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(16.dp)) { Text("← Prev", color = Leaf, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { vm.toggleFavouriteAffirmation(aff.id) },
                modifier = Modifier.weight(1.2f).height(52.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (fav) Amber else Leaf,
                    contentColor = if (fav) Forest else Color.White)
            ) { Text(if (fav) "♥ Favourited" else "♡ Favourite", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { idx++ }, modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest)
            ) { Text("Next →", fontWeight = FontWeight.Bold) }
        }
        val favs = state.content.affirmations.filter { it.id in state.favouriteAffirmations }
        if (favs.isNotEmpty()) {
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Your favourites")
                    favs.forEach { Text("♥  ${it.text}", color = Ink) }
                }
            }
        }
        if (!state.unlocked() && state.content.affirmations.any { it.premium }) {
            Text("Premium affirmation packs are part of premium depth — this deck stays free.",
                color = Muted, fontSize = 13.sp)
        }
    }
}

// ----------------------------------------------------------------- fitness
private data class SeedWorkout(
    val title: String, val minutes: Int, val level: String, val desc: String, val steps: List<String>
)

private val seedWorkouts = listOf(
    SeedWorkout("Five-minute wake-up", 5, "Easy", "A gentle morning circuit, no equipment. Stop if anything hurts.",
        listOf("March in place — 60 seconds", "Arm circles — 10 each direction", "Bodyweight squats — 12 reps",
            "Wall push-ups — 12 reps", "Standing side bends — 8 each side", "Slow breathing — 5 breaths")),
    SeedWorkout("Urge-buster circuit", 7, "Medium", "A brisk circuit for restless moments. Rest between moves as needed.",
        listOf("Jumping jacks or step-outs — 40 seconds", "Squats — 15 reps", "Push-ups, wall or floor — 10 reps",
            "Glute bridges — 15 reps", "Fast march or stair climb — 60 seconds", "Plank — 30 seconds",
            "Cool-down walk — 60 seconds")),
    SeedWorkout("Evening stretch & unwind", 10, "Easy", "Slow stretches to close the day. Never force a stretch.",
        listOf("Neck half-circles — 5 each side", "Shoulder & chest opener — 45 seconds",
            "Standing forward fold — 60 seconds", "Hip flexor stretch — 45 seconds each side",
            "Seated spinal twist — 45 seconds each side", "Legs up the wall — 2 minutes")),
    SeedWorkout("Desk break reset", 6, "Easy", "Posture, circulation, and a mental reset in six minutes.",
        listOf("Stand & roll shoulders — 10 each way", "Chair squats — 12 reps", "Calf raises — 15 reps",
            "Standing knee lifts — 10 each side", "Chest opener stretch — 45 seconds", "Walk & breathe — 60 seconds"))
)

@Composable
fun FitnessScreen(vm: AppViewModel, back: () -> Unit) {
    vm.state.collectAsState()
    var selected by remember { mutableIntStateOf(-1) }
    var remaining by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && remaining > 0) { delay(1000); remaining-- }
        if (remaining == 0) running = false
    }
    ScreenColumn {
        Header("Fitness resets", "Move the state, change the urge", back)
        seedWorkouts.forEachIndexed { i, w ->
            RowCard("⚡", w.title, "${w.minutes} min · ${w.level} · ${w.desc}", premium = false) {
                selected = i; remaining = w.minutes * 60; running = false
            }
        }
        if (selected >= 0) {
            val w = seedWorkouts[selected]
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(w.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(w.desc, color = Muted)
                    Text(mmss(remaining), color = Leaf, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                            .semantics { contentDescription = "Workout time remaining ${mmss(remaining)}" })
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { if (remaining == 0) remaining = w.minutes * 60; running = !running },
                            modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest)
                        ) { Text(if (running) "Pause timer" else "Start timer", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { running = false; remaining = w.minutes * 60 },
                            modifier = Modifier.height(52.dp), shape = RoundedCornerShape(16.dp)
                        ) { Text("Reset", color = Leaf, fontWeight = FontWeight.Bold) }
                    }
                    w.steps.forEachIndexed { i, s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(SoftLeaf),
                                contentAlignment = Alignment.Center) {
                                Text("${i + 1}", color = Leaf, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(Modifier.width(10.dp)); Text(s, color = Ink)
                        }
                    }
                    if (remaining == 0)
                        Text("Done ✓ — notice how your body feels now.", color = Leaf, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ----------------------------------------------------------------- blocker
@Composable
fun BlockerScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var newLabel by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf("keyword") }
    var allowLabel by remember { mutableStateOf("") }
    var showTest by remember { mutableStateOf(false) }
    var dnsNote by remember { mutableStateOf<String?>(null) }

    // Timer-lock commitments are stored as blocker items with kind "lock".
    val guarded = state.blockerItems.filter { !it.allowed && it.kind != "lock" }
    val allowed = state.blockerItems.filter { it.allowed }
    val locks = state.blockerItems.filter { it.kind == "lock" }

    ScreenColumn {
        Header("Blocker", "Safety is never paywalled", back)
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Honest status", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(
                    "Protection: your list + lock are saved on this device, and guided Private DNS is " +
                        "available below. This build does not yet filter other apps — full VPN filtering " +
                        "is planned for V1. We will not overclaim.",
                    color = Muted
                )
                Text("${guarded.count { it.enabled }} guarded items on · ${allowed.size} always allowed" +
                    if (locks.isNotEmpty()) " · lock: ${locks.last().label}" else "",
                    color = Leaf, fontWeight = FontWeight.SemiBold)
            }
        }

        SectionTitle("Guarded keywords & sites")
        if (guarded.isEmpty()) Text("None yet — add your trigger words or sites below.", color = Muted)
        guarded.forEach { item ->
            DCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = Ink, fontWeight = FontWeight.Bold)
                        Text(item.kind, color = Muted, fontSize = 13.sp)
                    }
                    Switch(checked = item.enabled, onCheckedChange = { vm.toggleBlocker(item.id) },
                        modifier = Modifier.semantics { contentDescription = "Guard ${item.label}" })
                    TextButton(onClick = { vm.removeBlocker(item.id) }) {
                        Text("Delete", color = Color(0xFF9A4A2F), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("keyword", "site", "app").forEach { k -> Chip(k, newKind == k) { newKind = k } }
                }
                OutlinedTextField(
                    value = newLabel, onValueChange = { newLabel = it }, singleLine = true,
                    label = { Text("Add $newKind to guard") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                AmberButton("Add to blocker list", enabled = newLabel.isNotBlank()) {
                    vm.addBlocker(newLabel.trim(), newKind, false); newLabel = ""
                }
            }
        }

        SectionTitle("Always allowed")
        Text("Banking, maps, work chat — these always win over the guard list.",
            color = Muted, fontSize = 13.sp)
        allowed.forEach { item ->
            DCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = Ink, fontWeight = FontWeight.Bold)
                        Text("always allowed · ${item.kind}", color = Muted, fontSize = 13.sp)
                    }
                    Switch(checked = item.enabled, onCheckedChange = { vm.toggleBlocker(item.id) },
                        modifier = Modifier.semantics { contentDescription = "Allow ${item.label}" })
                    TextButton(onClick = { vm.removeBlocker(item.id) }) {
                        Text("Delete", color = Color(0xFF9A4A2F), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = allowLabel, onValueChange = { allowLabel = it }, singleLine = true,
                    label = { Text("Add always-allowed site or app") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                GhostButton("Add to allow-list") {
                    if (allowLabel.isNotBlank()) {
                        vm.addBlocker(allowLabel.trim(), "site", true); allowLabel = ""
                    }
                }
            }
        }

        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Lock my list")
                Text("Timer lock adds friction when willpower is low. In this build the lock is recorded " +
                    "here as a commitment; enforcement arrives with V1 filtering.",
                    color = Muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(1L, 6L, 24L).forEach { h ->
                        OutlinedButton(
                            onClick = {
                                val until = LocalDateTime.now().plusHours(h)
                                    .format(DateTimeFormatter.ofPattern("EEE HH:mm"))
                                vm.addBlocker("Lock until $until", "lock", false)
                            },
                            modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)
                        ) { Text("${h}h", color = Leaf, fontWeight = FontWeight.Bold) }
                    }
                }
                locks.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔒  ${item.label}", color = Ink, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.removeBlocker(item.id) }) {
                            Text("Remove", color = Color(0xFF9A4A2F), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Guided Private DNS")
                Text("Android can filter at the network level with a family-filtering Private DNS " +
                    "hostname you trust. Canopy can't set this for you — this opens the system setting.",
                    color = Muted, fontSize = 13.sp)
                GhostButton("Open Private DNS settings") {
                    dnsNote = try {
                        context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS")); null
                    } catch (e: ActivityNotFoundException) {
                        try {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            "Opened Settings — search for “Private DNS”."
                        } catch (e2: ActivityNotFoundException) {
                            "Couldn't open Settings on this device — open Settings and search “Private DNS”."
                        }
                    }
                }
                dnsNote?.let { Text(it, color = Leaf, fontSize = 13.sp) }
                AmberButton("Test my protection") { showTest = true }
            }
        }
    }

    if (showTest) {
        AlertDialog(
            onDismissRequest = { showTest = false },
            title = { Text("Protection check") },
            text = {
                Text(
                    "Guard list: ${guarded.count { it.enabled }} of ${guarded.size} items switched on.\n" +
                        "Allow-list: ${allowed.count { it.enabled }} entries always allowed.\n" +
                        "Lock: ${if (locks.isEmpty()) "not set" else locks.last().label}.\n\n" +
                        "Honest status: this build saves your list and guides Private DNS, but does not " +
                        "yet filter other apps. Full VPN filtering is planned for V1 — we will not overclaim."
                )
            },
            confirmButton = { TextButton(onClick = { showTest = false }) { Text("Got it") } }
        )
    }
}

// ----------------------------------------------------------------- journal
@Composable
fun JournalScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<JournalEntry?>(null) }
    var composing by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<JournalEntry?>(null) }
    val entries = state.journal.sortedByDescending { it.timestampMillis }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }

    ScreenColumn {
        Header("Journal & letters", "On this phone only · no sharing, no counts", back)
        if (state.profile.letter.isNotBlank()) {
            DCard(dark = true) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("LETTER TO FUTURE YOU · RESURFACES DURING SOS", color = Amber,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(state.profile.letter, color = Cream, fontSize = 16.sp, lineHeight = 23.sp)
                }
            }
        }
        DCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Today's prompt", color = Ink, fontWeight = FontWeight.Bold)
                Text("What is one thing your future self will thank you for?", color = Muted)
            }
        }
        AmberButton("✎  New entry") { editing = null; composing = true }
        if (entries.isEmpty()) {
            DCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✎", fontSize = 32.sp)
                    Text("No entries yet", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Your first honest paragraph is the hardest — and the most useful.",
                        color = Muted, textAlign = TextAlign.Center)
                }
            }
        }
        entries.forEach { entry ->
            DCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.title.ifBlank { "Entry" }, color = Ink,
                        fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        (if (entry.kind == "letter") "💌 Letter · " else "Journal · ") +
                            LocalDate.ofEpochDay(entry.timestampMillis / 86_400_000L).format(dateFmt),
                        color = Muted, fontSize = 13.sp
                    )
                    Text(entry.body, color = Ink, lineHeight = 22.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editing = entry; composing = true },
                            shape = RoundedCornerShape(12.dp)) {
                            Text("Edit", color = Leaf, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { deleteTarget = entry },
                            shape = RoundedCornerShape(12.dp)) {
                            Text("Delete", color = Color(0xFF9A4A2F), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (composing) {
        var title by remember(editing?.id) { mutableStateOf(editing?.title ?: "") }
        var body by remember(editing?.id) { mutableStateOf(editing?.body ?: "") }
        var kind by remember(editing?.id) { mutableStateOf(editing?.kind ?: "journal") }
        AlertDialog(
            onDismissRequest = { composing = false },
            title = { Text(if (editing == null) "New entry" else "Edit entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Journal", kind == "journal") { kind = "journal" }
                        Chip("Letter", kind == "letter") { kind = "letter" }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true,
                        label = { Text("Title") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = body, onValueChange = { body = it },
                        label = { Text(if (kind == "letter") "Letter to future you" else "Entry") },
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        shape = RoundedCornerShape(12.dp))
                    Text("Private, on-device. Letters resurface during SOS.",
                        color = Muted, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = body.isNotBlank(),
                    onClick = {
                        vm.upsertJournal(
                            JournalEntry(
                                id = editing?.id ?: "j-${System.currentTimeMillis()}",
                                timestampMillis = editing?.timestampMillis ?: System.currentTimeMillis(),
                                title = title.trim(), body = body.trim(), kind = kind
                            )
                        )
                        composing = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { composing = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this entry?") },
            text = {
                Text("“${target.title.ifBlank { "Entry" }}” will be removed from this phone. " +
                    "This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteJournal(target.id); deleteTarget = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Keep it") } }
        )
    }
}
