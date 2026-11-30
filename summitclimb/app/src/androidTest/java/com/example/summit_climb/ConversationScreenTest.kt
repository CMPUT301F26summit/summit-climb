package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.example.summit_climb.ui.ConversationScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests private conversations between owners and entrants.
 *
 * Verifies message history, sending messages, input validation,
 * error handling and back navigation.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating UI tests for two-way messaging,
 * message display, sending messages, input validation
 * and navigation.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */
class ConversationScreenTest {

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
        messages: List<Notification> = emptyList(),
        onSendMessage: (String, () -> Unit) -> Unit = { _, _ -> },
        onBack: () -> Unit = {},
        isSending: Boolean = false,
        error: String = ""
    ) {
        composeTestRule.setContent {
            ConversationScreen(
                currentUserId = "entrant1",
                recipientName = "Ava Thompson",
                campsiteName = "Cedar Valley",
                messages = messages,
                onSendMessage = onSendMessage,
                onBack = onBack,
                isSending = isSending,
                error = error
            )
        }
    }

    @Test
    fun conversationDetailsDisplayed() {
        setConversationContent()

        composeTestRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Cedar Valley")
            .assertIsDisplayed()
    }

    @Test
    fun incomingAndOutgoingMessagesDisplayed() {
        setConversationContent(messages = messages)

        composeTestRule.onNodeWithText("Is parking available?")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Yes, parking is available.")
            .assertIsDisplayed()
    }

    @Test
    fun emptyConversationDisplayed() {
        setConversationContent()

        composeTestRule
            .onNodeWithText("No messages yet. Start a conversation!")
            .assertIsDisplayed()
    }

    @Test
    fun sendDisabledWhenMessageIsEmpty() {
        setConversationContent()

        composeTestRule.onNodeWithText("Send")
            .assertIsNotEnabled()
    }

    @Test
    fun sendDisabledWhenMessageIsBlank() {
        setConversationContent()

        composeTestRule.onNode(hasSetTextAction())
            .performTextInput("   ")

        composeTestRule.onNodeWithText("Send")
            .assertIsNotEnabled()
    }

    @Test
    fun messageSentAndInputCleared() {
        var sentMessage = ""

        setConversationContent(
            onSendMessage = { message, onSuccess ->
                sentMessage = message
                onSuccess()
            }
        )

        composeTestRule.onNode(hasSetTextAction())
            .performTextInput("Thank you!")

        composeTestRule.onNodeWithText("Send")
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals("Thank you!", sentMessage)
        }

        composeTestRule.onNodeWithText("Type a message...")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Send")
            .assertIsNotEnabled()
    }

    @Test
    fun sendDisabledWhileSending() {
        setConversationContent(isSending = true)

        composeTestRule.onNode(hasSetTextAction())
            .performTextInput("Thank you!")

        composeTestRule.onNodeWithText("...")
            .assertIsNotEnabled()
    }

    @Test
    fun errorMessageDisplayed() {
        setConversationContent(
            error = "Unable to send message"
        )

        composeTestRule.onNodeWithText("Unable to send message")
            .assertIsDisplayed()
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
}