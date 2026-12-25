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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.krish.canopy.ui.theme.CanopyDisplayNumeral
import com.krish.canopy.ui.theme.CanopyEyebrow
import com.krish.canopy.ui.theme.OnDark
import com.krish.canopy.ui.theme.OnDarkMuted

// Data-display components for v2 screens (insights, checkup, profile).
// Same rules as Components.kt: flat, scheme colours, real data only,
// amber reserved for action — charts highlight with weight, not amber.

/**
 * Small-caps section label, e.g. Eyebrow("Danger time"). Text is
 * uppercased for you. [onDark] for the forest hero.
 */
@Composable
fun Eyebrow(
    text: String,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = CanopyEyebrow,
        color = if (onDark) OnDarkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * One real number, set large: StatBlock("12", "days clean",
 * sublabel = "Longest streak: 21 days"). Typography is the design —
 * no card, no icon, no decoration around it. [onDark] for the hero.
 */
@Composable
fun StatBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    onDark: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            value,
            style = CanopyDisplayNumeral,
            color = if (onDark) OnDark else scheme.onSurface,
        )
        Eyebrow(label, onDark = onDark)
        if (sublabel != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = if (onDark) OnDarkMuted else scheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Flat list row for settings, lessons, journal entries: optional leading
 * Material icon, title, concrete subtitle, optional [trailing] slot
 * (switch, value, badge) and a chevron when tappable. Hairline divider
 * below unless [divider] is false (last row, or inside a card that
 * already separates rows). Pass horizontalPadding = 0.dp inside a
 * CanopyCard, whose own padding already insets the row.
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
    horizontalPadding: Dp = 20.dp,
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
                .heightIn(min = 56.dp)
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(14.dp))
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
                Spacer(Modifier.width(12.dp))
                trailing()
            }
            if (showChevron) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        if (divider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = horizontalPadding)
                    .height(1.dp)
                    .background(scheme.outlineVariant),
            )
        }
    }
}

/**
 * Simple flat bar chart for real series (urges per day, mood by week).
 * Bars are muted forest; the last bar is full-strength when
 * [highlightLast] — weight, not amber, marks "today". [labels] must
 * match [values] in size or they are ignored. Values are scaled to
 * [maxValue] or the largest value. Empty input renders nothing; show
 * an EmptyState at the call site instead of a fake chart.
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
                    "latest ${formatChartValue(values.last())}, highest ${formatChartValue(values.max())}"
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { index, value ->
                val fraction = (value / max).coerceIn(0f, 1f)
                val highlighted = highlightLast && index == values.lastIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((84f * fraction).dp.coerceAtLeast(3.dp))
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (highlighted) scheme.primary
                            else scheme.primary.copy(alpha = 0.28f),
                        ),
                )
            }
        }
        if (shownLabels != null) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
