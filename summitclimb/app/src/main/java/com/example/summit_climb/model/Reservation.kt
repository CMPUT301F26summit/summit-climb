package com.example.summit_climb.model

/**
 * Represents a campsite reservation made by an entrant.
 * Stores the reservation details, including the campsite,
 * entrant, booking dates, number of guests, and reservation status.
 * Reservation statuses include ACTIVE, COMPLETED, CANCELLED, and REJECTED.
 * Dates are stored as strings in yyyy-MM-dd format.
 *
 * @property id: unique ID of the reservation.
 * @property campsiteId: ID of the reserved campsite.
 * @property entrantId: ID of the entrant.
 * @property entrantName: name of the entrant.
 * @property startDate: check-in date.
 * @property endDate: check-out date.
 * @property guests: number of guests.
 * @property status: current reservation status.
 * @property totalPrice: total cost of the reservation, or null.
 * @property rulesAccepted: whether the entrant accepted the rules, or null.
 */

data class Reservation(
    val id: String = "",
    val campsiteId: String = "",
    val entrantId: String = "",
    val entrantName: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val guests: Int = 0,
    val status: String = "",
    val totalPrice: Double? = null,
    val rulesAccepted: Boolean? = null
)

