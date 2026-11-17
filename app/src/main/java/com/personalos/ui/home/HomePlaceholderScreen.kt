package com.personalos.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.ui.components.PlaceholderSectionScreen

@Composable
fun HomePlaceholderScreen(modifier: Modifier = Modifier) {
    PlaceholderSectionScreen(
        title = stringResource(R.string.nav_home),
        subtitle = stringResource(R.string.home_placeholder_subtitle),
        description = stringResource(R.string.home_placeholder_description),
        accentSurfaceColor = PersonalOSTheme.colors.elevatedSurface,
        modifier = modifier,
    )
}
