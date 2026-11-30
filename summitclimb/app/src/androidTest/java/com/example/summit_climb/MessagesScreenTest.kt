package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.example.summit_climb.ui.MessagesScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests the messaging inbox for owners and entrants.
 * Verifies conversation previews, navigation and error handling.
 */
class MessagesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val incomingMessage = Notification(
        id = "message1",
        senderId = "owner1",
        recipientId = "entrant1",
        campsiteId = "camp1",
        type = NotificationType.MESSAGE,
        text = "Parking is available.",
        timestamp = 1000L
    )

    private val outgoingMessage = Notification(
        id = "message2",
        senderId = "entrant1",
        recipientId = "owner2",
        campsiteId = "camp2",
        type = NotificationType.MESSAGE,
        text = "Is there a fire pit?",
        timestamp = 2000L
    )

    @Test
    fun emptyInboxDisplayed() {
        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = emptyList(),
                getUserName = { "" },
                getCampsiteName = { "" },
                onConversationClick = { _, _ -> },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Messages")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("No conversations yet.")
            .assertIsDisplayed()
    }

    @Test
    fun incomingConversationDisplayed() {
        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = listOf(incomingMessage),
                getUserName = { "Ava Thompson" },
                getCampsiteName = { "Cedar Valley" },
                onConversationClick = { _, _ -> },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Cedar Valley")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Parking is available.")
            .assertIsDisplayed()
    }

    @Test
    fun outgoingConversationDisplayed() {
        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = listOf(outgoingMessage),
                getUserName = { userId ->
                    if (userId == "owner2") {
                        "Alex Smith"
                    } else {
                        "Unknown user"
                    }
                },
                getCampsiteName = { "Lakeside Camp" },
                onConversationClick = { _, _ -> },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Alex Smith")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Lakeside Camp")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Is there a fire pit?")
            .assertIsDisplayed()
    }

    @Test
    fun multipleConversationsDisplayed() {
        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = listOf(
                    incomingMessage,
                    outgoingMessage
                ),
                getUserName = { userId ->
                    if (userId == "owner1") {
                        "Ava Thompson"
                    } else {
                        "Alex Smith"
                    }
                },
                getCampsiteName = { campsiteId ->
                    if (campsiteId == "camp1") {
                        "Cedar Valley"
                    } else {
                        "Lakeside Camp"
                    }
                },
                onConversationClick = { _, _ -> },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Alex Smith")
            .assertIsDisplayed()
    }

    @Test
    fun incomingConversationClicked() {
        var selectedCampsite = ""
        var selectedUser = ""

        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = listOf(incomingMessage),
                getUserName = { "Ava Thompson" },
                getCampsiteName = { "Cedar Valley" },
                onConversationClick = { campsiteId, userId ->
                    selectedCampsite = campsiteId
                    selectedUser = userId
                },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Ava Thompson")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals("camp1", selectedCampsite)
            assertEquals("owner1", selectedUser)
        }
    }

    @Test
    fun outgoingConversationClicked() {
        var selectedCampsite = ""
        var selectedUser = ""

        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = listOf(outgoingMessage),
                getUserName = { "Alex Smith" },
                getCampsiteName = { "Lakeside Camp" },
                onConversationClick = { campsiteId, userId ->
                    selectedCampsite = campsiteId
                    selectedUser = userId
                },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithText("Alex Smith")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals("camp2", selectedCampsite)
            assertEquals("owner2", selectedUser)
        }
    }

    @Test
    fun errorMessageDisplayed() {
        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = emptyList(),
                getUserName = { "" },
                getCampsiteName = { "" },
                onConversationClick = { _, _ -> },
                onBack = {},
                error = "Unable to load messages"
            )
        }

        composeTestRule.onNodeWithText("Unable to load messages")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("No conversations yet.")
            .assertDoesNotExist()
    }

    @Test
    fun backButtonClicked() {
        var backClicked = false

        composeTestRule.setContent {
            MessagesScreen(
                currentUserId = "entrant1",
                conversations = emptyList(),
                getUserName = { "" },
                getCampsiteName = { "" },
                onConversationClick = { _, _ -> },
                onBack = {
                    backClicked = true
                }
            )
        }

        composeTestRule.onNodeWithText("← Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(true, backClicked)
        }
    }
}