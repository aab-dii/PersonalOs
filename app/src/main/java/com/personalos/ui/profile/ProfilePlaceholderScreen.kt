package com.personalos.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.ui.components.PlaceholderSectionScreen

@Composable
fun ProfilePlaceholderScreen(modifier: Modifier = Modifier) {
    PlaceholderSectionScreen(
        title = stringResource(R.string.nav_profile),
        subtitle = stringResource(R.string.profile_placeholder_subtitle),
        description = stringResource(R.string.profile_placeholder_description),
        accentSurfaceColor = PersonalOSTheme.colors.categoryLearning,
        modifier = modifier,
    )
}
