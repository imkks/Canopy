package com.krish.canopy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krish.canopy.ui.theme.CanopyIcon
import com.krish.canopy.ui.theme.CanopyMotion
import com.krish.canopy.ui.theme.CanopySpace
import com.krish.canopy.ui.theme.canopy

// Shared components. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0.
//
// The chrome is quiet so the Life Tree moment can carry the color:
//  - Hierarchy by type and space first, color second, containers last.
//    Most content sits directly on the background with hairlines.
//  - One neutral ramp, three text roles, one accent used rarely.
//  - One icon set (Material outlined), one size (18dp), muted color.
//  - Sentence case, plain copy, no exclamation marks, no hype words.
//  - 4dp spacing grid, control radius 8 to 10, card radius 12 to 16,
//    nothing is a pill.
//  - Targets at least 48dp, min-height containers so large font scales
//    grow instead of clipping.

/** Hairline divider, the default separator. [insetStart] aligns it to text. */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 0.dp,
    onDark: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = insetStart)
            .height(1.dp)
            .background(
                if (onDark) MaterialTheme.canopy.onHero.copy(alpha = 0.16f)
                else scheme.outlineVariant,
            ),
    )
}

/**
 * A plain raised surface with a hairline. Containers come last: prefer
 * content directly on the background with [HairlineDivider], and use a
 * card only when a group genuinely needs a boundary.
 *
 * [dark] is the screen's one hero surface, behind the Life Tree. At
 * most one per screen. [framed] false drops fill and border, keeping
 * the padding rhythm for content that sits on the background.
 */
@Composable
fun CanopyCard(
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    onClick: (() -> Unit)? = null,
    framed: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    val container = when {
        dark -> palette.hero
        framed -> scheme.surface
        else -> Color.Transparent
    }
    val contentColor = if (dark) palette.onHero else scheme.onSurface
    val border = if (framed && !dark) BorderStroke(1.dp, scheme.outlineVariant) else null
    val shape = MaterialTheme.shapes.medium
    val inner: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(CanopySpace.cardPadding),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = container,
            contentColor = contentColor,
            border = border,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            content = inner,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = container,
            contentColor = contentColor,
            border = border,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            content = inner,
        )
    }
}

/**
 * The one primary action style. Ink fill on light Editorial, off-white
 * on dark themes, terracotta on Dawn light — all from scheme.primary.
 * [accent] is reserved for SOS, the one place the accent leads.
 * One primary per screen, in the bottom third where possible.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    accent: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = CanopySpace.s48),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) palette.accent else scheme.primary,
            contentColor = if (accent) palette.onAccent else scheme.onPrimary,
            disabledContainerColor = scheme.surfaceVariant,
            disabledContentColor = scheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = ButtonDefaults.ContentPadding,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CanopyIcon.size))
            Spacer(Modifier.width(CanopyIcon.gap))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** Secondary action: raised surface with a hairline, primary text. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = CanopySpace.s48),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = scheme.surface,
            contentColor = scheme.onSurface,
            disabledContentColor = scheme.onSurfaceVariant,
        ),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(CanopyIcon.size),
                tint = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(CanopyIcon.gap))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** Quiet text action for the third thing on a screen, if there is one. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = CanopySpace.s48),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Section heading. Sits 24dp below the previous group and 8dp above
 * its own items at the call site. [subtitle] states a fact, like
 * "3 of 5 done today". One quiet text action at most.
 */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    eyebrow: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Eyebrow(eyebrow)
                Spacer(Modifier.height(CanopySpace.s4))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(CanopySpace.s4))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            QuietButton(actionLabel, onAction)
        }
    }
}

/** Single-select wrapping chips. Selected is a surface step, not a glow. */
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
        horizontalArrangement = Arrangement.spacedBy(CanopySpace.s8),
        verticalArrangement = Arrangement.spacedBy(CanopySpace.s8),
    ) {
        options.forEach { option ->
            CanopyChip(
                label = option,
                selected = option == selected,
                role = Role.RadioButton,
                onClick = { onSelect(option) },
            )
        }
    }
}

