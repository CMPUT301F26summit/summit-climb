package com.example.summit_climb.controller

import android.util.Log
import com.example.summit_climb.data.NotificationRepository
import com.example.summit_climb.model.Reservation
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.example.summit_climb.data.ReservationRepository

/**
 * Purpose: Handles reservation management for campsite owners.
 *
 * Retrieves booked dates and reservations, rejects reservations,
 * and completes reservations after the stay has ended.
 * Uses repositories to access reservation and notification data.
 *
 * @param repository: stores and retrieves reservations.
 * @param notificationRepository: sends reservation notifications.
 */

class OwnerReservationController(
    private val repository: ReservationRepository, // Private so it can't be accessed from outside
    private val notificationRepository: NotificationRepository
){
    /**
     * Gets the booked date ranges for a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @param onSuccess: called with a list of start and end date pairs.
     * @param onFailure: called if booked dates cannot be loaded.
     */
    fun getBookedDates(
        campsiteId: String,
        onSuccess: (List<Pair<String, String>>) -> Unit,  // List of start and end dates (in a pair)
        onFailure: (Exception) -> Unit // Error message if failure to get booked dates
    ) {

        // Passes both callbacks to the repository so it can return the result or error
        repository.getBookedDates(campsiteId, onSuccess, onFailure)
    }
    /**
     * Gets all reservations associated with a campsite.
     *
     * @param campsiteId: ID of the campsite.
     * @param onSuccess: called with the list of reservations.
     * @param onFailure: called if reservations cannot be loaded.
     */
    fun getReservationsByCampsite(
        campsiteId: String,
        onSuccess: (List<Reservation>) -> Unit, // List of reservations if success
        onFailure: (Exception) -> Unit // Error message if failure to get reservations
    ){
        repository.getReservationsByCampsite(campsiteId, onSuccess, onFailure)
    }
    /**
     * Rejects a reservation and sends a notification to the entrant.
     *
     * @param reservationId: ID of the reservation being rejected.
     * @param entrantId: ID of the entrant receiving the notification.
     * @param campsiteId: ID of the reserved campsite.
     * @param onSuccess: called when the reservation is rejected.
     * @param onFailure: called if the reservation cannot be rejected.
     * @param campsiteName: campsite name shown in the notification.
     */
    fun rejectReservation(
        reservationId: String,
        entrantId: String,
        campsiteId: String,
        onSuccess: () -> Unit, // If the reservation is rejected successfully
        onFailure: (Exception) -> Unit, // Error message if failure to reject
        campsiteName: String = "your campsite"
    ){
        repository.rejectReservation(
            reservationId = reservationId,

            // If the reservation is rejected successfully,
            // send a notification and let the screen know it worked
            onSuccess = {
                notificationRepository.send(
                    Notification(
                        senderId = "system",
                        recipientId = entrantId,
                        type = NotificationType.RESERVATION_UPDATE,
                        title = "Reservation Rejected",
                        text = "Your reservation for $campsiteName has been rejected.",
                        campsiteId = campsiteId,
                        relatedId = reservationId
                    )
                )
                onSuccess()
            },

            // Left expects the failure callback; right provides the one received by this controller
            onFailure = onFailure
        )
    }
    /**
     * Completes a reservation after its end date has passed.
     * Sends a rating request notification to the entrant.
     *
     * @param reservation: reservation to complete.
     * @param campsiteName: campsite name shown in the notification.
     * @param onSuccess: called when the reservation is completed.
     * @param onFailure: called if the reservation cannot be completed.
     */
    fun completeReservation(
        reservation: Reservation,
        campsiteName: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val today = java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(java.util.Date())

        if (reservation.endDate >= today) {
            onFailure(IllegalStateException("Reservation has not ended yet."))
            return
        }

        repository.completeReservation(
            reservationId = reservation.id,
            onSuccess = {
                notificationRepository.send(
                    Notification(
                        senderId = "system",
                        recipientId = reservation.entrantId,
                        type = NotificationType.RATING_REQUEST,
                        title = "Rate Your Experience?",
                        text = "Your stay at $campsiteName has ended. How was your experience?",
                        campsiteId = reservation.campsiteId,
                        relatedId = reservation.id
                    )
                )

                onSuccess()
            },
            onFailure = onFailure
        )
    }
}
