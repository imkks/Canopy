package com.krish.canopy.ui.screens

/* Lane Learn/Tools/Blocker/Audio (v2).
 * Everything in Learn and Tools is open in this build: no gates, no badges,
 * no locked states. Audio is the dummy-tone engine in com.krish.canopy.audio
 * until real content packs land; the blocker is the local DNS VPN in
 * com.krish.canopy.blocker with honest status copy. Material icons only. */

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.VpnService
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krish.canopy.audio.AudioTrackInfo
import com.krish.canopy.audio.CanopyAudioPlayer
import com.krish.canopy.audio.DummyTracks
import com.krish.canopy.blocker.BlockerStatusStore
import com.krish.canopy.blocker.BlockerStore
import com.krish.canopy.blocker.CanopyVpnService
import com.krish.canopy.blocker.DnsForwarder
import com.krish.canopy.blocker.DomainRules
import com.krish.canopy.blocker.ScheduleRules
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.Route
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- palette
// Flat cream/ink, forest hero at most once per screen, amber for actions.
private val Forest = Color(0xFF0B2E2A)
private val Amber = Color(0xFFE8A33D)
private val Cream = Color(0xFFFAF6EE)
private val Leaf = Color(0xFF1E5B4F)
private val Ink = Color(0xFF17302B)
private val Muted = Color(0xFF5C6E68)
private val CardWhite = Color(0xFFFFFFFF)
private val SoftLeaf = Color(0xFFE3EFE8)
private val SoftAmber = Color(0xFFFBEED3)
private val BorderSoft = Color(0xFFE4DCC9)
private val DangerInk = Color(0xFF9A4A2F)

// ---------------------------------------------------------------- helpers
@Composable
private fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content(); Spacer(Modifier.height(28.dp)) }
}

@Composable
private fun Header(title: String, sub: String, back: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (back != null) {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable { back() }
                    .heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Back" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Back", color = Leaf, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        Text(title, color = Ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        if (sub.isNotEmpty()) Text(sub, color = Muted, fontSize = 15.sp)
    }
}

/** Flat white card with a hairline border. The default surface. */
@Composable
private fun FlatCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var m = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(CardWhite).border(1.dp, BorderSoft, RoundedCornerShape(16.dp))
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(16.dp)) { content() }
}

/** The one dark hero surface allowed per screen. */
@Composable
private fun HeroCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    var m = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Forest)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(20.dp)) { content() }
}

@Composable
private fun AmberButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Forest),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Leaf, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Leaf, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50.dp))
            .background(if (selected) Leaf else CardWhite)
            .border(1.dp, if (selected) Leaf else BorderSoft, RoundedCornerShape(50.dp))
            .clickable { onClick() }.heightIn(min = 40.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics { contentDescription = "$label${if (selected) ", selected" else ""}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Color.White else Ink,
            fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)

@Composable
private fun DoneMark(done: Boolean) {
    if (done) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Done",
                tint = Leaf, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Done", color = Leaf, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Flat list row: Material icon, title, subtitle, optional done mark. */
@Composable
private fun IconRow(
    icon: ImageVector,
    title: String,
    sub: String,
    done: Boolean = false,
    onClick: () -> Unit,
) {
    FlatCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(SoftLeaf),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Leaf, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (sub.isNotEmpty()) Text(sub, color = Muted, fontSize = 13.sp)
            }
            DoneMark(done)
            Icon(Icons.Filled.ChevronRight, contentDescription = null,
                tint = Muted, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    FlatCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.size(34.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(message, color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(2.dp))
                GhostButton(actionLabel, Modifier.width(240.dp), onClick = onAction)
            }
        }
    }
}

private fun mmss(totalSec: Int): String = "%d:%02d".format(totalSec / 60, totalSec % 60)

private fun mmssMs(ms: Long): String = mmss((ms / 1000).toInt())

// ------------------------------------------------------------ audio player
/**
 * Real player UI over [CanopyAudioPlayer]: play/pause, seek slider,
 * skip, speed, sleep timer. Dummy tracks are labelled as dummy tones.
 * Playback survives navigation (singleton engine + foreground service).
 */
@Composable
private fun PlayerCard(track: AudioTrackInfo) {
    val context = LocalContext.current
    val player by CanopyAudioPlayer.state.collectAsState()
    val isCurrent = player.track?.id == track.id
    val positionMs = if (isCurrent) player.positionMs else 0L
    val durationMs = if (isCurrent && player.durationMs > 0) player.durationMs else track.durationMs
    var scrubFraction by remember(track.id) { mutableStateOf<Float?>(null) }

    FlatCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Headphones, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(track.subtitle, color = Muted, fontSize = 13.sp)
                }
            }
            if (track.isDummy) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(SoftAmber)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null,
                        tint = Color(0xFF8A5A12), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dummy tone generated on this phone - real audio comes with content packs",
                        color = Color(0xFF8A5A12), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (isCurrent && player.error != null) {
                Text(player.error ?: "", color = DangerInk, fontSize = 13.sp)
            }
            val fraction = scrubFraction
                ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Slider(
                value = fraction,
                onValueChange = { scrubFraction = it },
                onValueChangeFinished = {
                    val target = ((scrubFraction ?: fraction) * durationMs).toLong()
                    if (isCurrent) {
                        CanopyAudioPlayer.seekTo(target)
                    } else {
                        CanopyAudioPlayer.play(context, track, target)
                    }
                    scrubFraction = null
                },
                modifier = Modifier.fillMaxWidth()
                    .semantics { contentDescription = "Seek in ${track.title}" },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(mmssMs((fraction * durationMs).toLong()), color = Muted, fontSize = 13.sp)
                Text(
                    when {
                        isCurrent && player.completed -> "Finished"
                        isCurrent && player.isPlaying -> "Playing"
                        isCurrent -> "Paused"
                        else -> "Ready"
                    },
                    color = Leaf, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(mmssMs(durationMs), color = Muted, fontSize = 13.sp)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (isCurrent) CanopyAudioPlayer.skipBy(-15_000) },
                    enabled = isCurrent,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Back 15 seconds",
                        tint = if (isCurrent) Leaf else Muted, modifier = Modifier.size(28.dp))
                }
                Box(
                    Modifier.size(68.dp).clip(CircleShape).background(Amber)
                        .clickable { CanopyAudioPlayer.toggle(context, track) }
                        .semantics {
                            contentDescription =
                                if (isCurrent && player.isPlaying) "Pause" else "Play ${track.title}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isCurrent && player.isPlaying) Icons.Filled.Pause
                        else Icons.Filled.PlayArrow,
                        contentDescription = null, tint = Forest, modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(
                    onClick = { if (isCurrent) CanopyAudioPlayer.skipBy(15_000) },
                    enabled = isCurrent,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Forward 15 seconds",
                        tint = if (isCurrent) Leaf else Muted, modifier = Modifier.size(28.dp))
                }
                if (isCurrent) {
                    IconButton(
                        onClick = { CanopyAudioPlayer.stop() },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop playback",
                            tint = DangerInk, modifier = Modifier.size(26.dp))
                    }
                }
            }
            if (isCurrent) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Speed", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    listOf(0.75f, 1f, 1.25f, 1.5f).forEach { speed ->
                        Chip("${speed}x", player.speed == speed) {
                            CanopyAudioPlayer.setSpeed(speed)
                        }
                    }
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null,
                        tint = Muted, modifier = Modifier.size(18.dp))
                    Text("Sleep timer", color = Muted, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold)
                    Chip("Off", player.sleepTimerEndsAtMs == null) {
                        CanopyAudioPlayer.setSleepTimer(null)
                    }
                    listOf(5, 10, 20, 30).forEach { minutes ->
                        val remaining = player.sleepRemainingMs
                        val selected = remaining != null &&
                            remaining in (minutes * 60_000L - 30_000L)..(minutes * 60_000L)
                        Chip("${minutes}m", selected) {
                            CanopyAudioPlayer.setSleepTimer(minutes)
                        }
                    }
                    player.sleepRemainingMs?.let { remaining ->
                        Text("pauses in ${mmssMs(remaining)}", color = Leaf, fontSize = 13.sp)
                    }
                }
                Text("Keeps playing if you leave this screen. Pause or stop from the notification.",
                    color = Muted, fontSize = 12.sp)
            }
        }
    }
}

