package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.rememberNavController
import com.example.summit_climb.model.AdminProfileView
import com.example.summit_climb.ui.admin.AdminBookingView
import com.example.summit_climb.ui.admin.AdminCampsiteView
import com.example.summit_climb.ui.admin.AdminProfileDetailsScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests admin profile details and management actions.
 *
 * Covers US 03.05.01, account deactivation related to
 * US 03.02.01 and owner removal actions for US 03.07.01.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating UI tests for profile details,
 * account suspension, owner removal, reservations
 * and campsite listings.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */
class AdminProfileDetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val profile = AdminProfileView(
        id = "user1",
        name = "Ava Thompson",
        email = "ava@example.com",
        phoneNumber = "7801234567",
        activeProfile = true,
        reservations = 1,
        listings = 1
    )

    private val booking = AdminBookingView(
        id = "reservation1",
        campsiteName = "Cedar Valley",
        details = "December 10, 2 nights",
        active = true
    )

    private val listing = AdminCampsiteView(
        id = "camp1",
        name = "Pine Ridge",
        location = "Banff, AB",
        status = "Approved"
    )

    private fun showScreen(
        user: AdminProfileView = profile,
        reservations: List<AdminBookingView> = listOf(booking),
        listings: List<AdminCampsiteView> = listOf(listing),
        onStatusChange: (Boolean) -> Unit = {},
        onRemoveOwner: () -> Unit = {},
        onReservStatusChange: (AdminBookingView, Boolean) -> Unit =
            { _, _ -> },
        onSuspend: () -> Unit = {}
    ) {
        composeRule.setContent {
            AdminProfileDetailsScreen(
                navController = rememberNavController(),
                profile = user,
                phone = user.phoneNumber,
                reservations = reservations,
                listings = listings,
                onStatusChange = onStatusChange,
                onRemoveOwner = onRemoveOwner,
                onReservStatusChange = onReservStatusChange,
                onSuspend = onSuspend
            )
        }
    }

    private fun clickItem(text: String) {
        composeRule.onNodeWithText(text)
            .performScrollTo()
            .performClick()
    }

    @Test
    fun personalInformationDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Personal Information")
            .assertExists()

        composeRule.onNodeWithText("ava@example.com")
            .assertExists()

        composeRule.onNodeWithText("7801234567")
            .assertExists()
    }

    @Test
    fun activeStatusDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Active")
            .assertExists()
    }

    @Test
    fun deactivatedStatusDisplayed() {
        showScreen(
            user = profile.copy(activeProfile = false)
        )

        composeRule.onNodeWithText("Deactivated")
            .assertExists()
    }

    @Test
    fun flaggedProfileDisplayed() {
        showScreen(
            user = profile.copy(flagged = true)
        )

        composeRule.onNodeWithText("This member has been flagged")
            .assertExists()
    }

    @Test
    fun deactivateProfile() {
        var newStatus = true

        showScreen(
            onStatusChange = { newStatus = it }
        )

        clickItem("Account Status")
        clickItem("Deactivate profile")

        composeRule.runOnIdle {
            assertFalse(newStatus)
        }
    }

    @Test
    fun reactivateProfile() {
        var newStatus = false

        showScreen(
            user = profile.copy(activeProfile = false),
            onStatusChange = { newStatus = it }
        )

        clickItem("Account Status")
        clickItem("Re-activate profile")

        composeRule.runOnIdle {
            assertTrue(newStatus)
        }
    }

    @Test
    fun removeCampsiteOwner() {
        var removed = false

        showScreen(
            onRemoveOwner = { removed = true }
        )

        clickItem("Account Status")
        clickItem("Remove campsite owner")

        composeRule.runOnIdle {
            assertTrue(removed)
        }
    }

    @Test
    fun reservationsDisplayed() {
        showScreen()

        clickItem("Reservations (1)")

        composeRule.onNodeWithText("Cedar Valley")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("December 10, 2 nights")
            .assertExists()
    }

    @Test
    fun emptyReservationsDisplayed() {
        showScreen(
            user = profile.copy(reservations = 0),
            reservations = emptyList()
        )

        clickItem("Reservations (0)")

        composeRule.onNodeWithText("No Reservations")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun deactivateReservation() {
        var selectedId = ""
        var newStatus = true

        showScreen(
            onReservStatusChange = { reservation, status ->
                selectedId = reservation.id
                newStatus = status
            }
        )

        clickItem("Reservations (1)")

        composeRule.onNode(
            hasText("Active") and hasClickAction()
        ).performScrollTo().performClick()

        composeRule.onNode(
            hasText("Deactivate") and
                    hasAnyAncestor(isPopup())
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("reservation1", selectedId)
            assertFalse(newStatus)
        }
    }

    @Test
    fun listingsDisplayed() {
        showScreen()

        clickItem("Listings (1)")

        composeRule.onNodeWithText("Pine Ridge")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Banff, AB")
            .assertExists()

        composeRule.onNodeWithText("Approved")
            .assertExists()
    }

    @Test
    fun emptyListingsDisplayed() {
        showScreen(
            user = profile.copy(listings = 0),
            listings = emptyList()
        )

        clickItem("Listings (0)")

        composeRule.onNodeWithText("No listings")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun suspensionRequiresConfirmation() {
        var suspended = false

        showScreen(
            onSuspend = { suspended = true }
        )

        composeRule.onNodeWithText("Suspend Account")
            .performClick()

        composeRule.onNodeWithText("Suspend Account?")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertFalse(suspended)
        }
    }

    @Test
    fun confirmAccountSuspension() {
        var suspended = false

        showScreen(
            onSuspend = { suspended = true }
        )

        composeRule.onNodeWithText("Suspend Account")
            .performClick()

        composeRule.onNodeWithText("Suspend")
            .performClick()

        composeRule.runOnIdle {
            assertTrue(suspended)
        }
    }

    @Test
    fun cancelAccountSuspension() {
        var suspended = false

        showScreen(
            onSuspend = { suspended = true }
        )

        composeRule.onNodeWithText("Suspend Account")
            .performClick()

        composeRule.onNodeWithText("Cancel")
            .performClick()

        composeRule.onNodeWithText("Suspend Account?")
            .assertDoesNotExist()

        composeRule.runOnIdle {
            assertFalse(suspended)
        }
    }
}