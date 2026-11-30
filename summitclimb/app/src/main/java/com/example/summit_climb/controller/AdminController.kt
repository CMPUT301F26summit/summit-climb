package com.example.summit_climb.controller

import com.example.summit_climb.data.AdminProfilesRepository
import com.example.summit_climb.data.CampsiteRepository
import com.example.summit_climb.data.UserRepository
import com.example.summit_climb.model.AdminProfileView
import com.example.summit_climb.model.Campsite
import com.example.summit_climb.model.ListingStatus
import com.example.summit_climb.model.User
import com.example.summit_climb.model.UserRole
import com.example.summit_climb.ui.admin.AdminBookingView
import com.example.summit_climb.ui.admin.AdminCampsiteView
import com.google.firebase.auth.FirebaseAuth

/**
 * Admin controller. Admin screens call this class instead of repositories directly.
 *
 * @param repository: reads and writes the profiles in Firestore.
 * @param campsiteRepository: reads and writes the campsites in Firestore.
 * @param userRepository: loads the signed-in user (to check the ADMIN role) and deletes users.
 * @param currentUserId: returns the id of the user, or null if nobody is signed in.
 */
class AdminController(
    private val repository: AdminProfilesRepository = AdminProfilesRepository(),
    private val campsiteRepository: CampsiteRepository = CampsiteRepository(),
    private val userRepository: UserRepository = UserRepository(),
    private val currentUserId: () -> String? = { FirebaseAuth.getInstance().currentUser?.uid }
) {

    // Admin check

    /**
     * Checks that the current user has the ADMIN role.
     *
     * @param onResult: true if the user is an admin, otherwise false.
     */
    fun checkAdmin(onResult: (Boolean) -> Unit) {
        val uid = currentUserId()
        if (uid == null) {
            onResult(false)
            return
        }
        userRepository.getUser(uid) { user ->
            val isAdmin = UserRole.ADMIN in user.roles
            onResult(isAdmin)
        }
    }

    // Flagging

    /**
     * Flags every user and campsite that is missing important information.
     * Called each time an admin logs in
     *
     * @param onDone: called with how many users and campsites were newly flagged.
     * @param onError: called if the check could not finish.
     */
    fun runFlagging(
        onDone: (AdminFlagging.FlagResult) -> Unit = {},
        onError: (Exception) -> Unit = {}
    ) {
        val flagging = AdminFlagging(repository, campsiteRepository)
        flagging.runChecks(onDone, onError)
    }

    // Profiles

    /**
     * Starts updating for all profiles.
     *
     * @param onProfiles: called with the up-to-date list of profiles every time one changes.
     * @param onError: called if the profiles can't be read.
     * @return a function that stops updating.
     */
    fun updateProfiles(
        onProfiles: (List<AdminProfileView>) -> Unit,
        onError: (Exception) -> Unit
    ): () -> Unit = repository.updateChanges(onProfiles, onError)

    /**
     * Deactivates or reactivates an account.
     * An admin can't deactivate their own account, so they can't lock themselves out.
     *
     * @param profile: the profile to change.
     * @param active: to reactivate is set to true, and false for deactivation,
     * or null to show all accounts.
     * @param onFailure: called with [MESSAGE_CANNOT_DEACTIVATE_SELF] if the admin tries to
     * deactivate themselves, or with the Firestore error if the change could not be saved.
     */
    fun setActive(
        profile: AdminProfileView,
        active: Boolean,
        onFailure: (Exception) -> Unit = {}
    ) {
        val isOwnAccount = profile.id == currentUserId()
        if (!active && isOwnAccount) {
            onFailure(IllegalStateException(MESSAGE_CANNOT_DEACTIVATE_SELF))
            return
        }
        repository.setActive(profile.id, active, onFailure)
    }

    /**
     * Flags or unflags a profile for review.
     *
     * @param profile: the profile to update.
     * @param flagged: flagged is true, otherwise unflagged
     * @param onFailure: called if the change could not be saved.
     */
    fun setFlagged(
        profile: AdminProfileView,
        flagged: Boolean,
        onFailure: (Exception) -> Unit = {}
    ) {
        repository.setFlagged(profile.id, flagged, onFailure)
    }

    /**
     * Takes away a user's owner role by deleting every campsite they listed then removes OWNER role.
     * @param profile: owner to remove.
     */
    fun removeOwner(profile: AdminProfileView) {
        campsiteRepository.deleteListing(profile.id)
    }

    /**
     * Deletes a user and everything that belongs to them
     * An admin can't delete their own account from here.
     * @param profile: profile to delete.
     * @param onDone: called with `null` if deleted or the reason it failed.
     */
    fun deleteProfile(
        profile: AdminProfileView,
        onDone: (String?) -> Unit = {}
    ) {
        if (profile.id == currentUserId()) {
            onDone(MESSAGE_CANNOT_DELETE_SELF)
            return
        }

        val user = User(
            userId = profile.id,
            profileImageUrl = profile.profileImageUrl
        )
        userRepository.deleteUser(user) { deleted ->
            if (deleted) {
                onDone(null)
            } else {
                onDone(MESSAGE_DELETE_FAILED)
            }
        }
    }

    /**
     * Keeps one user's bookings up to date, for profile details screen.
     * @return a function that stops updating.
     */
    fun getBookingsForUser(
        userId: String,
        onBookings: (List<AdminBookingView>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): () -> Unit = repository.updateReservation(userId, onBookings, onError)

    /**
     * Keeps one user's listings up to date, for profile details screen.
     * @return a function that stops updating.
     */
    fun getListingsForUser(
        userId: String,
        onListings: (List<AdminCampsiteView>) -> Unit,
        onError: (Exception) -> Unit = {}
    ): () -> Unit = repository.updateListings(userId, onListings, onError)

    //  Campsites

    /**
     * Gets every campsite, whatever its listing status. Updates automatically, because
     * [CampsiteRepository.campsite] is a Compose state list.
     * @return every campsite.
     */
    fun allCampsites(): List<Campsite> {
        return campsiteRepository.campsite
    }

    /**
     * Approves a campsite so entrants can find it. Also used to reactivate a hidden campsite.
     *
     * @param campsite: campsite to approve.
     * @param onDone: called with `true` if saved, `false` if it failed.
     */
    fun approveCampsite(campsite: Campsite, onDone: (Boolean) -> Unit = {}) {
        campsiteRepository.updateListingStatus(
            campsite.id,
            ListingStatus.APPROVED,
            campsite.adminNotes,
            onDone
        )
    }

    /**
     * Deactivates a campsite: it is hidden from entrants but not deleted,
     * so it can be approved again later.
     *
     * @param campsite: campsite to hide.
     * @param onDone: called with `true` if saved, `false` if it failed.
     */
    fun deactivateCampsite(campsite: Campsite, onDone: (Boolean) -> Unit = {}) {
        campsiteRepository.updateListingStatus(
            campsite.id,
            ListingStatus.HIDDEN,
            campsite.adminNotes,
            onDone
        )
    }

    /**
     * Removes a campsite for good (it is deleted with its image).
     *
     * @param campsite: campsite to remove.
     * @param onDone: called with `true` if deleted, `false` if it failed.
     */
    fun removeCampsite(campsite: Campsite, onDone: (Boolean) -> Unit = {}) {
        campsiteRepository.deleteCamp(campsite.id, onDone)
    }

    /**
     * Flags or unflags a campsite for review.
     *
     * @param campsite: campsite to update.
     * @param flagged: `true` to flag, `false` to remove the flag.
     * @param onFailure: called if the change could not be saved.
     */
    fun setCampsiteFlagged(
        campsite: Campsite,
        flagged: Boolean,
        onFailure: (Exception) -> Unit = {}
    ) {
        campsiteRepository.setFlagged(campsite.id, flagged, onFailure)
    }

    /**
     * Removes a campsite review that breaks app policy.
     *
     * @param campsiteId: campsite the review is on.
     * @param reservationId: reservation the review was written for.
     * @param removeStars: `false` clears only the written review, `true` also removes the stars.
     * @param onDone: called with `true` if removed, `false` if the IDs are empty or it failed.
     */
    fun removeReview(
        campsiteId: String,
        reservationId: String,
        removeStars: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (campsiteId.isBlank() || reservationId.isBlank()) {
            onDone(false)
            return
        }
        campsiteRepository.removeReview(campsiteId, reservationId, removeStars, onDone)
    }

    companion object {
        const val MESSAGE_CANNOT_DEACTIVATE_SELF = "You can't deactivate your own account."
        const val MESSAGE_CANNOT_DELETE_SELF = "You can't delete your own account."
        const val MESSAGE_DELETE_FAILED = "Couldn't delete this profile. Please try again."

        /**
         * Searches and filters a list of profiles.
         *
         * @param profiles: the profiles to start from.
         * @param searchText: text to look for in the name or email.
         * @param active: sets true for active accounts only, otherwise false for deactivated only.
         * @param flaggedProfiles: sets true to keep only flagged profiles.
         * @return the profiles that match, sorted by name.
         */
        fun filterProfiles(
            profiles: List<AdminProfileView>,
            searchText: String = "",
            active: Boolean? = null,
            flaggedProfiles: Boolean = false
        ): List<AdminProfileView> {
            val search = searchText.trim()
            val matches = profiles
                .filter { user ->
                    search == "" ||
                            user.name.contains(search, ignoreCase = true) ||
                            user.email.contains(search, ignoreCase = true)
                }
                .filter { user -> active == null || user.activeProfile == active }
                .filter { user -> !flaggedProfiles || user.flagged }

            return matches.sortedBy { it.name.lowercase() }
        }

        /**
         * Searches and filters a list of campsites for Manage Campsites screen.
         *
         * @param campsites: campsites to start from.
         * @param searchText: text to look for. Empty matches every campsite.
         * @param status: listing status to keep or `null` for every status.
         * @param flaggedOnly: `true` to keep only flagged campsites.
         * @return campsites that match sorted by name.
         */
        fun filterCampsites(
            campsites: List<Campsite>,
            searchText: String = "",
            status: ListingStatus? = null,
            flaggedOnly: Boolean = false
        ): List<Campsite> {
            val matches = campsites.filter { campsite ->
                val textMatch = campsite.keywordMatch(searchText) || campsite.locationMatch(searchText)
                val statusMatch = status == null || campsite.listingStatus == status
                val flagMatch = !flaggedOnly || campsite.flagged
                textMatch && statusMatch && flagMatch
            }
            return matches.sortedBy { it.name.lowercase() }
        }
    }
}
