package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

enum class FeedbackTone {
    SUCCESS,
    WARNING,
    ERROR,
    INFO,
}

@Composable
fun HeroScreenHeader(
    overline: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    topBar: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = spacing.pageHorizontalPadding,
                end = spacing.pageHorizontalPadding,
                top = spacing.space12,
                bottom = spacing.space8,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        if (topBar != null) {
            topBar()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    if (overline.isNotBlank()) {
                        Text(
                            text = overline.uppercase(),
                            style = typography.overline,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = title,
                        style = typography.h1,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
            if (trailing != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        }
        if (bottomContent != null) {
            bottomContent()
        }
    }
}

@Composable
fun GradientModalSurface(
    modifier: Modifier = Modifier,
    borderColor: Color = PersonalOSTheme.colors.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val shape = PersonalOSTheme.shapes.largeCard
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = colors.pageBackgroundBrush, shape = shape),
            content = content,
        )
    }
}

@Composable
fun GradientHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val shape = PersonalOSTheme.shapes.largeCard
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, colors.heroCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = colors.heroCardBrush, shape = shape)
                .padding(PersonalOSTheme.spacing.cardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(PersonalOSTheme.spacing.space12),
            content = content,
        )
    }
}

@Composable
fun SoftMinimalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PersonalOSTheme.colors.surface,
    borderColor: Color = PersonalOSTheme.colors.border,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = PersonalOSTheme.spacing
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(PersonalOSTheme.shapes.standardCard)
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = cardModifier,
        shape = PersonalOSTheme.shapes.standardCard,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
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
    contentColor: Color = defaultBadgeContentColor(backgroundColor),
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
            style = PersonalOSTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun defaultBadgeContentColor(backgroundColor: Color): Color {
    val colors = PersonalOSTheme.colors
    val isPastelOrDarkPill = backgroundColor == colors.categoryWellbeing ||
        backgroundColor == colors.categoryPersonal ||
        backgroundColor == colors.categoryLearning ||
        backgroundColor == colors.categoryNotes ||
        backgroundColor == colors.accent
    return when {
        isPastelOrDarkPill -> colors.onCategoryChip
        backgroundColor == colors.primary || backgroundColor == colors.heroCardBackground -> colors.onPrimary
        else -> colors.textPrimary
    }
}