/** Multi-select wrapping chips. Tap toggles via [onSelect]. */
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
        horizontalArrangement = Arrangement.spacedBy(CanopySpace.s8),
        verticalArrangement = Arrangement.spacedBy(CanopySpace.s8),
    ) {
        options.forEach { option ->
            CanopyChip(
                label = option,
                selected = option in selected,
                role = Role.Checkbox,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun CanopyChip(label: String, selected: Boolean, role: Role, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.semantics {
            this.selected = selected
            this.role = role
        },
        shape = MaterialTheme.shapes.small,
        color = if (selected) scheme.primary else Color.Transparent,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (selected) scheme.primary else scheme.outlineVariant,
        ),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = CanopySpace.s48)
                .padding(horizontal = CanopySpace.s16, vertical = CanopySpace.s12),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Progress ring with a centred figure, like rewired percent. One accent
 * arc on a hairline track, square caps, tabular figure. The arc tweens
 * once when the value changes, then sits still.
 */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    sublabel: String? = null,
    onDark: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    val fraction = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(
            durationMillis = CanopyMotion.enterMs,
            easing = CanopyMotion.easing,
        ),
        label = "progressRing",
    )
    val centreLabel = label ?: "${(fraction * 100).toInt()}%"
    Box(
        modifier = modifier
            .sizeIn(minWidth = 112.dp, minHeight = 112.dp)
            .semantics {
                contentDescription = listOfNotNull(centreLabel, sublabel).joinToString(", ")
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = if (onDark) palette.onHero.copy(alpha = 0.16f) else scheme.outlineVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            if (animated > 0f) {
                drawArc(
                    color = if (onDark) palette.accent else scheme.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = CanopySpace.s16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                centreLabel,
                style = MaterialTheme.typography.displaySmall,
                color = if (onDark) palette.onHero else scheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (sublabel != null) {
                Text(
                    sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (onDark) palette.onHeroMuted else scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Empty state with a next step, never a dead end and never an apology
 * paragraph. Left aligned, on the background, under a hairline. Copy
 * states what is missing and what the action does, like title
 * "No journal entries yet", action "Write today's entry".
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        HairlineDivider()
        Column(
            modifier = Modifier.padding(
                horizontal = CanopySpace.gutter,
                vertical = CanopySpace.s24,
            ),
        ) {
            Icon(
                icon ?: Icons.Outlined.Eco,
                contentDescription = null,
                modifier = Modifier.size(CanopyIcon.size),
                tint = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(CanopySpace.s12))
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(CanopySpace.s4))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(CanopySpace.s16))
                PrimaryButton(actionLabel, onAction)
            }
        }
    }
}

/**
 * Screen header. The title names the context, like the page or the
 * period. No greeting headlines. [onDark] for the hero surface.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onDark: Boolean = false,
    divider: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CanopySpace.gutter, vertical = CanopySpace.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(CanopySpace.s48),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(CanopyIcon.size),
                        tint = if (onDark) palette.onHero else scheme.onSurface,
                    )
                }
                Spacer(Modifier.width(CanopySpace.s8))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (onDark) palette.onHero else scheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (onDark) palette.onHeroMuted else scheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (divider) HairlineDivider(onDark = onDark)
    }
}

/**
 * Quiet factual meta, like "Offline" or "Day 12". Plain text in the
 * meta role, no pill, no glow. The paywall is off, so [premium] badges
 * render nothing. The parameter stays so call sites compile.
 */
@Composable
fun CanopyBadge(
    text: String,
    modifier: Modifier = Modifier,
    premium: Boolean = false,
) {
    if (premium) return
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Honest-status note in plain words, set as marginalia beside a rule
 * rather than boxed in a card. Like "Blocking runs on this phone only.
 * Nothing leaves the device."
 */
@Composable
fun HonestNote(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(scheme.outline),
        )
        Spacer(Modifier.width(CanopySpace.s12))
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(CanopyIcon.size),
            tint = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(CanopyIcon.gap))
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurface,
        )
    }
}
