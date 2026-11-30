package com.example.summit_climb.data

import com.example.summit_climb.model.Reservation

/**
 * Purpose: Defines the operations for managing reservations.
 *
 * Allows different repository implementations for Firestore
 * and testing.
 */
interface ReservationRepository {

    /**
     * Retrieves booked date ranges for a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @param onSuccess: called with the booked start and end date pairs.
     * @param onFailure: called if booked dates cannot be loaded.
     */
    fun getBookedDates(
        campsiteId: String,
        onSuccess: (List<Pair<String, String>>) -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Retrieves reservations associated with a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @param onSuccess: called with the campsite's reservations.
     * @param onFailure: called if reservations cannot be loaded.
     */
    fun getReservationsByCampsite(
        campsiteId: String,
        onSuccess: (List<Reservation>) -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Retrieves reservations belonging to an entrant.
     *
     * @param entrantId: ID of the entrant.
     * @param onSuccess: called with the entrant's reservations.
     * @param onFailure: called if reservations cannot be loaded.
     */
    fun getReservationsByEntrant(
        entrantId: String,
        onSuccess: (List<Reservation>) -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Rejects a reservation and releases its booked nights.
     *
     * @param reservationId: ID of the reservation being rejected.
     * @param onSuccess: called when the reservation is rejected.
     * @param onFailure: called if the reservation cannot be rejected.
     */
    fun rejectReservation(
        reservationId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Marks a reservation as completed.
     *
     * @param reservationId: ID of the reservation being completed.
     * @param onSuccess: called when the reservation is completed.
     * @param onFailure: called if the reservation cannot be completed.
     */
    fun completeReservation(
        reservationId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Creates a reservation for a campsite.
     *
     * @param campsiteId: ID of the campsite being reserved.
     * @param entrantId: ID of the entrant making the reservation.
     * @param entrantName: name of the entrant.
     * @param startDate: check-in date.
     * @param endDate: check-out date.
     * @param guests: number of guests.
     * @param totalPrice: total cost of the reservation, or null.
     * @param rulesAccepted: whether the entrant accepted the rules, or null.
     * @param onSuccess: called when the reservation is created.
     * @param onFailure: called if the reservation cannot be created.
     */
    fun createReservation(
        campsiteId: String,
        entrantId: String,
        entrantName: String,
        startDate: String,
        endDate: String,
        guests: Int,
        totalPrice: Double?,
        rulesAccepted: Boolean?,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    )

    /**
     * Cancels a reservation and releases its booked nights.
     *
     * @param reservationId: ID of the reservation being cancelled.
     * @param onSuccess: called when the reservation is cancelled.
     * @param onFailure: called if the reservation cannot be cancelled.
     */
    fun cancelReservation(
        reservationId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    )
}