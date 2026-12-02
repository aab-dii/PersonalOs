package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.growth.LifeDomain
import java.time.DayOfWeek
import com.personalos.R
import com.personalos.core.design.theme.DeepNavyBackgroundNight
import com.personalos.core.design.theme.OceanBlueGradientEndLight
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.SkyBluePrimaryNight

enum class ActivityCardTone {
    BLUE,
    PURPLE,
    MINT,
    AMBER,
}

sealed interface TimeTileContent {
    data class TimeRange(
        val startTime: String,
        val endTime: String,
        val durationLabel: String,
    ) : TimeTileContent

    data class DueDate(
        val primaryLine: String,
        val secondaryLine: String,
    ) : TimeTileContent
}

internal data class ActivityToneColors(
    val tileBackground: Color,
    val primaryText: Color,
    val mutedText: Color,
)

@Composable
internal fun activityToneColorsFor(tone: ActivityCardTone): ActivityToneColors {
    val isNight = PersonalOSTheme.colors.isNight
    return if (!isNight) {
        when (tone) {
            ActivityCardTone.BLUE -> ActivityToneColors(
                tileBackground = Color(0xFFE6F2FA),
                primaryText = Color(0xFF2B6AA0),
                mutedText = Color(0xFF2B6AA0),
            )
            ActivityCardTone.PURPLE -> ActivityToneColors(
                tileBackground = Color(0xFFEFEAF9),
                primaryText = Color(0xFF5E43A6),
                mutedText = Color(0xFF7B61C8),
            )
            ActivityCardTone.MINT -> ActivityToneColors(
                tileBackground = Color(0xFFE6F5EE),
                primaryText = Color(0xFF1F5E43),
                mutedText = Color(0xFF2E7D5B),
            )
            ActivityCardTone.AMBER -> ActivityToneColors(
                tileBackground = Color(0xFFFDF0D5),
                primaryText = Color(0xFF7A4F0D),
                mutedText = Color(0xFFA66E18),
            )
        }
    } else {
        when (tone) {
            ActivityCardTone.BLUE -> ActivityToneColors(
                tileBackground = Color(0xFF182D40),
                primaryText = Color(0xFF75B9E7),
                mutedText = Color(0xFF90C8F0),
            )
            ActivityCardTone.PURPLE -> ActivityToneColors(
                tileBackground = Color(0xFF2B2442),
                primaryText = Color(0xFFD6C9F2),
                mutedText = Color(0xFFB5A3E0),
            )
            ActivityCardTone.MINT -> ActivityToneColors(
                tileBackground = Color(0xFF152E28),
                primaryText = Color(0xFFA9DCC8),
                mutedText = Color(0xFF82C7AC),
            )
            ActivityCardTone.AMBER -> ActivityToneColors(
                tileBackground = Color(0xFF332616),
                primaryText = Color(0xFFF5C9A9),
                mutedText = Color(0xFFE0B27B),
            )
        }
    }
}

@Composable
fun v2PrimaryAccentColor(): Color =
    if (PersonalOSTheme.colors.isNight) SkyBluePrimaryNight else OceanBlueGradientEndLight

@Composable
fun v2OnPrimaryAccentColor(): Color =
    if (PersonalOSTheme.colors.isNight) DeepNavyBackgroundNight else Color.White