/** Mini now-playing bar for the Tools screen. */
@Composable
private fun NowPlayingCard() {
    val context = LocalContext.current
    val player by CanopyAudioPlayer.state.collectAsState()
    val track = player.track ?: return
    FlatCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Headphones, contentDescription = null,
                tint = Leaf, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "${if (player.isPlaying) "Playing" else "Paused"} · " +
                        "${mmssMs(player.positionMs)} of ${mmssMs(player.durationMs)}" +
                        if (track.isDummy) " · dummy tone" else "",
                    color = Muted, fontSize = 13.sp,
                )
            }
            IconButton(
                onClick = { CanopyAudioPlayer.toggle(context, track) },
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (player.isPlaying) "Pause" else "Resume",
                    tint = Leaf, modifier = Modifier.size(30.dp),
                )
            }
            IconButton(
                onClick = { CanopyAudioPlayer.stop() },
                modifier = Modifier.size(52.dp),
            ) {
                Icon(Icons.Filled.Stop, contentDescription = "Stop playback",
                    tint = DangerInk, modifier = Modifier.size(26.dp))
            }
        }
    }
}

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
    val libraryEmpty = content.lessons.isEmpty() && content.courses.isEmpty() &&
        content.worksheets.isEmpty() && content.ebookChapters.isEmpty()
    val noResults = q.isNotEmpty() && lessons.isEmpty() && sheets.isEmpty() &&
        courses.isEmpty() && !match("The Quiet Comeback ebook")

    ScreenColumn {
        Header("Learn", "Offline library on this phone. Everything here is open.")
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text("Search lessons, worksheets, courses") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            } else null,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search learn library" },
            shape = RoundedCornerShape(14.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Lessons", "Worksheets", "Courses", "Ebook").forEach {
                Chip(it, cat == it) { cat = it }
            }
        }
        if (libraryEmpty) {
            EmptyState(
                Icons.Filled.LibraryBooks, "Library is still loading",
                "The bundled content pack has not loaded yet. If this stays empty, " +
                    "restart the app - nothing here needs a connection or an account.",
            )
            return@ScreenColumn
        }
        if (noResults) {
            EmptyState(
                Icons.Filled.Search, "No matches for \"$query\"",
                "Try a shorter word, or clear the search to browse everything.",
                actionLabel = "Clear search", onAction = { query = "" },
            )
            return@ScreenColumn
        }
        HeroCard(onClick = {
            content.courses.lastOrNull()?.let { nav(Route.CourseDetail(it.id)) }
        }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("GUIDED COURSES", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Understand the urge, change the loop.", color = Cream,
                    fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${content.lessons.size} lessons · ${content.worksheets.size} CBT worksheets · " +
                        "${content.courses.size} guided courses · ebook. All offline, all open.",
                    color = Color(0xFFC9DCD4), fontSize = 14.sp,
                )
                Text(
                    "${state.completedLessons.size} of ${content.lessons.size} lessons done · " +
                        "${state.completedSessions.size} course sessions done",
                    color = Amber, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (show("Lessons")) {
            SectionTitle("Lessons")
            if (lessons.isEmpty()) {
                EmptyState(Icons.Filled.Article, "No lessons match",
                    "Clear the search or pick another category.",
                    actionLabel = "Clear search", onAction = { query = "" })
            }
            lessons.forEach { lesson ->
                IconRow(
                    Icons.Filled.Article, lesson.title,
                    "${lesson.category} · ${lesson.minutes} min read",
                    done = lesson.id in state.completedLessons,
                ) { nav(Route.LessonDetail(lesson.id)) }
            }
        }
        if (show("Worksheets")) {
            SectionTitle("CBT worksheets")
            if (sheets.isEmpty()) {
                EmptyState(Icons.Filled.Assignment, "No worksheets match",
                    "Clear the search or pick another category.",
                    actionLabel = "Clear search", onAction = { query = "" })
            }
            sheets.forEach { sheet ->
                val done = state.worksheetAnswers.keys.any {
                    it == sheet.id || it.startsWith("${sheet.id}:")
                }
                IconRow(
                    Icons.Filled.Assignment, sheet.title,
                    "${sheet.category} · ${sheet.minutes} min · ${sheet.prompts.size} prompts",
                    done = done,
                ) { nav(Route.WorksheetDetail(sheet.id)) }
            }
        }
        if (show("Courses")) {
            SectionTitle("Guided courses")
            Text("Every session is open. Audio is a labelled dummy tone until content packs land; " +
                "the full session text is included now.",
                color = Muted, fontSize = 13.sp)
            if (courses.isEmpty()) {
                EmptyState(Icons.Filled.Headphones, "No courses match",
                    "Clear the search or pick another category.",
                    actionLabel = "Clear search", onAction = { query = "" })
            }
            courses.forEach { course ->
                val done = course.sessions.count { it.id in state.completedSessions }
                val downloaded = course.id in state.downloadedCourses
                IconRow(
                    Icons.Filled.Headphones, course.title,
                    "${course.sessions.size} sessions · $done done" +
                        if (downloaded) " · kept offline" else "",
                    done = course.sessions.isNotEmpty() && done == course.sessions.size,
                ) { nav(Route.CourseDetail(course.id)) }
            }
        }
        if (show("Ebook")) {
            SectionTitle("Ebook")
            IconRow(
                Icons.Filled.MenuBook, "The Quiet Comeback",
                "A short field guide · ${content.ebookChapters.size} chapters · " +
                    "${content.ebookChapters.sumOf { it.minutes }} min",
            ) { nav(Route.Ebook) }
        }
    }
}

@Composable
fun LessonDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val lesson = state.content.lessons.firstOrNull { it.id == id }
    ScreenColumn {
        Header(lesson?.category ?: "Lesson",
            lesson?.let { "${it.minutes} min read · open to everyone" } ?: "", back)
        if (lesson == null) {
            EmptyState(
                Icons.Filled.Article, "Lesson not found",
                "This lesson is not in the current content pack.",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(lesson.title, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                lesson.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                    Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                }
            }
        }
        val done = lesson.id in state.completedLessons
        AmberButton(
            if (done) "Completed - tap to undo" else "Mark complete",
            icon = Icons.Filled.Check,
        ) { vm.toggleLesson(lesson.id) }
        val lessons = state.content.lessons
        val next = lessons.getOrNull(lessons.indexOf(lesson) + 1)
        if (next != null) {
            GhostButton("Next lesson: ${next.title}", icon = Icons.Filled.ChevronRight) {
                nav(Route.LessonDetail(next.id))
            }
        }
    }
}

@Composable
fun WorksheetScreen(vm: AppViewModel, id: String, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val sheet = state.content.worksheets.firstOrNull { it.id == id }
    // Answers may be stored joined under the worksheet id (this screen) or
    // per-prompt as "<id>:<index>" (Models.kt convention) - read both.
    val savedJoined = state.worksheetAnswers[id]
    var answers by remember(id, savedJoined, sheet?.prompts?.size) {
        mutableStateOf(
            List(sheet?.prompts?.size ?: 0) { i ->
                state.worksheetAnswers["$id:$i"]
                    ?: savedJoined?.split("\n---\n")?.getOrElse(i) { "" }
                    ?: ""
            },
        )
    }
    var savedMsg by remember { mutableStateOf(false) }
    ScreenColumn {
        Header("Worksheet", sheet?.let { "${it.minutes} min · answers stay on this phone" } ?: "", back)
        if (sheet == null) {
            EmptyState(
                Icons.Filled.Assignment, "Worksheet not found",
                "This worksheet is not in the current content pack.",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(sheet.title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${sheet.category} · ${answers.count { it.isNotBlank() }} of " +
                        "${sheet.prompts.size} prompts answered",
                    color = Muted, fontSize = 13.sp,
                )
                sheet.prompts.forEachIndexed { i, prompt ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(prompt, color = Ink, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = answers.getOrElse(i) { "" },
                            onValueChange = { value ->
                                answers = answers.toMutableList().also { it[i] = value }
                                savedMsg = false
                            },
                            modifier = Modifier.fillMaxWidth().height(96.dp)
                                .semantics { contentDescription = prompt },
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
            }
        }
        AmberButton("Save worksheet", icon = Icons.Filled.Check) {
            vm.saveWorksheet(sheet.id, answers.joinToString("\n---\n"))
            savedMsg = true
        }
        if (savedMsg) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Saved on this phone only", color = Leaf, fontWeight = FontWeight.SemiBold)
            }
        }
        if (answers.any { it.isNotBlank() }) {
            GhostButton("Clear all answers", icon = Icons.Filled.Delete) {
                answers = List(sheet.prompts.size) { "" }
                savedMsg = false
            }
        }
    }
}

