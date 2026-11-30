package com.example.summit_climb.ui

import com.example.summit_climb.model.Campsite

/**
 * Every navigation route in the app.
 * I think this will reduce crash risk caused by typo in filename
 */
object Routes {
    const val HOME_SCREEN = "homeScreen"

    const val SIGNUP_PAGE = "signUpPage"

    /** Entrant home: the campsite list.*/
    const val CAMPSITE_LIST = "entrantCampsiteList"

    /** The entrant's reservations.*/
    const val MY_RESERVATIONS = "entrantReservations"

    /** The entrant's booking screen for a won lottery. Use [reservation] to build it.*/
    const val RESERVATION = "entrantReservation/{lotteryId}"

    /** The lotteries the entrant joined.*/
    const val MY_LOTTERIES = "entrantLotteries"

    /** The owner's campsites.*/
    const val OWNER_CAMPSITES = "ownerCampsites"

    /** The user's profile. */
    const val PROFILE = "entrantProfile"

    // Entrant screens

    /** Argument name for the campsite ID in every route that has one.*/
    const val CAMPSITE_ID_ARG = "campsiteId"

    /** Route pattern for campsite details, registered in NavHost.*/
    const val CAMPSITE_DETAILS = "entrantCampDetails/{$CAMPSITE_ID_ARG}"

    /** The user's notifications (opened from the bell on the campsite list).*/
    const val NOTIFICATIONS = "entrantNotifs"

    /** The user's private conversations. */
    const val MESSAGES = "messages"

    /** QR code scanner (opened from the scan button on the campsite list).*/
    const val QR_SCANNER = "QRScanner"

    /** Policies & guidelines (opened from the profile screen).*/
    const val POLICIES = "policies"

    // Owner screens

    /** Pattern: owner's view of one campsite.*/
    const val OWNER_CAMPSITE_DETAILS = "ownerCampsiteDetails/{$CAMPSITE_ID_ARG}"

    /** Pattern: edit one existing campsite.*/
    const val OWNER_EDIT_CAMPSITE = "ownerEditCampsite/{$CAMPSITE_ID_ARG}"

    /**
     * Register a NEW campsite. Plain route with no ID, because a campsite that
     * doesn't exist yet has no ID. The (+) button navigates straight to this.
     */
    const val OWNER_REGISTER_CAMPSITE = "ownerRegisterCamp"

    /** Pattern: owner's management menu for one campsite.*/
    const val OWNER_MANAGE_CAMPSITE = "ownerManageCamp/{$CAMPSITE_ID_ARG}"

    /** Pattern: list one campsite in a lottery.*/
    const val OWNER_LIST_LOTTERY = "ownerListLottery/{$CAMPSITE_ID_ARG}"

    /** Pattern: waitlist of one campsite (opened from the manage menu).*/
    const val OWNER_WAITLIST = "ownerWaitlist/{$CAMPSITE_ID_ARG}"

    /** Owner's active reservations (opened from the manage menu).*/
    const val OWNER_ACTIVE_RESERVATIONS = "ownerActiveReserve/{$CAMPSITE_ID_ARG}"

    /** Owner's details for one reservation. */
    const val OWNER_RESERVATION_DETAILS = "ownerReservationDetails/{reservationId}"

    /** Notifications the owner has sent (opened from the manage menu).*/
    const val OWNER_SENT_NOTIFICATIONS = "ownerSentNotifications/{$CAMPSITE_ID_ARG}"

    /** Owner's QR code screen (opened from the manage menu).*/
    const val MANAGE_QR_CODE = "manageQRCode/{$CAMPSITE_ID_ARG}"

    // Admin screens
    const val ADMIN_DASHBOARD = "adminDashboard"
    const val ADMIN_CAMPSITES = "adminCampsites"
    const val ADMIN_PROFILES = "adminProfiles"
    const val ADMIN_LOGS = "adminLogs"

    const val ADMIN_PROFILE_DETAILS = "adminProfileDetails/{profileId}"

