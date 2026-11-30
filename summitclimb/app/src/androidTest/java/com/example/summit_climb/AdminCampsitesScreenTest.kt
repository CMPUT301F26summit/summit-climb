package com.example.summit_climb

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.ListingStatus
import com.example.summit_climb.ui.admin.AdminCampsitesContent
import com.example.summit_climb.ui.admin.AdminCampsitesTags
import com.example.summit_climb.ui.admin.AdminCampsitesText
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * Purpose: Tests the admin campsite management screen.
 *
 * Verifies browsing, searching, filtering, campsite removal,
 * rating and review removal, and listing approval.
 *
 * Covers US 03.01.01, US 03.04.01, US 03.09.01,
 * US 03.10.01 and listing approval for the WOW feature.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating UI tests for admin campsite management,
 * searching, filtering, listing approval, campsite removal,
 * and rating and review removal.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */

class AdminCampsitesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val approved = Campsite(
        id = "camp1",
        name = "Cedar Valley",
        location = "Banff, AB",
        listingStatus = ListingStatus.APPROVED,
        price = 60.0,
        ratings = mapOf("reservation1" to 4),
        reviews = mapOf("reservation1" to "Beautiful campsite.")
    )

    private val pending = Campsite(
        id = "camp2",
        name = "Lakeview",
        location = "Jasper, AB",
        listingStatus = ListingStatus.PENDING,
        price = 45.0
    )

    private val hidden = Campsite(
        id = "camp3",
        name = "Pine Ridge",
        location = "Canmore, AB",
        listingStatus = ListingStatus.HIDDEN,
        flagged = true
    )

    private val campsites = listOf(approved, pending, hidden)

    private fun showScreen(
        items: List<Campsite> = campsites,
        onBack: () -> Unit = {},
        onApprove: (Campsite) -> Unit = {},
        onDeactivate: (Campsite) -> Unit = {},
        onRemove: (Campsite) -> Unit = {},
        onFlagChange: (Campsite, Boolean) -> Unit = { _, _ -> },
        onRemoveReview: (Campsite, String, Boolean) -> Unit =
            { _, _, _ -> }
    ) {
        composeRule.setContent {
            AdminCampsitesContent(
                campsites = items,
                onBack = onBack,
                onApprove = onApprove,
                onDeactivate = onDeactivate,
                onRemove = onRemove,
                onFlagChange = onFlagChange,
                onRemoveReview = onRemoveReview
            )
        }
    }

    private fun openCampsite(id: String) {
        composeRule.onNodeWithTag(
            AdminCampsitesTags.card(id)
        ).performClick()
    }

    @Test
    fun screenTitleDisplayed() {
        showScreen()

        composeRule.onNodeWithText("Manage Campsites")
            .assertIsDisplayed()
    }

    @Test
    fun campsitesDisplayed() {
        showScreen()

        composeRule.onNodeWithText("3 campsites")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Cedar Valley")
            .assertExists()

        composeRule.onNodeWithText("Lakeview")
            .assertExists()

        composeRule.onNodeWithText("Pine Ridge")
            .assertExists()
    }

    @Test
    fun emptyCampsiteListDisplayed() {
        showScreen(items = emptyList())

        composeRule.onNodeWithText("No campsites match.")
            .assertIsDisplayed()
    }

    @Test
    fun searchByCampsiteName() {
        showScreen()

        composeRule.onNodeWithTag(AdminCampsitesTags.SEARCH_BOX)
            .performTextInput("Cedar")

        composeRule.onNodeWithText("Cedar Valley")
            .assertExists()

        composeRule.onNodeWithText("Lakeview")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Pine Ridge")
            .assertDoesNotExist()
    }

    @Test
    fun searchByLocation() {
        showScreen()

        composeRule.onNodeWithTag(AdminCampsitesTags.SEARCH_BOX)
            .performTextInput("Jasper")

        composeRule.onNodeWithText("Lakeview")
            .assertExists()

        composeRule.onNodeWithText("Cedar Valley")
            .assertDoesNotExist()
    }

    @Test
    fun searchWithNoMatches() {
        showScreen()

        composeRule.onNodeWithTag(AdminCampsitesTags.SEARCH_BOX)
            .performTextInput("Nonexistent campsite")

        composeRule.onNodeWithText("No campsites match.")
            .assertIsDisplayed()
    }

    @Test
    fun pendingStatusFilterWorks() {
        showScreen()

        composeRule.onNodeWithTag(
            AdminCampsitesTags.STATUS_FILTER
        ).performClick()

        composeRule.onNode(
            hasText("Pending") and
                    hasClickAction() and
                    hasAnyAncestor(isPopup())
        ).performClick()

        composeRule.onNodeWithText("Lakeview")
            .assertExists()

        composeRule.onNodeWithText("Cedar Valley")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Pine Ridge")
            .assertDoesNotExist()
    }

    @Test
    fun flaggedFilterWorks() {
        showScreen()

        composeRule.onNodeWithTag(
            AdminCampsitesTags.FLAGGED_FILTER
        ).performClick()

        composeRule.onNodeWithText("Pine Ridge")
            .assertExists()

        composeRule.onNodeWithText("Cedar Valley")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Lakeview")
            .assertDoesNotExist()
    }

    @Test
    fun approvePendingCampsite() {
        var approvedId = ""

        showScreen(
            items = listOf(pending),
            onApprove = { approvedId = it.id }
        )

        openCampsite("camp2")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.approve("camp2")
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp2", approvedId)
        }
    }

    @Test
    fun deactivateApprovedCampsite() {
        var deactivatedId = ""

        showScreen(
            items = listOf(approved),
            onDeactivate = { deactivatedId = it.id }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.deactivate("camp1")
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp1", deactivatedId)
        }
    }

    @Test
    fun reactivateHiddenCampsite() {
        var reactivatedId = ""

        showScreen(
            items = listOf(hidden),
            onApprove = { reactivatedId = it.id }
        )

        openCampsite("camp3")

        composeRule.onNodeWithText("Reactivate")
            .performClick()

        composeRule.runOnIdle {
            assertEquals("camp3", reactivatedId)
        }
    }

    @Test
    fun removingCampsiteRequiresConfirmation() {
        var removedId = ""

        showScreen(
            items = listOf(approved),
            onRemove = { removedId = it.id }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.remove("camp1")
        ).performClick()

        composeRule.onNodeWithText("Remove campsite?")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals("", removedId)
        }
    }

    @Test
    fun confirmingRemovalReturnsCampsiteId() {
        var removedId = ""

        showScreen(
            items = listOf(approved),
            onRemove = { removedId = it.id }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.remove("camp1")
        ).performClick()

        composeRule.onNode(
            hasText("Remove") and hasAnyAncestor(isDialog())
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp1", removedId)
        }
    }

    @Test
    fun campsiteReviewDisplayed() {
        showScreen(items = listOf(approved))

        openCampsite("camp1")

        composeRule.onNodeWithText("Beautiful campsite.")
            .assertExists()

        composeRule.onNodeWithText("4/5")
            .assertExists()
    }

    @Test
    fun removeWrittenReviewKeepsRating() {
        var reservationId = ""
        var campsiteId = ""
        var removeStars = true

        showScreen(
            items = listOf(approved),
            onRemoveReview = { campsite, id, stars ->
                campsiteId = campsite.id
                reservationId = id
                removeStars = stars
            }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.removeReview("reservation1")
        ).performClick()

        composeRule.onNodeWithText(
            AdminCampsitesText.REMOVE_REVIEW_MESSAGE
        ).assertIsDisplayed()

        composeRule.onNode(
            hasText("Remove") and hasAnyAncestor(isDialog())
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp1", campsiteId)
            assertEquals("reservation1", reservationId)
            assertFalse(removeStars)
        }
    }

    @Test
    fun removeRatingAlsoRemovesReview() {
        var reservationId = ""
        var campsiteId = ""
        var removeStars = false

        showScreen(
            items = listOf(approved),
            onRemoveReview = { campsite, id, stars ->
                campsiteId = campsite.id
                reservationId = id
                removeStars = stars
            }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.removeRating("reservation1")
        ).performClick()

        composeRule.onNodeWithText(
            AdminCampsitesText.REMOVE_RATING_MESSAGE
        ).assertIsDisplayed()

        composeRule.onNode(
            hasText("Remove") and hasAnyAncestor(isDialog())
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp1", campsiteId)
            assertEquals("reservation1", reservationId)
            assertTrue(removeStars)
        }
    }

    @Test
    fun flagCampsite() {
        var flaggedId = ""
        var flagged = false

        showScreen(
            items = listOf(approved),
            onFlagChange = { campsite, value ->
                flaggedId = campsite.id
                flagged = value
            }
        )

        openCampsite("camp1")

        composeRule.onNodeWithTag(
            AdminCampsitesTags.flag("camp1")
        ).performClick()

        composeRule.runOnIdle {
            assertEquals("camp1", flaggedId)
            assertTrue(flagged)
        }
    }

    @Test
    fun backButtonWorks() {
        var backClicked = false

        showScreen(onBack = { backClicked = true })

        composeRule.onNodeWithTag(
            AdminCampsitesTags.BACK
        ).performClick()

        composeRule.runOnIdle {
            assertTrue(backClicked)
        }
    }
}