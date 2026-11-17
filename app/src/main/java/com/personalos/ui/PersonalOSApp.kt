package com.personalos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ThemeMode
import com.personalos.core.navigation.PersonalOSNavHost
import com.personalos.core.navigation.TopLevelDestination
import com.personalos.ui.calendar.CalendarRoute
import com.personalos.ui.growth.GrowthRoute
import com.personalos.ui.home.HomeRoute
import com.personalos.ui.profile.ProfileRoute

@Composable
fun PersonalOSApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    homeContent: @Composable () -> Unit = { HomeRoute() },
    calendarContent: @Composable () -> Unit = { CalendarRoute() },
    growthContent: @Composable () -> Unit = { GrowthRoute() },
    profileContent: @Composable () -> Unit = {
        ProfileRoute(
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
        )
    },
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PersonalOSTheme.colors.background,
        bottomBar = {
            PersonalOSBottomBar(
                destinations = TopLevelDestination.entries,
                isSelected = { destination ->
                    currentDestination?.hierarchy?.any { it.route == destination.route } == true
                },
                onNavigate = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { innerPadding ->
        PersonalOSNavHost(
            navController = navController,
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            modifier = Modifier.padding(innerPadding),
            homeContent = homeContent,
            calendarContent = calendarContent,
            growthContent = growthContent,
            profileContent = profileContent,
        )
    }
}

@Composable
private fun PersonalOSBottomBar(
    destinations: List<TopLevelDestination>,
    isSelected: (TopLevelDestination) -> Boolean,
    onNavigate: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val shapes = PersonalOSTheme.shapes
    val typography = PersonalOSTheme.typography

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                horizontal = spacing.pageHorizontalPadding,
                vertical = spacing.space12,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shapes.largeCard,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .padding(horizontal = spacing.space8, vertical = spacing.space8),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = isSelected(destination)
                    val label = stringResource(destination.labelRes)
                    val itemColor = if (selected) colors.primary else colors.textSecondary
                    val pillColor = if (selected) colors.elevatedSurface else Color.Transparent

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = PersonalOSTheme.dimensions.iconTouchTarget)
                            .clip(shapes.smallCard)
                            .background(pillColor)
                            .selectable(
                                selected = selected,
                                onClick = { onNavigate(destination) },
                                role = Role.Tab,
                            )
                            .padding(vertical = spacing.space8, horizontal = spacing.space4),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.space4),
                    ) {
                        Icon(
                            painter = painterResource(destination.iconRes),
                            contentDescription = null,
                            tint = itemColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = label,
                            style = typography.caption,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