@Composable
fun EnrichedActivityCard(
    timeTile: TimeTileContent,
    tone: ActivityCardTone,
    title: String,
    subtitle: String,
    categoryLabel: String,
    contextDetail: String? = null,
    modifier: Modifier = Modifier,
    isActiveHighlighted: Boolean = false,
    statusBadge: String? = null,
    statusBadgeTone: ActivityCardTone = tone,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onCardClick: () -> Unit = {},
) {
    val colors = PersonalOSTheme.colors
    val tileColors = activityToneColorsFor(tone)
    val badgeColors = activityToneColorsFor(statusBadgeTone)
    val primaryAccent = v2PrimaryAccentColor()
    val borderColor = if (isActiveHighlighted) primaryAccent else colors.border
    val borderWidth = if (isActiveHighlighted) 1.5.dp else 1.dp
    val cardShape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onCardClick),
        shape = cardShape,
        color = colors.surface,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tileColors.tileBackground),
                contentAlignment = Alignment.Center,
            ) {
                when (timeTile) {
                    is TimeTileContent.TimeRange -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = timeTile.startTime,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tileColors.primaryText,
                                maxLines = 1,
                            )
                            Text(
                                text = timeTile.endTime,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tileColors.primaryText,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(1.dp)
                                    .background(tileColors.primaryText.copy(alpha = 0.22f)),
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = timeTile.durationLabel,
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = tileColors.mutedText,
                                maxLines = 1,
                            )
                        }
                    }
                    is TimeTileContent.DueDate -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = timeTile.primaryLine,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tileColors.primaryText,
                                maxLines = 1,
                            )
                            Text(
                                text = timeTile.secondaryLine,
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tileColors.mutedText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tileColors.tileBackground)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = categoryLabel,
                            fontSize = 9.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tileColors.primaryText,
                            maxLines = 1,
                        )
                    }
                    if (!contextDetail.isNullOrBlank()) {
                        Text(
                            text = "· $contextDetail",
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(primaryAccent)
                        .clickable(role = Role.Button, onClick = onActionClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = v2OnPrimaryAccentColor(),
                        maxLines = 1,
                    )
                }
            } else if (!statusBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeColors.tileBackground)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = statusBadge,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColors.primaryText,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun SubpageTopHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    applyStatusBarPadding: Boolean = true,
) {
    val colors = PersonalOSTheme.colors
    val backShape = RoundedCornerShape(14.dp)
    val rowModifier = modifier
        .fillMaxWidth()
        .let { if (applyStatusBarPadding) it.statusBarsPadding() else it }
        .padding(top = 8.dp, bottom = 2.dp)
        .defaultMinSize(minHeight = 40.dp)

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(backShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Navigate back",
                    onClick = onBack,
                ),
            shape = backShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_profile_arrow_back),
                    contentDescription = "Navigate back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Text(
            text = title,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(v2PrimaryAccentColor())
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = v2OnPrimaryAccentColor(),
                    maxLines = 1,
                )
            }
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
fun BottomHintBar(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.elevatedSurface.copy(alpha = 0.75f),
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
fun <T> EqualTabFilterBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) primaryAccent else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(value) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) onPrimaryAccent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun MissionDomainChipSelector(
    domains: List<LifeDomain>,
    selectedDomainId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "MISSION / LIFE DOMAIN (OPTIONAL)",
) {
    if (domains.isEmpty()) return
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val noneSelected = selectedDomainId == null
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (noneSelected) primaryAccent else colors.elevatedSurface.copy(alpha = 0.7f),
                    )
                    .clickable(role = Role.RadioButton) { onSelect(null) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "None",
                    fontSize = 10.5.sp,
                    fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (noneSelected) onPrimaryAccent else colors.textSecondary,
                    maxLines = 1,
                )
            }
            domains.forEach { domain ->
                val isSelected = selectedDomainId == domain.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) primaryAccent else colors.elevatedSurface.copy(alpha = 0.7f),
                        )
                        .clickable(role = Role.RadioButton) { onSelect(domain.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = domain.name,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) onPrimaryAccent else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurrenceSelectorSection(
    selectedPattern: RecurrencePattern,
    selectedDays: Set<DayOfWeek>,
    onSelectPattern: (RecurrencePattern) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "REPEAT CADENCE",
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RecurrencePattern.entries.forEach { pattern ->
                val active = selectedPattern == pattern
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) primaryAccent else colors.elevatedSurface.copy(alpha = 0.7f),
                        )
                        .clickable(role = Role.RadioButton) { onSelectPattern(pattern) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pattern.displayLabel,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) onPrimaryAccent else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        if (selectedPattern == RecurrencePattern.CUSTOM_DAYS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RecurrencePattern.CANONICAL_WEEK_ORDER.forEach { day ->
                    val token = RecurrencePattern.toCanonicalToken(day)
                    val active = day in selectedDays
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (active) primaryAccent else colors.elevatedSurface.copy(alpha = 0.7f),
                            )
                            .clickable(role = Role.Checkbox) { onToggleDay(day) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = token,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) onPrimaryAccent else colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (selectedDays.isEmpty()) {
                Text(
                    text = "Select at least 1 weekday for custom recurrence.",
                    fontSize = 10.sp,
                    color = colors.error,
                )
            }
        }
    }
}
