package com.krish.canopy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krish.canopy.ui.theme.Amber
import com.krish.canopy.ui.theme.AmberPale
import com.krish.canopy.ui.theme.AmberSoft
import com.krish.canopy.ui.theme.BorderStrong
import com.krish.canopy.ui.theme.BorderWarm
import com.krish.canopy.ui.theme.CardShape
import com.krish.canopy.ui.theme.CreamDeep
import com.krish.canopy.ui.theme.Forest
import com.krish.canopy.ui.theme.GlassBorderOnDark
import com.krish.canopy.ui.theme.GlassOnDark
import com.krish.canopy.ui.theme.Ink
import com.krish.canopy.ui.theme.Muted
import com.krish.canopy.ui.theme.OnDark
import com.krish.canopy.ui.theme.OnDarkMuted
import com.krish.canopy.ui.theme.PillShape
import com.krish.canopy.ui.theme.Success
import com.krish.canopy.ui.theme.SuccessSoft
import com.krish.canopy.ui.theme.SurfaceWarm
import com.krish.canopy.ui.theme.Teal50
import com.krish.canopy.ui.theme.Teal700

/**
 * The 24dp Canopy card. [dark] = forest hero card (cream text inside).
 * Pass [onClick] to make the whole card tappable.
 */
@Composable
fun CanopyCard(
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = if (dark) Forest to OnDark else SurfaceWarm to Ink
    val border = if (dark) null else BorderStroke(1.dp, BorderWarm)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = CardShape,
            color = colors.first,
            contentColor = colors.second,
            border = border,
            shadowElevation = 2.dp,
        ) {
            Column(modifier = Modifier.padding(20.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = CardShape,
            color = colors.first,
            contentColor = colors.second,
            border = border,
            shadowElevation = 2.dp,
        ) {
            Column(modifier = Modifier.padding(20.dp), content = content)
        }
    }
}

/** Amber pill CTA. Forest text on amber — never white. Thumb-first 56dp. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Amber,
            contentColor = Forest,
            disabledContainerColor = AmberSoft,
            disabledContentColor = Muted,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/** Ghost pill — e.g. "Continue free", equally prominent by design. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        shape = PillShape,
        border = BorderStroke(2.dp, BorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Forest),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = Teal700, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Single-select wrapping chips. Selected = forest fill, cream text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            CanopyChip(
                label = option,
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

/** Multi-select wrapping chips (tap toggles via [onSelect]). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(
    options: List<String>,
    selected: Set<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            CanopyChip(
                label = option,
                selected = option in selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun CanopyChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (selected) Forest else SurfaceWarm,
        contentColor = if (selected) OnDark else Ink,
        border = BorderStroke(1.5.dp, if (selected) Forest else BorderWarm),
        shadowElevation = if (selected) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Amber,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Amber progress ring with centred label, e.g. rewired %. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    sublabel: String? = null,
    onDark: Boolean = false,
) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(modifier = modifier.size(112.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(112.dp)) {
            val stroke = 11.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = if (onDark) GlassBorderOnDark else CreamDeep,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (fraction > 0f) {
                drawArc(
                    color = Amber,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label ?: "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (onDark) OnDark else Forest,
            )
            if (sublabel != null) {
                Text(
                    sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onDark) OnDarkMuted else Muted,
                )
            }
        }
    }
}

/** Supportive empty state — never a dead end, always a next step. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(Teal50, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon ?: Icons.Filled.Eco,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = Teal700,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            PrimaryButton(actionLabel, onAction)
        }
    }
}

/** Screen header with optional back button. [onDark] for forest heroes. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onDark: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = if (onDark) GlassOnDark else SurfaceWarm,
                border = BorderStroke(
                    1.dp,
                    if (onDark) GlassBorderOnDark else BorderWarm,
                ),
                shadowElevation = 1.dp,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (onDark) OnDark else Ink,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (onDark) OnDark else Ink,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (onDark) OnDarkMuted else Muted,
                )
            }
        }
    }
}

/** Small pill badge: amber for Premium, soft green otherwise (Free/Offline). */
@Composable
fun CanopyBadge(
    text: String,
    modifier: Modifier = Modifier,
    premium: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = PillShape,
        color = if (premium) Amber else SuccessSoft,
        contentColor = if (premium) Forest else Success,
    ) {
        Text(
            text.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (premium) Forest else Success,
        )
    }
}

/** Amber-soft honest-status / privacy note card. */
@Composable
fun HonestNote(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = AmberPale,
        border = BorderStroke(1.dp, AmberSoft),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Ink,
        )
    }
}