@Composable
fun SectionHeader(
    overline: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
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
                color = PersonalOSTheme.colors.primary,
            )
            Text(
                text = title,
                style = PersonalOSTheme.typography.h1,
                color = PersonalOSTheme.colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = PersonalOSTheme.typography.caption,
                    color = PersonalOSTheme.colors.textSecondary,
                )
            }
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
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.space4),
            horizontalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            val isCompact = options.size >= 4
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = PersonalOSTheme.dimensions.smallButtonHeight)
                        .clip(PersonalOSTheme.shapes.pill)
                        .background(if (isSelected) colors.primaryButtonContainer else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .padding(
                            horizontal = if (isCompact) spacing.space4 else spacing.space8,
                            vertical = spacing.space8,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val baseStyle = if (isCompact) PersonalOSTheme.typography.caption else PersonalOSTheme.typography.label
                    Text(
                        text = label,
                        style = if (isSelected) {
                            baseStyle.copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            baseStyle.copy(fontWeight = FontWeight.Medium)
                        },
                        color = if (isSelected) colors.primaryButtonContent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

enum class SoftButtonSize {
    STANDARD,
    COMPACT,
}

@Composable
private fun buttonHeightFor(size: SoftButtonSize) = when (size) {
    SoftButtonSize.STANDARD -> PersonalOSTheme.dimensions.standardButtonHeight
    SoftButtonSize.COMPACT -> 40.dp
}

@Composable
private fun buttonShapeFor(size: SoftButtonSize) = when (size) {
    SoftButtonSize.STANDARD -> PersonalOSTheme.shapes.button
    SoftButtonSize.COMPACT -> RoundedCornerShape(14.dp)
}

@Composable
private fun buttonTextStyleFor(size: SoftButtonSize, weight: FontWeight) = when (size) {
    SoftButtonSize.STANDARD -> PersonalOSTheme.typography.label.copy(fontWeight = weight)
    SoftButtonSize.COMPACT -> PersonalOSTheme.typography.caption.copy(fontWeight = weight)
}

@Composable
private fun buttonPaddingFor(size: SoftButtonSize) = when (size) {
    SoftButtonSize.STANDARD -> PaddingValues(
        horizontal = PersonalOSTheme.spacing.space12,
        vertical = PersonalOSTheme.spacing.space8,
    )
    SoftButtonSize.COMPACT -> PaddingValues(
        horizontal = 10.dp,
        vertical = 6.dp,
    )
}

@Composable
fun SoftIconButton(
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAccent: Boolean = false,
) {
    val colors = PersonalOSTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val containerColor = when {
        !enabled && isAccent -> colors.border.copy(alpha = 0.7f)
        isAccent -> colors.accentButtonContainer
        else -> colors.surface
    }
    val contentColor = when {
        !enabled -> colors.textSecondary
        isAccent -> colors.accentButtonContent
        else -> colors.textPrimary
    }
    val border = if (isAccent) null else BorderStroke(1.dp, colors.border)

    Surface(
        modifier = modifier
            .size(40.dp)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = shape,
        color = containerColor,
        border = border,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = PersonalOSTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SoftPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    size: SoftButtonSize = SoftButtonSize.STANDARD,
) {
    val colors = PersonalOSTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.defaultMinSize(minHeight = buttonHeightFor(size)),
        shape = buttonShapeFor(size),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryButtonContainer,
            contentColor = colors.primaryButtonContent,
            disabledContainerColor = colors.border.copy(alpha = 0.7f),
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = buttonPaddingFor(size),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = colors.primaryButtonContent,
            )
            Spacer(modifier = Modifier.width(PersonalOSTheme.spacing.space8))
        }
        Text(
            text = text,
            style = buttonTextStyleFor(size, FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SoftAccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: SoftButtonSize = SoftButtonSize.STANDARD,
) {
    val colors = PersonalOSTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = buttonHeightFor(size)),
        shape = buttonShapeFor(size),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accentButtonContainer,
            contentColor = colors.accentButtonContent,
            disabledContainerColor = colors.border.copy(alpha = 0.7f),
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = buttonPaddingFor(size),
    ) {
        Text(
            text = text,
            style = buttonTextStyleFor(size, FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SoftSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: SoftButtonSize = SoftButtonSize.STANDARD,
) {
    val colors = PersonalOSTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = buttonHeightFor(size)),
        shape = buttonShapeFor(size),
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = buttonPaddingFor(size),
    ) {
        Text(
            text = text,
            style = buttonTextStyleFor(size, FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SoftToneButton(
    text: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: SoftButtonSize = SoftButtonSize.STANDARD,
) {
    val colors = PersonalOSTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = buttonHeightFor(size)),
        shape = buttonShapeFor(size),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = colors.onCategoryChip,
            disabledContainerColor = colors.border.copy(alpha = 0.6f),
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = buttonPaddingFor(size),
    ) {
        Text(
            text = text,
            style = buttonTextStyleFor(size, FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SoftOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    errorText: String? = null,
    minLines: Int = 1,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = singleLine,
            minLines = minLines,
            enabled = enabled,
            isError = !errorText.isNullOrBlank(),
            shape = PersonalOSTheme.shapes.input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.error,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.textSecondary,
                errorLabelColor = colors.error,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                disabledTextColor = colors.textSecondary,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                disabledContainerColor = colors.elevatedSurface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = typography.caption,
                color = colors.error,
            )
        }
    }
}

@Composable
fun SkeletonLoadingCard(modifier: Modifier = Modifier) {
    val colors = PersonalOSTheme.colors
    val barColor = if (colors.isNight) colors.elevatedSurface else colors.elevatedSurface
    SoftMinimalCard(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.42f)
                .height(14.dp)
                .clip(CircleShape)
                .background(colors.secondaryAccent.copy(alpha = 0.55f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(14.dp)
                .clip(CircleShape)
                .background(barColor),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(14.dp)
                .clip(CircleShape)
                .background(barColor),
        )
    }
}

@Composable
fun FeedbackBanner(
    message: String,
    tone: FeedbackTone,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    val (bg, border, textColor) = when (tone) {
        FeedbackTone.SUCCESS -> Triple(colors.categoryWellbeing, colors.success, colors.onCategoryChip)
        FeedbackTone.WARNING -> Triple(colors.categoryPersonal, colors.warning, colors.onCategoryChip)
        FeedbackTone.ERROR -> Triple(colors.categoryNotes, colors.error, colors.onCategoryChip)
        FeedbackTone.INFO -> Triple(colors.elevatedSurface, colors.primary, colors.textPrimary)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PersonalOSTheme.shapes.standardCard,
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Column(
            modifier = Modifier.padding(spacing.cardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val prefix = when (tone) {
                    FeedbackTone.SUCCESS -> "✓ "
                    FeedbackTone.WARNING, FeedbackTone.ERROR -> "! "
                    FeedbackTone.INFO -> ""
                }
                Text(
                    text = "$prefix$message",
                    style = typography.label.copy(fontWeight = FontWeight.Medium),
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = if (tone == FeedbackTone.SUCCESS) "OK" else "Dismiss",
                        style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor,
                    )
                }
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                SoftPrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                )
            }
        }
    }
}

@Composable
fun EmptySectionCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    isSearchEmpty: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    SoftMinimalCard(
        modifier = modifier,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.space8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.space12),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSearchEmpty) colors.categoryPersonal else colors.elevatedSurface)
                    .border(
                        width = 1.dp,
                        color = if (isSearchEmpty) colors.warning else colors.accent,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isSearchEmpty) "?" else "○",
                    style = typography.h4,
                    color = if (isSearchEmpty) colors.onCategoryChip else colors.primary,
                )
            }
            Text(
                text = title,
                style = typography.h4,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                SoftAccentButton(
                    text = actionLabel,
                    onClick = onAction,
                )
            }
        }
    }
}

