package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.summit_climb.ui.entrant.MyReservationUiItem
import com.example.summit_climb.ui.entrant.MyReservationsContent
import com.example.summit_climb.ui.entrant.MyReservationsTags
import com.example.summit_climb.ui.entrant.MyReservationsText
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests the entrant's reservation management screen.
 *
 * Verifies reservation details, status filtering, empty states
 * and reservation cancellation.
 *
 * Covers US 01.06.01, US 01.06.02 and US 01.07.01.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating UI tests for active, past and
 * cancelled entrant reservations and reservation
 * cancellation confirmation.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */
class MyReservationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val active = MyReservationUiItem(
        reservationId = "1",
        campsiteName = "Cedar Valley",
        location = "Banff, AB",
        dates = "November 14 - 16, 2027",
        nights = 2,
        total = "$120",
        status = "ACTIVE"
    )

    private val past = active.copy(
        reservationId = "2",
        campsiteName = "Lakeview",
        status = "COMPLETED"
    )

    private val cancelled = active.copy(
        reservationId = "3",
        campsiteName = "Dark Forest",
        status = "CANCELLED"
    )

    private val rejected = active.copy(
        reservationId = "4",
        campsiteName = "Pine Ridge",
        status = "REJECTED"
    )

    private val reservations = listOf(
        active, past, cancelled, rejected
    )

    private fun showScreen(
        items: List<MyReservationUiItem> = reservations,
        message: String = "",
        onCancel: (String) -> Unit = {}
    ) {
        composeRule.setContent {
            MyReservationsContent(
                reservations = items,
                message = message,
                onMessageShown = {},
                onCancel = onCancel
            )
        }
    }

    @Test
    fun screenTitleDisplayed() {
        showScreen()

        composeRule.onNodeWithText("My Reservations")
            .assertIsDisplayed()
    }

    @Test
    fun activeReservationsDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Cedar Valley")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Confirmed")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Lakeview")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Dark Forest")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Pine Ridge")
            .assertDoesNotExist()
    }

    @Test
    fun activeReservationDetailsDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Banff, AB")
            .assertIsDisplayed()

        composeRule.onNodeWithText(
            "November 14 - 16, 2027 | 2 nights"
        ).assertIsDisplayed()

        composeRule.onNodeWithText("$120 total")
            .assertIsDisplayed()

        composeRule.onNodeWithTag(
            MyReservationsTags.cancel("1")
        ).assertIsDisplayed()
    }

    @Test
    fun pastReservationsDisplayed() {
        showScreen()

        composeRule.onNodeWithTag(
            MyReservationsTags.tab("Past")
        ).performClick()

        composeRule.onNodeWithText("Lakeview")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Completed")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Cedar Valley")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Cancel Reservation")
            .assertDoesNotExist()
    }

    @Test
    fun cancelledAndRejectedReservationsDisplayed() {
        showScreen()

        composeRule.onNodeWithTag(
            MyReservationsTags.tab("Cancelled")
        ).performClick()

        composeRule.onNodeWithText("Dark Forest")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Pine Ridge")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Rejected")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Cedar Valley")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Cancel Reservation")
            .assertDoesNotExist()
    }

    @Test
    fun emptyActiveReservationsDisplayed() {
        showScreen(items = emptyList())

        composeRule.onNodeWithText("No active reservations.")
            .assertIsDisplayed()
    }

    @Test
    fun emptyPastReservationsDisplayed() {
        showScreen(items = emptyList())

        composeRule.onNodeWithTag(
            MyReservationsTags.tab("Past")
        ).performClick()

        composeRule.onNodeWithText("No past reservations.")
            .assertIsDisplayed()
    }

    @Test
    fun emptyCancelledReservationsDisplayed() {
        showScreen(items = emptyList())

        composeRule.onNodeWithTag(
            MyReservationsTags.tab("Cancelled")
        ).performClick()

        composeRule.onNodeWithText("No cancelled reservations.")
            .assertIsDisplayed()
    }

    @Test
    fun cancelReservationOpensConfirmation() {
        var cancelledId = ""

        showScreen(onCancel = { cancelledId = it })

        composeRule.onNodeWithTag(
            MyReservationsTags.cancel("1")
        ).performClick()

        composeRule.onNodeWithText(
            MyReservationsText.CANCEL_TITLE
        ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals("", cancelledId)
        }
    }

    @Test
    fun confirmingCancellationReturnsReservationId() {
        var cancelledId = ""

        showScreen(onCancel = { cancelledId = it })

        composeRule.onNodeWithTag(
            MyReservationsTags.cancel("1")
        ).performClick()

        composeRule.onNodeWithText(
            MyReservationsText.CONFIRM_CANCEL
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("1", cancelledId)
        }

        composeRule.onNodeWithText(
            MyReservationsText.CANCEL_TITLE
        ).assertDoesNotExist()
    }

    @Test
    fun keepingReservationDoesNotCancel() {
        var cancelledId = ""

        showScreen(onCancel = { cancelledId = it })

        composeRule.onNodeWithTag(
            MyReservationsTags.cancel("1")
        ).performClick()

        composeRule.onNodeWithText(
            MyReservationsText.KEEP
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("", cancelledId)
        }

        composeRule.onNodeWithText(
            MyReservationsText.CANCEL_TITLE
        ).assertDoesNotExist()

        composeRule.onNodeWithText("Cedar Valley")
            .assertIsDisplayed()
    }

    @Test
    fun cancellationMessageDisplayed() {
        val message = MyReservationsText.cancelled("Cedar Valley")

        showScreen(message = message)

        composeRule.onNodeWithTag(MyReservationsTags.MESSAGE)
            .assertIsDisplayed()
            .assertTextEquals(message)
    }
}