package com.example.summit_climb.controller

import com.example.summit_climb.data.LotteryRepository
import com.example.summit_climb.model.Lottery
import com.example.summit_climb.model.LotteryStatus
import com.example.summit_climb.model.WaitlistEntry

/**
 * Purpose: everything a campsite owner does with lotteries:
 * create and edit them (with validation), list their lotteries,
 * watch a lottery's waitlist, and get a status label for badges.
 *
 * @param repository: stores and retrieves lotteries and waitlist entries.
 */

class OwnerLotteryController(
    private val repository: LotteryRepository
) {

    /**
     * Checks whether a lottery's settings are valid.
     *
     * @param lottery: lottery to validate.
     * @param now: current time in milliseconds.
     * @return an error message or null if the lottery is valid.
     */
    fun validate(lottery: Lottery, now: Long = System.currentTimeMillis()): String? {
        if (lottery.campsiteIds.isEmpty()) {
            return "Pick at least one campsite"
        }
        if (lottery.registrationStart >= lottery.registrationEnd) {
            return "Registration must end after it starts"
        }
        if (lottery.registrationEnd <= now) {
            return "Registration must end in the future"
        }
        if (lottery.bookingStart < lottery.registrationEnd) {
            return "Booking can't start before registration ends"
        }
        if (lottery.bookingStart >= lottery.bookingEnd) {
            return "Booking must end after it starts"
        }
        if (lottery.winnerCount < 1) {
            return "There must be at least one winner"
        }
        val cap = lottery.waitlistCap
        if (cap != null && cap < lottery.winnerCount) {
            return "Waitlist limit can't be smaller than the number of winners"
        }
        return null
    }

    /**
     * Creates a new lottery after validating its settings.
     *
     * @param lottery: lottery to create.
     * @param onSuccess: called after requesting the lottery to be saved.
     * @param onFailure: called if validation fails.
     * @param now: current time in milliseconds.
     */
    fun createLottery(
        lottery: Lottery,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit,
        now: Long = System.currentTimeMillis()
    ) {
        val problem = validate(lottery, now)
        if (problem != null) {
            onFailure(Exception(problem))
            return
        }
        repository.add(lottery)
        onSuccess()
    }

    /**
     * Updates a lottery before its registration period closes.
     *
     * @param lottery: lottery with the updated details.
     * @param onSuccess: called after requesting the update.
     * @param onFailure: called if the lottery cannot be found or edited.
     * @param now: current time in milliseconds.
     */
    fun editLottery(
        lottery: Lottery,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit,
        now: Long = System.currentTimeMillis()
    ) {
        val saved = repository.get(lottery.id)
        if (saved == null) {
            onFailure(Exception("Lottery not found"))
            return
        }
        if (saved.status != LotteryStatus.OPEN || now >= saved.registrationEnd) {
            onFailure(Exception("A lottery can't be edited after registration closes"))
            return
        }
        val problem = validate(lottery, now)
        if (problem != null) {
            onFailure(Exception(problem))
            return
        }
        repository.update(lottery)
        onSuccess()
    }

    /**
     * Gets all lotteries created by an owner.
     *
     * @param ownerId: ID of the campsite owner.
     * @return the owner's lotteries.
     */
    fun lotteriesFor(ownerId: String): List<Lottery> =
        repository.forOwner(ownerId)

    /**
     * Listens for changes to a lottery's waitlist.
     *
     * @param lotteryId: ID of the lottery.
     * @param onUpdate: called with the updated waitlist entries.
     * @return a function that stops listening.
     */
    fun listenToWaitlist(lotteryId: String, onUpdate: (List<WaitlistEntry>) -> Unit): () -> Unit =
        repository.listenToEntries(lotteryId, onUpdate)

    /**
     * Gets the display label for a lottery based on its dates.
     *
     * @param lottery: lottery to check.
     * @param now: current time in milliseconds.
     * @return Upcoming, Lottery Open or Closed.
     */
    fun statusLabel(lottery: Lottery, now: Long = System.currentTimeMillis()): String {
        if (now < lottery.registrationStart) {
            return "Upcoming"
        }
        if (lottery.isRegistrationOpen(now)) {
            return "Lottery Open"
        }
        return "Closed"
    }

    /**
     * Finds the lottery associated with an owner's campsite.
     * Prioritizes open lotteries before drawn or closed lotteries.
     *
     * @param ownerId: ID of the campsite owner.
     * @param campsiteId: ID of the campsite.
     * @return the selected lottery or null if none is found.
     */
    fun lotteryForCampsite(
        ownerId: String,
        campsiteId: String
    ): Lottery? {
        val lotteries = lotteriesFor(ownerId)
            .filter { campsiteId in it.campsiteIds }

        return lotteries
            .filter { it.status == LotteryStatus.OPEN }
            .maxByOrNull { it.registrationEnd }
            ?: lotteries
                .filter {
                    it.status == LotteryStatus.DRAWN ||
                            it.status == LotteryStatus.CLOSED
                }
                .maxByOrNull { it.registrationEnd }
    }
}