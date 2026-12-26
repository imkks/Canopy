package com.krish.canopy.ui.screens

/* Lane C, Canopy v4 unslop second cycle: Learn / Tools / Blocker /
 * Journal. Direction, signs and per-pass report: UNSLOP-V4-lane-c.md
 * (unslop by Damir Sokolovsky, CC BY 4.0). Everything is open: no
 * gates, no badges, no locked states. Audio is the dummy-tone engine in
 * com.krish.canopy.audio until real content packs land; the blocker is
 * the local DNS VPN in com.krish.canopy.blocker with honest status copy.
 * Scheme roles and theme type only, no hex. Material icons only. */

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.provider.Settings as AndroidSettings
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import com.krish.canopy.ui.components.CanopyCard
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krish.canopy.audio.AudioTrackInfo
import com.krish.canopy.audio.CanopyAudioPlayer
import com.krish.canopy.audio.DummyToneKind
import com.krish.canopy.audio.DummyTracks
import com.krish.canopy.blocker.BlockerStatusStore
import com.krish.canopy.blocker.BlockerStore
import com.krish.canopy.blocker.CanopyVpnService
import com.krish.canopy.blocker.DnsForwarder
import com.krish.canopy.blocker.DomainRules
import com.krish.canopy.blocker.ScheduleRules
import com.krish.canopy.data.BreathingPhase
import com.krish.canopy.data.BreathingTechnique
import com.krish.canopy.data.JournalEntry
import com.krish.canopy.data.MediaPackStore
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.components.PrimaryButton
import com.krish.canopy.ui.components.QuietButton
import com.krish.canopy.ui.components.SecondaryButton
import com.krish.canopy.ui.theme.CanopyIcon
import com.krish.canopy.ui.theme.CanopyMotion
import com.krish.canopy.ui.theme.canopy
import com.krish.canopy.ui.Route
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- system
// Unslop system for these screens (see UNSLOP-V4-lane-c.md): neutral
// surfaces from the scheme, hairlines instead of cards, one accent
// (primary) for the primary action and selection, sentence case, weights
// 400-600, icons 18dp muted in a fixed box, 4dp spacing grid, controls
// radius 10dp. Richness lives in the moments: the letter, the pacer,
// growth rings. No hex values anywhere below.

@Composable
private fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content(); Spacer(Modifier.height(32.dp)) }
}