    /**
     * Builds the route to a user's profile details for admin review.
     *
     * @param profileId: ID of the selected user profile.
     * @return the profile details route.
     */
    fun adminProfileDetails(profileId: String): String {
        return "adminProfileDetails/$profileId"
    }

    const val CONVERSATION = "conversation/{campsiteId}/{recipientId}"


    /**
     * Route to the booking screen for a won lottery.
     */
    fun reservation(lotteryId: String): String {
        return RESERVATION.replace("{lotteryId}", lotteryId)
    }

    /**
     * Builds the route that opens one campsite's details.
     * @param campsiteId: ID of the campsite to show.
     * @return for example `"entrantCampDetails/abc123"`.
     */
    fun campsiteDetails(campsiteId: String): String {
        return "entrantCampDetails/$campsiteId"
    }

    /**
     * Builds the route to the owner's campsite details.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the campsite details route.
     */
    fun ownerCampsiteDetails(campsiteId: String): String {
        return OWNER_CAMPSITE_DETAILS.replace("{$CAMPSITE_ID_ARG}", campsiteId)
    }

    /**
     * Builds the route to edit a campsite.
     *
     * @param campsiteId: ID of the campsite to edit.
     * @return the campsite editing route.
     */
    fun ownerEditCampsite(campsiteId: String): String {
        return OWNER_EDIT_CAMPSITE.replace("{$CAMPSITE_ID_ARG}", campsiteId)
    }

    /**
     * Builds the route to the campsite management menu.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the campsite management route.
     */
    fun ownerManageCampsite(campsiteId: String): String {
        return OWNER_MANAGE_CAMPSITE.replace("{$CAMPSITE_ID_ARG}", campsiteId)
    }

    /**
     * Builds the route to create or edit a campsite lottery.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the lottery creation route.
     */
    fun ownerListLottery(campsiteId: String): String {
        return OWNER_LIST_LOTTERY.replace("{$CAMPSITE_ID_ARG}", campsiteId)
    }

    /**
     * Builds the route to a campsite's waitlist.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the waitlist route.
     */
    fun ownerWaitlist(campsiteId: String): String {
        return OWNER_WAITLIST.replace("{$CAMPSITE_ID_ARG}", campsiteId)
    }

    /**
     * Builds the route to the owner's reservations screen.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the reservations route.
     */
    fun ownerActiveReservations(campsiteId: String): String {
        return OWNER_ACTIVE_RESERVATIONS.replace(
            "{$CAMPSITE_ID_ARG}",
            campsiteId
        )
    }

    /**
     * Builds the route to an individual reservation's details.
     *
     * @param reservationId: ID of the selected reservation.
     * @return the reservation details route.
     */
    fun ownerReservationDetails(reservationId: String): String {
        return OWNER_RESERVATION_DETAILS.replace(
            "{reservationId}",
            reservationId
        )
    }

    /**
     * Builds the route to the owner's sent notifications.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the sent notifications route.
     */
    fun ownerSentNotifications(campsiteId: String): String {
        return OWNER_SENT_NOTIFICATIONS.replace(
            "{$CAMPSITE_ID_ARG}",
            campsiteId
        )
    }
    /**
     * Builds the route to a campsite's QR code screen.
     *
     * @param campsiteId: ID of the selected campsite.
     * @return the QR code management route.
     */
    fun manageQRCode(campsiteId: String): String {
        return MANAGE_QR_CODE.replace(
            "{$CAMPSITE_ID_ARG}",
            campsiteId
        )
    }

    /**
     * Builds the route to a conversation using encoded IDs.
     *
     * @param campsiteId: ID of the campsite associated with the conversation.
     * @param recipientId: ID of the other user in the conversation.
     * @return the conversation route.
     */
    fun conversation(
        campsiteId: String,
        recipientId: String
    ): String {
        return "conversation/${android.net.Uri.encode(campsiteId)}/${android.net.Uri.encode(recipientId)}"
    }

}