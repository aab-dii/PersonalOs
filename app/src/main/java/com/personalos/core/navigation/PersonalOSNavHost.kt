package com.personalos.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.personalos.ui.calendar.CalendarPlaceholderScreen
import com.personalos.ui.growth.GrowthPlaceholderScreen
import com.personalos.ui.home.HomePlaceholderScreen
import com.personalos.ui.profile.ProfilePlaceholderScreen

@Composable
fun PersonalOSNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.HOME.route,
        modifier = modifier,
    ) {
        composable(route = TopLevelDestination.HOME.route) {
            HomePlaceholderScreen()
        }
        composable(route = TopLevelDestination.CALENDAR.route) {
            CalendarPlaceholderScreen()
        }
        composable(route = TopLevelDestination.GROWTH.route) {
            GrowthPlaceholderScreen()
        }
        composable(route = TopLevelDestination.PROFILE.route) {
            ProfilePlaceholderScreen()
        }
    }
}
