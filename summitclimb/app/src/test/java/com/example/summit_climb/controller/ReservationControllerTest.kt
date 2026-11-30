package com.example.summit_climb.controller

import com.example.summit_climb.data.NotificationRepository
import com.example.summit_climb.data.ReservationRepository
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.example.summit_climb.model.Reservation
import org.junit.Assert
import org.junit.Test

class ReservationControllerTest {

    private class FakeNotificationRepository : NotificationRepository {

        val sentNotifications = mutableListOf<Notification>()

        override val notifications: List<Notification>
            get() = sentNotifications

        override fun send(notification: Notification) {
            sentNotifications.add(notification)
        }

        override fun markRead(notificationId: String) {}

        override fun delete(notificationId: String) {
            sentNotifications.removeAll { it.id == notificationId }
        }

        override fun forUser(userId: String): List<Notification> {
            return sentNotifications.filter {
                it.recipientId == userId
            }
        }

        override fun sentBy(senderId: String): List<Notification> {
            return sentNotifications.filter {
                it.senderId == senderId
            }
        }

        override fun listenToUser(
            userId: String,
            onAdded: (Notification) -> Unit,
            onModified: (Notification) -> Unit,
            onRemoved: (Notification) -> Unit
        ): () -> Unit {
            return {}
        }
        override fun listenToSender(
            senderId: String,
            onAdded: (Notification) -> Unit,
            onModified: (Notification) -> Unit,
            onRemoved: (Notification) -> Unit
        ): () -> Unit {
            return {}
        }
    }

    private class FakeRepository : ReservationRepository {

        var receivedCampsiteId = ""
        var receivedEntrantId = ""
        var receivedEntrantName = ""
        var receivedStartDate = ""
        var receivedEndDate = ""
        var receivedGuests = 0
        var receivedReservationId = ""

        var receivedTotalPrice: Double? = null
        var receivedRulesAccepted: Boolean? = null

        var shouldFail = false

        override fun completeReservation(
            reservationId: String,
            onSuccess: () -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            onSuccess()
        }

        override fun getBookedDates(
            campsiteId: String,
            onSuccess: (List<Pair<String, String>>) -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            onSuccess(emptyList())
        }

        override fun getReservationsByCampsite(
            campsiteId: String,
            onSuccess: (List<Reservation>) -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            onSuccess(emptyList())
        }

        override fun rejectReservation(
            reservationId: String,
            onSuccess: () -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            onSuccess()
        }

        override fun createReservation(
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
            receivedCampsiteId = campsiteId
            receivedEntrantId = entrantId
            receivedEntrantName = entrantName
            receivedStartDate = startDate
            receivedEndDate = endDate
            receivedGuests = guests
            receivedTotalPrice = totalPrice
            receivedRulesAccepted = rulesAccepted

            if (shouldFail) {
                onFailure(Exception("Reservation failed"))
            } else {
                onSuccess()
            }
        }

        override fun cancelReservation(
            reservationId: String,
            onSuccess: () -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            receivedReservationId = reservationId

            if (shouldFail) {
                onFailure(Exception("Cancellation failed"))
            } else {
                onSuccess()
            }
        }

        override fun getReservationsByEntrant(
            entrantId: String,
            onSuccess: (List<Reservation>) -> Unit,
            onFailure: (Exception) -> Unit
        ) {
            onSuccess(emptyList())
        }
    }

    @Test
    fun overlappingDatesReturnTrue() {
        Assert.assertTrue(
            ReservationController.datesOverlap(
                "2023-06-01",
                "2023-06-05",
                "2023-06-03",
                "2023-06-07"
            )
        )
    }

    @Test
    fun nonOverlappingDatesReturnFalse() {
        Assert.assertFalse(
            ReservationController.datesOverlap(
                "2023-06-01",
                "2023-06-05",
                "2023-06-09",
                "2023-06-11"
            )
        )
    }

    @Test
    fun checkoutAndCheckinOnSameDayDoNotOverlap() {
        Assert.assertFalse(
            ReservationController.datesOverlap(
                "2026-11-10",
                "2026-11-12",
                "2026-11-12",
                "2026-11-14"
            )
        )
    }

