package com.personalos.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ThemeMode
import com.personalos.ui.calendar.CalendarPlaceholderScreen
import com.personalos.ui.growth.GrowthPlaceholderScreen
import com.personalos.ui.home.HomePlaceholderScreen
import com.personalos.ui.profile.ProfilePlaceholderScreen
import org.junit.Rule
import org.junit.Test

class PersonalOSNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun navigationShell_switchesAcrossAllFourDestinationsInLightTheme() {
        composeRule.setContent {
            PersonalOSTheme(themeMode = ThemeMode.LIGHT) {
                PersonalOSApp(
                    homeContent = { HomePlaceholderScreen() },
                    calendarContent = { CalendarPlaceholderScreen() },
                    growthContent = { GrowthPlaceholderScreen() },
                    profileContent = { ProfilePlaceholderScreen() },
                )
            }
        }

        // Default destination is Home
        composeRule.onNode(tabMatcher("Home")).assertIsSelected()
        composeRule.onNodeWithText("DAILY OVERVIEW").assertIsDisplayed()

        // Navigate to Calendar
        composeRule.onNode(tabMatcher("Calendar")).performClick()
        composeRule.onNode(tabMatcher("Calendar")).assertIsSelected()
        composeRule.onNodeWithText("TIME & SCHEDULE").assertIsDisplayed()

        // Navigate to Growth
        composeRule.onNode(tabMatcher("Growth")).performClick()
        composeRule.onNode(tabMatcher("Growth")).assertIsSelected()
        composeRule.onNodeWithText("PERSONAL GROWTH").assertIsDisplayed()

        // Navigate to Profile
        composeRule.onNode(tabMatcher("Profile")).performClick()
        composeRule.onNode(tabMatcher("Profile")).assertIsSelected()
        composeRule.onNodeWithText("LIFE DIRECTION & SETTINGS").assertIsDisplayed()

        // Return to Home
        composeRule.onNode(tabMatcher("Home")).performClick()
        composeRule.onNode(tabMatcher("Home")).assertIsSelected()
        composeRule.onNodeWithText("DAILY OVERVIEW").assertIsDisplayed()
    }

    @Test
    fun navigationShell_rendersCleanlyInNightTheme() {
        composeRule.setContent {
            PersonalOSTheme(themeMode = ThemeMode.NIGHT) {
                PersonalOSApp(
                    homeContent = { HomePlaceholderScreen() },
                    calendarContent = { CalendarPlaceholderScreen() },
                    growthContent = { GrowthPlaceholderScreen() },
                    profileContent = { ProfilePlaceholderScreen() },
                )
            }
        }

        composeRule.onNode(tabMatcher("Home")).assertIsDisplayed()
        composeRule.onNode(tabMatcher("Calendar")).assertIsDisplayed()
        composeRule.onNode(tabMatcher("Growth")).assertIsDisplayed()
        composeRule.onNode(tabMatcher("Profile")).assertIsDisplayed()
        composeRule.onNodeWithText("DAILY OVERVIEW").assertIsDisplayed()
    }

    private fun tabMatcher(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label)
}
