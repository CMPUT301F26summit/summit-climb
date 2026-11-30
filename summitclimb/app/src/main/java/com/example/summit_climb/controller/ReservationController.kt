package com.example.summit_climb.controller

import com.example.summit_climb.data.ReservationRepository
import com.example.summit_climb.model.Reservation
import com.example.summit_climb.data.NotificationRepository
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType

/**
 * Purpose: Handles reservation management for entrants.
 *
 * Retrieves booked dates, creates and cancels reservations,
 * and sends reservation confirmation notifications.
 *
 * @param repository: stores and retrieves reservations.
 * @param notificationRepository: sends reservation notifications.
 */
class ReservationController(
    private val repository: ReservationRepository,
    private val notificationRepository: NotificationRepository
) {
    /**
     * Retrieves booked dates for a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @param onSuccess: called with a list of start and end date pairs.
     * @param onFailure: called if booked dates cannot be loaded.
     */
    fun getBookedDates(
        campsiteId: String,
        onSuccess: (List<Pair<String, String>>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        repository.getBookedDates(campsiteId, onSuccess, onFailure)
    }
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
    ) {
        repository.getReservationsByEntrant(
            entrantId,
            onSuccess,
            onFailure)
    }

    // Companion object to make the function static
    // and accessible without creating an instance of the class
    companion object{
        /**
         * Checks whether two date ranges overlap.
         *
         * @param start1: start date of the first range.
         * @param end1: end date of the first range.
         * @param start2: start date of the second range.
         * @param end2: end date of the second range.
         * @return true if the date ranges overlap, otherwise false.
         */
        fun datesOverlap(
            start1: String,
            end1: String,
            start2: String,
            end2: String
        ): Boolean {
            return start1 < end2 && start2 < end1 // If start1 is before end2 and start2 is before end1,
                                                 // they overlap
        }
    }
    /**
     * Creates a reservation and sends a confirmation notification
     * to the entrant.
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

    ) {
        repository.createReservation(
            campsiteId,
            entrantId,
            entrantName,
            startDate,
            endDate,
            guests,
            totalPrice,
            rulesAccepted,
            {
                notificationRepository.send(
                    Notification(
                        senderId = "system",
                        recipientId = entrantId,
                        type = NotificationType.RESERVATION_UPDATE,
                        title = "Reservation confirmed",
                        text = "Your reservation from $startDate to $endDate has been confirmed.",
                        campsiteId = campsiteId
                    )
                )
                onSuccess()
            },
            onFailure
        )
    }
    /**
     * Cancels a reservation and sends a cancellation notification
     * to the entrant.
     *
     * @param reservationId: ID of the reservation being cancelled.
     * @param entrantId: ID of the entrant receiving the notification.
     * @param campsiteId: ID of the reserved campsite.
     * @param onSuccess: called when the reservation is cancelled.
     * @param onFailure: called if the reservation cannot be cancelled.
     */
    fun cancelReservation(
        reservationId: String,
        entrantId: String,
        campsiteId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        repository.cancelReservation(
            reservationId,
            {
                notificationRepository.send(
                    Notification(
                        senderId = "system",
                        recipientId = entrantId,
                        type = NotificationType.RESERVATION_UPDATE,
                        title = "Reservation cancelled",
                        text = "Your campsite reservation has been successfully cancelled.",
                        campsiteId = campsiteId,
                        relatedId = reservationId
                    )
                )
                onSuccess()
            },
            onFailure
        )
    }

}