@Composable
fun CourseDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == id }
    ScreenColumn {
        Header("Guided course", course?.subtitle ?: "", back)
        if (course == null) {
            EmptyState(
                Icons.Filled.Headphones, "Course not found",
                "This course is not in the current content pack.",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        val done = course.sessions.count { it.id in state.completedSessions }
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GUIDED COURSE · ALL SESSIONS OPEN", color = Amber,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(course.title, color = Cream, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text(course.subtitle, color = Color(0xFFC9DCD4), fontSize = 14.sp)
                LinearProgressIndicator(
                    progress = {
                        if (course.sessions.isEmpty()) 0f
                        else done.toFloat() / course.sessions.size
                    },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50.dp))
                        .semantics {
                            contentDescription = "$done of ${course.sessions.size} sessions done"
                        },
                    color = Amber, trackColor = Leaf,
                )
                Text(
                    "$done of ${course.sessions.size} sessions done · session text included · " +
                        "audio is a dummy tone until content packs land",
                    color = Color(0xFFC9DCD4), fontSize = 13.sp,
                )
            }
        }
        val downloaded = course.id in state.downloadedCourses
        FlatCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Download, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Keep offline", color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        if (downloaded) "Kept on this device"
                        else "Mark this course to keep with your content packs",
                        color = Muted, fontSize = 13.sp,
                    )
                }
                Switch(
                    checked = downloaded,
                    onCheckedChange = { vm.toggleCourseDownload(course.id) },
                    modifier = Modifier.semantics { contentDescription = "Keep course offline" },
                )
            }
        }
        if (course.sessions.isEmpty()) {
            EmptyState(Icons.Filled.Headphones, "No sessions yet",
                "This course has no sessions in the current content pack.")
        }
        course.sessions.forEachIndexed { i, session ->
            IconRow(
                Icons.Filled.PlayArrow,
                "Day ${i + 1}: ${session.title}",
                "${session.minutes} min · guided session with dummy-tone audio",
                done = session.id in state.completedSessions,
            ) { nav(Route.SessionPlayer(course.id, session.id)) }
        }
    }
}

@Composable
fun SessionPlayerScreen(vm: AppViewModel, courseId: String, sessionId: String, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == courseId }
    val session = course?.sessions?.firstOrNull { it.id == sessionId }
    ScreenColumn {
        Header(course?.title ?: "Session", "Guided session", back)
        if (course == null || session == null) {
            EmptyState(
                Icons.Filled.Headphones, "Session not found",
                "This session is not in the current content pack.",
                actionLabel = "Back", onAction = back,
            )
            return@ScreenColumn
        }
        val index = course.sessions.indexOf(session)
        Text(
            "Session ${index + 1} of ${course.sessions.size} · ${session.minutes} min",
            color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        )
        PlayerCard(DummyTracks.session(course.id, session.id, session.title, session.minutes))
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Session text", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                session.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                    Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                }
            }
        }
        val done = session.id in state.completedSessions
        AmberButton(
            if (done) "Session completed" else "Complete session",
            icon = Icons.Filled.Check,
        ) {
            vm.completeSession(session.id)
            back()
        }
    }
}

