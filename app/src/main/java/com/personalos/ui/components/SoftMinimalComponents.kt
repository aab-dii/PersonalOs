package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalos.core.design.theme.PersonalOSTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SoftMinimalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PersonalOSTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PersonalOSTheme.shapes.standardCard,
        color = containerColor,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(spacing.cardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.space12),
            content = content,
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color = PersonalOSTheme.colors.textPrimary,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(color = backgroundColor, shape = PersonalOSTheme.shapes.pill)
            .padding(
                horizontal = PersonalOSTheme.spacing.space12,
                vertical = PersonalOSTheme.spacing.space4,
            ),
    ) {
        Text(
            text = text,
            style = PersonalOSTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionHeader(
    overline: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(PersonalOSTheme.spacing.space4),
        ) {
            Text(
                text = overline.uppercase(),
                style = PersonalOSTheme.typography.overline,
                color = PersonalOSTheme.colors.textSecondary,
            )
            Text(
                text = title,
                style = PersonalOSTheme.typography.h1,
                color = PersonalOSTheme.colors.textPrimary,
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun <T> SegmentedPillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PersonalOSTheme.shapes.pill,
        color = colors.elevatedSurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.space4),
            horizontalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = PersonalOSTheme.dimensions.smallButtonHeight)
                        .clip(PersonalOSTheme.shapes.pill)
                        .background(if (isSelected) colors.surface else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .padding(horizontal = spacing.space12, vertical = spacing.space8),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = PersonalOSTheme.typography.label,
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun SoftPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = PersonalOSTheme.dimensions.standardButtonHeight),
        shape = PersonalOSTheme.shapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = PersonalOSTheme.colors.textPrimary,
            contentColor = PersonalOSTheme.colors.surface,
        ),
        contentPadding = PaddingValues(horizontal = PersonalOSTheme.spacing.space16),
    ) {
        Text(text = text, style = PersonalOSTheme.typography.label)
    }
}

@Composable
fun SoftSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = PersonalOSTheme.dimensions.smallButtonHeight),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PersonalOSTheme.colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = PersonalOSTheme.colors.textPrimary,
        ),
        contentPadding = PaddingValues(horizontal = PersonalOSTheme.spacing.space12),
    ) {
        Text(text = text, style = PersonalOSTheme.typography.caption.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
fun EmptySectionCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    SoftMinimalCard(
        modifier = modifier,
        containerColor = PersonalOSTheme.colors.elevatedSurface,
    ) {
        Text(
            text = title,
            style = PersonalOSTheme.typography.h4,
            color = PersonalOSTheme.colors.textPrimary,
        )
        Text(
            text = message,
            style = PersonalOSTheme.typography.body,
            color = PersonalOSTheme.colors.textSecondary,
        )
    }
}

object UiDateTimeFormatter {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val headerDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())

    fun formatTimeRange(
        startAt: Long,
        endAt: Long,
        zoneId: String,
    ): String {
        val zone = ZoneId.of(zoneId)
        val start = Instant.ofEpochMilli(startAt).atZone(zone).toLocalTime().format(timeFormatter)
        val end = Instant.ofEpochMilli(endAt).atZone(zone).toLocalTime().format(timeFormatter)
        return "$start – $end"
    }

    fun formatReadableDate(isoDate: String): String {
        return LocalDate.parse(isoDate).format(headerDateFormatter)
    }

    fun shortDayLabel(isoDate: String): String {
        val date = LocalDate.parse(isoDate)
        return date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }

    fun dayOfMonth(isoDate: String): String = LocalDate.parse(isoDate).dayOfMonth.toString()

    fun parseHourMinuteToEpoch(
        isoDate: String,
        hourMinute: String,
        zoneId: String,
    ): Long? {
        return runCatching {
            val date = LocalDate.parse(isoDate)
            val time = LocalTime.parse(hourMinute.trim(), timeFormatter)
            date.atTime(time).atZone(ZoneId.of(zoneId)).toInstant().toEpochMilli()
        }.getOrNull()
    }
}
