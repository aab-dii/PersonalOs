package com.personalos.ui.growth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.ui.components.PlaceholderSectionScreen

@Composable
fun GrowthPlaceholderScreen(modifier: Modifier = Modifier) {
    PlaceholderSectionScreen(
        title = stringResource(R.string.nav_growth),
        subtitle = stringResource(R.string.growth_placeholder_subtitle),
        description = stringResource(R.string.growth_placeholder_description),
        accentSurfaceColor = PersonalOSTheme.colors.categoryWellbeing,
        modifier = modifier,
    )
}
