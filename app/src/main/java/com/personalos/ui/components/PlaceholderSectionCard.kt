package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme

/**
 * Shared Soft Minimal placeholder layout for the four top-level destinations in P0.
 */
@Composable
fun PlaceholderSectionScreen(
    title: String,
    subtitle: String,
    description: String,
    accentSurfaceColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography
    val shapes = PersonalOSTheme.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = spacing.pageHorizontalPadding, vertical = spacing.space24),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
            Text(
                text = subtitle.uppercase(),
                style = typography.overline,
                color = colors.textSecondary,
            )
            Text(
                text = title,
                style = typography.h1,
                color = colors.textPrimary,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shapes.standardCard,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(spacing.cardInternalPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Box(
                    modifier = Modifier
                        .background(color = accentSurfaceColor, shape = shapes.pill)
                        .padding(horizontal = spacing.space12, vertical = spacing.space4),
                ) {
                    Text(
                        text = stringResource(R.string.p0_foundation_badge),
                        style = typography.caption,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = description,
                    style = typography.body,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
