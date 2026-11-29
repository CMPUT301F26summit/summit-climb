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

    /** creates a new lottery. Firestore makes the ID */
    override fun add(lottery: Lottery) {
        val doc = lotteriesRef.document()
        val copy = lottery.copy(id = doc.id)
        if (_lotteries.none { it.id == copy.id }) {
            _lotteries.add(copy)
        }
        doc.set(copy)
    }

    /** saves only the fields an owner can edit */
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

    /** one lottery by its ID */
    override fun get(lotteryId: String): Lottery? =
        _lotteries.find { it.id == lotteryId }

    /** lotteries created by this owner */
    override fun forOwner(ownerId: String): List<Lottery> =
        _lotteries.filter { it.ownerId == ownerId }

    /** lotteries that include this campsite */
    override fun forCampsite(campsiteId: String): List<Lottery> =
        _lotteries.filter { campsiteId in it.campsiteIds }

    //changes the lottery's stage
    override fun setStatus(lotteryId: String, status: LotteryStatus) {
        lotteriesRef.document(lotteryId).update("status", status)
    }

    // ---------- EVERYTHING under this is UNTESTED ----------

    // Where one lottery's entries live: lotteries/{lotteryId}/entries */
    private fun entriesRef(lotteryId: String) =
        lotteriesRef.document(lotteryId).collection("entries")

    // Joins in a transaction so two people can't take the last spot at the same time */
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

    //leaves in a transaction so entrantCount always matches the real number of entries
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

    // live waitlist for one lottery, call the returned function to stop listening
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

    // all of one entrant's entries, across every lottery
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

    // marks one entry WON, LOST, DECLINED or RESERVED
    override fun setResult(lotteryId: String, entrantId: String, result: WaitlistResult) {
        entriesRef(lotteryId).document(entrantId).update("result", result)
    }

    // makes the error a transaction throws to cancel itself, its message reaches onFailure
    private fun stop(reason: String) =
        FirebaseFirestoreException(reason, FirebaseFirestoreException.Code.ABORTED)

    // reads one lottery's waitlist once, used by the draw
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

    // claims the draw in a transaction so only one phone ever runs it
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
