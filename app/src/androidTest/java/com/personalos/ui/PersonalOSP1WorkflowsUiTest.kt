package com.personalos.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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

        // 1. Wait until initial loading resolves and quick-create TimeBlock on Home
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Block").fetchSemanticsNodes().isNotEmpty()
        }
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

    @Test
    fun endToEndP3Workflow_domainsGoalsJournalReflectionLearningAndSkills() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Block").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Seed starter Life Domains on Profile
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Seed 8 Domains"))
        activityRule.onNodeWithText("Seed 8 Domains").performClick()
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Career & Professional"))
        activityRule.onNodeWithText("Career & Professional").assertIsDisplayed()

        // 2. Navigate through P3 sections inside Growth and create a Goal
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.onNode(tabMatcher("Goals")).performClick()
        val goalTitle = "Goal ${System.currentTimeMillis() % 100000}"
        activityRule.onNodeWithText("+ New Goal").performClick()
        activityRule.onNodeWithText("Goal Title").performTextInput(goalTitle)
        activityRule.onNodeWithText("Save").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(goalTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(goalTitle))
        activityRule.onNodeWithText(goalTitle).assertIsDisplayed()

        // 3. Verify Journal, Reflection, Learning, and Skills tabs are interactive
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(tabMatcher("Journal"))
        activityRule.onNode(tabMatcher("Journal")).performClick()
        activityRule.onNodeWithText("+ New Entry").assertIsDisplayed()

        activityRule.onNode(tabMatcher("Reflection")).performClick()
        activityRule.onNodeWithText("+ New Reflection").assertIsDisplayed()

        activityRule.onNode(tabMatcher("Learning")).performClick()
        activityRule.onNodeWithText("+ New Learning").assertIsDisplayed()

        activityRule.onNode(tabMatcher("Skills")).performClick()
        activityRule.onNodeWithText("+ New Skill").assertIsDisplayed()
    }

    private fun tabMatcher(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label)
}