@Composable
fun EbookScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val chapters = state.content.ebookChapters
    var expanded by remember { mutableStateOf(setOf<String>()) }
    ScreenColumn {
        Header(
            "Ebook",
            "${chapters.size} chapters · ${chapters.sumOf { it.minutes }} min · all open",
            back,
        )
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("THE QUIET COMEBACK", color = Amber, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold)
                Text("A short field guide to changing a habit that has had too much of your time.",
                    color = Cream, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = 27.sp)
            }
        }
        if (chapters.isEmpty()) {
            EmptyState(
                Icons.Filled.MenuBook, "Ebook is still loading",
                "Chapters come from the bundled content pack. If this stays empty, restart the app.",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        chapters.forEachIndexed { i, chapter ->
            val isOpen = chapter.id in expanded
            FlatCard(onClick = {
                expanded = if (isOpen) expanded - chapter.id else expanded + chapter.id
            }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Chapter ${i + 1}", color = Muted, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold)
                            Text(chapter.title, color = Ink, fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold)
                            Text("${chapter.minutes} min read", color = Muted, fontSize = 13.sp)
                        }
                        Icon(
                            if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isOpen) "Collapse chapter" else "Read chapter",
                            tint = Leaf, modifier = Modifier.size(26.dp),
                        )
                    }
                    if (isOpen) {
                        HorizontalDivider(color = BorderSoft)
                        chapter.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                            Text(it.trim(), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                        }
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
    val blockerStatus by BlockerStatusStore.state.collectAsState()
    val moods = state.checkIns.sortedBy { it.dateEpochDay }.takeLast(7).map { it.mood }
    val avgMood = if (moods.isEmpty()) null else moods.average()
    val enabledBlocker = state.blockerItems.count { it.enabled && !it.allowed && it.kind != "lock" }

    ScreenColumn {
        Header("Tools", "For hard moments and ordinary days. All offline, all open.")
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Urge hitting now?", color = Cream, fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold)
                Text("3-minute rescue: breathe, surf, remember, act.",
                    color = Color(0xFFC9DCD4), fontSize = 14.sp)
                AmberButton("SOS - Ride the urge", icon = Icons.Filled.Spa) { nav(Route.Sos) }
            }
        }
        NowPlayingCard()
        val tools: List<Triple<ImageVector, String, String>> = listOf(
            Triple(Icons.Filled.Air, "Breathing", "3 patterns with dummy-tone audio"),
            Triple(Icons.Filled.Edit, "Journal & letters",
                "${state.journal.size} entries · private, on-device"),
            Triple(Icons.Filled.Favorite, "Affirmations",
                "${state.content.affirmations.size} cards · ${state.favouriteAffirmations.size} favourited"),
            Triple(Icons.Filled.FitnessCenter, "Fitness resets", "4 mini-workouts, no equipment"),
            Triple(Icons.Filled.Shield, "Blocker",
                if (blockerStatus.running) {
                    "On · ${blockerStatus.blockedQueries} queries blocked"
                } else {
                    "Off · $enabledBlocker guarded items ready"
                }),
            Triple(Icons.Filled.Psychology, "Check-in", "Mood, why and when"),
        )
        val routes = listOf(
            Route.Breathing, Route.Journal, Route.Affirmations,
            Route.Fitness, Route.Blocker, Route.CheckIn,
        )
        tools.zip(routes).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (tool, route) ->
                    Box(Modifier.weight(1f)) {
                        FlatCard(onClick = { nav(route) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(tool.first, contentDescription = null,
                                    tint = Leaf, modifier = Modifier.size(26.dp))
                                Text(tool.second, color = Ink, fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp)
                                Text(tool.third, color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle("Mood summary")
                Text(
                    when {
                        avgMood == null ->
                            "No check-ins yet. Your first evening check-in starts the pattern."
                        else -> "Last ${moods.size} check-ins average " +
                            "${"%.1f".format(avgMood)}/5" +
                            (moods.lastOrNull()?.let { " · most recent $it/5" } ?: "") + "."
                    },
                    color = Muted,
                )
                GhostButton("Open check-in", icon = Icons.Filled.Psychology) {
                    nav(Route.CheckIn)
                }
            }
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Your reasons")
                if (state.profile.reasons.isEmpty()) {
                    Text("No reasons saved yet. Add them in Profile - they resurface during SOS.",
                        color = Muted)
                } else {
                    state.profile.reasons.forEach { reason ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Spa, contentDescription = null,
                                tint = Leaf, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(reason, color = Ink, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------- breathing
private data class ToolBreathPattern(
    val name: String,
    val desc: String,
    val phases: List<Pair<String, Int>>,
)

private val breathPatterns = listOf(
    ToolBreathPattern(
        "Calm 4-4-6",
        "In for 4, hold for 4, out for 6. A gentle everyday pattern for settling down.",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out slowly" to 6),
    ),
    ToolBreathPattern(
        "Box 4-4-4-4",
        "Equal sides. A steady, structured pattern to refocus before a hard moment.",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out" to 4, "Hold, empty" to 4),
    ),
    ToolBreathPattern(
        "Slow 4-7-8",
        "In for 4, hold for 7, out for 8. An evening wind-down pattern. Breathe normally if dizzy.",
        listOf("Breathe in" to 4, "Hold" to 7, "Breathe out slowly" to 8),
    ),
)

@Composable
fun BreathingScreen(vm: AppViewModel, back: () -> Unit) {
    vm.state.collectAsState()
    val context = LocalContext.current
    var patternIdx by remember { mutableIntStateOf(0) }
    val pattern = breathPatterns[patternIdx]
    var running by remember { mutableStateOf(false) }
    var phaseIdx by remember { mutableIntStateOf(0) }
    var phaseLeft by remember { mutableIntStateOf(pattern.phases[0].second) }
    var cycles by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var toneFollowsPacer by remember { mutableStateOf(false) }
    val toneTrack = remember(pattern.name) { DummyTracks.breathing(pattern.name) }

    fun reset(p: ToolBreathPattern) {
        running = false
        phaseIdx = 0
        phaseLeft = p.phases[0].second
        cycles = 0
        elapsed = 0
    }
    LaunchedEffect(running, patternIdx) {
        while (running) {
            delay(1000)
            elapsed++
            if (phaseLeft > 1) {
                phaseLeft--
            } else {
                val next = (phaseIdx + 1) % pattern.phases.size
                if (next == 0) cycles++
                phaseIdx = next
                phaseLeft = pattern.phases[next].second
            }
        }
    }
    val phase = pattern.phases[phaseIdx]
    val targetScale = when {
        !running -> 1f
        phase.first.startsWith("Breathe in") -> 1.3f
        phase.first.startsWith("Breathe out") -> 0.82f
        else -> if (phaseIdx == 1) 1.3f else 0.82f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = if (running) phase.second * 1000 else 400),
        label = "breathScale",
    )

    ScreenColumn {
        Header("Breathing", "Works offline. Stop and breathe normally if you feel dizzy.", back)
        Row(Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            breathPatterns.forEachIndexed { i, p ->
                Chip(p.name, i == patternIdx) { patternIdx = i; reset(p) }
            }
        }
        FlatCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(pattern.desc, color = Muted, textAlign = TextAlign.Center)
                Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(205.dp).scale(scale).clip(CircleShape).background(SoftLeaf))
                    Box(
                        Modifier.size(158.dp).scale(scale).clip(CircleShape).background(Forest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (running) phase.first else "Ready",
                                color = Cream, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                textAlign = TextAlign.Center,
                            )
                            if (running) {
                                Text("$phaseLeft", color = Amber, fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                Text(
                    "${mmss(elapsed)} elapsed · $cycles full cycles",
                    color = Muted,
                    modifier = Modifier.semantics {
                        contentDescription = "Elapsed ${mmss(elapsed)}, $cycles cycles"
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            running = !running
                            if (toneFollowsPacer) {
                                if (running) CanopyAudioPlayer.play(context, toneTrack)
                                else CanopyAudioPlayer.pause()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber, contentColor = Forest),
                    ) {
                        Icon(
                            if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null, modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (running) "Pause" else "Start", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { reset(pattern) },
                        modifier = Modifier.heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null,
                            tint = Leaf, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset", color = Leaf, fontWeight = FontWeight.Bold)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tone follows pacer", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Start/pause the dummy breathing tone with the pacer",
                            color = Muted, fontSize = 13.sp)
                    }
                    Switch(
                        checked = toneFollowsPacer,
                        onCheckedChange = { toneFollowsPacer = it },
                        modifier = Modifier.semantics {
                            contentDescription = "Tone follows pacer"
                        },
                    )
                }
            }
        }
        SectionTitle("Breathing audio")
        PlayerCard(toneTrack)
        SectionTitle("Ambient audio")
        PlayerCard(DummyTracks.ambient())
        PlayerCard(DummyTracks.rain())
    }
}

// ------------------------------------------------------------ affirmations
@Composable
fun AffirmationsScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val all = state.content.affirmations
    var category by remember { mutableStateOf("All") }
    val categories = remember(all) {
        listOf("All") + all.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val deck = all.filter { category == "All" || it.category == category }
    var idx by remember { mutableIntStateOf(0) }
    ScreenColumn {
        Header("Affirmations", "Every card is open. Favourite the ones that land.", back)
        if (all.isEmpty()) {
            EmptyState(
                Icons.Filled.Favorite, "Affirmations are still loading",
                "Cards come from the bundled content pack. If this stays empty, restart the app.",
                actionLabel = "Back to Tools", onAction = back,
            )
            return@ScreenColumn
        }
        if (categories.size > 2) {
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    Chip(c, category == c) { category = c; idx = 0 }
                }
            }
        }
        if (deck.isEmpty()) {
            EmptyState(
                Icons.Filled.Favorite, "No cards in this category",
                "Pick another category above.",
                actionLabel = "Show all", onAction = { category = "All"; idx = 0 },
            )
            return@ScreenColumn
        }
        val aff = deck[((idx % deck.size) + deck.size) % deck.size]
        val fav = aff.id in state.favouriteAffirmations
        FlatCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
            ) {
                Icon(Icons.Filled.Spa, contentDescription = null,
                    tint = Amber, modifier = Modifier.size(32.dp))
                if (aff.category.isNotBlank()) {
                    Text(aff.category.uppercase(), color = Muted, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold)
                }
                Text(
                    "\"${aff.text}\"", color = Ink, fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    lineHeight = 34.sp,
                )
                Text("Card ${((idx % deck.size) + deck.size) % deck.size + 1} of ${deck.size}",
                    color = Muted, fontSize = 13.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { idx-- },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(20.dp))
                Text("Prev", color = Leaf, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { vm.toggleFavouriteAffirmation(aff.id) },
                modifier = Modifier.weight(1.2f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (fav) Amber else Leaf,
                    contentColor = if (fav) Forest else Color.White,
                ),
            ) {
                Icon(
                    if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null, modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (fav) "Favourited" else "Favourite", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { idx++ },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber, contentColor = Forest),
            ) {
                Text("Next", fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.SkipNext, contentDescription = null,
                    modifier = Modifier.size(20.dp))
            }
        }
        val favs = all.filter { it.id in state.favouriteAffirmations }
        SectionTitle("Your favourites")
        if (favs.isEmpty()) {
            EmptyState(
                Icons.Filled.FavoriteBorder, "No favourites yet",
                "Tap Favourite on a card and it will be kept here for hard moments.",
            )
        } else {
            FlatCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    favs.forEach { favourite ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Favorite, contentDescription = null,
                                tint = Amber, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(favourite.text, color = Ink, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { vm.toggleFavouriteAffirmation(favourite.id) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Filled.Close,
                                    contentDescription = "Remove favourite",
                                    tint = Muted, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- fitness
private data class SeedWorkout(
    val title: String,
    val minutes: Int,
    val level: String,
    val desc: String,
    val steps: List<String>,
)

// Placeholder seed workouts (labelled in the UI); final programmes come
// with content packs.
private val seedWorkouts = listOf(
    SeedWorkout(
        "Five-minute wake-up", 5, "Easy",
        "A gentle morning circuit, no equipment. Stop if anything hurts.",
        listOf(
            "March in place - 60 seconds", "Arm circles - 10 each direction",
            "Bodyweight squats - 12 reps", "Wall push-ups - 12 reps",
            "Standing side bends - 8 each side", "Slow breathing - 5 breaths",
        ),
    ),
    SeedWorkout(
        "Urge-buster circuit", 7, "Medium",
        "A brisk circuit for restless moments. Rest between moves as needed.",
        listOf(
            "Jumping jacks or step-outs - 40 seconds", "Squats - 15 reps",
            "Push-ups, wall or floor - 10 reps", "Glute bridges - 15 reps",
            "Fast march or stair climb - 60 seconds", "Plank - 30 seconds",
            "Cool-down walk - 60 seconds",
        ),
    ),
    SeedWorkout(
        "Evening stretch and unwind", 10, "Easy",
        "Slow stretches to close the day. Never force a stretch.",
        listOf(
            "Neck half-circles - 5 each side", "Shoulder and chest opener - 45 seconds",
            "Standing forward fold - 60 seconds", "Hip flexor stretch - 45 seconds each side",
            "Seated spinal twist - 45 seconds each side", "Legs up the wall - 2 minutes",
        ),
    ),
    SeedWorkout(
        "Desk break reset", 6, "Easy",
        "Posture, circulation, and a mental reset in six minutes.",
        listOf(
            "Stand and roll shoulders - 10 each way", "Chair squats - 12 reps",
            "Calf raises - 15 reps", "Standing knee lifts - 10 each side",
            "Chest opener stretch - 45 seconds", "Walk and breathe - 60 seconds",
        ),
    ),
)

@Composable
fun FitnessScreen(vm: AppViewModel, back: () -> Unit) {
    vm.state.collectAsState()
    var selected by remember { mutableIntStateOf(-1) }
    var remaining by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var checkedSteps by remember { mutableStateOf(setOf<Int>()) }
    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining--
        }
        if (remaining == 0) running = false
    }
    ScreenColumn {
        Header("Fitness resets", "Move the state, change the urge. Placeholder seed workouts.", back)
        seedWorkouts.forEachIndexed { i, workout ->
            IconRow(
                Icons.Filled.FitnessCenter, workout.title,
                "${workout.minutes} min · ${workout.level} · ${workout.steps.size} moves",
            ) {
                selected = i
                remaining = workout.minutes * 60
                running = false
                checkedSteps = emptySet()
            }
        }
        if (selected < 0) {
            EmptyState(
                Icons.Filled.FitnessCenter, "Pick a reset",
                "Choose a workout above to see the moves and start the timer.",
            )
        } else {
            val workout = seedWorkouts[selected]
            FlatCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(workout.title, color = Ink, fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold)
                    Text(workout.desc, color = Muted)
                    Text(
                        mmss(remaining), color = Leaf, fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                            .semantics {
                                contentDescription = "Workout time remaining ${mmss(remaining)}"
                            },
                    )
                    LinearProgressIndicator(
                        progress = {
                            val total = workout.minutes * 60
                            if (total == 0) 0f else 1f - remaining.toFloat() / total
                        },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                            .clip(RoundedCornerShape(50.dp)),
                        color = Amber, trackColor = SoftLeaf,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (remaining == 0) remaining = workout.minutes * 60
                                running = !running
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Amber, contentColor = Forest),
                        ) {
                            Icon(
                                if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null, modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (running) "Pause timer" else "Start timer",
                                fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { running = false; remaining = workout.minutes * 60 },
                            modifier = Modifier.heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null,
                                tint = Leaf, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset", color = Leaf, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Tap a move to tick it off", color = Muted, fontSize = 13.sp)
                    workout.steps.forEachIndexed { i, step ->
                        val checked = i in checkedSteps
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    checkedSteps =
                                        if (checked) checkedSteps - i else checkedSteps + i
                                }
                                .heightIn(min = 48.dp).padding(vertical = 6.dp)
                                .semantics {
                                    contentDescription =
                                        "$step${if (checked) ", done" else ""}"
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape)
                                    .background(if (checked) Leaf else SoftLeaf),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) {
                                    Icon(Icons.Filled.Check, contentDescription = null,
                                        tint = Color.White, modifier = Modifier.size(17.dp))
                                } else {
                                    Text("${i + 1}", color = Leaf,
                                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(step, color = if (checked) Muted else Ink)
                        }
                    }
                    if (remaining == 0 && checkedSteps.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null,
                                tint = Leaf, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Done. Notice how your body feels now.",
                                color = Leaf, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- blocker
@Composable
private fun HonestRow(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = tint,
            modifier = Modifier.size(19.dp).padding(top = 1.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp,
            modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MinuteStepper(label: String, minute: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((minute - 30 + 1440) % 1440) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "$label 30 minutes earlier",
                    tint = Leaf)
            }
            Text(
                ScheduleRules.formatMinute(minute), color = Ink, fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.width(72.dp).semantics {
                    contentDescription = "$label ${ScheduleRules.formatMinute(minute)}"
                },
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = { onChange((minute + 30) % 1440) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "$label 30 minutes later",
                    tint = Leaf)
            }
        }
    }
}

@Composable
fun BlockerScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val status by BlockerStatusStore.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var newLabel by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf("site") }
    var allowLabel by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var showTest by remember { mutableStateOf(false) }
    var dnsNote by remember { mutableStateOf<String?>(null) }
    var checkingForwarding by remember { mutableStateOf(false) }
    var forwardingWarning by remember { mutableStateOf<String?>(null) }
    var testForwarding by remember { mutableStateOf<String?>(null) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var configTick by remember { mutableIntStateOf(0) }

    val config = remember(configTick, state.blockerItems) { BlockerStore.load(context) }
    var scheduleEnabled by remember(configTick) { mutableStateOf(config.scheduleEnabled) }
    var scheduleStart by remember(configTick) { mutableIntStateOf(config.scheduleStartMinute) }
    var scheduleEnd by remember(configTick) { mutableIntStateOf(config.scheduleEndMinute) }

    // Keep the VPN service's rule mirror in sync with the Room-backed list.
    LaunchedEffect(state.blockerItems) {
        BlockerStore.syncFromItems(context, state.blockerItems)
    }

    val guarded = state.blockerItems.filter { !it.allowed && it.kind != "lock" }
    val allowed = state.blockerItems.filter { it.allowed }
    val locks = state.blockerItems.filter { it.kind == "lock" }
    val nowMs = System.currentTimeMillis()
    val timerLocked = config.isLocked(nowMs)
    val pinSet = state.pinHash != null
    val minuteOfDay = remember(status.running, configTick) {
        val now = java.time.LocalTime.now()
        now.hour * 60 + now.minute
    }
    val scheduleActiveNow = ScheduleRules.isActive(
        scheduleEnabled, scheduleStart, scheduleEnd, minuteOfDay,
    )

    /**
     * Destructive changes (stop, remove, switch off, weaken schedule/lock)
     * require the PIN when one is set. A timer lock without a PIN blocks
     * them in this UI until it expires; system VPN settings can always
     * stop the VPN, and the copy below says so.
     */
    fun guardedChange(action: () -> Unit) {
        when {
            pinSet -> {
                pinInput = ""
                pinError = false
                pendingPinAction = action
            }
            timerLocked -> Unit // buttons are disabled with an explanation
            else -> action()
        }
    }

    fun startVpnService() {
        context.startService(
            Intent(context, CanopyVpnService::class.java)
                .setAction(CanopyVpnService.ACTION_START),
        )
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnService()
        } else {
            dnsNote = "VPN permission was not granted, so the blocker did not start."
        }
    }

    fun requestStart() {
        val consentIntent = VpnService.prepare(context)
        if (consentIntent != null) {
            vpnConsentLauncher.launch(consentIntent)
        } else {
            startVpnService()
        }
    }

    fun startWithPreflight() {
        checkingForwarding = true
        scope.launch {
            val result = DnsForwarder.preflight(context)
            checkingForwarding = false
            if (result.ok) requestStart() else forwardingWarning = result.message
        }
    }

    ScreenColumn {
        Header("Blocker", "Local DNS filtering on this phone. Nothing leaves the device.", back)

        // ---------------------------------------------------------- status
        if (status.running) {
            HeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null,
                            tint = Amber, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (scheduleActiveNow) "Blocker is on" else "Blocker on, outside schedule",
                            color = Cream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        if (scheduleActiveNow) {
                            "${config.blockedDomains.size} blocked domains · " +
                                "${config.keywords.size} keywords · " +
                                "${status.blockedQueries} queries blocked this session"
                        } else {
                            "Schedule is ${ScheduleRules.formatMinute(scheduleStart)}-" +
                                "${ScheduleRules.formatMinute(scheduleEnd)}. Queries are " +
                                "forwarded unfiltered until the window starts."
                        },
                        color = Color(0xFFC9DCD4), fontSize = 14.sp,
                    )
                    status.lastBlockedDomain?.let {
                        Text("Last blocked: $it", color = Amber, fontSize = 13.sp)
                    }
                    if (status.failedQueries > 0) {
                        Text(
                            "${status.failedQueries} lookups failed to forward. If browsing " +
                                "breaks, stop the blocker and use Private DNS below instead.",
                            color = Amber, fontSize = 13.sp,
                        )
                    }
                    AmberButton(
                        "Stop blocker", icon = Icons.Filled.Stop,
                        enabled = pinSet || !timerLocked,
                    ) {
                        guardedChange {
                            context.startService(
                                Intent(context, CanopyVpnService::class.java)
                                    .setAction(CanopyVpnService.ACTION_STOP),
                            )
                        }
                    }
                    if (timerLocked && !pinSet) {
                        Text(
                            "Timer lock is active, so Stop is disabled here until it ends. " +
                                "Android Settings (Network, VPN) can always stop it.",
                            color = Color(0xFFC9DCD4), fontSize = 13.sp,
                        )
                    }
                }
            }
        } else {
            FlatCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null,
                            tint = Muted, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Blocker is off", color = Ink, fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        "${guarded.count { it.enabled }} guarded items ready · " +
                            "${allowed.size} always allowed" +
                            if (scheduleEnabled) {
                                " · schedule ${ScheduleRules.formatMinute(scheduleStart)}-" +
                                    ScheduleRules.formatMinute(scheduleEnd)
                            } else "",
                        color = Muted, fontSize = 14.sp,
                    )
                    status.lastError?.let { Text(it, color = DangerInk, fontSize = 13.sp) }
                    AmberButton(
                        if (checkingForwarding) "Checking this device..." else "Start blocker",
                        icon = Icons.Filled.Shield,
                        enabled = !checkingForwarding,
                    ) { startWithPreflight() }
                    Text(
                        "Android will ask for VPN permission. Canopy uses it only to answer " +
                            "DNS lookups on this phone - no traffic is sent to Canopy or anyone else.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
            }
        }

        // --------------------------------------------------- honest limits
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("What this does and does not do")
                HonestRow(
                    Icons.Filled.Check,
                    "Blocks the domains and domain keywords on your list, in every app that " +
                        "uses normal DNS, by answering \"no such domain\".",
                    Leaf,
                )
                HonestRow(
                    Icons.Filled.Check,
                    "Allow-list entries always win, so banking, maps and work tools stay reachable.",
                    Leaf,
                )
                HonestRow(
                    Icons.Filled.Close,
                    "Cannot see page content, searches or in-app feeds. Keywords match domain " +
                        "names only.",
                    DangerInk,
                )
                HonestRow(
                    Icons.Filled.Close,
                    "Apps with built-in encrypted DNS, and Android Private DNS, bypass local " +
                        "VPN filtering. So does typing an IP address directly.",
                    DangerInk,
                )
                HonestRow(
                    Icons.Filled.Close,
                    "App entries are saved but not enforced - DNS cannot reliably tell which " +
                        "app asked. Only one VPN can run at a time, so starting this stops " +
                        "any other VPN.",
                    DangerInk,
                )
                HonestRow(
                    Icons.Filled.Warning,
                    "Canopy requests no INTERNET permission, so forwarding allowed lookups " +
                        "depends on Android's system resolver. The start check tests this on " +
                        "your device first and warns if it may fail.",
                    Color(0xFF8A5A12),
                )
            }
        }

        // ------------------------------------------------------ guard list
        SectionTitle("Guarded sites and keywords")
        if (guarded.isEmpty()) {
            EmptyState(
                Icons.Filled.Block, "Nothing guarded yet",
                "Add the sites or domain keywords that pull you in. Subdomains of a " +
                    "blocked site are blocked too.",
            )
        }
        guarded.forEach { item ->
            val parsesAsDomain = item.kind != "site" ||
                DomainRules.normalizeDomain(item.label) != null
            FlatCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = Ink, fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                item.kind == "app" -> "app · saved, not enforced by DNS"
                                item.kind == "keyword" -> "keyword · matches domain names"
                                !parsesAsDomain -> "site · not a valid domain, will not block"
                                else -> "site · includes subdomains"
                            },
                            color = if (parsesAsDomain) Muted else DangerInk,
                            fontSize = 13.sp,
                        )
                    }
                    Switch(
                        checked = item.enabled,
                        onCheckedChange = { turningOn ->
                            if (turningOn) vm.toggleBlocker(item.id)
                            else guardedChange { vm.toggleBlocker(item.id) }
                        },
                        enabled = item.enabled.not() || pinSet || !timerLocked,
                        modifier = Modifier.semantics {
                            contentDescription = "Guard ${item.label}"
                        },
                    )
                    IconButton(
                        onClick = { guardedChange { vm.removeBlocker(item.id) } },
                        enabled = pinSet || !timerLocked,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Delete,
                            contentDescription = "Remove ${item.label}",
                            tint = DangerInk, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("site", "keyword", "app").forEach { kind ->
                        Chip(kind, newKind == kind) { newKind = kind; addError = null }
                    }
                }
                Text(
                    when (newKind) {
                        "site" -> "A domain like example.com. Subdomains are blocked too."
                        "keyword" -> "Matches any domain name containing this word."
                        else -> "Saved for reference. DNS filtering cannot enforce app blocks."
                    },
                    color = Muted, fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = newLabel, onValueChange = { newLabel = it; addError = null },
                    singleLine = true,
                    label = { Text("Add $newKind to guard") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                )
                addError?.let { Text(it, color = DangerInk, fontSize = 13.sp) }
                AmberButton(
                    "Add to blocker list", icon = Icons.Filled.Add,
                    enabled = newLabel.isNotBlank(),
                ) {
                    val label = newLabel.trim()
                    if (newKind == "site" && DomainRules.normalizeDomain(label) == null) {
                        addError = "\"$label\" does not look like a domain. " +
                            "Try the form example.com."
                    } else {
                        vm.addBlocker(
                            if (newKind == "site") {
                                DomainRules.normalizeDomain(label) ?: label
                            } else label,
                            newKind, false,
                        )
                        newLabel = ""
                    }
                }
            }
        }

        // ------------------------------------------------------ allow list
        SectionTitle("Always allowed")
        Text("These always win over the guard list.", color = Muted, fontSize = 13.sp)
        if (allowed.isEmpty()) {
            Text("No allow-list entries yet.", color = Muted, fontSize = 14.sp)
        }
        allowed.forEach { item ->
            FlatCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = Ink, fontWeight = FontWeight.Bold)
                        Text("always allowed · ${item.kind}", color = Muted, fontSize = 13.sp)
                    }
                    Switch(
                        checked = item.enabled,
                        onCheckedChange = { vm.toggleBlocker(item.id) },
                        modifier = Modifier.semantics {
                            contentDescription = "Allow ${item.label}"
                        },
                    )
                    IconButton(
                        onClick = { vm.removeBlocker(item.id) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Filled.Delete,
                            contentDescription = "Remove ${item.label}",
                            tint = DangerInk, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = allowLabel,
                    onValueChange = { allowLabel = it; addError = null },
                    singleLine = true,
                    label = { Text("Add always-allowed domain") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                )
                GhostButton("Add to allow-list", icon = Icons.Filled.Add) {
                    val normalized = DomainRules.normalizeDomain(allowLabel)
                    if (normalized == null) {
                        addError = "\"${allowLabel.trim()}\" does not look like a domain. " +
                            "Try the form example.com."
                    } else {
                        vm.addBlocker(normalized, "site", true)
                        allowLabel = ""
                    }
                }
            }
        }

        // -------------------------------------------------------- schedule
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null,
                        tint = Leaf, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Schedule", color = Ink, fontWeight = FontWeight.Bold,
                            fontSize = 17.sp)
                        Text(
                            if (scheduleEnabled) {
                                "Blocking ${ScheduleRules.formatMinute(scheduleStart)}-" +
                                    "${ScheduleRules.formatMinute(scheduleEnd)}" +
                                    if (scheduleActiveNow) " · active now" else " · not active now"
                            } else "Blocking whenever the blocker is on",
                            color = Muted, fontSize = 13.sp,
                        )
                    }
                    Switch(
                        checked = scheduleEnabled,
                        onCheckedChange = { turningOn ->
                            val apply = {
                                scheduleEnabled = turningOn
                                BlockerStore.setSchedule(
                                    context, turningOn, scheduleStart, scheduleEnd,
                                )
                            }
                            // Turning the schedule ON weakens always-on
                            // blocking, so it is a guarded change.
                            if (turningOn) guardedChange(apply) else apply()
                        },
                        modifier = Modifier.semantics { contentDescription = "Use schedule" },
                    )
                }
                if (scheduleEnabled) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MinuteStepper("Starts", scheduleStart) { minute ->
                            guardedChange {
                                scheduleStart = minute
                                BlockerStore.setSchedule(
                                    context, true, minute, scheduleEnd,
                                )
                            }
                        }
                        MinuteStepper("Ends", scheduleEnd) { minute ->
                            guardedChange {
                                scheduleEnd = minute
                                BlockerStore.setSchedule(
                                    context, true, scheduleStart, minute,
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Nights 22:00-07:00", false) {
                            guardedChange {
                                scheduleStart = 22 * 60
                                scheduleEnd = 7 * 60
                                BlockerStore.setSchedule(context, true, 22 * 60, 7 * 60)
                            }
                        }
                        Chip("Work 09:00-17:00", false) {
                            guardedChange {
                                scheduleStart = 9 * 60
                                scheduleEnd = 17 * 60
                                BlockerStore.setSchedule(context, true, 9 * 60, 17 * 60)
                            }
                        }
                    }
                    Text(
                        "Outside the window the VPN stays connected but forwards everything " +
                            "unfiltered. Windows that cross midnight work as expected.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
            }
        }

        // ------------------------------------------------------- lock / PIN
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null,
                        tint = Leaf, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Lock my list", color = Ink, fontWeight = FontWeight.Bold,
                        fontSize = 17.sp)
                }
                Text(
                    when {
                        timerLocked && pinSet ->
                            "Locked until " + formatLockTime(config.lockUntilMs) +
                                ". Your PIN can still make changes."
                        timerLocked ->
                            "Locked until " + formatLockTime(config.lockUntilMs) +
                                ". Stopping, removing and switching off are disabled here " +
                                "until then. Android Settings can always stop the VPN."
                        pinSet ->
                            "A PIN is set. Stopping the blocker, removing entries, switching " +
                                "guards off and weakening the schedule ask for it."
                        else ->
                            "Timer lock adds friction when willpower is low. No PIN is set " +
                                "yet - set one in Profile so changes ask for it."
                    },
                    color = Muted, fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(1L, 6L, 24L).forEach { hours ->
                        OutlinedButton(
                            onClick = {
                                val until = System.currentTimeMillis() + hours * 3_600_000L
                                BlockerStore.setLockUntil(context, until)
                                vm.addBlocker("Lock until ${formatLockTime(until)}", "lock", false)
                                configTick++
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null,
                                tint = Leaf, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${hours}h", color = Leaf, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                locks.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null,
                            tint = Muted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(item.label, color = Ink, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                guardedChange {
                                    BlockerStore.setLockUntil(context, 0L)
                                    vm.removeBlocker(item.id)
                                    configTick++
                                }
                            },
                            enabled = pinSet || !timerLocked,
                        ) {
                            Text("Remove", color = DangerInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ----------------------------------------------------- private DNS
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Guided Private DNS (fallback)")
                Text(
                    "If forwarding does not work on this device, Android's Private DNS can " +
                        "filter at the network level with a family-filtering hostname you " +
                        "trust. Canopy cannot set it for you, and it replaces (not combines " +
                        "with) local VPN filtering.",
                    color = Muted, fontSize = 13.sp,
                )
                GhostButton("Open Private DNS settings", icon = Icons.Filled.Settings) {
                    dnsNote = try {
                        context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS"))
                        null
                    } catch (e: ActivityNotFoundException) {
                        try {
                            context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS))
                            "Opened Settings - search for \"Private DNS\"."
                        } catch (e2: ActivityNotFoundException) {
                            "Could not open Settings on this device. Open Settings " +
                                "and search \"Private DNS\"."
                        }
                    }
                }
                dnsNote?.let { Text(it, color = Leaf, fontSize = 13.sp) }
                AmberButton("Test my protection", icon = Icons.Filled.Shield) {
                    showTest = true
                    testForwarding = null
                    scope.launch {
                        val result = DnsForwarder.preflight(context)
                        testForwarding = result.message
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ dialogs
    forwardingWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { forwardingWarning = null },
            icon = {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFF8A5A12))
            },
            title = { Text("Forwarding may not work here") },
            text = {
                Text(
                    "$warning\n\nIf you start anyway, blocked domains will still be " +
                        "blocked, but allowed sites may fail to load until you stop the " +
                        "blocker. The Private DNS fallback below avoids this.",
                )
            },
            confirmButton = {
                TextButton(onClick = { forwardingWarning = null; requestStart() }) {
                    Text("Start anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { forwardingWarning = null }) { Text("Not now") }
            },
        )
    }

    pendingPinAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingPinAction = null },
            icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = Leaf) },
            title = { Text("Enter your PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This change weakens your blocker, so it asks for your PIN first.",
                        color = Muted)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }; pinError = false },
                        singleLine = true,
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                            .semantics { contentDescription = "Blocker PIN" },
                        shape = RoundedCornerShape(12.dp),
                    )
                    if (pinError) {
                        Text("That PIN does not match.", color = DangerInk, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pinInput.isNotEmpty(),
                    onClick = {
                        if (vm.verifyPin(pinInput)) {
                            pendingPinAction = null
                            action()
                        } else {
                            pinError = true
                        }
                    },
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPinAction = null }) { Text("Cancel") }
            },
        )
    }

    if (showTest) {
        AlertDialog(
            onDismissRequest = { showTest = false },
            title = { Text("Protection check") },
            text = {
                Text(
                    "Blocker: ${if (status.running) "on" else "off"}" +
                        if (status.running && !scheduleActiveNow) " (outside schedule)" else "" +
                        ".\nGuard list: ${guarded.count { it.enabled }} of ${guarded.size} " +
                        "items switched on (${config.blockedDomains.size} domains, " +
                        "${config.keywords.size} keywords enforced).\n" +
                        "Allow-list: ${allowed.count { it.enabled }} entries always allowed.\n" +
                        "This session: ${status.blockedQueries} blocked, " +
                        "${status.forwardedQueries} forwarded, " +
                        "${status.failedQueries} failed.\n" +
                        "Lock: ${if (timerLocked) "until ${formatLockTime(config.lockUntilMs)}" else "not active"}" +
                        " · PIN: ${if (pinSet) "set" else "not set"}.\n\n" +
                        "Forwarding: ${testForwarding ?: "testing..."}\n\n" +
                        "Reminder: encrypted DNS in apps and Android Private DNS bypass " +
                        "local filtering. This check cannot see those.",
                )
            },
            confirmButton = {
                TextButton(onClick = { showTest = false }) { Text("Got it") }
            },
        )
    }
}

