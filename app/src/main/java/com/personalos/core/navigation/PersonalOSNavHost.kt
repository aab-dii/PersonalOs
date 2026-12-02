package com.personalos.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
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
    onShowBottomBar: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    homeContent: @Composable () -> Unit = {
        HomeRoute(
            onNavigateToCalendar = { navigateTopLevelDestination(navController, TopLevelDestination.CALENDAR) },
            onNavigateToGrowth = { navigateTopLevelDestination(navController, TopLevelDestination.GROWTH) },
        )
    },
    calendarContent: @Composable () -> Unit = {
        CalendarRoute(onShowBottomBar = onShowBottomBar)
    },
    growthContent: @Composable () -> Unit = {
        GrowthRoute(onShowBottomBar = onShowBottomBar)
    },
    profileContent: @Composable () -> Unit = {
        ProfileRoute(
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            onShowBottomBar = onShowBottomBar,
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

private fun navigateTopLevelDestination(
    navController: NavHostController,
    destination: TopLevelDestination,
) {
    navController.navigate(destination.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
