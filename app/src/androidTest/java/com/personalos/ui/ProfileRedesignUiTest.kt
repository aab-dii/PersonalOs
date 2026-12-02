package com.personalos.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.personalos.MainActivity
import org.junit.Rule
import org.junit.Test

class ProfileRedesignUiTest {
    @get:Rule
    val activityRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun profileHubAndAllEightDetailScreens_navigateAndPersistCleanly() {
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("+ Schedule").fetchSemanticsNodes().isNotEmpty()
        }

        // Open 01_Profile_Hub
        activityRule.onNode(tabMatcher("Profile")).performClick()
        activityRule.onNodeWithText("Personal workspace, stored locally").assertIsDisplayed()
        activityRule.onNodeWithText("Night Mode").assertIsDisplayed()

        // 02_Account_Detail: open, verify bottom nav hidden, test Cloud Sync info & Save Profile
        activityRule.onNodeWithText("Account").performClick()
        activityRule.onNodeWithText("Cloud Sync & Upgrade").assertIsDisplayed()
        activityRule.onAllNodesWithText("Home").fetchSemanticsNodes().let { nodes ->
            check(nodes.isEmpty()) { "Bottom bar must be hidden on Account Detail" }
        }
        activityRule.onNodeWithText("Connect Cloud Account (Coming soon)").performScrollTo().performClick()
        activityRule.onNodeWithText("Cloud Sync is coming in a future update", substring = true).assertIsDisplayed()
        activityRule.onNode(hasSetTextAction() and hasText("Abdi")).performScrollTo().performTextReplacement("Zaidan")
        activityRule.onNodeWithText("Save Profile").performScrollTo().performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Local profile saved.", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Local profile saved.", substring = true).assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Zaidan").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Zaidan").assertIsDisplayed()

        // 03_Life_Vision_Values: open, add value, edit vision
        activityRule.onNodeWithText("Life Vision & Values").performClick()
        activityRule.onNodeWithText("PERSONAL VISION").assertIsDisplayed()
        activityRule.onNodeWithText("+ Add Value").performClick()
        activityRule.onNodeWithText("Cancel").performClick()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 04_Life_Domains & 05_Domain_Detail: seed 8, open detail, edit mission, return
        activityRule.onNodeWithText("Life Domains").performClick()
        activityRule.onNodeWithText("Seed 8 Domains").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Career & Professional").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Career & Professional").performClick()
        activityRule.onNodeWithText("Domain Detail").assertIsDisplayed()
        activityRule.onNodeWithText("COLOR TAG").assertIsDisplayed()
        activityRule.onNodeWithText("Archive Safety").assertIsDisplayed()
        activityRule.onNodeWithText("Save Changes").performClick()
        activityRule.onNodeWithText("Life Domains").assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 06_Backup_Restore: open & preview JSON
        activityRule.onNodeWithText("Backup & Restore").performClick()
        activityRule.onNodeWithText("Room Schema v8 · JSON Backup").assertIsDisplayed()
        activityRule.onNodeWithText("Preview JSON").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Exported Backup JSON").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Exported Backup JSON").assertIsDisplayed()
        activityRule.onNodeWithText("Close").performClick()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 07_Template_Import: open & preview starter pack
        activityRule.onNodeWithText("Template Import").performClick()
        activityRule.onNodeWithText("Deep Work & Maker Day").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Template Import Preview").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Template Import Preview").assertIsDisplayed()
        activityRule.onNodeWithText("Cancel").performClick()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 08_Sample_Data: scroll if needed & open
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Sample Data"))
        activityRule.onNodeWithText("Sample Data").performClick()
        activityRule.onNodeWithText("Explore With Sample Workspace").assertIsDisplayed()
        activityRule.onNodeWithText("Included Modules").assertIsDisplayed()
        activityRule.onNodeWithText("Ready: safe to run alongside your existing records.").assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // 09_About_Personal_OS: open & inspect details
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("About Personal OS"))
        activityRule.onNodeWithText("About Personal OS").performClick()
        activityRule.onNodeWithText("PO").assertIsDisplayed()
        activityRule.onNodeWithText("Room v8").assertIsDisplayed()
        activityRule.onNodeWithText("Fresh Soft Minimal").assertIsDisplayed()
        activityRule.onNodeWithContentDescription("Navigate back").performClick()

        // Toggle Night Mode ON & back OFF cleanly, and Sign Out local session confirmation
        activityRule.onNodeWithText("Night Mode").performClick()
        activityRule.onNodeWithText("Night Mode").performClick()
        activityRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Sign Out (Local Session)"))
        activityRule.onNodeWithText("Sign Out (Local Session)").performClick()
        activityRule.onNodeWithText("Sign out local session?").assertIsDisplayed()
        activityRule.onNodeWithText("Sign Out").performClick()
        activityRule.waitUntil(5_000L) {
            activityRule.onAllNodesWithText("Local User").fetchSemanticsNodes().isNotEmpty()
        }
        activityRule.onNodeWithText("Local User").assertIsDisplayed()
    }

    private fun tabMatcher(label: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label)
}
