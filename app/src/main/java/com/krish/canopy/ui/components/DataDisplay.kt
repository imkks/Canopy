package com.krish.canopy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krish.canopy.ui.theme.CanopyIcon
import com.krish.canopy.ui.theme.CanopySpace
import com.krish.canopy.ui.theme.CanopyStroke
import com.krish.canopy.ui.theme.canopy

// Data display. Design standard: unslop by Damir Sokolovsky
// (@heydamir), CC BY 4.0.
//
// Real data or a real action in every element. Numbers are the user's
// own, in one format, tabular. A stat is a label, a figure and a change
// with what it compares to. Nothing is added to fill space.
//
// v4 second cycle: a stat figure no longer borrows the streak's 40sp
// (three heroes per screen was the template), chart bars lost their
// pill tops and full-strength amber, and row geometry reads tokens
// instead of one-off 56/80dp values.

/**
 * Section label in sentence case at normal tracking, like "Danger
 * time". Deliberately not uppercase: tracked uppercase labels are a
 * slop sign. [withRule] adds a short hairline before the label, the
 * journal-margin mark used above the tree moment. [onDark] for hero.
 */
@Composable
fun Eyebrow(
    text: String,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    withRule: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    val color = if (onDark) palette.onHeroMuted else scheme.onSurfaceVariant
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (withRule) {
            Box(
                modifier = Modifier
                    .width(CanopySpace.s16)
                    .height(CanopyStroke.hairline)
                    .background(color),
            )
            Spacer(Modifier.width(CanopySpace.s8))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

/**
 * One real number, set large: a label, a figure, and optionally a
 * change with its reference, like StatBlock("12", "Days clean",
 * change = "Longest streak 21 days"). No card, no icon, no sparkline
 * added to fill it. The figure follows the theme type voice.
 */
@Composable
fun StatBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    onDark: Boolean = false,
    change: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = MaterialTheme.canopy
    Column(modifier = modifier) {
        Eyebrow(label, onDark = onDark)
        Spacer(Modifier.height(CanopySpace.s4))
        Text(
            value,
            // Card figure, not the streak figure: one hero per screen.
            style = MaterialTheme.typography.displayMedium,
            color = if (onDark) palette.onHero else scheme.onSurface,
        )
        val detail = change ?: sublabel
        if (detail != null) {
            Spacer(Modifier.height(CanopySpace.s4))
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = if (onDark) palette.onHeroMuted else scheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Flat list row for settings, lessons and journal entries. Icons sit
 * in one 18dp column with a fixed gap, labels start on one line, a
 * hairline separates rows and aligns to the label. Same height and
 * padding for every row in a list.
 *
 * Pass horizontalPadding = 0.dp inside a CanopyCard, whose own padding
 * already insets the row.
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    divider: Boolean = true,
    horizontalPadding: Dp = CanopySpace.gutter,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = CanopySpace.rowMinHeight)
                .padding(horizontal = horizontalPadding, vertical = CanopySpace.s12),
            verticalAlignment = Alignment.CenterVertically,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(CanopySpace.s12))
                trailing()
            }
            if (showChevron) {
                Spacer(Modifier.width(CanopySpace.s8))
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(CanopyIcon.size),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        if (divider) {
            HairlineDivider(
                insetStart = horizontalPadding +
                    if (icon != null) CanopyIcon.size + CanopyIcon.gap else 0.dp,
            )
        }
    }
}

/**
 * Bar chart for one real series, like urges per day. Neutral steps for
 * the series, the accent only on the bar that matters (today by
 * default), a hairline baseline, sentence-case meta labels. No rainbow
 * bars, no glow, no pill bars. Empty input renders nothing. Show an
 * EmptyState at the call site instead of a fake chart.
 */
@Composable
fun ChartBars(
    values: List<Float>,
    modifier: Modifier = Modifier,
    labels: List<String>? = null,
    highlightLast: Boolean = true,
    maxValue: Float? = null,
) {
    if (values.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val max = (maxValue ?: values.max()).takeIf { it > 0f } ?: 1f
    val shownLabels = if (labels != null && labels.size == values.size) labels else null
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Bar chart, ${values.size} values, " +
                    "latest ${formatChartValue(values.last())}, " +
                    "highest ${formatChartValue(values.max())}"
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CanopySpace.chartHeight),
            horizontalArrangement = Arrangement.spacedBy(CanopySpace.s4),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { index, value ->
                val fraction = (value / max).coerceIn(0f, 1f)
                val highlighted = highlightLast && index == values.lastIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(
                            (CanopySpace.chartHeight * fraction)
                                .coerceAtLeast(CanopyStroke.rule),
                        )
                        // Square-set bars with a 2dp top: data, not pills.
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(
                            if (highlighted) scheme.secondary
                            else scheme.onSurface.copy(alpha = 0.24f),
                        ),
                )
            }
        }
        HairlineDivider()
        if (shownLabels != null) {
            Spacer(Modifier.height(CanopySpace.s8))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CanopySpace.s4),
            ) {
                shownLabels.forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatChartValue(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(value)
