package com.example.summit_climb.controller

import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Purpose: unit tests for the flagging rules in [AdminFlagging].
*/
class AdminFlaggingTest {

    /** campsite with everything filled. */
    private val completeCampsite = Campsite(
        id = "c1",
        name = "Cedar Valley",
        location = "Banff, AB",
        latitude = 51.17,
        longitude = -115.57,
        price = 40.0,
        promoImageUrl = "https://example.com/c1.jpg",
        availableDates = listOf("2026-12-01")
    )

    // users

    @Test
    fun userFlagReasons_completeProfile_isEmpty() {
        val reasons = AdminFlagging.userFlagReasons("Alex", "alex@example.com", "7801234567")

        assertTrue(reasons.isEmpty())
    }

    @Test
    fun userFlagReasons_noName_givesNoName() {
        val reasons = AdminFlagging.userFlagReasons("", "alex@example.com", "7801234567")

        assertEquals(listOf(AdminFlagging.NO_NAME), reasons)
    }

    @Test
    fun userFlagReasons_onlySpaces_countsAsMissing() {
        val reasons = AdminFlagging.userFlagReasons("Alex", "   ", "7801234567")

        assertEquals(listOf(AdminFlagging.NO_EMAIL), reasons)
    }

    @Test
    fun userFlagReasons_newUser_givesAllThreeReasonsInOrder() {
        // a user who just opened app only has an ID
        val reasons = AdminFlagging.userFlagReasons(User(userId = "u1"))

        assertEquals(
            listOf(AdminFlagging.NO_NAME, AdminFlagging.NO_EMAIL, AdminFlagging.NO_PHONE),
            reasons
        )
    }

    @Test
    fun usersToFlag_keepsIncompleteUsersThatAreNotFlaggedYet() {
        val complete = User(userId = "u1", name = "Alex", email = "a@x.com", phoneNumber = "7801234567")
        val noPhone = User(userId = "u2", name = "Sam", email = "s@x.com")
        val alreadyFlagged = User(userId = "u3", flagged = true)

        val result = AdminFlagging.usersToFlag(listOf(complete, noPhone, alreadyFlagged))

        assertEquals(listOf("u2"), result.map { it.userId })
    }

    // campsites

    @Test
    fun campsiteFlagReasons_completeCampsite_isEmpty() {
        assertTrue(AdminFlagging.campsiteFlagReasons(completeCampsite).isEmpty())
    }

    @Test
    fun campsiteFlagReasons_noImage_givesNoImage() {
        val campsite = completeCampsite.copy(promoImageUrl = "")

        assertEquals(listOf(AdminFlagging.NO_IMAGE), AdminFlagging.campsiteFlagReasons(campsite))
    }

    @Test
    fun campsiteFlagReasons_noLocationText_givesNoLocation() {
        val campsite = completeCampsite.copy(location = "")

        assertEquals(listOf(AdminFlagging.NO_LOCATION), AdminFlagging.campsiteFlagReasons(campsite))
    }

    @Test
    fun campsiteFlagReasons_noMapPin_givesNoLocation() {
        val campsite = completeCampsite.copy(latitude = 0.0, longitude = 0.0)

        assertEquals(listOf(AdminFlagging.NO_LOCATION), AdminFlagging.campsiteFlagReasons(campsite))
    }

    @Test
    fun campsiteFlagReasons_freeCampsite_givesNoPrice() {
        val campsite = completeCampsite.copy(price = 0.0)

        assertEquals(listOf(AdminFlagging.NO_PRICE), AdminFlagging.campsiteFlagReasons(campsite))
    }

    @Test
    fun campsiteFlagReasons_noDates_givesNoAvailableDates() {
        val campsite = completeCampsite.copy(availableDates = emptyList())

        assertEquals(listOf(AdminFlagging.NO_DATES), AdminFlagging.campsiteFlagReasons(campsite))
    }

    @Test
    fun campsiteFlagReasons_emptyCampsite_givesAllFourReasonsInOrder() {
        val reasons = AdminFlagging.campsiteFlagReasons(Campsite(id = "empty"))

        assertEquals(
            listOf(
                AdminFlagging.NO_IMAGE,
                AdminFlagging.NO_LOCATION,
                AdminFlagging.NO_PRICE,
                AdminFlagging.NO_DATES
            ),
            reasons
        )
    }

    @Test
    fun campsitesToFlag_keepsIncompleteCampsitesThatAreNotFlaggedYet() {
        val noDates = completeCampsite.copy(id = "c2", availableDates = emptyList())
        val alreadyFlagged = completeCampsite.copy(id = "c3", price = 0.0, flagged = true)

        val result = AdminFlagging.campsitesToFlag(listOf(completeCampsite, noDates, alreadyFlagged))

        assertEquals(listOf("c2"), result.map { it.id })
    }
}
