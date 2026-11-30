package com.example.summit_climb.controller

import com.example.summit_climb.data.MessageRepository
import com.example.summit_climb.model.Notification

/**
 * Purpose: Handles private messaging between campsite owners and entrants.
 *
 * Connects messaging screens to [MessageRepository].
 * Groups conversations for the user's inbox and admin message logs.
 *
 * @param repository: stores and retrieves private messages.
 */

class ConversationController(
    private val repository: MessageRepository = MessageRepository()
) {

    /**
     * Sends a private message to another user for a specific campsite.
     *
     * @param currentUserId: ID of the user sending the message.
     * @param recipientId: ID of the user receiving the message.
     * @param campsiteId: campsite the conversation belongs to.
     * @param message: text being sent.
     * @param onSuccess: called when the message is saved.
     * @param onFailure: called if the message cannot be sent.
     */
    fun sendMessage(
        currentUserId: String,
        recipientId: String,
        campsiteId: String,
        message: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit)
    {
        repository.sendMessage(
            senderId = currentUserId,
            recipientId = recipientId,
            campsiteId = campsiteId,
            text = message,
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }

    /**
     * Keeps messages between two users for a campsite up to date.
     *
     * @param currentUserId: ID of the signed-in user.
     * @param recipientId: ID of the other user.
     * @param campsiteId: campsite the conversation belongs to.
     * @param onMessages: called with the updated conversation history.
     * @param onFailure: called if messages cannot be loaded.
     * @return a function that stops listening for messages.
     */
    fun getConversationMessages(
        currentUserId: String,
        recipientId: String,
        campsiteId: String,
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ) : () -> Unit {
        return repository.getConversationMessages(
            currentUserId = currentUserId,
            recipientId = recipientId,
            campsiteId = campsiteId,
            onMessages = onMessages,
            onFailure = onFailure
        )
    }

    /**
     * Gets all messages sent or received by the current user.
     *
     * @param currentUserId: ID of the signed-in user.
     * @param onMessages: called with the updated list of messages.
     * @param onFailure: called if messages cannot be loaded.
     * @return a function that stops listening for messages.
     */
    fun getUserMessages(
        currentUserId: String,
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ) : () -> Unit {
        return repository.getUserMessages(
            currentUserId = currentUserId,
            onMessages = onMessages,
            onFailure = onFailure
        )
    }
    /**
     * Groups messages by the other user and campsite.
     * Keeps the latest message from each conversation for the inbox.
     *
     * @param messages: messages sent or received by the current user.
     * @param currentUserId: ID of the signed-in user.
     * @return the latest message from each conversation, newest first.
     */
    fun groupConversations(
        messages: List<Notification>,
        currentUserId: String
    ): List<Notification> {

        val latestMessages = mutableListOf<Notification>()

        val conversations = messages.groupBy { message ->
            val otherUserId = if (message.senderId == currentUserId) {
                message.recipientId
            } else {
                message.senderId
            }

            Pair(otherUserId, message.campsiteId)
        }

        for (conversation in conversations.values) {
            val latestMessage = conversation.maxByOrNull { it.timestamp }

            if (latestMessage != null) {
                latestMessages.add(latestMessage)
            }
        }

        return latestMessages.sortedByDescending { it.timestamp }
    }
    /**
     * Retrieves all private messages for admin review.
     *
     * @param onMessages: called with the updated list of messages.
     * @param onFailure: called if messages cannot be loaded.
     * @return a function that stops listening for messages.
     */
    fun getAllMessages(
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ): () -> Unit {
        return repository.getAllMessages(onMessages, onFailure)
    }

    /**
     * Groups messages by campsite and participants for admin review.
     * Messages within each conversation are sorted from oldest to newest.
     *
     * @param messages: all private messages.
     * @return conversations sorted by their latest message, newest first.
     */
    fun groupAdminConversations(
        messages: List<Notification>
    ): List<List<Notification>> {
        val conversations = messages.groupBy { message ->
            val participants = listOf(
                message.senderId,
                message.recipientId
            ).sorted()

            Pair(message.campsiteId, participants)
        }

        val groupedMessages = mutableListOf<List<Notification>>()

        for (conversation in conversations.values) {
            val sortedMessages = conversation.sortedBy { it.timestamp }
            groupedMessages.add(sortedMessages)
        }

        return groupedMessages.sortedByDescending {
            it.last().timestamp
        }
    }
}