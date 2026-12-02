package com.personalos.ui.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.personalos.R
import com.personalos.core.design.theme.DeepNavyBackgroundNight
import com.personalos.core.design.theme.OceanBlueGradientEndLight
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ProfileSubtleDividerLight
import com.personalos.core.design.theme.ProfileSubtleDividerNight
import com.personalos.core.design.theme.SkyBorderLight
import com.personalos.core.design.theme.SkyBluePrimaryNight
import com.personalos.core.design.theme.SurfaceWhite
import com.personalos.ui.components.FeedbackBanner
import com.personalos.ui.components.FeedbackTone

sealed interface ProfileDestination {
    data object Hub : ProfileDestination
    data object AccountDetail : ProfileDestination
    data object LifeVisionValues : ProfileDestination
    data object LifeDomains : ProfileDestination
    data class DomainDetail(val domainId: String?) : ProfileDestination
    data object BackupRestore : ProfileDestination
    data object TemplateImport : ProfileDestination
    data object SampleData : ProfileDestination
    data object About : ProfileDestination
}

@Composable
internal fun profileAccentTextColor(): Color =
    if (PersonalOSTheme.colors.isNight) SkyBluePrimaryNight else OceanBlueGradientEndLight

@Composable
internal fun profileAccentFillColor(): Color =
    if (PersonalOSTheme.colors.isNight) SkyBluePrimaryNight else OceanBlueGradientEndLight

@Composable
internal fun profileOnAccentColor(): Color =
    if (PersonalOSTheme.colors.isNight) DeepNavyBackgroundNight else SurfaceWhite

@Composable
internal fun profileHighlightedBorderColor(): Color =
    if (PersonalOSTheme.colors.isNight) PersonalOSTheme.colors.heroCardBorder else PersonalOSTheme.colors.border

@Composable
internal fun profileDividerColor(): Color =
    if (PersonalOSTheme.colors.isNight) ProfileSubtleDividerNight else ProfileSubtleDividerLight

@Composable
internal fun ProfileSubtleDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = profileDividerColor(),
    )
}

@Composable
internal fun ProfileSectionOverline(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = PersonalOSTheme.typography.overline,
        color = profileAccentTextColor(),
        modifier = modifier,
    )
}

@Composable
internal fun ProfileDetailTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val backShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp),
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
            style = typography.h4,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )

        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
internal fun ProfileStatusBanners(
    state: ProfileUiState,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAny = state.errorMessage != null || state.statusMessage != null || state.infoMessage != null
    if (!hasAny) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.errorMessage?.let { error ->
            FeedbackBanner(
                message = error,
                tone = FeedbackTone.ERROR,
                onDismiss = onClearMessages,
            )
        }
        state.statusMessage?.let { status ->
            FeedbackBanner(
                message = status,
                tone = FeedbackTone.SUCCESS,
                onDismiss = onClearMessages,
            )
        }
        state.infoMessage?.let { info ->
            FeedbackBanner(
                message = info,
                tone = FeedbackTone.INFO,
                onDismiss = onClearMessages,
            )
        }
    }
}

@Composable
internal fun ProfileLabeledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    isValueMediumWeight: Boolean = false,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val textStyle = if (isValueMediumWeight) {
        typography.body.copy(fontWeight = FontWeight.Medium)
    } else {
        typography.body
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = typography.overline,
            color = colors.textSecondary,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            enabled = enabled,
            textStyle = textStyle,
            placeholder = {
                Text(
                    text = placeholder,
                    style = typography.body,
                    color = colors.textSecondary,
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = profileAccentTextColor(),
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                disabledTextColor = colors.textSecondary,
                focusedContainerColor = colors.background,
                unfocusedContainerColor = colors.background,
                disabledContainerColor = colors.elevatedSurface,
                cursorColor = profileAccentTextColor(),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun NightModeTogglePill(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) SkyBluePrimaryNight else SkyBorderLight,
        animationSpec = tween(durationMillis = 160),
        label = "night_toggle_track",
    )
    val knobColor by animateColorAsState(
        targetValue = if (checked) DeepNavyBackgroundNight else SurfaceWhite,
        animationSpec = tween(durationMillis = 160),
        label = "night_toggle_knob",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 160),
        label = "night_toggle_offset",
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (colors.isNight && !checked) colors.border else trackColor)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(knobColor),
        )
    }
}

@Composable
internal fun ProfileRoundedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PersonalOSTheme.colors.surface,
    borderColor: Color = PersonalOSTheme.colors.border,
    cornerRadiusDp: Int = 20,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val baseModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = baseModifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

@Composable
internal fun ProfileAccentFilledButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 48,
    cornerRadiusDp: Int = 16,
    fontSizeSp: Int = 14,
) {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = heightDp.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = profileAccentFillColor(),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = PersonalOSTheme.typography.label.copy(
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = profileOnAccentColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ProfileDetailScaffold(
    title: String,
    state: ProfileUiState,
    onBack: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    imeAware: Boolean = false,
    contentSpacingDp: Int = 14,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val baseModifier = modifier
        .fillMaxSize()
        .background(colors.pageBackgroundBrush)
        .statusBarsPadding()
        .navigationBarsPadding()
        .let { if (imeAware) it.imePadding() else it }

    Column(modifier = baseModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.pageHorizontalPadding,
                    end = spacing.pageHorizontalPadding,
                    top = 12.dp,
                    bottom = 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProfileDetailTopBar(
                title = title,
                onBack = onBack,
                trailing = trailing,
            )
            ProfileStatusBanners(
                state = state,
                onClearMessages = onClearMessages,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = spacing.pageHorizontalPadding,
                    end = spacing.pageHorizontalPadding,
                    top = 4.dp,
                    bottom = if (bottomBar == null) 24.dp else 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(contentSpacingDp.dp),
            content = content,
        )

        if (bottomBar != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.pageHorizontalPadding, vertical = 16.dp),
            ) {
                bottomBar()
            }
        }
    }
}
