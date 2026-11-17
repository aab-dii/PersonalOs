package com.personalos.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ThemeMode
import com.personalos.ui.components.SectionHeader
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftMinimalCard

@Composable
fun ProfileRoute(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    ProfileScreen(
        themeMode = themeMode,
        onSelectThemeMode = onSelectThemeMode,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = spacing.pageHorizontalPadding,
            end = spacing.pageHorizontalPadding,
            top = spacing.space24,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        item {
            SectionHeader(
                overline = stringResource(R.string.profile_placeholder_subtitle),
                title = stringResource(R.string.nav_profile),
            )
        }

        item {
            SoftMinimalCard {
                Text(
                    text = "Appearance",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Powder Blue Light and Midnight Blue Night themes. Defaults to System Default.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
                SegmentedPillRow(
                    options = listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.NIGHT to "Night",
                    ),
                    selected = themeMode,
                    onSelect = onSelectThemeMode,
                )
            }
        }

        item {
            SoftMinimalCard(containerColor = colors.elevatedSurface) {
                Text(
                    text = "Personal-first & Offline-first",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "All schedules, habits, tasks, and activity logs stay locally on this device. " +
                        "Backup/restore (P2) and Life Domains/Goals/Reflection (P3) arrive in upcoming milestones.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