private fun formatLockTime(epochMs: Long): String =
    DateTimeFormatter.ofPattern("EEE HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(epochMs))

// ----------------------------------------------------------------- journal
// Placeholder prompt pool. Final prompts arrive with content packs; the UI
// labels these as placeholders.
private val journalPrompts = listOf(
    "What is one thing your future self will thank you for?",
    "When was the urge strongest today, and what was happening right before it?",
    "Write the sentence you needed to hear this morning.",
    "What did you do instead, the last time you rode out an urge?",
    "Which place, app or time of day is riskiest for you this week? What is the plan?",
    "What has already changed since day one, even a little?",
    "Who would you like to be in 90 days? Describe an ordinary Tuesday.",
    "What is the honest cost of the old habit, in time and attention?",
    "Write a short note to yourself for the next hard evening.",
    "What are you proud of this week that nobody saw?",
    "If a friend described your situation, what would you tell them?",
    "What does a good morning look like for you now?",
    "Which reason matters most today, and why today?",
    "What will you do with the hour you used to lose?",
)

private val journalMilestones = listOf(3, 7, 14, 30, 60, 90, 180, 365)

@Composable
fun JournalScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<JournalEntry?>(null) }
    var composing by remember { mutableStateOf(false) }
    var composePrompt by remember { mutableStateOf<String?>(null) }
    var composeKind by remember { mutableStateOf("journal") }
    var deleteTarget by remember { mutableStateOf<JournalEntry?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var promptOffset by remember { mutableIntStateOf(0) }
    var resurfacedIndex by remember { mutableIntStateOf(0) }

    val entries = state.journal.sortedByDescending { it.timestampMillis }
    val letters = entries.filter { it.kind == "letter" }
    val q = query.trim().lowercase()
    val visible = entries.filter { entry ->
        (filter == "All" ||
            (filter == "Journal" && entry.kind != "letter") ||
            (filter == "Letters" && entry.kind == "letter")) &&
            (q.isEmpty() || entry.title.lowercase().contains(q) ||
                entry.body.lowercase().contains(q))
    }
    val streakDays = (LocalDate.now().toEpochDay() - state.profile.startDateEpochDay + 1)
        .coerceAtLeast(1)
    val milestoneReached = journalMilestones.lastOrNull { streakDays >= it }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }
    fun entryDate(entry: JournalEntry): String =
        Instant.ofEpochMilli(entry.timestampMillis)
            .atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt)

    fun shareText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, subject))
        }
    }

    fun exportAllText(): String = buildString {
        appendLine("Canopy journal export")
        appendLine("Exported ${LocalDate.now().format(dateFmt)} · ${entries.size} entries")
        if (state.profile.letter.isNotBlank()) {
            appendLine()
            appendLine("Letter to future you")
            appendLine(state.profile.letter)
        }
        entries.forEach { entry ->
            appendLine()
            appendLine("---")
            appendLine(
                "${if (entry.kind == "letter") "Letter" else "Journal"} · ${entryDate(entry)}" +
                    if (entry.title.isNotBlank()) " · ${entry.title}" else "",
            )
            appendLine(entry.body)
        }
    }

    val todayPrompt = journalPrompts[
        ((LocalDate.now().toEpochDay() + promptOffset) % journalPrompts.size).toInt()
            .let { if (it < 0) it + journalPrompts.size else it },
    ]

    ScreenColumn {
        Header("Journal & letters", "On this phone only. Export whenever you want a copy.", back)

        // Victory letter + milestone resurfacing.
        if (state.profile.letter.isNotBlank() || letters.isNotEmpty()) {
            HeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Email, contentDescription = null,
                            tint = Amber, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                milestoneReached != null ->
                                    "DAY $streakDays · PAST YOUR $milestoneReached-DAY MARK"
                                else -> "LETTER TO FUTURE YOU"
                            },
                            color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    val resurfaced = letters.getOrNull(
                        if (letters.isEmpty()) -1 else resurfacedIndex % letters.size,
                    )
                    Text(
                        resurfaced?.body ?: state.profile.letter,
                        color = Cream, fontSize = 16.sp, lineHeight = 23.sp,
                    )
                    Text(
                        when {
                            resurfaced != null ->
                                "Your letter from ${entryDate(resurfaced)}. " +
                                    "Letters also resurface during SOS."
                            else -> "Written by you, for exactly this kind of day. " +
                                "It also resurfaces during SOS."
                        },
                        color = Color(0xFFC9DCD4), fontSize = 13.sp,
                    )
                    if (letters.size > 1) {
                        AmberButton("Read another past letter", icon = Icons.Filled.Replay) {
                            resurfacedIndex++
                        }
                    }
                }
            }
        }

        // Daily prompt (placeholder pool).
        FlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Edit, contentDescription = null,
                        tint = Leaf, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Today's prompt", color = Ink, fontWeight = FontWeight.Bold,
                        fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("placeholder prompts", color = Muted, fontSize = 12.sp)
                }
                Text(todayPrompt, color = Ink, fontSize = 16.sp, lineHeight = 23.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            editing = null
                            composeKind = "journal"
                            composePrompt = todayPrompt
                            composing = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber, contentColor = Forest),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null,
                            modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Write from prompt", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { promptOffset++ },
                        modifier = Modifier.heightIn(min = 50.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null,
                            tint = Leaf, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Another", color = Leaf, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    editing = null
                    composeKind = "journal"
                    composePrompt = null
                    composing = true
                },
                modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber, contentColor = Forest),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("New entry", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = {
                    editing = null
                    composeKind = "letter"
                    composePrompt = null
                    composing = true
                },
                modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Email, contentDescription = null,
                    tint = Leaf, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("New letter", color = Leaf, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        if (entries.isNotEmpty()) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                label = { Text("Search entries and letters") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth()
                    .semantics { contentDescription = "Search journal" },
                shape = RoundedCornerShape(14.dp),
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("All", "Journal", "Letters").forEach { f ->
                    Chip(f, filter == f) { filter = f }
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    "${visible.size} of ${entries.size} shown",
                    color = Muted, fontSize = 13.sp,
                )
            }
            GhostButton("Export all as text", icon = Icons.Filled.Share) {
                shareText("Canopy journal export", exportAllText())
            }
        }

        when {
            entries.isEmpty() -> EmptyState(
                Icons.Filled.Edit, "No entries yet",
                "Your first honest paragraph is the hardest, and the most useful. " +
                    "Start from today's prompt above.",
                actionLabel = "Write first entry",
                onAction = {
                    editing = null
                    composeKind = "journal"
                    composePrompt = todayPrompt
                    composing = true
                },
            )
            visible.isEmpty() -> EmptyState(
                Icons.Filled.Search, "Nothing matches",
                "No ${filter.lowercase()} entries match \"$query\".",
                actionLabel = "Clear search and filters",
                onAction = { query = ""; filter = "All" },
            )
            else -> visible.forEach { entry ->
                FlatCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (entry.kind == "letter") Icons.Filled.Email
                                else Icons.Filled.Article,
                                contentDescription = null, tint = Leaf,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title.ifBlank {
                                        if (entry.kind == "letter") "Letter" else "Entry"
                                    },
                                    color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                )
                                Text(
                                    (if (entry.kind == "letter") "Letter · " else "Journal · ") +
                                        entryDate(entry),
                                    color = Muted, fontSize = 13.sp,
                                )
                            }
                        }
                        Text(entry.body, color = Ink, lineHeight = 22.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                editing = entry
                                composeKind = entry.kind
                                composePrompt = null
                                composing = true
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = null,
                                    tint = Leaf, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", color = Leaf, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = {
                                shareText(
                                    entry.title.ifBlank { "Canopy journal entry" },
                                    "${entryDate(entry)}\n\n${entry.body}",
                                )
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = null,
                                    tint = Leaf, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export", color = Leaf, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { deleteTarget = entry }) {
                                Icon(Icons.Filled.Delete, contentDescription = null,
                                    tint = DangerInk, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = DangerInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (composing) {
        var title by remember(editing?.id, composePrompt) {
            mutableStateOf(editing?.title ?: composePrompt ?: "")
        }
        var body by remember(editing?.id) { mutableStateOf(editing?.body ?: "") }
        var kind by remember(editing?.id, composeKind) {
            mutableStateOf(editing?.kind ?: composeKind)
        }
        AlertDialog(
            onDismissRequest = { composing = false },
            title = {
                Text(
                    when {
                        editing != null -> "Edit entry"
                        kind == "letter" -> "Letter to future you"
                        else -> "New entry"
                    },
                )
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Journal", kind == "journal") { kind = "journal" }
                        Chip("Letter", kind == "letter") { kind = "letter" }
                    }
                    if (composePrompt != null && editing == null) {
                        Text(composePrompt ?: "", color = Muted, fontSize = 14.sp)
                    }
                    OutlinedTextField(
                        value = title, onValueChange = { title = it }, singleLine = true,
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = body, onValueChange = { body = it },
                        label = {
                            Text(if (kind == "letter") "Letter to future you" else "Entry")
                        },
                        modifier = Modifier.fillMaxWidth().height(170.dp)
                            .semantics { contentDescription = "Journal entry text" },
                        shape = RoundedCornerShape(12.dp),
                    )
                    Text(
                        "${body.trim().split(Regex("\\s+")).count { it.isNotBlank() }} words · " +
                            "private, on-device" +
                            if (kind == "letter") " · resurfaces on milestones and during SOS"
                            else "",
                        color = Muted, fontSize = 12.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = body.isNotBlank(),
                    onClick = {
                        vm.upsertJournal(
                            JournalEntry(
                                id = editing?.id ?: "j-${System.currentTimeMillis()}",
                                timestampMillis = editing?.timestampMillis
                                    ?: System.currentTimeMillis(),
                                title = title.trim(), body = body.trim(), kind = kind,
                            ),
                        )
                        composing = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { composing = false }) { Text("Cancel") }
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete this entry?") },
            text = {
                Text(
                    "\"${target.title.ifBlank { "Entry" }}\" will be removed from this " +
                        "phone. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.deleteJournal(target.id); deleteTarget = null }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Keep it") }
            },
        )
    }
}
