package com.personalos.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.personalos.R

/**
 * Four canonical top-level destinations of Personal OS (PD-006 / DD-009).
 */
enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    HOME(
        route = "home",
        labelRes = R.string.nav_home,
        iconRes = R.drawable.ic_nav_home,
    ),
    CALENDAR(
        route = "calendar",
        labelRes = R.string.nav_calendar,
        iconRes = R.drawable.ic_nav_calendar,
    ),
    GROWTH(
        route = "growth",
        labelRes = R.string.nav_growth,
        iconRes = R.drawable.ic_nav_growth,
    ),
    PROFILE(
        route = "profile",
        labelRes = R.string.nav_profile,
        iconRes = R.drawable.ic_nav_profile,
    ),
}
