package com.personalos.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.personalos.MainActivity
import org.junit.Rule
import org.junit.Test

class PersonalOSP1WorkflowsUiTest {
    @get:Rule
    val activityRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun endToEndP1Workflow_createCompleteTimeBlockAndNavigateScreens() {
        val uniqueTitle = "Focus ${System.currentTimeMillis() % 100000}"

        // 1. Quick-create TimeBlock on Home
        activityRule.onNodeWithText("+ Block").performClick()
        activityRule.onNodeWithText("Title").performTextInput(uniqueTitle)
        activityRule.onNodeWithText("Save").performClick()

        activityRule.onNodeWithText(uniqueTitle).assertIsDisplayed()

        // 2. Complete the TimeBlock on Home and inspect Daily Recap
        activityRule.onAllNodesWithText("Complete").onFirst().performClick()
        activityRule.onNodeWithText("Daily Recap").performClick()
        activityRule.onNodeWithText("$uniqueTitle (60m)", substring = true).assertIsDisplayed()
        activityRule.onNodeWithText("Close").performClick()

        // 3. Navigate to Calendar and switch Daily <-> Weekly
        activityRule.onNode(tabMatcher("Calendar")).performClick()
        activityRule.onNode(tabMatcher("Weekly")).performClick()
        activityRule.onNodeWithText("Weekly Overview").assertIsDisplayed()
        activityRule.onNode(tabMatcher("Daily")).performClick()

        // 4. Navigate to Growth and switch Habits <-> Tasks
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.onNodeWithText("+ New Habit").assertIsDisplayed()
        activityRule.onNode(tabMatcher("Tasks")).performClick()
        activityRule.onNodeWithText("+ New Task").assertIsDisplayed()

        // 5. Navigate to Profile and switch ThemeMode
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNode(tabMatcher("Night")).performClick()
        activityRule.onNode(tabMatcher("Light")).performClick()
        activityRule.onNode(tabMatcher("System")).performClick()
    }

    private fun tabMatcher(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label)
}
