package com.personalos.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.ui.components.PlaceholderSectionScreen

@Composable
fun CalendarPlaceholderScreen(modifier: Modifier = Modifier) {
    PlaceholderSectionScreen(
        title = stringResource(R.string.nav_calendar),
        subtitle = stringResource(R.string.calendar_placeholder_subtitle),
        description = stringResource(R.string.calendar_placeholder_description),
        accentSurfaceColor = PersonalOSTheme.colors.categoryPersonal,
        modifier = modifier,
    )
}
