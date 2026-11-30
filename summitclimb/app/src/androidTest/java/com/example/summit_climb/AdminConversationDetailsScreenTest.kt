package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.example.summit_climb.ui.admin.AdminConversationDetailsScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests the admin's read-only conversation details screen.
 *
 * Verifies message history, participant information,
 * profile navigation and read-only functionality.
 */

class AdminConversationDetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val messages = listOf(
        Notification(
            id = "1",
            senderId = "entrant1",
            recipientId = "owner1",
            campsiteId = "camp1",
            type = NotificationType.MESSAGE,
            text = "Is parking available?",
            timestamp = 1000L
        ),
        Notification(
            id = "2",
            senderId = "owner1",
            recipientId = "entrant1",
            campsiteId = "camp1",
            type = NotificationType.MESSAGE,
            text = "Yes, parking is available.",
            timestamp = 2000L
        )
    )

    private fun setConversationContent(
        onBack: () -> Unit = {},
        onViewOwner: () -> Unit = {},
        onViewCamper: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            AdminConversationDetailsScreen(
                messages = messages,
                ownerName = "Ava Thompson",
                camperName = "Alex Smith",
                campsiteName = "Cedar Valley",
                getUserName = { userId ->
                    if (userId == "owner1") {
                        "Ava Thompson"
                    } else {
                        "Alex Smith"
                    }
                },
                onBack = onBack,
                onViewOwner = onViewOwner,
                onViewCamper = onViewCamper
            )
        }
    }

    @Test
    fun conversationDetailsDisplayed() {
        setConversationContent()

        composeTestRule.onNodeWithText("Admin View")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Ava Thompson → Alex Smith")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Cedar Valley")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Message History")
            .assertIsDisplayed()
    }

    @Test
    fun messageHistoryDisplayed() {
        setConversationContent()

        composeTestRule.onNodeWithText("Is parking available?")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Yes, parking is available.")
            .assertIsDisplayed()
    }

    @Test
    fun senderNamesDisplayed() {
        setConversationContent()

        composeTestRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Alex Smith")
            .assertIsDisplayed()
    }

    @Test
    fun viewOwnerButtonClicked() {
        var ownerClicked = false

        setConversationContent(
            onViewOwner = { ownerClicked = true }
        )

        composeTestRule.onNodeWithText("View Owner")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(true, ownerClicked)
        }
    }

    @Test
    fun viewCamperButtonClicked() {
        var camperClicked = false

        setConversationContent(
            onViewCamper = { camperClicked = true }
        )

        composeTestRule.onNodeWithText("View Camper")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(true, camperClicked)
        }
    }

    @Test
    fun backButtonClicked() {
        var backClicked = false

        setConversationContent(
            onBack = { backClicked = true }
        )

        composeTestRule.onNodeWithText("← Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(true, backClicked)
        }
    }

    @Test
    fun conversationIsReadOnly() {
        setConversationContent()

        composeTestRule.onNodeWithText(
            "Read-only: Logs can't be edited or deleted."
        ).assertIsDisplayed()

        composeTestRule.onNode(hasSetTextAction())
            .assertDoesNotExist()

        composeTestRule.onNodeWithText("Send")
            .assertDoesNotExist()

        composeTestRule.onNodeWithText("Edit")
            .assertDoesNotExist()

        composeTestRule.onNodeWithText("Delete")
            .assertDoesNotExist()
    }
}