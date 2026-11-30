package com.example.summit_climb.data

import com.example.summit_climb.model.Lottery
import com.example.summit_climb.model.LotteryStatus
import com.example.summit_climb.model.WaitlistEntry
import com.example.summit_climb.model.WaitlistResult

/**
 * Purpose: Defines the operations for managing lotteries
 * and their waitlist entries.
 *
 * Allows different repository implementations for Firestore
 * and testing.
 */
interface LotteryRepository {

    /**
     * List of currently loaded lotteries.
     */
    val lotteries: List<Lottery>

    /**
     * Creates a new lottery in Firestore.
     * Firestore makes the ID
     *
     * @param lottery: lottery to save
     * */
    fun add(lottery: Lottery)

    /**
     * Saves an owner's edits to a lottery.
     *
     * @param lottery: lottery containing the updated details.
     */
    fun update(lottery: Lottery)

    /**
     * Retrieves a lottery by its ID.
     *
     * @param lotteryId: ID of the lottery.
     * @return the lottery or null if it is not found.
     */
    fun get(lotteryId: String): Lottery?

    /**
     * Retrieves lotteries created by an owner.
     *
     * @param ownerId: ID of the owner.
     * @return the owner's lotteries.
     */
    fun forOwner(ownerId: String): List<Lottery>

    /**
     * Retrieves lotteries that include a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @return lotteries containing the campsite.
     */
    fun forCampsite(campsiteId: String): List<Lottery>

    /**
     * Updates a lottery's status.
     *
     * @param lotteryId: ID of the lottery.
     * @param status: new lottery status.
     */
    fun setStatus(lotteryId: String, status: LotteryStatus)

    /**
     * Adds an entrant to a lottery's waitlist.
     *
     * @param lotteryId: ID of the lottery.
     * @param entrantId: ID of the entrant joining.
     * @param onSuccess: called when joining succeeds.
     * @param onFailure: called if joining fails.
     */
    fun join(lotteryId: String, entrantId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit)

    /**
     * Removes an entrant from a lottery's waitlist.
     *
     * @param lotteryId: ID of the lottery.
     * @param entrantId: ID of the entrant leaving.
     * @param onSuccess: called when leaving succeeds.
     * @param onFailure: called if leaving fails.
     */
    fun leave(lotteryId: String, entrantId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit)

    /**
     * Listens for changes to a lottery's waitlist.
     *
     * @param lotteryId: ID of the lottery.
     * @param onUpdate: called with the updated waitlist entries.
     * @return a function that stops listening.
     */
    fun listenToEntries(lotteryId: String, onUpdate: (List<WaitlistEntry>) -> Unit): () -> Unit

    /**
     * Retrieves all waitlist entries belonging to an entrant.
     *
     * @param entrantId: ID of the entrant.
     * @param onResult: called with the entrant's waitlist entries.
     */
    fun entriesFor(entrantId: String, onResult: (List<WaitlistEntry>) -> Unit)

    /**
     * Updates an entrant's lottery result.
     *
     * @param lotteryId: ID of the lottery.
     * @param entrantId: ID of the entrant.
     * @param result: new waitlist result.
     */
    fun setResult(lotteryId: String, entrantId: String, result: WaitlistResult)

    /**
     * Loads a lottery's waitlist entries once.
     *
     * @param lotteryId: ID of the lottery.
     * @param onResult: called with the waitlist entries.
     */
    fun getEntries(lotteryId: String, onResult: (List<WaitlistEntry>) -> Unit) {
        onResult(emptyList())
    }

    /**
     * Attempts to claim a lottery draw after registration closes.
     *
     * @param lotteryId: ID of the lottery.
     * @param now: current time in milliseconds.
     * @param onResult: called with true if the draw was claimed,
     * otherwise false.
     */
    fun claimDraw(lotteryId: String, now: Long, onResult: (Boolean) -> Unit) {
        onResult(false)
    }
}