package com.example.summit_climb

import com.example.summit_climb.controller.OwnerNotificationController
import com.example.summit_climb.data.NotificationRepository
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import org.junit.Assert.*
import org.junit.Test

/**
 * Purpose: Tests notifications sent by campsite owners.
 *
 * Verifies individual notifications, waitlist notifications,
 * batch grouping, input validation and sent notification retrieval.
 */
class OwnerNotificationControllerTest {

    private class FakeNotificationRepository : NotificationRepository {

        private val storedNotifications = mutableListOf<Notification>()

        override val notifications: List<Notification>
            get() = storedNotifications

        override fun send(notification: Notification) {
            storedNotifications.add(notification)
        }

        override fun markRead(notificationId: String) {}

        override fun delete(notificationId: String) {
            storedNotifications.removeAll {
                it.id == notificationId
            }
        }

        override fun forUser(userId: String): List<Notification> {
            return storedNotifications.filter {
                it.recipientId == userId
            }.sortedByDescending { it.timestamp }
        }

        override fun sentBy(senderId: String): List<Notification> {
            return storedNotifications.filter {
                it.senderId == senderId
            }.sortedByDescending { it.timestamp }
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

    private val repository = FakeNotificationRepository()
    private val controller = OwnerNotificationController(repository)

    @Test
    fun messageEntrantSendsNotification() {
        controller.messageEntrant(
            ownerId = "owner1",
            entrantId = "entrant1",
            campsiteId = "camp1",
            message = "Your campsite is ready."
        )

        assertEquals(1, repository.notifications.size)

        val notification = repository.notifications[0]

        assertEquals("owner1", notification.senderId)
        assertEquals("entrant1", notification.recipientId)
        assertEquals("camp1", notification.campsiteId)
        assertEquals("Your campsite is ready.", notification.text)
        assertEquals(NotificationType.MESSAGE, notification.type)
        assertEquals(
            "Message from campsite owner",
            notification.title
        )
    }

    @Test
    fun notifyWaitlistSendsToAllEntrants() {
        controller.notifyWaitlist(
            ownerId = "owner1",
            entrantIds = listOf("entrant1", "entrant2", "entrant3"),
            campsiteId = "camp1",
            message = "More spaces are available."
        )

        assertEquals(3, repository.notifications.size)

        val recipients = repository.notifications.map {
            it.recipientId
        }

        assertTrue(recipients.contains("entrant1"))
        assertTrue(recipients.contains("entrant2"))
        assertTrue(recipients.contains("entrant3"))

        for (notification in repository.notifications) {
            assertEquals("owner1", notification.senderId)
            assertEquals("camp1", notification.campsiteId)
            assertEquals(
                "More spaces are available.",
                notification.text
            )
            assertEquals(
                "Campsite waitlist update",
                notification.title
            )
            assertEquals(NotificationType.MESSAGE, notification.type)
        }
    }

    @Test
    fun duplicateEntrantsReceiveOnlyOneNotification() {
        controller.notifyWaitlist(
            ownerId = "owner1",
            entrantIds = listOf(
                "entrant1",
                "entrant1",
                "entrant2"
            ),
            campsiteId = "camp1",
            message = "Waitlist update"
        )

        assertEquals(2, repository.notifications.size)
    }

    @Test
    fun waitlistNotificationsShareBatchId() {
        controller.notifyWaitlist(
            ownerId = "owner1",
            entrantIds = listOf("entrant1", "entrant2"),
            campsiteId = "camp1",
            message = "Waitlist update"
        )

        val first = repository.notifications[0]
        val second = repository.notifications[1]

        assertFalse(first.batchId.isNullOrBlank())
        assertEquals(first.batchId, second.batchId)
    }

    @Test
    fun separateWaitlistMessagesHaveDifferentBatchIds() {
        controller.notifyWaitlist(
            "owner1",
            listOf("entrant1"),
            "camp1",
            "First update"
        )

        controller.notifyWaitlist(
            "owner1",
            listOf("entrant1"),
            "camp1",
            "Second update"
        )

        val first = repository.notifications[0]
        val second = repository.notifications[1]

        assertNotEquals(first.batchId, second.batchId)
    }

    @Test
    fun emptyWaitlistSendsNoNotifications() {
        controller.notifyWaitlist(
            "owner1",
            emptyList(),
            "camp1",
            "Waitlist update"
        )

        assertTrue(repository.notifications.isEmpty())
    }

    @Test
    fun getSentNotificationsReturnsOnlyOwnersNotifications() {
        controller.messageEntrant(
            "owner1", "entrant1", "camp1", "First message"
        )

        controller.messageEntrant(
            "owner2", "entrant2", "camp2", "Second message"
        )

        val result = controller.getSentNotifications("owner1")

        assertEquals(1, result.size)
        assertEquals("owner1", result[0].senderId)
        assertEquals("First message", result[0].text)
    }

    @Test
    fun ownerWithNoSentNotificationsReturnsEmptyList() {
        val result = controller.getSentNotifications("owner1")

        assertTrue(result.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun messageEntrantRejectsEmptyOwnerId() {
        controller.messageEntrant(
            "", "entrant1", "camp1", "Hello"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun messageEntrantRejectsEmptyEntrantId() {
        controller.messageEntrant(
            "owner1", "", "camp1", "Hello"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun messageEntrantRejectsBlankMessage() {
        controller.messageEntrant(
            "owner1", "entrant1", "camp1", "   "
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun notifyWaitlistRejectsEmptyOwnerId() {
        controller.notifyWaitlist(
            "",
            listOf("entrant1"),
            "camp1",
            "Waitlist update"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun notifyWaitlistRejectsBlankMessage() {
        controller.notifyWaitlist(
            "owner1",
            listOf("entrant1"),
            "camp1",
            "   "
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun notifyWaitlistRejectsInvalidEntrantId() {
        controller.notifyWaitlist(
            "owner1",
            listOf("entrant1", ""),
            "camp1",
            "Waitlist update"
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun getSentNotificationsRejectsEmptyOwnerId() {
        controller.getSentNotifications("")
    }
}