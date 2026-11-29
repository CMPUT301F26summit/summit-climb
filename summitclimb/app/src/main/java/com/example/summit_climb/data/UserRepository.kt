package com.example.summit_climb.data

import androidx.compose.runtime.mutableStateListOf
import com.example.summit_climb.model.AccountStatus
import com.example.summit_climb.model.User
import com.google.firebase.firestore.FirebaseFirestore
import com.example.summit_climb.service.ImageService
import android.util.Log
import com.example.summit_climb.model.UserRole
import com.google.firebase.firestore.FieldValue

/**
 * Handles the Firestore operations for user profiles.
 * Firestore stores users in a `users` collection.
 * Each document's ID is the user's device based User.userId.
 * A snapshot listener keeps users up to date for the admin screens.
 *
 * @param db: the Firestore database to read from and write to.
 * @constructor Connects to the `users` collection and starts listening for changes.
 */
class UserRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val userRef = db.collection("users")

    //private val imageService = ImageService()
    private val _users = mutableStateListOf<User>()


    // Every user in Firestore. Updates automatically. Used by the admin screens.
    val users: List<User> = _users

    init {
        userRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            _users.clear()

            snapshot?.documents?.forEach { document ->
                val user = document.toObject(User::class.java)
                if (user != null) {
                    user.userId = document.id
                    _users.add(user)
                }
            }
        }
    }

    /**
     * Gets the user for this device or creates a new one on first launch.
     * A new user only has User.userId set and the default UserRole.ENTRANT role.
     * @param deviceId:  device based ID
     * @param onResult: called with the existing or newly created user.
     */
    fun getUser(
        deviceId: String,
        onResult: (User) -> Unit
    ) {
        userRef.document(deviceId).get()
            .addOnSuccessListener { document ->
                val exist = document.toObject(User::class.java)
                if (exist != null) {
                    if (exist.userId != deviceId) {
                        exist.userId = deviceId
                        userRef.document(deviceId).update("userId", deviceId)
                    }
                    // User already exists, check if they should also be an owner
                    db.collection("campsites")
                        .whereEqualTo("ownerId", deviceId)
                        .whereEqualTo("listingStatus", "APPROVED")
                        .get()
                        .addOnSuccessListener { snapshot ->
                            if (!snapshot.isEmpty && !exist.roles.contains(UserRole.OWNER)) {
                                addOwnerRole(deviceId)
                                exist.roles = exist.roles + UserRole.OWNER
                            }
                            onResult(exist)
                        }
                        .addOnFailureListener { onResult(exist) }
                } else {
                    val newUser = User(userId = deviceId)
                    userRef.document(deviceId).set(newUser)
                        .addOnSuccessListener { onResult(newUser) }
                        .addOnFailureListener { onResult(newUser) }
                }
            }
            .addOnFailureListener { error ->
                Log.e("UserRepository", "Failed to get user from Firestore, falling back to default user", error)
                val fallbackUser = User(userId = deviceId)
                onResult(fallbackUser)
            }
    }

    /**
     * Saves profile changes by replacing the stored profile with user
     * @param user: user with the changes.
     */
    fun saveProfile(
        user: User
    ) {
        userRef.document(user.userId).set(user)
    }

    /**
     * Clears the profile image URL for a user.
     *
     * @param userId: user whose profile image should be removed.
     * @param onDone: called with true if the Firestore update succeeds.
     */
    fun removeProfileImage(
        userId: String,
        onDone: (Boolean) -> Unit
    ) {
        if (userId.isBlank()) {
            onDone(false)
            return
        }

        userRef.document(userId)
            .update("profileImageUrl", "")
            .addOnSuccessListener {
                onDone(true)
            }
            .addOnFailureListener { error ->
                Log.e("UserRepository", "Failed to remove profile image", error)
                onDone(false)
            }
    }

    /**
     * Saves the user's notification opt out setting.
     * @param userId: user to update.
     * @param optOut: `true` to stop notifications, `false` to receive them.
     */
    fun updateNotificationOpt(
        userId: String,
        optOut: Boolean
    ) {
        userRef.document(userId).update("notificationsOptedOut", optOut)
    }

    /**
     * Deletes the user and everything that belongs to them.
     * Entrants use this to delete their own profile. Admins can use it to remove a user.
     *
     * @param user: user to be deleted.
     * @param onDone: called with `true` once the user document is deleted, `false` if it failed.
     */
    fun deleteUser(user: User, onDone: (Boolean) -> Unit = {}) {
        val userId = user.userId
        if (userId.isBlank()) {
            onDone(false)
            return
        }

        removeFromWaitlists(userId)
        deleteOwnedCampsites(userId)
        deleteOwnedLotteries(userId)
        deleteReservations(userId)
        ImageService().delete(user.profileImageUrl)

        userRef.document(userId).delete()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { error ->
                Log.e("DeleteUser", "Failed to delete user $userId", error)
                onDone(false)
            }
    }

    /**
     * Deletes the user's entry from every lottery waitlist and lowers that lottery's
     * entrantCount by one. Works even after registration has closed
     * @param userId: user being deleted.
     */
    private fun removeFromWaitlists(userId: String) {
        db.collectionGroup("entries")
            .whereEqualTo("entrantId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                for (entryDoc in snapshot.documents) {
                    // entries live at lotteries/{lotteryId}/entries/{entrantId}
                    val lotteryDoc = entryDoc.reference.parent.parent

                    entryDoc.reference.delete()
                    lotteryDoc?.update("entrantCount", FieldValue.increment(-1L))
                }
            }
            .addOnFailureListener { error ->
                Log.e("DeleteUser", "Couldn't remove $userId from waitlists", error)
            }
    }

    /**
     * Deletes every campsite user owns with its promo image.
     * @param userId: user being deleted.
     */
    private fun deleteOwnedCampsites(userId: String) {
        val imageService = ImageService()
        db.collection("campsites")
            .whereEqualTo("ownerId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                for (campsiteDoc in snapshot.documents) {
                    val imageUrl = campsiteDoc.getString("promoImageUrl") ?: ""
                    imageService.delete(imageUrl)
                    campsiteDoc.reference.delete()
                }
            }
            .addOnFailureListener { error ->
                Log.e("DeleteUser", "Couldn't delete campsites of $userId", error)
            }
    }

    /**
     * Deletes every lottery the user runs as an owner.
     * @param userId: user being deleted.
     */
    private fun deleteOwnedLotteries(userId: String) {
        db.collection("lotteries")
            .whereEqualTo("ownerId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                for (lotteryDoc in snapshot.documents) {
                    lotteryDoc.reference.delete()
                }
            }
            .addOnFailureListener { error ->
                Log.e("DeleteUser", "Couldn't delete lotteries of $userId", error)
            }
    }

    /**
     * Deletes every reservation the user made.
     * @param userId: user being deleted.
     */
    private fun deleteReservations(userId: String) {
        db.collection("reservations")
            .whereEqualTo("entrantId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                for (reservationDoc in snapshot.documents) {
                    reservationDoc.reference.delete()
                }
            }
            .addOnFailureListener { error ->
                Log.e("DeleteUser", "Couldn't delete reservations of $userId", error)
            }
    }

    /**
     * Gets all users, searched by name, email and filtered by account status. For admins.
     * Example: `searchUsers("alex", AccountStatus.ACTIVE)`
     * returns active users whose name or email contains "alex".
     *
     * @param searchText: text the name or email must contain. Not case sensitive.
     * @param status: account status to keep or `null` to keep every status.
     * @return the matching users.
     */
    fun searchUsers(
        searchText: String,
        status: AccountStatus?
    ): List<User> {
        return _users.filter { user ->
            val nameMatch = user.name.contains(searchText.trim(), ignoreCase = true)
            val emailMatch = user.email.contains(searchText.trim(), ignoreCase = true)
            val statusMatch = status == null || user.accountStatus == status
            (nameMatch || emailMatch) && statusMatch
        }
    }

    /**
     * Changes a user's account status, for example to deactivate them. For admins.
     * @param userId: the user to update.
     * @param status: the new account status.
     */
    fun updateStatus(
        userId: String,
        status: AccountStatus
    ) {
        userRef.document(userId).update("accountStatus", status.name)
    }

    /**
     * Adds the owner role to a user when the campsite has been approved.
     * Does nothing if they are already an owner.
     * @param userId: user to update role.
     */
    fun addOwnerRole(userId: String) {
        userRef.document(userId)
            .update("roles", FieldValue.arrayUnion(UserRole.OWNER.name))
            .addOnFailureListener { Log.e("OwnerRole", "failed to add $userId", it) }
    }

    /**
     * Removes the owner role if the user has no approved campsites.
     * @param userId: user to update role.
     */
    fun removeOwnerRole(userId: String) {
        userRef.document(userId)
            .update("roles", FieldValue.arrayRemove(UserRole.OWNER.name))
            .addOnFailureListener { Log.e("OwnerRole", "failed to remove owner role", it) }
    }
}