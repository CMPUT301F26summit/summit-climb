package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.rememberNavController
import com.example.summit_climb.model.AdminProfileView
import com.example.summit_climb.ui.admin.AdminProfilesScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests browsing and managing user profiles.
 *
 * Covers US 03.05.01 and account deactivation
 * related to US 03.02.01.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating UI tests for browsing, searching,
 * filtering, flagging and managing user profiles.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */
class AdminManageProfilesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val active = AdminProfileView(
        id = "user1",
        name = "Ava Thompson",
        email = "ava@example.com",
        activeProfile = true,
        reservations = 2,
        listings = 1
    )

    private val deactivated = AdminProfileView(
        id = "user2",
        name = "Noah Smith",
        email = "noah@example.com",
        activeProfile = false,
        reservations = 0,
        listings = 0
    )

    private val flagged = AdminProfileView(
        id = "user3",
        name = "Emma Wilson",
        email = "",
        activeProfile = true,
        reservations = 1,
        listings = 0,
        flagged = true,
        flagReasons = listOf("No email")
    )

    private val profiles = listOf(active, deactivated, flagged)

    private fun showScreen(
        items: List<AdminProfileView> = profiles,
        error: String? = null,
        onOpen: (AdminProfileView) -> Unit = {},
        onStatusChange: (AdminProfileView, Boolean) -> Unit =
            { _, _ -> },
        onFlagChange: (AdminProfileView, Boolean) -> Unit =
            { _, _ -> }
    ) {
        composeRule.setContent {
            AdminProfilesScreen(
                navController = rememberNavController(),
                profiles = items,
                errorMessage = error,
                profileClicked = onOpen,
                onStatusChange = onStatusChange,
                onFlagChange = onFlagChange
            )
        }
    }

    private fun search(text: String) {
        composeRule.onNode(hasSetTextAction())
            .performTextInput(text)
    }

    private fun selectStatus(status: String) {
        composeRule.onNodeWithText("Status")
            .performClick()

        composeRule.onNode(
            hasText(status) and
                    hasClickAction() and
                    hasAnyAncestor(isPopup())
        ).performClick()
    }

    private fun selectMenuOption(option: String) {
        composeRule.onNodeWithContentDescription("More options")
            .performClick()

        composeRule.onNode(
            hasText(option) and
                    hasClickAction() and
                    hasAnyAncestor(isPopup())
        ).performClick()
    }

    @Test
    fun screenTitleDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Admin View")
            .assertIsDisplayed()
    }

    @Test
    fun allProfilesDisplayed() {
        showScreen()

        composeRule.onNodeWithText("3 profiles")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Ava Thompson")
            .assertExists()

        composeRule.onNodeWithText("Noah Smith")
            .assertExists()

        composeRule.onNodeWithText("Emma Wilson")
            .assertExists()
    }

    @Test
    fun emptyProfilesDisplayed() {
        showScreen(items = emptyList())

        composeRule.onNodeWithText("0 profiles")
            .assertIsDisplayed()
    }

    @Test
    fun profileDetailsDisplayed() {
        showScreen(items = listOf(active))

        composeRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeRule.onNodeWithText("ava@example.com")
            .assertIsDisplayed()

        composeRule.onNodeWithText("2 Reservations • 1 Listing")
            .assertExists()
    }

    @Test
    fun searchByName() {
        showScreen()

        search("Ava")

        composeRule.onNodeWithText("Ava Thompson")
            .assertExists()

        composeRule.onNodeWithText("Noah Smith")
            .assertDoesNotExist()

        composeRule.onNodeWithText("1 profiles")
            .assertExists()
    }

    @Test
    fun searchByEmail() {
        showScreen()

        search("noah@example.com")

        composeRule.onNodeWithText("Noah Smith")
            .assertExists()

        composeRule.onNodeWithText("Ava Thompson")
            .assertDoesNotExist()
    }

    @Test
    fun searchWithNoMatches() {
        showScreen()

        search("Nonexistent user")

        composeRule.onNodeWithText("0 profiles")
            .assertExists()
    }

    @Test
    fun activeStatusFilterWorks() {
        showScreen()

        selectStatus("Active")

        composeRule.onNodeWithText("Ava Thompson")
            .assertExists()

        composeRule.onNodeWithText("Emma Wilson")
            .assertExists()

        composeRule.onNodeWithText("Noah Smith")
            .assertDoesNotExist()
    }

    @Test
    fun deactivatedStatusFilterWorks() {
        showScreen()

        selectStatus("Deactivated")

        composeRule.onNodeWithText("Noah Smith")
            .assertExists()

        composeRule.onNodeWithText("Ava Thompson")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Emma Wilson")
            .assertDoesNotExist()
    }

    @Test
    fun flaggedFilterWorks() {
        showScreen()

        composeRule.onNodeWithText("Flagged")
            .performClick()

        composeRule.onNodeWithText("Emma Wilson")
            .assertExists()

        composeRule.onNodeWithText("Ava Thompson")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Noah Smith")
            .assertDoesNotExist()
    }

    @Test
    fun flaggedProfileShowsReason() {
        showScreen(items = listOf(flagged))

        composeRule.onNodeWithText("Flagged: No email")
            .assertExists()
    }

    @Test
    fun missingEmailDisplayed() {
        showScreen(items = listOf(flagged))

        composeRule.onNodeWithText("No email")
            .assertExists()
    }

    @Test
    fun openProfileReturnsCorrectUser() {
        var selectedId = ""

        showScreen(
            items = listOf(active),
            onOpen = { selectedId = it.id }
        )

        selectMenuOption("View profile")

        composeRule.runOnIdle {
            assertEquals("user1", selectedId)
        }
    }

    @Test
    fun deactivateProfile() {
        var selectedId = ""
        var newStatus = true

        showScreen(
            items = listOf(active),
            onStatusChange = { profile, status ->
                selectedId = profile.id
                newStatus = status
            }
        )

        selectMenuOption("Deactivate")

        composeRule.runOnIdle {
            assertEquals("user1", selectedId)
            assertFalse(newStatus)
        }
    }

    @Test
    fun reactivateProfile() {
        var selectedId = ""
        var newStatus = false

        showScreen(
            items = listOf(deactivated),
            onStatusChange = { profile, status ->
                selectedId = profile.id
                newStatus = status
            }
        )

        selectMenuOption("Reactivate")

        composeRule.runOnIdle {
            assertEquals("user2", selectedId)
            assertTrue(newStatus)
        }
    }

    @Test
    fun flagProfile() {
        var selectedId = ""
        var newFlag = false

        showScreen(
            items = listOf(active),
            onFlagChange = { profile, value ->
                selectedId = profile.id
                newFlag = value
            }
        )

        selectMenuOption("Flag")

        composeRule.runOnIdle {
            assertEquals("user1", selectedId)
            assertTrue(newFlag)
        }
    }

    @Test
    fun removeProfileFlag() {
        var selectedId = ""
        var newFlag = true

        showScreen(
            items = listOf(flagged),
            onFlagChange = { profile, value ->
                selectedId = profile.id
                newFlag = value
            }
        )

        selectMenuOption("Remove flag")

        composeRule.runOnIdle {
            assertEquals("user3", selectedId)
            assertFalse(newFlag)
        }
    }

    @Test
    fun errorMessageDisplayed() {
        showScreen(error = "Could not load profiles")

        composeRule.onNodeWithText("Could not load profiles")
            .assertExists()
    }
}