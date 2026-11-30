package com.example.summit_climb

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.summit_climb.ui.owner.OwnerReservationDetailsScreen
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests the display of reservation details
 * on the owner's reservation details screen.
 */

class OwnerReservationDetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun reservationDetailsDisplayed() {

        composeTestRule.setContent {
            OwnerReservationDetailsScreen(
                entrantName = "Ava Thompson",
                dates = "November 9–11, 2026",
                nights = 2,
                guests = 4,
                totalPrice = "$90",
                status = "ACTIVE",
                rulesAccepted = true,
                onMessageClick = {},
                onRejectClick = {}
            )
        }

        composeTestRule.onNodeWithText("Ava Thompson")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Confirmed")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Dates")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("November 9–11, 2026")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Length of stay")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("2 nights")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Guests")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("4")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Total price")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("$90")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Campsite rules")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Accepted")
            .assertIsDisplayed()
    }
}