@Composable
private fun Header(title: String, sub: String, back: (() -> Unit)? = null) {
    Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (back != null) {
            Row(
                Modifier.clip(MaterialTheme.shapes.small).clickable { back() }
                    .heightIn(min = 48.dp).padding(end = 12.dp)
                    .semantics { contentDescription = "Back" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
                Spacer(Modifier.width(8.dp))
                Text("Back", style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(title, style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
        if (sub.isNotEmpty()) {
            Text(sub, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Section label: hairline, then sentence-case title close to its items. */
@Composable
private fun SectionTitle(text: String, meta: String? = null) {
    Column {
        Spacer(Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f))
            if (meta != null) {
                Text(meta, style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Plain group on the background. The card is gone; grouping is space and
 * the section hairline above. Kept name so call sites stay readable.
 */
@Composable
private fun FlatCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    hairline: Boolean = false,
    content: @Composable () -> Unit,
) {
    var m = modifier.fillMaxWidth()
    if (onClick != null) m = m.clip(MaterialTheme.shapes.small).clickable { onClick() }
    Column(m, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        content()
        if (hairline) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** The one moment surface: hairlines top and bottom, no fill. */
@Composable
private fun HeroCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        var m = Modifier.fillMaxWidth()
        if (onClick != null) m = m.clip(MaterialTheme.shapes.small).clickable { onClick() }
        Column(m.padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AmberButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    PrimaryButton(text, onClick, modifier.fillMaxWidth(), enabled, icon)
}

@Composable
private fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    SecondaryButton(text, onClick, modifier.fillMaxWidth(), enabled, icon)
}

/** Text selector: selected item carries a short accent rule, like a
 * journal underline. No filled chip, no pill. */
@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.canopy.accent
    Column(
        Modifier.width(IntrinsicSize.Max)
            .clip(MaterialTheme.shapes.small)
            .clickable { onClick() }.heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics {
                contentDescription = "$label${if (selected) ", selected" else ""}"
            },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            Modifier.fillMaxWidth().height(2.dp)
                .background(if (selected) accent else Color.Transparent),
        )
    }
}

@Composable
private fun DoneMark(done: Boolean) {
    if (done) {
        Text("Done", style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
    }
}

/**
 * The one ledger row: title, concrete meta, status or count at the
 * right, hairline below. Icons only where they explain, 18dp muted in
 * one column. Min 56dp.
 */
@Composable
private fun IconRow(
    icon: ImageVector?,
    title: String,
    sub: String,
    done: Boolean = false,
    meta: String? = null,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                .clickable { onClick() }.heightIn(min = 56.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
                Spacer(Modifier.width(CanopyIcon.gap))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (sub.isNotEmpty()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (meta != null) {
                Text(meta, style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
            }
            DoneMark(done)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
    // The icon parameter stays for call-site compatibility; empty states
    // here are type and one action, not an icon in a box.
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground)
        Text(message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            AmberButton(actionLabel, onClick = onAction)
        }
    }
}

/**
 * The day line, straightened from the day arc: 00:00 to 24:00 on one
 * hairline. Elapsed time in the secondary role, the danger or schedule
 * segment in the accent, now as a dot, an optional tonight tick. Used
 * only where the hour is the decision: before tonight, before the
 * danger window, inside the blocker schedule.
 */
@Composable
private fun DayLine(
    nowMinute: Int,
    segmentStart: Int? = null,
    segmentEnd: Int? = null,
    markerMinute: Int? = null,
    markerLabel: String? = null,
    description: String,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = MaterialTheme.canopy.accent
    Column(
        Modifier.fillMaxWidth().semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val y = size.height / 2f
            fun x(minute: Int) = size.width * (minute.coerceIn(0, 1440) / 1440f)
            drawLine(scheme.outlineVariant, Offset(0f, y), Offset(size.width, y), 2f)
            drawLine(
                scheme.onSurfaceVariant, Offset(0f, y),
                Offset(x(nowMinute), y), 2f,
            )
            if (segmentStart != null && segmentEnd != null) {
                // Segments that cross midnight arrive pre-split by callers
                // as start > end; draw both pieces.
                if (segmentStart <= segmentEnd) {
                    drawLine(accent, Offset(x(segmentStart), y),
                        Offset(x(segmentEnd), y), 4f)
                } else {
                    drawLine(accent, Offset(x(segmentStart), y),
                        Offset(size.width, y), 4f)
                    drawLine(accent, Offset(0f, y), Offset(x(segmentEnd), y), 4f)
                }
            }
            if (markerMinute != null) {
                drawLine(
                    scheme.onSurface, Offset(x(markerMinute), y - 6.dp.toPx()),
                    Offset(x(markerMinute), y + 6.dp.toPx()), 2f,
                )
            }
            drawCircle(accent, radius = 4.dp.toPx(), center = Offset(x(nowMinute), y))
        }
        Row(Modifier.fillMaxWidth()) {
            Text("00:00", style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (markerLabel != null) {
                Text(markerLabel, style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant)
                Spacer(Modifier.width(16.dp))
            }
            Text("24:00", style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant)
        }
    }
}

private fun nowMinuteOfDay(): Int {
    val now = java.time.LocalTime.now()
    return now.hour * 60 + now.minute
}

private fun clockLabel(minute: Int): String =
    "%02d:%02d".format((minute / 60) % 24, minute % 60)

/** Hairline progress: square caps, accent fill, no pill bar. */
@Composable
private fun HairlineProgress(progress: Float, description: String) {
    val scheme = MaterialTheme.colorScheme
    val accent = MaterialTheme.canopy.accent
    Canvas(
        Modifier.fillMaxWidth().height(8.dp)
            .semantics { contentDescription = description },
    ) {
        val y = size.height / 2f
        drawLine(scheme.outlineVariant, Offset(0f, y), Offset(size.width, y), 2f)
        drawLine(
            accent, Offset(0f, y),
            Offset(size.width * progress.coerceIn(0f, 1f), y), 4f,
        )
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                if (track.subtitle.isNotBlank()) {
                    Text(track.subtitle, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (track.isDummy) {
                    Text("Dummy tone made on this phone, real audio arrives with content packs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (isCurrent && player.error != null) {
                Text(player.error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                Text(mmssMs((fraction * durationMs).toLong()),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when {
                        isCurrent && player.completed -> "Finished"
                        isCurrent && player.isPlaying -> "Playing"
                        isCurrent -> "Paused"
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(mmssMs(durationMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (isCurrent) CanopyAudioPlayer.skipBy(-15_000) },
                    enabled = isCurrent,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Back 15 seconds",
                        tint = if (isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size))
                }
                Box(
                    Modifier.size(48.dp).clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { CanopyAudioPlayer.toggle(context, track) }
                        .semantics {
                            contentDescription =
                                if (isCurrent && player.isPlaying) "Pause" else "Play ${track.title}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isCurrent && player.isPlaying) Icons.Outlined.Pause
                        else Icons.Outlined.PlayArrow,
                        contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(CanopyIcon.size),
                    )
                }
                IconButton(
                    onClick = { if (isCurrent) CanopyAudioPlayer.skipBy(15_000) },
                    enabled = isCurrent,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Forward 15 seconds",
                        tint = if (isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size))
                }
                if (isCurrent) {
                    IconButton(
                        onClick = { CanopyAudioPlayer.stop() },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = "Stop playback",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(CanopyIcon.size))
                    }
                }
            }
            if (isCurrent) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Speed", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("Sleep timer", style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Text("pauses in ${mmssMs(remaining)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Keeps playing if you leave this screen, pause or stop from the notification",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Global audio mini-player now lives in CanopyApp above the bottom bar. */
@Composable
private fun NowPlayingCard() = Unit

// ==================================================================== LEARN
// Editorial library: continue first, search subordinate, categories as a
// quiet index, then a numbered browse list. No chips, no hero card.
@Composable
fun LearnScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val content = state.content
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    val q = query.trim().lowercase()
    fun match(vararg parts: String) = q.isEmpty() || parts.joinToString(" ").lowercase().contains(q)
    val lessons = content.lessons.filter { match(it.title, it.category, it.body) }
    val sheets = content.worksheets.filter { match(it.title, it.category) }
    val courses = content.courses.filter { match(it.title, it.subtitle) }
    val libraryEmpty = content.lessons.isEmpty() && content.courses.isEmpty() &&
        content.worksheets.isEmpty() && content.ebookChapters.isEmpty()
    val ebookMatches = match("The Quiet Comeback ebook field guide")
    val noResults = q.isNotEmpty() && lessons.isEmpty() && sheets.isEmpty() &&
        courses.isEmpty() && !ebookMatches

    // Continue: derived from real completion state, never catalogue order
    // alone. A course in progress beats a lesson; a fresh library starts
    // at lesson one and says so.
    val courseInProgress = content.courses.firstOrNull { course ->
        val done = course.sessions.count { it.id in state.completedSessions }
        done in 1 until course.sessions.size
    }
    val nextSession = courseInProgress?.sessions?.firstOrNull {
        it.id !in state.completedSessions
    }
    val nextLesson = content.lessons.firstOrNull { it.id !in state.completedLessons }
    val nothingDone = state.completedLessons.isEmpty() &&
        state.completedSessions.isEmpty() && state.worksheetAnswers.isEmpty()

    val tonightMinute = if (state.reminders.eveningEnabled) {
        state.reminders.eveningHour * 60 + state.reminders.eveningMinute
    } else {
        null
    }
    val categories = (content.lessons.map { it.category } +
        content.worksheets.map { it.category })
        .filter { it.isNotBlank() }.distinct()
    fun categoryCount(name: String) =
        content.lessons.count { it.category == name } +
            content.worksheets.count { it.category == name }

    ScreenColumn {
        Header(
            "Learn",
            if (libraryEmpty) "The library on this phone"
            else "${content.lessons.size} lessons, ${content.courses.size} courses, " +
                "${content.worksheets.size} worksheets, on this phone",
        )
        if (libraryEmpty) {
            EmptyState(
                Icons.AutoMirrored.Outlined.LibraryBooks, "The shelves are empty",
                "Lessons, courses and worksheets ship inside the app and need " +
                    "no connection or account. Close and reopen Canopy; if the " +
                    "shelves stay empty, this build is missing its content pack.",
            )
            return@ScreenColumn
        }

        NowPlayingCard()

        // ------------------------------------------------------ continue
        when {
            courseInProgress != null && nextSession != null -> {
                val done = courseInProgress.sessions.count {
                    it.id in state.completedSessions
                }
                val index = courseInProgress.sessions.indexOf(nextSession)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (tonightMinute != null) {
                            "Continue before tonight's ${clockLabel(tonightMinute)} check-in"
                        } else {
                            "Continue listening"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(nextSession.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "${courseInProgress.title}, session ${index + 1} of " +
                            "${courseInProgress.sessions.size}, " +
                            "${nextSession.minutes} min, $done done",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DayLine(
                    nowMinute = nowMinuteOfDay(),
                    markerMinute = tonightMinute,
                    markerLabel = tonightMinute?.let { "tonight ${clockLabel(it)}" },
                    description = "Day line, now ${clockLabel(nowMinuteOfDay())}" +
                        (tonightMinute?.let { ", check-in at ${clockLabel(it)}" } ?: ""),
                )
                AmberButton("Continue session ${index + 1}", icon = Icons.Outlined.PlayArrow) {
                    nav(Route.SessionPlayer(courseInProgress.id, nextSession.id))
                }
            }
            nextLesson != null -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        when {
                            nothingDone -> "Start here"
                            tonightMinute != null ->
                                "Read before tonight's ${clockLabel(tonightMinute)} check-in"
                            else -> "Continue reading"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(nextLesson.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "${nextLesson.category}, ${nextLesson.minutes} min read, " +
                            "${state.completedLessons.size} of " +
                            "${content.lessons.size} lessons done",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DayLine(
                    nowMinute = nowMinuteOfDay(),
                    markerMinute = tonightMinute,
                    markerLabel = tonightMinute?.let { "tonight ${clockLabel(it)}" },
                    description = "Day line, now ${clockLabel(nowMinuteOfDay())}" +
                        (tonightMinute?.let { ", check-in at ${clockLabel(it)}" } ?: ""),
                )
                AmberButton(
                    if (nothingDone) "Read the first lesson" else "Read lesson",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                ) { nav(Route.LessonDetail(nextLesson.id)) }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Library finished",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Every lesson and course session is done",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text("Reread the field guide, or redo a worksheet with " +
                        "fresh eyes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AmberButton("Reread The Quiet Comeback", icon = Icons.AutoMirrored.Outlined.MenuBook) {
                    nav(Route.Ebook)
                }
            }
        }

        // -------------------------------------------------------- search
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text("Search") },
            leadingIcon = {
                Icon(Icons.Outlined.Search, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search",
                            modifier = Modifier.size(CanopyIcon.size))
                    }
                }
            } else null,
            modifier = Modifier.fillMaxWidth()
                .semantics { contentDescription = "Search the library" },
            shape = MaterialTheme.shapes.small,
        )

        if (noResults) {
            EmptyState(
                Icons.Outlined.Search, "No matches for \"$query\"",
                "Try a shorter word, or clear the search and browse by subject",
                actionLabel = "Clear search", onAction = { query = "" },
            )
            return@ScreenColumn
        }

        if (q.isNotEmpty()) {
            // Search results: same ledger rows, grouped by kind.
            if (lessons.isNotEmpty()) {
                SectionTitle("Lessons", "${lessons.size}")
                Column {
                    lessons.forEach { lesson ->
                        IconRow(null, lesson.title,
                            "${lesson.category}, ${lesson.minutes} min read",
                            done = lesson.id in state.completedLessons) {
                            nav(Route.LessonDetail(lesson.id))
                        }
                    }
                }
            }
            if (courses.isNotEmpty()) {
                SectionTitle("Courses", "${courses.size}")
                Column {
                    courses.forEach { course ->
                        val done = course.sessions.count {
                            it.id in state.completedSessions
                        }
                        IconRow(null, course.title,
                            "${course.sessions.size} sessions, $done done",
                            done = course.sessions.isNotEmpty() &&
                                done == course.sessions.size) {
                            nav(Route.CourseDetail(course.id))
                        }
                    }
                }
            }
            if (sheets.isNotEmpty()) {
                SectionTitle("Worksheets", "${sheets.size}")
                Column {
                    sheets.forEach { sheet ->
                        IconRow(null, sheet.title,
                            "${sheet.category}, ${sheet.minutes} min, " +
                                "${sheet.prompts.size} prompts",
                            done = state.worksheetAnswers.keys.any {
                                it == sheet.id || it.startsWith("${sheet.id}:")
                            }) { nav(Route.WorksheetDetail(sheet.id)) }
                    }
                }
            }
            if (ebookMatches && content.ebookChapters.isNotEmpty()) {
                SectionTitle("Ebook")
                Column {
                    IconRow(null, "The Quiet Comeback",
                        "${content.ebookChapters.size} chapters, " +
                            "${content.ebookChapters.sumOf { it.minutes }} min") {
                        nav(Route.Ebook)
                    }
                }
            }
            return@ScreenColumn
        }

        // --------------------------------------------------------- index
        SectionTitle("Subjects", "${categories.size} in the library")
        Column {
            IndexRow("All subjects",
                content.lessons.size + content.worksheets.size,
                selected = category == null) { category = null }
            categories.forEach { name ->
                IndexRow(name, categoryCount(name), selected = category == name) {
                    category = if (category == name) null else name
                }
            }
        }

        // -------------------------------------------------------- browse
        val shownLessons = content.lessons.filter {
            category == null || it.category == category
        }
        val shownSheets = content.worksheets.filter {
            category == null || it.category == category
        }
        if (shownLessons.isNotEmpty()) {
            SectionTitle("Lessons",
                "${state.completedLessons.size} of ${content.lessons.size} done")
            Column {
                shownLessons.forEach { lesson ->
                    val number = content.lessons.indexOf(lesson) + 1
                    IconRow(null, lesson.title,
                        "${lesson.category}, ${lesson.minutes} min read",
                        done = lesson.id in state.completedLessons,
                        meta = "%02d".format(number)) {
                        nav(Route.LessonDetail(lesson.id))
                    }
                }
            }
        }
        if (category == null && content.courses.isNotEmpty()) {
            SectionTitle("Courses", "Audio is a dummy tone in this build")
            Column {
                content.courses.forEach { course ->
                    val done = course.sessions.count { it.id in state.completedSessions }
                    val kept = course.id in state.downloadedCourses
                    IconRow(null, course.title,
                        course.subtitle.ifBlank {
                            "${course.sessions.size} sessions"
                        } + ", $done of ${course.sessions.size} done" +
                            if (kept) ", kept offline" else "",
                        done = course.sessions.isNotEmpty() &&
                            done == course.sessions.size) {
                        nav(Route.CourseDetail(course.id))
                    }
                }
            }
        }
        if (shownSheets.isNotEmpty()) {
            SectionTitle("Worksheets", "Answers stay on this phone")
            Column {
                shownSheets.forEach { sheet ->
                    IconRow(null, sheet.title,
                        "${sheet.category}, ${sheet.minutes} min, " +
                            "${sheet.prompts.size} prompts",
                        done = state.worksheetAnswers.keys.any {
                            it == sheet.id || it.startsWith("${sheet.id}:")
                        }) { nav(Route.WorksheetDetail(sheet.id)) }
                }
            }
        }
        if (category == null && content.ebookChapters.isNotEmpty()) {
            SectionTitle("Ebook")
            Column {
                IconRow(null, "The Quiet Comeback",
                    "${content.ebookChapters.size} chapters, " +
                        "${content.ebookChapters.sumOf { it.minutes }} min read") {
                    nav(Route.Ebook)
                }
            }
        }
        if (shownLessons.isEmpty() && shownSheets.isEmpty()) {
            EmptyState(
                Icons.AutoMirrored.Outlined.LibraryBooks, "Nothing under this subject",
                "Pick another subject above, or show them all",
                actionLabel = "Show all subjects", onAction = { category = null },
            )
        }
    }
}

/** Index entry: subject, quiet count at the right, surface step if active. */
@Composable
private fun IndexRow(name: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                .background(
                    if (selected) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.background,
                )
                .clickable { onClick() }.heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .semantics {
                    contentDescription = "$name, $count items" +
                        if (selected) ", selected" else ""
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f))
            Text("$count", style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun LessonDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val lesson = state.content.lessons.firstOrNull { it.id == id }
    ScreenColumn {
        Header(lesson?.title ?: "Lesson",
            lesson?.let { "${it.category}, ${it.minutes} min read" } ?: "", back)
        if (lesson == null) {
            EmptyState(
                Icons.AutoMirrored.Outlined.Article, "Lesson not in this pack",
                "This lesson is missing from the content bundled with this " +
                    "build. The rest of the library is still under Learn",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            lesson.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                Text(it.trim(), style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground)
            }
        }
        val done = lesson.id in state.completedLessons
        AmberButton(
            if (done) "Done, tap to undo" else "Mark lesson done",
            icon = Icons.Outlined.Check,
        ) { vm.toggleLesson(lesson.id) }
        val lessons = state.content.lessons
        val next = lessons.getOrNull(lessons.indexOf(lesson) + 1)
        if (next != null) {
            Column {
                IconRow(null, next.title, "Next, ${next.category}, ${next.minutes} min read") {
                    nav(Route.LessonDetail(next.id))
                }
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
        Header(sheet?.title ?: "Worksheet",
            sheet?.let {
                "${it.category}, ${it.minutes} min, answers stay on this phone"
            } ?: "", back)
        if (sheet == null) {
            EmptyState(
                Icons.AutoMirrored.Outlined.Assignment, "Worksheet not in this pack",
                "This worksheet is missing from the content bundled with " +
                    "this build. Other worksheets are still under Learn",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "${answers.count { it.isNotBlank() }} of " +
                        "${sheet.prompts.size} prompts answered",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                sheet.prompts.forEachIndexed { i, prompt ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Prompt ${i + 1} of ${sheet.prompts.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(prompt, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground)
                        OutlinedTextField(
                            value = answers.getOrElse(i) { "" },
                            onValueChange = { value ->
                                answers = answers.toMutableList().also { it[i] = value }
                                savedMsg = false
                            },
                            modifier = Modifier.fillMaxWidth().height(96.dp)
                                .semantics { contentDescription = prompt },
                            shape = MaterialTheme.shapes.small,
                        )
                    }
                }
        }
        AmberButton("Save worksheet", icon = Icons.Outlined.Check) {
            vm.saveWorksheet(sheet.id, answers.joinToString("\n---\n"))
            savedMsg = true
        }
        if (savedMsg) {
            Text("Saved on this phone only",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (answers.any { it.isNotBlank() }) {
            QuietButton("Clear all answers", onClick = {
                answers = List(sheet.prompts.size) { "" }
                savedMsg = false
            })
        }
    }
}

@Composable
fun CourseDetailScreen(vm: AppViewModel, id: String, nav: (Route) -> Unit, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == id }
    ScreenColumn {
        Header(course?.title ?: "Course", course?.subtitle ?: "", back)
        if (course == null) {
            EmptyState(
                Icons.Outlined.Headphones, "Course not in this pack",
                "This course is missing from the content bundled with this " +
                    "build. Other courses are still under Learn",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        val done = course.sessions.count { it.id in state.completedSessions }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Guided course, every session open",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            HairlineProgress(
                progress = if (course.sessions.isEmpty()) 0f
                    else done.toFloat() / course.sessions.size,
                description = "$done of ${course.sessions.size} sessions done",
            )
            Text(
                "$done of ${course.sessions.size} sessions done, session text " +
                    "included, audio a dummy tone until content packs land",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val nextSession = course.sessions.firstOrNull {
            it.id !in state.completedSessions
        }
        if (nextSession != null) {
            AmberButton(
                if (done == 0) "Start session 1" else "Continue, session ${done + 1}",
                icon = Icons.Outlined.PlayArrow,
            ) { nav(Route.SessionPlayer(course.id, nextSession.id)) }
        }
        val downloaded = course.id in state.downloadedCourses
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Keep offline", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (downloaded) "Kept on this phone"
                        else "Mark this course to keep with your content packs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = downloaded,
                    onCheckedChange = { vm.toggleCourseDownload(course.id) },
                    modifier = Modifier.semantics { contentDescription = "Keep course offline" },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (course.sessions.isEmpty()) {
            EmptyState(Icons.Outlined.Headphones, "No sessions in this pack",
                "This course arrived without sessions in this build. " +
                    "Lessons and worksheets under Learn still work",
                actionLabel = "Back to Learn", onAction = back)
        }
        Column {
        course.sessions.forEachIndexed { i, session ->
            IconRow(
                null,
                session.title,
                "${session.minutes} min, text included",
                done = session.id in state.completedSessions,
                meta = "%02d".format(i + 1),
            ) { nav(Route.SessionPlayer(course.id, session.id)) }
        }
        }
    }
}

@Composable
fun SessionPlayerScreen(vm: AppViewModel, courseId: String, sessionId: String, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val course = state.content.courses.firstOrNull { it.id == courseId }
    val session = course?.sessions?.firstOrNull { it.id == sessionId }
    ScreenColumn {
        Header(session?.title ?: "Session",
            if (course != null && session != null) {
                "${course.title}, session ${course.sessions.indexOf(session) + 1} " +
                    "of ${course.sessions.size}, ${session.minutes} min"
            } else {
                ""
            }, back)
        if (course == null || session == null) {
            EmptyState(
                Icons.Outlined.Headphones, "Session not in this pack",
                "This session is missing from the content bundled with this build",
                actionLabel = "Back to course", onAction = back,
            )
            return@ScreenColumn
        }
        val index = course.sessions.indexOf(session)
        PlayerCard(DummyTracks.session(course.id, session.id, session.title, session.minutes))
        SectionTitle("Session text", "${index + 1} of ${course.sessions.size}")
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            session.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                Text(it.trim(), style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground)
            }
        }
        val done = session.id in state.completedSessions
        AmberButton(
            if (done) "Session done" else "Mark session done",
            icon = Icons.Outlined.Check,
        ) {
            vm.completeSession(session.id)
            back()
        }
    }
}

@Composable
fun EbookScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val chapters = state.content.ebookChapters
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val detoxPdf = remember(context) {
        MediaPackStore.resolveDownloadedFile(context, "docs/dopamine-detox.pdf")
    }
    var showPdfViewer by remember { mutableStateOf(false) }

    ScreenColumn {
        Header(
            "The Quiet Comeback",
            "${chapters.size} chapters, ${chapters.sumOf { it.minutes }} min read",
            back,
        )
        Text("A short field guide to changing a habit that has had too much of your time",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground)
        FlatCard(hairline = true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "30-Day Dopamine Detox workbook (PDF)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    if (detoxPdf != null) {
                        "45-page printable checklist and daily log, saved offline on this phone."
                    } else {
                        "Chapter 4 below covers the full rules offline. Download the 45-page " +
                            "printable PDF tracker under Profile -> Offline media packs."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (detoxPdf != null) {
                    GhostButton("Open offline PDF", icon = Icons.AutoMirrored.Outlined.MenuBook) {
                        showPdfViewer = true
                    }
                }
            }
        }
        if (chapters.isEmpty()) {
            EmptyState(
                Icons.AutoMirrored.Outlined.MenuBook, "No chapters in this pack",
                "The field guide ships inside the app. Close and reopen " +
                    "Canopy; if chapters stay missing, this build is missing " +
                    "its content pack",
                actionLabel = "Back to Learn", onAction = back,
            )
            return@ScreenColumn
        }
        chapters.forEachIndexed { i, chapter ->
            val isOpen = chapter.id in expanded
            FlatCard(onClick = {
                expanded = if (isOpen) expanded - chapter.id else expanded + chapter.id
            }, hairline = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("%02d".format(i + 1),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(chapter.title, style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground)
                            Text("Chapter ${i + 1}, ${chapter.minutes} min read",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isOpen) "Collapse chapter" else "Read chapter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(CanopyIcon.size),
                        )
                    }
                    if (isOpen) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        chapter.body.split("\n\n").filter { it.isNotBlank() }.forEach {
                            Text(it.trim(), style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }
    }

    if (showPdfViewer && detoxPdf != null) {
        OfflinePdfViewerDialog(
            title = "30-Day Dopamine Detox",
            pdfFile = detoxPdf,
            onDismiss = { showPdfViewer = false },
        )
    }
}

@Composable
private fun OfflinePdfViewerDialog(
    title: String,
    pdfFile: File,
    onDismiss: () -> Unit,
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pdfFile.path, pageIndex) {
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount
                        if (count <= 0) error("PDF has no pages")
                        val safePage = pageIndex.coerceIn(0, count - 1)
                        renderer.openPage(safePage).use { page ->
                            val scale = 2
                            val width = (page.width * scale).coerceAtMost(1440)
                            val height = (page.height * scale).coerceAtMost(2048)
                            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            count to bmp.asImageBitmap()
                        }
                    }
                }
            }
        }
        rendered.onSuccess { (count, img) ->
            pageCount = count
            pageBitmap = img
            loadError = null
        }.onFailure { err ->
            loadError = err.message ?: "Could not render PDF page"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (pageCount > 0) "$title (${pageIndex + 1} / $pageCount)" else title,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                when {
                    loadError != null -> Text(
                        loadError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    pageBitmap != null -> Image(
                        bitmap = pageBitmap!!,
                        contentDescription = "PDF page ${pageIndex + 1} of $pageCount",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 420.dp)
                            .clip(MaterialTheme.shapes.small),
                    )
                    else -> Text(
                        "Rendering page…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pageCount > 1) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0,
                        ) { Text("Previous") }
                        Text(
                            "Page ${pageIndex + 1} of $pageCount",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                            enabled = pageIndex < pageCount - 1,
                        ) { Text("Next") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ToolGridCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.heightIn(min = 128.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = scheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ==================================================================== TOOLS
// Synced with Stitch Tools Hub: unified single header, dark SOS hero banner,
// balanced 2-column Material 3 tool grid with uniform card heights, and
// contract clauses below.
@Composable
fun ToolsScreen(vm: AppViewModel, nav: (Route) -> Unit) {
    val state by vm.state.collectAsState()
    val blockerStatus by BlockerStatusStore.state.collectAsState()
    val lastCheckIn = state.checkIns.maxByOrNull { it.dateEpochDay }
    val today = LocalDate.now().toEpochDay()
    val enabledBlocker = state.blockerItems.count {
        it.enabled && !it.allowed && it.kind != "lock"
    }
    val favCount = state.favouriteAffirmations.size
    val ownReasons = state.profile.reasons.filterNot { it.startsWith("Plan:") }.filter { it.isNotBlank() }
    val palette = MaterialTheme.canopy

    fun bucketOf(hour: Int) = when (hour) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..20 -> "Evening"
        else -> "Night"
    }
    val urgeBuckets = state.checkIns.filter { it.tempted }
        .map { it.whenLabel.trim() }.filter { it.isNotEmpty() } +
        state.sosSessions.map {
            bucketOf(
                Instant.ofEpochMilli(it.timestampMillis)
                    .atZone(ZoneId.systemDefault()).hour,
            )
        }
    val peak = urgeBuckets.groupingBy { it }.eachCount().entries
        .maxByOrNull { it.value }
    val danger = peak?.takeIf { it.value >= 2 }
    val dangerRange = when (danger?.key) {
        "Morning" -> 5 * 60 to 12 * 60
        "Afternoon" -> 12 * 60 to 17 * 60
        "Evening" -> 17 * 60 to 21 * 60
        "Night" -> 21 * 60 to 5 * 60
        else -> null
    }
    val tonightMinute = if (state.reminders.eveningEnabled) {
        state.reminders.eveningHour * 60 + state.reminders.eveningMinute
    } else {
        null
    }

    ScreenColumn {
        Header(
            "Tools",
            if (danger != null) {
                "${danger.value} of ${urgeBuckets.size} logged urges landed in the ${danger.key.lowercase()}"
            } else {
                "Offline tools for hard moments"
            },
        )
        DayLine(
            nowMinute = nowMinuteOfDay(),
            segmentStart = dangerRange?.first,
            segmentEnd = dangerRange?.second,
            markerMinute = tonightMinute,
            markerLabel = tonightMinute?.let { "tonight ${clockLabel(it)}" },
            description = "Day line, now ${clockLabel(nowMinuteOfDay())}" +
                (danger?.let { ", danger window ${it.key.lowercase()}" } ?: "") +
                (tonightMinute?.let { ", check-in at ${clockLabel(it)}" } ?: ""),
        )
        Spacer(Modifier.height(4.dp))

        // Grounded dark SOS Hero Card (matching Stitch Tools Hub).
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.hero,
            contentColor = palette.onHero,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.onHero.copy(alpha = 0.10f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            "Immediate support",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onHero,
                        )
                    }
                }
                Text(
                    "Feeling an urge right now?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    color = palette.onHero,
                )
                Text(
                    "Take a steady breath. Guided grounding and urge-surfing tools are ready offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onHeroMuted,
                )
                Spacer(Modifier.height(2.dp))
                PrimaryButton(
                    text = "SOS — ride the urge",
                    onClick = { nav(Route.Sos) },
                    accent = true,
                    icon = Icons.Outlined.Spa,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Balanced 2-Column Material 3 Tool Grid (equal card heights, zero badge spam).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolGridCard(
                icon = Icons.Outlined.Spa,
                title = "Breathing",
                subtitle = "${state.content.breathingTechniques.size.coerceAtLeast(3)} guided sessions",
                modifier = Modifier.weight(1f),
            ) { nav(Route.Breathing) }
            ToolGridCard(
                icon = Icons.Outlined.Edit,
                title = "Journal",
                subtitle = if (state.journal.isEmpty()) "Private, on-device"
                else "${state.journal.size} private entries",
                modifier = Modifier.weight(1f),
            ) { nav(Route.Journal) }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolGridCard(
                icon = Icons.Outlined.CheckCircle,
                title = "Check-in",
                subtitle = when {
                    lastCheckIn == null -> "Log mood & triggers"
                    lastCheckIn.dateEpochDay == today -> "Done · mood ${lastCheckIn.mood}/5"
                    else -> "${today - lastCheckIn.dateEpochDay}d ago · mood ${lastCheckIn.mood}/5"
                },
                modifier = Modifier.weight(1f),
            ) { nav(Route.CheckIn) }
            ToolGridCard(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Affirmations",
                subtitle = if (favCount > 0) "$favCount favourited"
                else "${state.content.affirmations.size} daily cards",
                modifier = Modifier.weight(1f),
            ) { nav(Route.Affirmations) }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ToolGridCard(
                icon = Icons.Outlined.DirectionsRun,
                title = "Fitness resets",
                subtitle = "${state.content.fitnessPrograms.size.coerceAtLeast(4)} bodyweight sets",
                modifier = Modifier.weight(1f),
            ) { nav(Route.Fitness) }
            ToolGridCard(
                icon = Icons.Outlined.Shield,
                title = "Blocker",
                subtitle = if (blockerStatus.running) "On · ${blockerStatus.blockedQueries} saved"
                else "$enabledBlocker guarded items",
                modifier = Modifier.weight(1f),
            ) { nav(Route.Blocker) }
        }

        // ---------------------------------------------------- contract
        SectionTitle("Your contract", "Resurfaces during SOS")
        if (ownReasons.isEmpty()) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No reasons saved yet. One concrete reason, in your words, is what SOS shows you before the danger window.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                GhostButton("Add your reasons in Profile") { nav(Route.Profile) }
            }
        } else {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                ownReasons.forEachIndexed { idx, reason ->
                    Text(
                        reason,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    if (idx < ownReasons.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
        "In for 4, hold for 4, out for 6, an everyday pattern for settling down",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out slowly" to 6),
    ),
    ToolBreathPattern(
        "Box 4-4-4-4",
        "Equal sides, a steady pattern to refocus before a hard moment",
        listOf("Breathe in" to 4, "Hold" to 4, "Breathe out" to 4, "Hold, empty" to 4),
    ),
    ToolBreathPattern(
        "Slow 4-7-8",
        "In for 4, hold for 7, out for 8, an evening wind-down. Breathe normally if dizzy",
        listOf("Breathe in" to 4, "Hold" to 7, "Breathe out slowly" to 8),
    ),
)

@Composable
fun BreathingScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val techniques = remember(state.content.breathingTechniques) {
        if (state.content.breathingTechniques.isNotEmpty()) {
            state.content.breathingTechniques
        } else {
            breathPatterns.mapIndexed { idx, p ->
                BreathingTechnique(
                    id = "fallback-$idx",
                    name = p.name,
                    description = p.desc,
                    phases = p.phases.map { BreathingPhase(it.first, "", it.second) },
                )
            }
        }
    }
    var patternIdx by remember { mutableIntStateOf(0) }
    val safeIdx = patternIdx.coerceIn(0, techniques.lastIndex)
    val technique = techniques[safeIdx]
    var running by remember { mutableStateOf(false) }
    var phaseIdx by remember { mutableIntStateOf(0) }
    var phaseLeft by remember(technique.id) { mutableIntStateOf(technique.phases[0].seconds) }
    var cycles by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var toneFollowsPacer by remember { mutableStateOf(true) }
    var preferVoice by remember { mutableStateOf(false) }

    val voiceFile = remember(technique.voiceKey) {
        MediaPackStore.resolveDownloadedFile(context, technique.voiceKey)
    }
    val cycleDurationMs = remember(technique) {
        technique.phases.sumOf { it.seconds }.coerceAtLeast(1) * 1000L
    }
    val guidanceTrack = remember(technique.id, voiceFile?.path, preferVoice) {
        when {
            preferVoice && voiceFile != null -> AudioTrackInfo(
                id = "breathing:voice:${technique.id}",
                title = "${technique.name} — voice guide",
                subtitle = "Spoken cues synced to this pattern, looping offline",
                durationMs = cycleDurationMs,
                filePath = voiceFile.absolutePath,
                looping = true,
            )
            technique.gongAsset != null -> AudioTrackInfo(
                id = "breathing:gong:${technique.id}",
                title = "${technique.name} — gong cues",
                subtitle = "Real gong cues synced to each phase, bundled offline",
                durationMs = cycleDurationMs,
                assetPath = technique.gongAsset,
                looping = true,
            )
            else -> DummyTracks.breathing(technique.name)
        }
    }

    fun reset(t: BreathingTechnique) {
        running = false
        phaseIdx = 0
        phaseLeft = t.phases[0].seconds
        cycles = 0
        elapsed = 0
    }
    LaunchedEffect(running, safeIdx) {
        while (running) {
            delay(1000)
            elapsed++
            if (phaseLeft > 1) {
                phaseLeft--
            } else {
                val next = (phaseIdx + 1) % technique.phases.size
                if (next == 0) cycles++
                phaseIdx = next
                phaseLeft = technique.phases[next].seconds
            }
        }
    }
    val phase = technique.phases[phaseIdx.coerceIn(0, technique.phases.lastIndex)]
    val targetScale = when {
        !running -> 1f
        phase.label.startsWith("Breathe in", ignoreCase = true) -> 1.3f
        phase.label.startsWith("Breathe out", ignoreCase = true) -> 0.82f
        else -> if (phaseIdx == 1 || phaseIdx == 4) 1.3f else 0.82f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = if (running) phase.seconds * 1000 else CanopyMotion.enterMs,
            easing = CanopyMotion.easing,
        ),
        label = "breathScale",
    )

    val ambientList = state.content.ambientTracks
    var selectedAmbientIdx by remember { mutableIntStateOf(0) }
    val selectedAmbient = ambientList.getOrNull(selectedAmbientIdx)
    val ambientTrack = remember(selectedAmbient?.id, context) {
        if (selectedAmbient == null) {
            DummyTracks.ambient()
        } else {
            val cached = MediaPackStore.resolveDownloadedFile(context, selectedAmbient.audioKey)
            if (cached != null) {
                AudioTrackInfo(
                    id = "ambient:${selectedAmbient.id}",
                    title = selectedAmbient.title,
                    subtitle = "Nature soundscape, saved offline on this phone",
                    durationMs = 120_000L,
                    filePath = cached.absolutePath,
                    looping = true,
                )
            } else {
                AudioTrackInfo(
                    id = "ambient:${selectedAmbient.id}",
                    title = selectedAmbient.title,
                    subtitle = "On-device synth fallback · real recording in Nature Soundscapes pack",
                    durationMs = 15 * 60_000L,
                    dummyKind = if (selectedAmbient.fallbackTone == "rain") {
                        DummyToneKind.RAIN
                    } else {
                        DummyToneKind.AMBIENT_PAD
                    },
                )
            }
        }
    }

    ScreenColumn {
        Header("Breathing", "Stop and breathe normally if you feel dizzy", back)
        Row(Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            techniques.forEachIndexed { i, t ->
                Chip(t.name, i == safeIdx) { patternIdx = i; reset(t) }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(technique.description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth())
            Box(Modifier.size(224.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(192.dp).scale(scale).clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                )
                Box(
                    Modifier.size(160.dp).clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (running) phase.label else "Ready",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        if (running) {
                            Text("$phaseLeft",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground)
                            if (phase.subtitle.isNotBlank()) {
                                Text(
                                    phase.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "${mmss(elapsed)} elapsed, $cycles of ${technique.recommendedSets} sets",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics {
                    contentDescription = "Elapsed ${mmss(elapsed)}, $cycles cycles"
                },
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    AmberButton(
                        if (running) "Pause" else "Start",
                        icon = if (running) Icons.Outlined.Pause
                            else Icons.Outlined.PlayArrow,
                    ) {
                        running = !running
                        if (toneFollowsPacer) {
                            if (running) CanopyAudioPlayer.play(context, guidanceTrack)
                            else CanopyAudioPlayer.pause()
                        }
                    }
                }
                QuietButton("Reset", onClick = {
                    reset(technique)
                    if (toneFollowsPacer) CanopyAudioPlayer.pause()
                })
            }
            if (voiceFile != null && technique.gongAsset != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Cue audio", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Chip("Gong", !preferVoice) { preferVoice = false }
                    Chip("Voice", preferVoice) { preferVoice = true }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Audio follows pacer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (guidanceTrack.isDummy) {
                            "Start and pause the breathing tone with the pacer"
                        } else {
                            "Start and pause real gong/voice cues with the pacer"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = toneFollowsPacer,
                    onCheckedChange = { toneFollowsPacer = it },
                    modifier = Modifier.semantics {
                        contentDescription = "Audio follows pacer"
                    },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        SectionTitle("Breathing audio")
        PlayerCard(guidanceTrack)
        SectionTitle("Ambient soundscapes",
            if (ambientList.isNotEmpty()) "${ambientList.size} nature loops" else null)
        if (ambientList.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ambientList.forEachIndexed { i, item ->
                    Chip(item.title, i == selectedAmbientIdx) { selectedAmbientIdx = i }
                }
            }
            PlayerCard(ambientTrack)
        } else {
            PlayerCard(DummyTracks.ambient())
            PlayerCard(DummyTracks.rain())
        }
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
        Header("Affirmations", "${state.favouriteAffirmations.size} favourited, kept for hard moments", back)
        if (all.isEmpty()) {
            EmptyState(
                Icons.Outlined.Favorite, "No cards in this pack",
                "Affirmation cards ship inside the app. Close and reopen " +
                    "Canopy; if they stay missing, this build is missing its " +
                    "content pack",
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
                Icons.Outlined.Favorite, "No cards in this category",
                "Pick another category above, or show every card",
                actionLabel = "Show all", onAction = { category = "All"; idx = 0 },
            )
            return@ScreenColumn
        }
        val aff = deck[((idx % deck.size) + deck.size) % deck.size]
        val fav = aff.id in state.favouriteAffirmations
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (aff.category.isNotBlank()) {
                    Text(aff.category.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(aff.text, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                Text("Card ${((idx % deck.size) + deck.size) % deck.size + 1} of ${deck.size}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            QuietButton("Prev", onClick = { idx-- })
            Box(Modifier.weight(1f)) {
                GhostButton(
                    if (fav) "Favourited" else "Favourite",
                    icon = if (fav) Icons.Outlined.Favorite
                        else Icons.Outlined.FavoriteBorder,
                ) { vm.toggleFavouriteAffirmation(aff.id) }
            }
            Box(Modifier.weight(1f)) {
                AmberButton("Next", icon = Icons.Outlined.SkipNext) { idx++ }
            }
        }
        val favs = all.filter { it.id in state.favouriteAffirmations }
        SectionTitle("Your favourites")
        if (favs.isEmpty()) {
            Text("None yet. Favourite a card above and it stays here, " +
                "one tap from Tools on a hard night",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                favs.forEach { favourite ->
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(favourite.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { vm.toggleFavouriteAffirmation(favourite.id) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Outlined.Close,
                                    contentDescription = "Remove favourite",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(CanopyIcon.size))
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant)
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
        "A gentle morning circuit, no equipment. Stop if anything hurts",
        listOf(
            "March in place - 60 seconds", "Arm circles - 10 each direction",
            "Bodyweight squats - 12 reps", "Wall push-ups - 12 reps",
            "Standing side bends - 8 each side", "Slow breathing - 5 breaths",
        ),
    ),
    SeedWorkout(
        "Urge-buster circuit", 7, "Medium",
        "A brisk circuit for restless moments, rest between moves as needed",
        listOf(
            "Jumping jacks or step-outs - 40 seconds", "Squats - 15 reps",
            "Push-ups, wall or floor - 10 reps", "Glute bridges - 15 reps",
            "Fast march or stair climb - 60 seconds", "Plank - 30 seconds",
            "Cool-down walk - 60 seconds",
        ),
    ),
    SeedWorkout(
        "Evening stretch and unwind", 10, "Easy",
        "Slow stretches to close the day, never force a stretch",
        listOf(
            "Neck half-circles - 5 each side", "Shoulder and chest opener - 45 seconds",
            "Standing forward fold - 60 seconds", "Hip flexor stretch - 45 seconds each side",
            "Seated spinal twist - 45 seconds each side", "Legs up the wall - 2 minutes",
        ),
    ),
    SeedWorkout(
        "Desk break reset", 6, "Easy",
        "Posture, circulation, and a mental reset in six minutes",
        listOf(
            "Stand and roll shoulders - 10 each way", "Chair squats - 12 reps",
            "Calf raises - 15 reps", "Standing knee lifts - 10 each side",
            "Chest opener stretch - 45 seconds", "Walk and breathe - 60 seconds",
        ),
    ),
)

@Composable
fun FitnessScreen(vm: AppViewModel, back: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val programs = state.content.fitnessPrograms
    var selected by remember { mutableIntStateOf(-1) }
    var remaining by remember { mutableIntStateOf(0) }
    var totalSeconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var checkedSteps by remember { mutableStateOf(setOf<Int>()) }
    var previewVideo by remember { mutableStateOf<Pair<String, File>?>(null) }
    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining--
        }
        if (remaining == 0) running = false
    }
    ScreenColumn {
        Header(
            "Move",
            if (programs.isNotEmpty()) "${programs.size} bodyweight programs, no equipment"
            else "Seed workouts in this build, no equipment",
            back,
        )
        if (programs.isNotEmpty()) {
            programs.forEachIndexed { i, program ->
                IconRow(
                    null, program.title,
                    "${program.exercises.size} exercises" +
                        if (selected == i) ", selected" else "",
                    meta = "${program.minutes} min",
                ) {
                    selected = i
                    totalSeconds = program.durationSec.coerceAtLeast(60)
                    remaining = totalSeconds
                    running = false
                    checkedSteps = emptySet()
                }
            }
            if (selected !in programs.indices) {
                Text("Choose a program above, the form cues and timer open below",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val program = programs[selected]
                val videosCached = remember(program.id) {
                    program.exercises.count { ex ->
                        MediaPackStore.resolveDownloadedFile(context, ex.videoKey) != null
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(program.title, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (videosCached == program.exercises.size) {
                            "Move at a steady pace, stop if anything hurts. Video demos cached offline."
                        } else {
                            "Move at a steady pace, stop if anything hurts. Video demos available in Profile -> Offline media packs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        mmss(remaining),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics {
                            contentDescription = "Workout time remaining ${mmss(remaining)}"
                        },
                    )
                    HairlineProgress(
                        progress = if (totalSeconds == 0) 0f
                            else 1f - remaining.toFloat() / totalSeconds,
                        description = "Workout progress, ${mmss(remaining)} left",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            AmberButton(
                                if (running) "Pause timer" else "Start timer",
                                icon = if (running) Icons.Outlined.Pause
                                    else Icons.Outlined.PlayArrow,
                            ) {
                                if (remaining == 0) remaining = totalSeconds
                                running = !running
                            }
                        }
                        QuietButton("Reset", onClick = {
                            running = false; remaining = totalSeconds
                        })
                    }
                    Text("Tap a move when it is done", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    program.exercises.forEachIndexed { i, ex ->
                        val checked = i in checkedSteps
                        val cachedVideo = remember(ex.videoKey) {
                            MediaPackStore.resolveDownloadedFile(context, ex.videoKey)
                        }
                        Column(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                .clickable {
                                    checkedSteps =
                                        if (checked) checkedSteps - i else checkedSteps + i
                                }
                                .padding(vertical = 8.dp)
                                .semantics {
                                    contentDescription =
                                        "${ex.name}, ${ex.reps} reps${if (checked) ", done" else ""}"
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("%02d".format(i + 1),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(12.dp))
                                Text("${ex.name} · ${ex.reps} reps",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f))
                                if (cachedVideo != null) {
                                    TextButton(onClick = { previewVideo = ex.name to cachedVideo }) {
                                        Text("Demo", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (checked) {
                                    Text("Done",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (ex.description.isNotBlank()) {
                                Text(ex.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 28.dp))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    if (remaining == 0 && checkedSteps.isNotEmpty()) {
                        Text("Done, notice how your body feels now",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            seedWorkouts.forEachIndexed { i, workout ->
                IconRow(
                    null, workout.title,
                    "${workout.level}, ${workout.steps.size} moves" +
                        if (selected == i) ", selected" else "",
                    meta = "${workout.minutes} min",
                ) {
                    selected = i
                    totalSeconds = workout.minutes * 60
                    remaining = totalSeconds
                    running = false
                    checkedSteps = emptySet()
                }
            }
            if (selected in seedWorkouts.indices) {
                val workout = seedWorkouts[selected]
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(workout.title, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Text(workout.desc, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(mmss(remaining),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            AmberButton(if (running) "Pause timer" else "Start timer",
                                icon = if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow) {
                                if (remaining == 0) remaining = workout.minutes * 60
                                running = !running
                            }
                        }
                        QuietButton("Reset", onClick = {
                            running = false; remaining = workout.minutes * 60
                        })
                    }
                    workout.steps.forEachIndexed { i, step ->
                        val checked = i in checkedSteps
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                checkedSteps = if (checked) checkedSteps - i else checkedSteps + i
                            }.heightIn(min = 48.dp).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("%02d".format(i + 1), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(16.dp))
                            Text(step, style = MaterialTheme.typography.bodyLarge,
                                color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    previewVideo?.let { (name, file) ->
        OfflineVideoDemoDialog(
            title = name,
            videoFile = file,
            onDismiss = { previewVideo = null },
        )
    }
}

@Composable
private fun OfflineVideoDemoDialog(
    title: String,
    videoFile: File,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoPath(videoFile.absolutePath)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                mp.setVolume(0f, 0f)
                                start()
                            }
                        }
                    },
                    onRelease = { view -> runCatching { view.stopPlayback() } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.small),
                )
                Text(
                    "Looping offline form demo, muted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

// ----------------------------------------------------------------- blocker
@Composable
private fun HonestRow(text: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(vertical = 12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MinuteStepper(label: String, minute: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((minute - 30 + 1440) % 1440) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "$label 30 minutes earlier",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
            }
            Text(
                ScheduleRules.formatMinute(minute),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.width(72.dp).semantics {
                    contentDescription = "$label ${ScheduleRules.formatMinute(minute)}"
                },
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = { onChange((minute + 30) % 1440) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "$label 30 minutes later",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(CanopyIcon.size))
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
            dnsNote = "VPN permission was not granted, so the blocker did not start"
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
        Header(
            "Blocker",
            "${guarded.count { it.enabled }} guarded, ${allowed.size} always " +
                "allowed, filtering stays on this phone",
            back,
        )

        // ---------------------------------------------------------- status
        if (status.running) {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.canopy.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.canopy.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (scheduleActiveNow) "Local DNS shield active" else "Shield active, outside window",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "On-device only · Nothing leaves your phone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (scheduleEnabled) {
                        DayLine(
                            nowMinute = nowMinuteOfDay(),
                            segmentStart = scheduleStart,
                            segmentEnd = scheduleEnd,
                            description = "Schedule day line, blocking " +
                                "${ScheduleRules.formatMinute(scheduleStart)} to " +
                                "${ScheduleRules.formatMinute(scheduleEnd)}, " +
                                "now ${clockLabel(nowMinuteOfDay())}",
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        if (scheduleActiveNow) {
                            "${config.blockedDomains.size} domains blocked · ${status.blockedQueries} quiet saves this session"
                        } else {
                            "Schedule ${ScheduleRules.formatMinute(scheduleStart)}–${ScheduleRules.formatMinute(scheduleEnd)} · paused until window opens."
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (status.failedQueries > 0) {
                        Text(
                            "${status.failedQueries} lookups failed to forward. If browsing " +
                                "breaks, stop the blocker and use Private DNS below instead.",
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    AmberButton(
                        "Stop shield", icon = Icons.Outlined.Stop,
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        } else {
            CanopyCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Local DNS shield off",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "${guarded.count { it.enabled }} guarded items ready · ${allowed.size} always allowed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (scheduleEnabled) {
                        DayLine(
                            nowMinute = nowMinuteOfDay(),
                            segmentStart = scheduleStart,
                            segmentEnd = scheduleEnd,
                            description = "Schedule day line, blocking " +
                                "${ScheduleRules.formatMinute(scheduleStart)} to " +
                                "${ScheduleRules.formatMinute(scheduleEnd)}, " +
                                "now ${clockLabel(nowMinuteOfDay())}",
                        )
                    }
                    status.lastError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    AmberButton(
                        if (checkingForwarding) "Checking forwarding on this phone" else "Start local DNS shield",
                        icon = Icons.Outlined.Shield,
                        enabled = !checkingForwarding,
                    ) { startWithPreflight() }
                    Text(
                        "Android asks for local VPN permission only to answer DNS lookups on this phone. Nothing leaves your device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // --------------------------------------------------- honest limits
        SectionTitle("What DNS blocking does")
        Column {
            HonestRow(
                "Blocks the domains and domain keywords on your list, in every " +
                    "app that uses normal DNS, by answering \"no such domain\"",
            )
            HonestRow(
                "Allow-list entries always win, so banking, maps and work " +
                    "tools stay reachable",
            )
        }
        SectionTitle("What it cannot do")
        Column {
            HonestRow(
                "It cannot see page content, searches or in-app feeds. " +
                    "Keywords match domain names only",
            )
            HonestRow(
                "Apps with built-in encrypted DNS, and Android Private DNS, " +
                    "bypass local VPN filtering. So does typing an IP address " +
                    "directly",
            )
            HonestRow(
                "App entries are saved but not enforced, DNS cannot reliably " +
                    "tell which app asked. Only one VPN can run at a time, so " +
                    "starting this stops any other VPN",
            )
            HonestRow(
                "Canopy requests no INTERNET permission, so forwarding allowed " +
                    "lookups depends on Android's system resolver. The start " +
                    "check tests this on your phone first and warns if it may fail",
            )
        }

        // ------------------------------------------------------ guard list
        SectionTitle("Guarded sites and keywords")
        val starterSites = state.content.starterBlockedSites
        if (starterSites.isNotEmpty()) {
            val existingDomains = guarded
                .filter { it.kind == "site" }
                .map { it.label.trim().lowercase() }
                .toSet()
            val missingStarter = starterSites.filterNot { it in existingDomains }
            FlatCard(hairline = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Starter adult-site guard list",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        if (missingStarter.isNotEmpty()) {
                            "Add ${missingStarter.size} common adult domains in one tap. " +
                                "Subdomains are covered too, and you can toggle or remove any entry."
                        } else {
                            "All ${starterSites.size} starter sites are in your guard list."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (missingStarter.isNotEmpty()) {
                        GhostButton(
                            "Add ${missingStarter.size} starter sites",
                            icon = Icons.Outlined.Shield,
                        ) {
                            vm.addStarterBlockedSites(missingStarter)
                        }
                    }
                }
            }
        }
        if (guarded.isEmpty()) {
            EmptyState(
                Icons.Outlined.Block, "Nothing guarded yet",
                "Add the sites or domain keywords that pull you in. Subdomains of a " +
                    "blocked site are blocked too.",
            )
        }
        guarded.forEach { item ->
            val parsesAsDomain = item.kind != "site" ||
                DomainRules.normalizeDomain(item.label) != null
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.label, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            when {
                                item.kind == "app" -> "app · saved, not enforced by DNS"
                                item.kind == "keyword" -> "keyword · matches domain names"
                                !parsesAsDomain -> "site · not a valid domain, will not block"
                                else -> "site · includes subdomains"
                            },
                            color = if (parsesAsDomain) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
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
                        Icon(Icons.Outlined.Delete,
                            contentDescription = "Remove ${item.label}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(CanopyIcon.size))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("site", "keyword", "app").forEach { kind ->
                        Chip(kind, newKind == kind) { newKind = kind; addError = null }
                    }
                }
                Text(
                    when (newKind) {
                        "site" -> "A domain like example.com, subdomains are blocked too"
                        "keyword" -> "Matches any domain name containing this word"
                        else -> "Saved for reference, DNS filtering cannot enforce app blocks"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = newLabel, onValueChange = { newLabel = it; addError = null },
                    singleLine = true,
                    label = { Text("Add $newKind to guard") },
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                )
                addError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                AmberButton(
                    "Add to blocker list", icon = Icons.Outlined.Add,
                    enabled = newLabel.isNotBlank(),
                ) {
                    val label = newLabel.trim()
                    if (newKind == "site" && DomainRules.normalizeDomain(label) == null) {
                        addError = "\"$label\" does not look like a domain, try example.com"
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

        // ------------------------------------------------------ allow list
        SectionTitle("Always allowed")
        Text("These always win over the guard list", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (allowed.isEmpty()) {
            Text("No allow-list entries yet", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        allowed.forEach { item ->
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.label, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground)
                        Text("Always allowed, ${item.kind}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Icon(Icons.Outlined.Delete,
                            contentDescription = "Remove ${item.label}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(CanopyIcon.size))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = allowLabel,
                    onValueChange = { allowLabel = it; addError = null },
                    singleLine = true,
                    label = { Text("Add always-allowed domain") },
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                )
                GhostButton("Add to allow-list", icon = Icons.Outlined.Add) {
                    val normalized = DomainRules.normalizeDomain(allowLabel)
                    if (normalized == null) {
                        addError = "\"${allowLabel.trim()}\" does not look like a domain, try example.com"
                    } else {
                        vm.addBlocker(normalized, "site", true)
                        allowLabel = ""
                    }
                }
        }

        // -------------------------------------------------------- schedule
        SectionTitle("Schedule and lock")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Schedule", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            if (scheduleEnabled) {
                                "Blocking ${ScheduleRules.formatMinute(scheduleStart)}-" +
                                    "${ScheduleRules.formatMinute(scheduleEnd)}" +
                                    if (scheduleActiveNow) " · active now" else " · not active now"
                            } else "Blocking whenever the blocker is on",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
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
                        "Outside the window the VPN stays connected but forwards " +
                            "everything unfiltered. Windows that cross midnight " +
                            "work as expected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lock my list", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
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
                                "yet, set one in Profile so changes ask for it"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
                Column {
                    listOf(1L, 6L, 24L).forEach { hours ->
                        val until = System.currentTimeMillis() + hours * 3_600_000L
                        IconRow(
                            null,
                            "Lock for ${hours}h",
                            "Until ${formatLockTime(until)}, weakening changes ask for your PIN",
                        ) {
                            BlockerStore.setLockUntil(context, until)
                            vm.addBlocker("Lock until ${formatLockTime(until)}", "lock", false)
                            configTick++
                        }
                    }
                }
                locks.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.label, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f))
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
                            Text("Remove", style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
        }

        // ----------------------------------------------------- private DNS
        SectionTitle("If forwarding fails")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Guided Private DNS", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "If forwarding does not work on this device, Android's Private DNS can " +
                        "filter at the network level with a family-filtering hostname you " +
                        "trust. Canopy cannot set it for you, and it replaces (not combines " +
                        "with) local VPN filtering.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
                GhostButton("Open Private DNS settings", icon = Icons.Outlined.Settings) {
                    dnsNote = try {
                        context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS"))
                        null
                    } catch (e: ActivityNotFoundException) {
                        try {
                            context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS))
                            "Opened Settings, search for \"Private DNS\""
                        } catch (e2: ActivityNotFoundException) {
                            "Could not open Settings on this device. Open Settings " +
                                "and search \"Private DNS\"."
                        }
                    }
                }
                dnsNote?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                GhostButton("Test my protection", icon = Icons.Outlined.Shield) {
                    showTest = true
                    testForwarding = null
                    scope.launch {
                        val result = DnsForwarder.preflight(context)
                        testForwarding = result.message
                    }
                }
        }
    }

    // ------------------------------------------------------------ dialogs
    forwardingWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { forwardingWarning = null },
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
            title = { Text("Enter your PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This change weakens your blocker, so it asks for your PIN first.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }; pinError = false },
                        singleLine = true,
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                            .semantics { contentDescription = "Blocker PIN" },
                        shape = MaterialTheme.shapes.small,
                    )
                    if (pinError) {
                        Text("That PIN does not match", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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
                        "Forwarding: ${testForwarding ?: "testing"}\n\n" +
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

    Box(modifier = Modifier.fillMaxSize()) {
    ScreenColumn {
        Header(
            "Journal",
            "${entries.size} entries · ${letters.size} letters · on this phone only",
            back,
        )

        // Victory letter + milestone resurfacing.
        if (state.profile.letter.isNotBlank() || letters.isNotEmpty()) {
            HeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        when {
                            milestoneReached != null ->
                                "Day $streakDays, past your $milestoneReached-day mark"
                            else -> "Letter to future you"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val resurfaced = letters.getOrNull(
                        if (letters.isEmpty()) -1 else resurfacedIndex % letters.size,
                    )
                    Text(
                        resurfaced?.body ?: state.profile.letter,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        when {
                            resurfaced != null ->
                                "Your letter from ${entryDate(resurfaced)}. " +
                                    "Letters also resurface during SOS"
                            else -> "Written by you, for exactly this kind of day. " +
                                "It also resurfaces during SOS"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                    )
                    if (letters.size > 1) {
                        QuietButton("Read another past letter",
                            onClick = { resurfacedIndex++ })
                    }
                }
            }
        }

        // Daily prompt (placeholder pool, labelled as such).
        SectionTitle("Today's prompt", "Placeholder prompts in this build")
        Text(todayPrompt, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                GhostButton("Write from prompt", icon = Icons.Outlined.Edit) {
                    editing = null
                    composeKind = "journal"
                    composePrompt = todayPrompt
                    composing = true
                }
            }
            QuietButton("Another prompt", onClick = { promptOffset++ })
        }
        AmberButton("New entry", icon = Icons.Outlined.Add) {
                    editing = null
                    composeKind = "journal"
                    composePrompt = null
                    composing = true
        }
        Column {
            IconRow(
                null, "Write a letter to future you",
                "Resurfaces at milestones and during SOS",
            ) {
                editing = null
                composeKind = "letter"
                composePrompt = null
                composing = true
            }
        }
        if (entries.isNotEmpty()) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                label = { Text("Search") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(CanopyIcon.size))
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(CanopyIcon.size))
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth()
                    .semantics { contentDescription = "Search journal" },
                shape = MaterialTheme.shapes.small,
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
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            QuietButton("Export all as text",
                onClick = { shareText("Canopy journal export", exportAllText()) })
        }

        when {
            entries.isEmpty() -> EmptyState(
                Icons.Outlined.Edit, "No entries yet",
                "Tonight's prompt above is the easiest first page. Entries " +
                    "stay on this phone and resurface in your own words",
                actionLabel = "Write first entry",
                onAction = {
                    editing = null
                    composeKind = "journal"
                    composePrompt = todayPrompt
                    composing = true
                },
            )
            visible.isEmpty() -> EmptyState(
                Icons.Outlined.Search, "Nothing matches",
                "No ${filter.lowercase()} entries match \"$query\"",
                actionLabel = "Clear search and filters",
                onAction = { query = ""; filter = "All" },
            )
            else -> visible.forEach { entry ->
                Column(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            (if (entry.kind == "letter") "Letter · " else "Journal · ") +
                                entryDate(entry),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            entry.title.ifBlank {
                                if (entry.kind == "letter") "Letter" else "Entry"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(entry.body, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            QuietButton("Edit", onClick = {
                                editing = entry
                                composeKind = entry.kind
                                composePrompt = null
                                composing = true
                            })
                            QuietButton("Export", onClick = {
                                shareText(
                                    entry.title.ifBlank { "Canopy journal entry" },
                                    "${entryDate(entry)}\n\n${entry.body}",
                                )
                            })
                            TextButton(onClick = { deleteTarget = entry }) {
                                Text("Delete",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        // Generous bottom clearance so the Extended FAB never overlaps the last card.
        Spacer(Modifier.height(84.dp))
    }

    ExtendedFloatingActionButton(
        onClick = {
            editing = null
            composeKind = "journal"
            composePrompt = null
            composing = true
        },
        icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
        text = { Text("New entry", fontWeight = FontWeight.SemiBold) },
        containerColor = MaterialTheme.canopy.accent,
        contentColor = MaterialTheme.canopy.onAccent,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(20.dp),
    )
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
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Journal", kind == "journal") { kind = "journal" }
                        Chip("Letter", kind == "letter") { kind = "letter" }
                    }
                    if (composePrompt != null && editing == null) {
                        Text(composePrompt ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = title, onValueChange = { title = it }, singleLine = true,
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                    )
                    OutlinedTextField(
                        value = body, onValueChange = { body = it },
                        label = {
                            Text(if (kind == "letter") "Letter to future you" else "Entry")
                        },
                        modifier = Modifier.fillMaxWidth().height(168.dp)
                            .semantics { contentDescription = "Journal entry text" },
                        shape = MaterialTheme.shapes.small,
                    )
                    Text(
                        "${body.trim().split(Regex("\\s+")).count { it.isNotBlank() }} words · " +
                            "private, on this phone" +
                            if (kind == "letter") " · resurfaces on milestones and during SOS"
                            else "",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium,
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
                        "phone and cannot be undone",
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