@Composable
fun SoftConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    confirmContainerColor: Color = PersonalOSTheme.colors.categoryNotes,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(text = title, style = typography.h4, color = colors.textPrimary) },
        text = { Text(text = message, style = typography.body, color = colors.textSecondary) },
        confirmButton = {
            SoftToneButton(
                text = confirmLabel,
                containerColor = confirmContainerColor,
                onClick = onConfirm,
                size = SoftButtonSize.COMPACT,
            )
        },
        dismissButton = {
            SoftSecondaryButton(
                text = dismissLabel,
                onClick = onDismiss,
                size = SoftButtonSize.COMPACT,
            )
        },
    )
}

object UiDateTimeFormatter {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val headerDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val sameYearDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val shortMonthDayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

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

    fun formatEpochToHourMinute(
        epochMillis: Long,
        zoneId: String,
    ): String {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(zoneId)).toLocalTime().format(timeFormatter)
    }

    fun formatReadableDate(isoDate: String): String {
        return LocalDate.parse(isoDate).format(headerDateFormatter)
    }

    fun formatFriendlyDate(
        isoDate: String,
        referenceIsoDate: String? = null,
    ): String {
        return runCatching {
            val date = LocalDate.parse(isoDate.trim())
            val refDate = referenceIsoDate
                ?.let { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
                ?: LocalDate.now()
            when (date) {
                refDate -> "Today"
                refDate.plusDays(1) -> "Tomorrow"
                refDate.minusDays(1) -> "Yesterday"
                else -> if (date.year == refDate.year) {
                    date.format(sameYearDateFormatter)
                } else {
                    date.format(headerDateFormatter)
                }
            }
        }.getOrDefault(isoDate)
    }

    fun shortMonthDay(isoDate: String): String {
        return LocalDate.parse(isoDate).format(shortMonthDayFormatter)
    }

    fun shortDayLabel(isoDate: String): String {
        val date = LocalDate.parse(isoDate)
        return date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }

    fun dayOfWeekInitial(isoDate: String): String {
        return shortDayLabel(isoDate).take(1).uppercase(Locale.getDefault())
    }

    fun dayOfMonth(isoDate: String): String = LocalDate.parse(isoDate).dayOfMonth.toString()

    fun formatMinutesAsHoursMinutes(minutes: Long): String {
        if (minutes <= 0L) return "0m"
        val hrs = minutes / 60L
        val mins = minutes % 60L
        return when {
            hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
            hrs > 0L -> "${hrs}h 0m"
            else -> "${mins}m"
        }
    }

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
