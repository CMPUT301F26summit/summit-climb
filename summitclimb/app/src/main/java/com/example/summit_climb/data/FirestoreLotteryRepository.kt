package com.example.summit_climb.data

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.example.summit_climb.model.Lottery
import com.example.summit_climb.model.LotteryStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.summit_climb.model.WaitlistEntry
import com.example.summit_climb.model.WaitlistResult
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Purpose: saves and loads lotteries using the Firestore "lotteries" collection.
 * Entrants are stored in each lottery's "entries" subcollection (added later).
 * Known problems:
 * It downloads ALL lotteries, then filters on the phone.
 * It starts watching Firestore when created and never stops.
 *
 * @param db: Firestore database used to store lotteries and waitlist entries.
 */

//Firestore version of LotteryRepository.
class FirestoreLotteryRepository(
    private val db: FirebaseFirestore
) : LotteryRepository {

    private val lotteriesRef = db.collection("lotteries")

    // local copy of the lotteries
    private val _lotteries = mutableStateListOf<Lottery>()

    override val lotteries: List<Lottery>
        get() = _lotteries

    // runs once when the repository is created, starts watching Firestore
    init {
        lotteriesRef.addSnapshotListener { snapshot, error ->

            // something went wrong: print the error to Logcat and stop
            if (error != null) {
                Log.e("LotteryRepo", "Listen failed", error)
                return@addSnapshotListener
            }
            // otherwise replace local copy with the newest data from Firestore
            if (snapshot != null) {
                val fresh = snapshot.documents.mapNotNull { document ->
                    document.toObject(Lottery::class.java)
                        ?.copy(id = document.id)
                }

                _lotteries.clear()
                _lotteries.addAll(fresh)
            }
        }
    }
    /**
     * Creates a new lottery with a Firestore-generated ID.
     *
     * @param lottery: lottery to save.
     */
    override fun add(lottery: Lottery) {
        val doc = lotteriesRef.document()
        val copy = lottery.copy(id = doc.id)
        if (_lotteries.none { it.id == copy.id }) {
            _lotteries.add(copy)
        }
        doc.set(copy)
    }
    /**
     * Saves the lottery fields that an owner can edit.
     *
     * @param lottery: lottery containing the updated details.
     */
    override fun update(lottery: Lottery) {
        val index = _lotteries.indexOfFirst { it.id == lottery.id }
        if (index != -1) {
            _lotteries[index] = lottery
        } else {
            _lotteries.add(lottery)
        }
        lotteriesRef.document(lottery.id).set(
            lottery,
            SetOptions.mergeFields(
                "campsiteIds",
                "registrationStart",
                "registrationEnd",
                "bookingStart",
                "bookingEnd",
                "winnerCount",
                "waitlistCap"
            )
        )
    }
    /**
     * Retrieves a lottery by its ID.
     *
     * @param lotteryId: ID of the lottery.
     * @return the lottery or null if it is not found.
     */
    override fun get(lotteryId: String): Lottery? =
        _lotteries.find { it.id == lotteryId }

    /**
     * Retrieves lotteries created by an owner.
     *
     * @param ownerId: ID of the campsite owner.
     * @return the owner's lotteries.
     */
    override fun forOwner(ownerId: String): List<Lottery> =
        _lotteries.filter { it.ownerId == ownerId }

    /**
     * Retrieves lotteries that include a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @return lotteries containing the campsite.
     */
    override fun forCampsite(campsiteId: String): List<Lottery> =
        _lotteries.filter { campsiteId in it.campsiteIds }

    /**
     * Updates a lottery's status in Firestore.
     *
     * @param lotteryId: ID of the lottery.
     * @param status: new lottery status.
     */
    override fun setStatus(lotteryId: String, status: LotteryStatus) {
        lotteriesRef.document(lotteryId).update("status", status)
    }

    // ---------- EVERYTHING under this is UNTESTED ----------

    /**
     * Gets the entries subcollection for a lottery.
     *
     * @param lotteryId: ID of the lottery.
     * @return reference to the lottery's entries collection.
     */
    private fun entriesRef(lotteryId: String) =
        lotteriesRef.document(lotteryId).collection("entries")

    /**
     * Adds an entrant to a lottery's waitlist.
     * Uses a transaction to prevent exceeding the waitlist capacity.
     *
     * @param lotteryId: ID of the lottery being joined.
     * @param entrantId: ID of the entrant joining.
     * @param onSuccess: called when the transaction succeeds.
     * @param onFailure: called if the entrant cannot join.
     */
    override fun join(
        lotteryId: String,
        entrantId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val lotteryDoc = lotteriesRef.document(lotteryId)
        val entryDoc = entriesRef(lotteryId).document(entrantId)

        db.runTransaction { transaction ->
            //read everything first (Firestore requires reads before writes)
            val lottery = transaction.get(lotteryDoc).toObject(Lottery::class.java)
                ?: throw stop("Lottery not found")
            val alreadyJoined = transaction.get(entryDoc).exists()

            //check the rules
            if (alreadyJoined) return@runTransaction
            if (!lottery.isRegistrationOpen()) throw stop("Registration is closed")
            val cap = lottery.waitlistCap
            if (cap != null && lottery.entrantCount >= cap) throw stop("Waitlist is full")

            // add the entry and count it
            transaction.set(entryDoc, WaitlistEntry(lotteryId, entrantId, System.currentTimeMillis()))
            transaction.update(lotteryDoc, "entrantCount", lottery.entrantCount + 1)
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                Log.e("LotteryRepo", "Join failed", e)
                onFailure(e)
            }
    }

    /**
     * Removes an entrant from a lottery's waitlist.
     * Updates the entrant count in the same transaction.
     *
     * @param lotteryId: ID of the lottery being left.
     * @param entrantId: ID of the entrant leaving.
     * @param onSuccess: called when the transaction succeeds.
     * @param onFailure: called if the entrant cannot leave.
     */
    override fun leave(
        lotteryId: String,
        entrantId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val lotteryDoc = lotteriesRef.document(lotteryId)
        val entryDoc = entriesRef(lotteryId).document(entrantId)

        db.runTransaction { transaction ->
            val lottery = transaction.get(lotteryDoc).toObject(Lottery::class.java)
                ?: throw stop("Lottery not found")
            val joined = transaction.get(entryDoc).exists()

            if (!joined) throw stop("Not on this waitlist")
            if (!lottery.isRegistrationOpen()) throw stop("Registration is closed")

            transaction.delete(entryDoc)
            transaction.update(lotteryDoc, "entrantCount", maxOf(0, lottery.entrantCount - 1))
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e ->
                Log.e("LotteryRepo", "Leave failed", e)
                onFailure(e)
            }
    }

    /**
     * Listens for changes to a lottery's waitlist.
     *
     * @param lotteryId: ID of the lottery.
     * @param onUpdate: called with the updated waitlist entries.
     * @return a function that stops listening.
     */
    override fun listenToEntries(
        lotteryId: String,
        onUpdate: (List<WaitlistEntry>) -> Unit
    ): () -> Unit {
        val registration = entriesRef(lotteryId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("LotteryRepo", "Entries listen failed", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                onUpdate(snapshot.documents.mapNotNull { it.toObject(WaitlistEntry::class.java) })
            }
        }
        return { registration.remove() }
    }

    /**
     * Retrieves an entrant's waitlist entries across all lotteries.
     *
     * @param entrantId: ID of the entrant.
     * @param onResult: called with the entrant's waitlist entries,
     * or an empty list if loading fails.
     */
    override fun entriesFor(entrantId: String, onResult: (List<WaitlistEntry>) -> Unit) {
        db.collectionGroup("entries")
            .whereEqualTo("entrantId", entrantId)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { it.toObject(WaitlistEntry::class.java) })
            }
            .addOnFailureListener { e ->
                Log.e("LotteryRepo", "Couldn't load entrant's entries", e)
                onResult(emptyList())
            }
    }

    /**
     * Updates the result of an entrant's lottery entry.
     *
     * @param lotteryId: ID of the lottery.
     * @param entrantId: ID of the entrant.
     * @param result: new waitlist result.
     */
    override fun setResult(lotteryId: String, entrantId: String, result: WaitlistResult) {
        entriesRef(lotteryId).document(entrantId).update("result", result)
    }

    /**
     * Creates an exception used to abort a Firestore transaction.
     *
     * @param reason: reason the transaction cannot continue.
     * @return the Firestore exception.
     */
    private fun stop(reason: String) =
        FirebaseFirestoreException(reason, FirebaseFirestoreException.Code.ABORTED)

    /**
     * Loads a lottery's waitlist entries once.
     *
     * @param lotteryId: ID of the lottery.
     * @param onResult: called with the waitlist entries,
     * or an empty list if loading fails.
     */
    override fun getEntries(lotteryId: String, onResult: (List<WaitlistEntry>) -> Unit) {
        entriesRef(lotteryId).get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { it.toObject(WaitlistEntry::class.java) })
            }
            .addOnFailureListener { e ->
                Log.e("LotteryRepo", "Couldn't load entries", e)
                onResult(emptyList())
            }
    }
    /**
     * Claims a lottery draw using a transaction to prevent
     * multiple devices from drawing the same lottery.
     *
     * @param lotteryId: ID of the lottery.
     * @param now: current time in milliseconds.
     * @param onResult: called with true if the draw was claimed,
     * otherwise false.
     */
    override fun claimDraw(lotteryId: String, now: Long, onResult: (Boolean) -> Unit) {
        val lotteryDoc = lotteriesRef.document(lotteryId)

        db.runTransaction { transaction ->
            val lottery = transaction.get(lotteryDoc).toObject(Lottery::class.java)
                ?: return@runTransaction false

            // someone already drew it, or registration hasn't ended yet
            if (lottery.status != LotteryStatus.OPEN || now < lottery.registrationEnd) {
                return@runTransaction false
            }

            transaction.update(lotteryDoc, "status", LotteryStatus.DRAWN)
            true
        }
            .addOnSuccessListener { claimed -> onResult(claimed) }
            .addOnFailureListener { e ->
                Log.e("LotteryRepo", "Couldn't claim draw", e)
                onResult(false)
            }
    }
}
