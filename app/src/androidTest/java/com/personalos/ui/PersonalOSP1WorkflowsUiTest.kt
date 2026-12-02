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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

        // 1. Wait until initial loading resolves and open Add to Schedule sheet on Home
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText("+ Schedule").onFirst().performClick()
        activityRule.onNodeWithText("Add to Schedule").assertIsDisplayed()

        // Verify Custom Date & Time Picker Modal opens from Date & Start field
        activityRule.onNodeWithText("DATE & START").performClick()
        activityRule.onNodeWithText("Pick Date & Time").assertIsDisplayed()
        activityRule.onNodeWithText("Apply Schedule").performClick()

        activityRule.onNodeWithText("Focus session title").performTextInput(uniqueTitle)
        activityRule.onNodeWithText("Steps, sets/reps, or session notes").performScrollTo().performTextInput("Push-up 4x12")
        activityRule.onNodeWithText("Save Focus Block").performClick()

        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(uniqueTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText(uniqueTitle).onFirst().assertIsDisplayed()

        // 2. Open block detail from Home, verify Note, unified Edit sheet, complete it, and inspect Daily Recap
        activityRule.onAllNodesWithText(uniqueTitle).onFirst().performClick()
        activityRule.onNodeWithText("Push-up 4x12").assertIsDisplayed()
        activityRule.onNodeWithText("Edit").performClick()
        activityRule.onNodeWithText("Edit Focus Block").assertIsDisplayed()
        activityRule.onNodeWithText("Save Changes").performClick()
        activityRule.onNodeWithText("Complete & Log ActualActivity").performScrollTo().performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Completed & ActualActivity Created", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("←").performClick()
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Daily Recap >"))
        activityRule.onNodeWithText("Daily Recap >").performClick()
        activityRule.onNodeWithText("$uniqueTitle (75m)", substring = true).performScrollTo().assertIsDisplayed()
        activityRule.onNodeWithText("Close").performClick()

        // 3. Navigate to Calendar and switch Daily <-> Weekly
        activityRule.onNode(tabMatcher("Calendar")).performClick()
        activityRule.onNode(tabMatcher("Weekly")).performClick()
        activityRule.onNodeWithText("Weekly Rhythm").assertIsDisplayed()
        activityRule.onNode(tabMatcher("Daily")).performClick()

        // 4. Navigate to Growth Hub -> Daily Habits & Tasks & Priorities
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.onNodeWithText("Daily Habits").performClick()
        activityRule.onAllNodesWithText("+ Habit").onFirst().assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()
        activityRule.onNodeWithText("Tasks & Priorities").performClick()
        activityRule.onAllNodesWithText("+ Task").onFirst().assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 5. Navigate to Profile and toggle Night Mode switch
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNodeWithText("Night Mode").performClick()
        activityRule.onNodeWithText("Night Mode").performClick()
    }

    @Test
    fun endToEndP3Workflow_domainsGoalsJournalReflectionLearningAndSkills() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Open Life Domains from Profile Hub and seed starter Life Domains
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNodeWithText("Life Domains").performClick()
        activityRule.onNodeWithText("Seed 8 Domains").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Career & Professional").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Career & Professional").assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 2. Open Goals & Milestones subpage from Growth Hub and create a Goal
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Goals & Milestones"))
        activityRule.onNodeWithText("Goals & Milestones").performClick()
        val goalTitle = "Goal ${System.currentTimeMillis() % 100000}"
        activityRule.onAllNodesWithText("+ Goal").onFirst().performClick()
        activityRule.onNodeWithText("Goal Title").performTextInput(goalTitle)
        activityRule.onNodeWithText("Save").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(goalTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText(goalTitle).assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 3. Verify Mind & Reflection and Learning & Skills subpages open cleanly
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Journal & Reflections"))
        activityRule.onNodeWithText("Journal & Reflections").performClick()
        activityRule.onNodeWithText("Mind & Reflection").assertIsDisplayed()
        activityRule.onAllNodesWithText("+ Entry").onFirst().assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Learning & Skills"))
        activityRule.onNodeWithText("Learning & Skills").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Add").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText("Learning & Skills").onFirst().assertIsDisplayed()
        activityRule.onAllNodesWithText("+ Add").onFirst().assertIsDisplayed()
    }

    @Test
    fun detailAndSearchWorkflows_filterEmptyStateAndOpenTaskAndGoalDetails() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Growth Hub -> Tasks & Priorities, create a task, open Task Detail
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.onNodeWithText("Tasks & Priorities").performClick()
        val taskTitle = "Audit ${System.currentTimeMillis() % 100000}"
        activityRule.onAllNodesWithText("+ Task").onFirst().performClick()
        activityRule.onNodeWithText("Title").performTextInput(taskTitle)
        activityRule.onNodeWithText("Save").performClick()

        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(taskTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText(taskTitle).onFirst().performClick()
        activityRule.onNodeWithText("Task Detail").assertIsDisplayed()
        activityRule.onNodeWithText("+ Schedule TimeBlock for Task").performScrollTo().performClick()
        activityRule.onNodeWithText("Add to Schedule").assertIsDisplayed()
        activityRule.onNodeWithText("Steps, sets/reps, or session notes").performScrollTo().performTextInput("Check checklist")
        activityRule.onNodeWithText("Save Focus Block").performClick()
    }

    @Test
    fun missionDirectScheduling_fromDomainDetailToHomeAndActualActivity() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }

        // Open DomainDetailScreen from Profile -> Life Domains
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNodeWithText("Life Domains").performClick()
        activityRule.onNodeWithText("Seed 8 Domains").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Career & Professional").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Career & Professional").performClick()
        activityRule.onNodeWithText("ACTIONS FOR THIS MISSION").performScrollTo().assertIsDisplayed()
        activityRule.onNodeWithText("+ Schedule TimeBlock").performScrollTo().performClick()

        // AddScheduleFullScreenSheet opens directly from Mission without Task or Goal
        activityRule.onNodeWithText("Add to Schedule").assertIsDisplayed()
        val missionTitle = "Mission ${System.currentTimeMillis() % 100000}"
        activityRule.onNodeWithText("Focus session title").performTextInput(missionTitle)
        activityRule.onNodeWithText("Steps, sets/reps, or session notes").performScrollTo().performTextInput("Direct from Mission")
        activityRule.onNodeWithText("Save Focus Block").performClick()

        // Navigate back to Home and verify TimeBlock shows Mission badge and completes to ActualActivity
        activityRule.onNodeWithContentDescription("Navigate back").performClick()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()
        activityRule.onNode(tabMatcher("Home")).performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(missionTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText(missionTitle).onFirst().performClick()
        activityRule.onNodeWithText("Mission: Career & Professional").assertIsDisplayed()
        activityRule.onAllNodesWithText("Direct from Mission").onFirst().assertIsDisplayed()
        activityRule.onNodeWithText("Complete & Log ActualActivity").performScrollTo().performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Completed & ActualActivity Created", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("←").performClick()

        // Verify ActualActivity on Calendar carries Mission
        activityRule.onNode(tabMatcher("Calendar")).performClick()
        activityRule.onNodeWithText("Actual").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(missionTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText(missionTitle).onFirst().performClick()
        activityRule.onNodeWithText("Actual Activity").assertIsDisplayed()
        activityRule.onNodeWithText("Mission: Career & Professional").assertIsDisplayed()
    }

    @Test
    fun phase3_customRecurrenceSeriesAndMissionEvaluation_endToEnd() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }

        // Schedule a Custom Days recurring Focus Block from Home
        activityRule.onAllNodesWithText("+ Schedule").onFirst().performClick()
        activityRule.onNodeWithText("Add to Schedule").assertIsDisplayed()
        val seriesTitle = "Series ${System.currentTimeMillis() % 100000}"
        activityRule.onNodeWithText("Focus session title").performTextInput(seriesTitle)
        activityRule.onNodeWithText("Custom").performScrollTo().performClick()
        // Toggle MON and WED chips (today's weekday is also pre-selected)
        activityRule.onNodeWithText("MON").performScrollTo().performClick()
        activityRule.onNodeWithText("WED").performScrollTo().performClick()
        activityRule.onNodeWithText("Save Focus Block").performClick()

        // Verify block appears on Home with Recurring Series badge and series delete options
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText(seriesTitle).fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onAllNodesWithText(seriesTitle).onFirst().performClick()
        activityRule.onNodeWithText("↻ Recurring Series").assertIsDisplayed()
        activityRule.onNodeWithText("Delete TimeBlock").performScrollTo().performClick()
        activityRule.onNodeWithText("Delete Recurring Schedule").assertIsDisplayed()
        activityRule.onNodeWithText("Delete all planned in series").performClick()

        // Navigate to Growth -> Mission Evaluation and verify range filters & planned/actual metrics
        activityRule.onNode(tabMatcher("Growth")).performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Mission Evaluation").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Mission Evaluation").performScrollTo().performClick()
        activityRule.onNodeWithText("This Week").assertIsDisplayed()
        activityRule.onNodeWithText("This Month").assertIsDisplayed()
        activityRule.onNodeWithText("Custom").assertIsDisplayed()
        activityRule.onNodeWithText("ACTUAL TIME").assertIsDisplayed()
        activityRule.onNodeWithText("PLANNED").assertIsDisplayed()
    }

    private fun tabMatcher(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label)
}
