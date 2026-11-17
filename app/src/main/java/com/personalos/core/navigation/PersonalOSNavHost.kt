package com.personalos.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.personalos.core.design.theme.ThemeMode
import com.personalos.ui.calendar.CalendarRoute
import com.personalos.ui.growth.GrowthRoute
import com.personalos.ui.home.HomeRoute
import com.personalos.ui.profile.ProfileRoute

@Composable
fun PersonalOSNavHost(
    navController: NavHostController,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    modifier: Modifier = Modifier,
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
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.HOME.route,
        modifier = modifier,
    ) {
        composable(route = TopLevelDestination.HOME.route) {
            homeContent()
        }
        composable(route = TopLevelDestination.CALENDAR.route) {
            calendarContent()
        }
        composable(route = TopLevelDestination.GROWTH.route) {
            growthContent()
        }
        composable(route = TopLevelDestination.PROFILE.route) {
            profileContent()
        }
    }
}
