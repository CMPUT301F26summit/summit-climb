package com.example.summit_climb

import com.example.summit_climb.controller.ConversationController
import com.example.summit_climb.data.MessageRepository
import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * Purpose: Tests conversation grouping for user inboxes
 * and admin message logs.
 *
 * Verifies message ordering, separation of conversations
 * and grouping of incoming and outgoing messages.
 */
class ConversationControllerTest {

    private val repository = mock(MessageRepository::class.java)
    private val controller = ConversationController(repository)

    private fun createMessage(
        id: String,
        senderId: String,
        recipientId: String,
        campsiteId: String,
        timestamp: Long
    ): Notification {
        return Notification(
            id = id,
            senderId = senderId,
            recipientId = recipientId,
            campsiteId = campsiteId,
            timestamp = timestamp,
            type = NotificationType.MESSAGE,
            text = "Test message $id"
        )
    }

    @Test
    fun emptyInboxReturnsEmptyList() {
        val result = controller.groupConversations(
            emptyList(),
            "entrant1"
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun incomingAndOutgoingMessagesGroupedTogether() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val reply = createMessage(
            "2", "owner1", "entrant1", "camp1", 2000L
        )

        val result = controller.groupConversations(
            listOf(first, reply),
            "entrant1"
        )

        assertEquals(1, result.size)
        assertEquals(reply, result[0])
    }

    @Test
    fun differentCampsitesCreateSeparateConversations() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val second = createMessage(
            "2", "entrant1", "owner1", "camp2", 2000L
        )

        val result = controller.groupConversations(
            listOf(first, second),
            "entrant1"
        )

        assertEquals(2, result.size)
    }

    @Test
    fun differentUsersCreateSeparateConversations() {
        val first = createMessage(
            "1", "owner1", "entrant1", "camp1", 1000L
        )

        val second = createMessage(
            "2", "owner1", "entrant2", "camp1", 2000L
        )

        val result = controller.groupConversations(
            listOf(first, second),
            "owner1"
        )

        assertEquals(2, result.size)
    }

    @Test
    fun inboxSortedNewestFirst() {
        val older = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val newer = createMessage(
            "2", "entrant1", "owner2", "camp2", 3000L
        )

        val result = controller.groupConversations(
            listOf(older, newer),
            "entrant1"
        )

        assertEquals(listOf(newer, older), result)
    }

    @Test
    fun adminEmptyMessagesReturnEmptyList() {
        val result = controller.groupAdminConversations(
            emptyList()
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun adminGroupsBothDirectionsTogether() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val reply = createMessage(
            "2", "owner1", "entrant1", "camp1", 2000L
        )

        val result = controller.groupAdminConversations(
            listOf(reply, first)
        )

        assertEquals(1, result.size)
        assertEquals(listOf(first, reply), result[0])
    }

    @Test
    fun adminSeparatesDifferentCampsites() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val second = createMessage(
            "2", "entrant1", "owner1", "camp2", 2000L
        )

        val result = controller.groupAdminConversations(
            listOf(first, second)
        )

        assertEquals(2, result.size)
    }

    @Test
    fun adminSeparatesDifferentParticipants() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val second = createMessage(
            "2", "entrant2", "owner1", "camp1", 2000L
        )

        val result = controller.groupAdminConversations(
            listOf(first, second)
        )

        assertEquals(2, result.size)
    }

    @Test
    fun adminConversationsSortedNewestFirst() {
        val first = createMessage(
            "1", "entrant1", "owner1", "camp1", 1000L
        )

        val second = createMessage(
            "2", "entrant2", "owner1", "camp1", 2000L
        )

        val result = controller.groupAdminConversations(
            listOf(first, second)
        )

        assertEquals(second, result[0][0])
        assertEquals(first, result[1][0])
    }
}