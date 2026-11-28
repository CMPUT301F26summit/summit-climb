package com.example.summit_climb.controller

import com.example.summit_climb.data.AdminProfilesRepository
import com.example.summit_climb.data.CampsiteRepository
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.User

/**
 * Purpose: finds users and campsites that are missing information and flags them
 * so admin can review them and decide whether to deactivate them.
 * [runChecks] is called every time admin logs in
 *
 * A user is flagged if they have no name, no email or no phone number.
 * A campsite is flagged if it has no image, no location, no price or no available dates.
 *
 * @param profilesRepository: loads every user and saves a user's flag.
 * @param campsiteRepository: loads every campsite and saves a campsite's flag.
 */
class AdminFlagging(
    private val profilesRepository: AdminProfilesRepository,
    private val campsiteRepository: CampsiteRepository
) {

    /**
     * How many users and campsites one check flagged.
     *
     * @property usersFlagged: users that were newly flagged by this check.
     * @property campsitesFlagged: campsites that were newly flagged by this check.
     */
    data class FlagResult(
        val usersFlagged: Int,
        val campsitesFlagged: Int
    )

    /**
     * Goes through every user and campsite and flags the ones that break the rules.
     * Users and campsites that are already flagged are skipped
     *
     * @param onDone: called once flagging is done with how many were flagged.
     * @param onError: called if the users or campsites can't be loaded or a flag can't be saved.
     */
    fun runChecks(
        onDone: (FlagResult) -> Unit = {},
        onError: (Exception) -> Unit = {}
    ) {
        // users
        profilesRepository.loadAllUsers(
            onResult = { users ->
                val usersToFlag = usersToFlag(users)
                for (user in usersToFlag) {
                    profilesRepository.setFlagged(user.userId, true, onError)
                }

                // campsites
                campsiteRepository.loadAllCampsites(
                    onResult = { campsites ->
                        val campsitesToFlag = campsitesToFlag(campsites)
                        for (campsite in campsitesToFlag) {
                            campsiteRepository.setFlagged(campsite.id, true, onError)
                        }

                        // report
                        val result = FlagResult(
                            usersFlagged = usersToFlag.size,
                            campsitesFlagged = campsitesToFlag.size
                        )
                        onDone(result)
                    },
                    onError = onError
                )
            },
            onError = onError
        )
    }

    companion object {
        // Reasons shown to the admin.
        const val NO_NAME = "No name"
        const val NO_EMAIL = "No email"
        const val NO_PHONE = "No phone number"

        const val NO_IMAGE = "No image"
        const val NO_LOCATION = "No location"
        const val NO_PRICE = "No price"
        const val NO_DATES = "No available dates"

        /**
         * Lists what a user's profile is missing.
         *
         * @param name: user's name.
         * @param email: user's email.
         * @param phone: user's phone number.
         * @return reasons to flag user
         */
        fun userFlagReasons(name: String, email: String, phone: String): List<String> {
            val reasons = mutableListOf<String>()
            if (name.isBlank()) {
                reasons.add(NO_NAME)
            }
            if (email.isBlank()) {
                reasons.add(NO_EMAIL)
            }
            if (phone.isBlank()) {
                reasons.add(NO_PHONE)
            }
            return reasons
        }

        /**
         * Lists what a user's profile is missing.
         * @param user: user to check.
         * @return reasons to flag the user
         */
        fun userFlagReasons(user: User): List<String> {
            return userFlagReasons(user.name, user.email, user.phoneNumber)
        }

        /**
         * Lists what a campsite listing is missing.
         * @param campsite: campsite to check.
         * @return reasons to flag the campsite
         */
        fun campsiteFlagReasons(campsite: Campsite): List<String> {
            val reasons = mutableListOf<String>()

            if (campsite.promoImageUrl.isBlank()) {
                reasons.add(NO_IMAGE)
            }

            val noLocationText = campsite.location.isBlank()
            val noMapPin = campsite.latitude == 0.0 && campsite.longitude == 0.0
            if (noLocationText || noMapPin) {
                reasons.add(NO_LOCATION)
            }

            if (campsite.price <= 0.0) {
                reasons.add(NO_PRICE)
            }

            if (campsite.availableDates.isEmpty()) {
                reasons.add(NO_DATES)
            }

            return reasons
        }

        /**
         * Picks users that should be flagged now: they break a rule and are not flagged yet.
         * @param users: every user.
         * @return  users to flag.
         */
        fun usersToFlag(users: List<User>): List<User> {
            return users.filter { user ->
                val breaksRule = userFlagReasons(user).isNotEmpty()
                breaksRule && !user.flagged
            }
        }

        /**
         * Picks campsites that should be flagged now:they break a rule and are not flagged yet
         * @param campsites: every campsite.
         * @return  campsites to flag.
         */
        fun campsitesToFlag(campsites: List<Campsite>): List<Campsite> {
            return campsites.filter { campsite ->
                val breaksRule = campsiteFlagReasons(campsite).isNotEmpty()
                breaksRule && !campsite.flagged
            }
        }
    }
}
