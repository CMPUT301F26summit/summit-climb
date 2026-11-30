package com.example.summit_climb.model

import org.junit.Assert.*
import org.junit.Test

/**
 * Purpose: Tests the user model and profile validation.
 *
 * Verifies personal information, default account settings
 * and support for multiple user roles.
 *
 * AI Reference: OpenAI, ChatGPT,
 * Subject: Generating unit tests for user profile
 * validation, default account properties and user roles.
 * Date: 2026-11-30.
 *
 * AI assistance applies to the entire test class.
 */
class UserTest {

    @Test
    fun newUserDefaultsToEntrant() {
        val user = User()

        assertEquals(listOf(UserRole.ENTRANT), user.roles)
    }

    @Test
    fun newUserAccountIsActive() {
        val user = User()

        assertEquals(AccountStatus.ACTIVE, user.accountStatus)
    }

    @Test
    fun notificationsEnabledByDefault() {
        val user = User()

        assertFalse(user.notificationsOptedOut)
    }

    @Test
    fun newUserIsNotFlagged() {
        val user = User()

        assertFalse(user.flagged)
    }

    @Test
    fun newUserHasNoProfileImage() {
        val user = User()

        assertEquals("", user.profileImageUrl)
    }

    @Test
    fun validNameAccepted() {
        val user = User(name = "Alex Smith")

        assertTrue(user.validName())
    }

    @Test
    fun emptyNameRejected() {
        val user = User(name = "")

        assertFalse(user.validName())
    }

    @Test
    fun blankNameRejected() {
        val user = User(name = "   ")

        assertFalse(user.validName())
    }

    @Test
    fun validEmailAccepted() {
        val user = User(email = "alex@example.com")

        assertTrue(user.validEmail())
    }

    @Test
    fun emailWithoutAtSymbolRejected() {
        val user = User(email = "alexexample.com")

        assertFalse(user.validEmail())
    }

    @Test
    fun emailWithoutDomainRejected() {
        val user = User(email = "alex@")

        assertFalse(user.validEmail())
    }

    @Test
    fun emailWithSpacesRejected() {
        val user = User(email = "alex smith@example.com")

        assertFalse(user.validEmail())
    }

    @Test
    fun emailWithSurroundingSpacesAccepted() {
        val user = User(email = " alex@example.com ")

        assertTrue(user.validEmail())
    }

    @Test
    fun validPhoneNumberAccepted() {
        val user = User(phoneNumber = "7805551234")

        assertTrue(user.validPhone())
    }

    @Test
    fun emptyPhoneNumberAccepted() {
        val user = User(phoneNumber = "")

        assertTrue(user.validPhone())
    }

    @Test
    fun shortPhoneNumberRejected() {
        val user = User(phoneNumber = "12345")

        assertFalse(user.validPhone())
    }

    @Test
    fun longPhoneNumberRejected() {
        val user = User(phoneNumber = "12345678901")

        assertFalse(user.validPhone())
    }

    @Test
    fun phoneNumberWithLettersRejected() {
        val user = User(phoneNumber = "780555ABCD")

        assertFalse(user.validPhone())
    }

    @Test
    fun completeValidProfileAccepted() {
        val user = User(
            name = "Alex Smith",
            email = "alex@example.com",
            phoneNumber = "7805551234"
        )

        assertTrue(user.validProfile())
    }

    @Test
    fun profileWithoutOptionalPhoneAccepted() {
        val user = User(
            name = "Alex Smith",
            email = "alex@example.com"
        )

        assertTrue(user.validProfile())
    }

    @Test
    fun profileWithInvalidNameRejected() {
        val user = User(
            name = "",
            email = "alex@example.com",
            phoneNumber = "7805551234"
        )

        assertFalse(user.validProfile())
    }

    @Test
    fun profileWithInvalidEmailRejected() {
        val user = User(
            name = "Alex Smith",
            email = "invalid",
            phoneNumber = "7805551234"
        )

        assertFalse(user.validProfile())
    }

    @Test
    fun profileWithInvalidPhoneRejected() {
        val user = User(
            name = "Alex Smith",
            email = "alex@example.com",
            phoneNumber = "123"
        )

        assertFalse(user.validProfile())
    }

    @Test
    fun userCanHaveMultipleRoles() {
        val user = User(
            roles = listOf(
                UserRole.ENTRANT,
                UserRole.OWNER,
                UserRole.ADMIN
            )
        )

        assertEquals(3, user.roles.size)
        assertTrue(user.roles.contains(UserRole.ENTRANT))
        assertTrue(user.roles.contains(UserRole.OWNER))
        assertTrue(user.roles.contains(UserRole.ADMIN))
    }
}