    @Test
    fun correctDetails() {

        val fakeRepository = FakeRepository()
        val fakeNotifications = FakeNotificationRepository()

        val controller = ReservationController(
            fakeRepository,
            fakeNotifications
        )

        controller.createReservation(
            "campsite123",
            "entrant456",
            "John Doe",
            "2023-06-01",
            "2023-06-05",
            4,
            totalPrice = 160.0,
            rulesAccepted = true,
            onSuccess = {},
            onFailure = { throw AssertionError(it) }
        )

        Assert.assertEquals("campsite123", fakeRepository.receivedCampsiteId)
        Assert.assertEquals("entrant456", fakeRepository.receivedEntrantId)
        Assert.assertEquals("John Doe", fakeRepository.receivedEntrantName)
        Assert.assertEquals("2023-06-01", fakeRepository.receivedStartDate)
        Assert.assertEquals("2023-06-05", fakeRepository.receivedEndDate)
        Assert.assertEquals(4, fakeRepository.receivedGuests)
        Assert.assertEquals(160.0, fakeRepository.receivedTotalPrice!!, 0.001)
        Assert.assertEquals(true, fakeRepository.receivedRulesAccepted)

        // Verify the booking confirmation notification.
        Assert.assertEquals(1, fakeNotifications.sentNotifications.size)

        val notification = fakeNotifications.sentNotifications.single()

        Assert.assertEquals("entrant456", notification.recipientId)
        Assert.assertEquals("campsite123", notification.campsiteId)
        Assert.assertEquals(NotificationType.RESERVATION_UPDATE, notification.type)
        Assert.assertEquals("Reservation confirmed", notification.title)
    }

    @Test
    fun correctReservationID() {

        val fakeRepository = FakeRepository()
        val fakeNotifications = FakeNotificationRepository()

        val controller = ReservationController(
            fakeRepository,
            fakeNotifications
        )

        controller.cancelReservation(
            reservationId = "reservation789",
            entrantId = "entrant456",
            campsiteId = "campsite123",
            onSuccess = {},
            onFailure = { throw AssertionError(it) }
        )

        Assert.assertEquals("reservation789", fakeRepository.receivedReservationId)

        // Verify the cancellation confirmation notification.
        Assert.assertEquals(1, fakeNotifications.sentNotifications.size)

        val notification = fakeNotifications.sentNotifications.single()

        Assert.assertEquals("entrant456", notification.recipientId)
        Assert.assertEquals("campsite123", notification.campsiteId)
        Assert.assertEquals("reservation789", notification.relatedId)
        Assert.assertEquals(NotificationType.RESERVATION_UPDATE, notification.type)
        Assert.assertEquals("Reservation cancelled", notification.title)
    }

    @Test
    fun failedReservationDoesNotSendNotification() {

        val fakeRepository = FakeRepository()
        fakeRepository.shouldFail = true

        val fakeNotifications = FakeNotificationRepository()

        val controller = ReservationController(
            fakeRepository,
            fakeNotifications
        )

        var failureCalled = false
        var successCalled = false

        controller.createReservation(
            campsiteId = "campsite123",
            entrantId = "entrant456",
            entrantName = "John Doe",
            startDate = "2026-12-01",
            endDate = "2026-12-05",
            guests = 2,
            totalPrice = 160.0,
            rulesAccepted = true,
            onSuccess = { successCalled = true },
            onFailure = { failureCalled = true }
        )

        Assert.assertTrue(failureCalled)
        Assert.assertFalse(successCalled)
        Assert.assertTrue(fakeNotifications.sentNotifications.isEmpty())
    }

    @Test
    fun failedCancellationDoesNotSendNotification() {

        val fakeRepository = FakeRepository()
        fakeRepository.shouldFail = true

        val fakeNotifications = FakeNotificationRepository()

        val controller = ReservationController(
            fakeRepository,
            fakeNotifications
        )

        var failureCalled = false
        var successCalled = false

        controller.cancelReservation(
            reservationId = "reservation789",
            entrantId = "entrant456",
            campsiteId = "campsite123",
            onSuccess = { successCalled = true },
            onFailure = { failureCalled = true }
        )

        Assert.assertTrue(failureCalled)
        Assert.assertFalse(successCalled)
        Assert.assertTrue(fakeNotifications.sentNotifications.isEmpty())
    }
}