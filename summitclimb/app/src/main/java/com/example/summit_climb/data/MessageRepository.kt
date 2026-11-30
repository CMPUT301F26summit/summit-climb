package com.example.summit_climb.data

import com.example.summit_climb.model.Notification
import com.example.summit_climb.model.NotificationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log

/**
 * Stores private messages and retrieves conversation
 * history between two users for a specific campsite.
 *
 * @param db: Firestore database used to store messages.
 * @param notificationRepository: sends notifications for new messages.
 */
class MessageRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val notificationRepository: NotificationRepository = FirestoreNotificationRepository(db)
) {
    private val messagesRef = db.collection("messages")

    /**
     * Saves a private message and sends a notification to the recipient.
     *
     * @param senderId: ID of the user sending the message.
     * @param recipientId: ID of the user receiving the message.
     * @param campsiteId: campsite the conversation belongs to.
     * @param text: message being sent.
     * @param onSuccess: called when the message is saved.
     * @param onFailure: called if validation or saving fails.
     */
    fun sendMessage(
        senderId: String,
        recipientId: String,
        campsiteId: String,
        text: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        if (
            FirebaseAuth.getInstance().currentUser?.uid != senderId ||
            recipientId.isBlank() ||
            campsiteId.isBlank() ||
            text.isBlank()
        ) {
            onFailure(Exception("Invalid message"))
            return
        }

        val document = messagesRef.document()

        val message = Notification(
            id = document.id,
            senderId = senderId,
            recipientId = recipientId,
            campsiteId = campsiteId,
            type = NotificationType.MESSAGE,
            title = "Private message",
            text = text.trim(),
            timestamp = System.currentTimeMillis(),
            read = false
        )

        document.set(message)
            .addOnSuccessListener {

                // Create a push notification for the recipient
                val pushNotification = Notification(
                    senderId = senderId,
                    recipientId = recipientId,
                    campsiteId = campsiteId,
                    relatedId = document.id,
                    type = NotificationType.MESSAGE,
                    title = "New message",
                    text = text.trim(),
                    timestamp = System.currentTimeMillis(),
                    read = false
                )

                // Save notification to the notifications collection
                notificationRepository.send(pushNotification)

                onSuccess()
            }
            .addOnFailureListener { error ->
                onFailure(error)
            }
    }

    /**
     * Listens to incoming and outgoing messages.
     * Returns a function that removes both listeners.
     *
     * @param currentUserId: ID of the signed-in user.
     * @param recipientId: ID of the recipient.
     * @param campsiteId: campsite the conversation belongs to.
     * @param onMessages: called with updated conversation history.
     * @param onFailure: called if messages can't be loaded.
     * @return a function that removes both message listeners.
     */
    fun getConversationMessages(
        currentUserId: String,
        recipientId: String,
        campsiteId: String,
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ): () -> Unit {
        var incoming = emptyList<Notification>()
        var outgoing = emptyList<Notification>()

        fun publishMessages() {
            val allMessages = incoming + outgoing
            val uniqueMessages = allMessages.distinctBy { it.id }
            val sortedMessages = uniqueMessages.sortedBy{ it.timestamp }

            onMessages(sortedMessages)
        }

        val incomingListener = messagesRef
            .whereEqualTo("senderId", recipientId)
            .whereEqualTo("recipientId", currentUserId)
            .whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ConversationDebug", "Message retrieval failed", error)
                    onFailure(error)
                    return@addSnapshotListener
                }

                val messages = mutableListOf<Notification>()

                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val message = document.toObject(Notification::class.java)

                        if (message != null) {
                            messages.add(message.copy(id = document.id))
                        }
                    }
                }
                incoming = messages
                publishMessages()
            }

        val outgoingListener = messagesRef
            .whereEqualTo("senderId", currentUserId)
            .whereEqualTo("recipientId", recipientId)
            .whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error)
                    return@addSnapshotListener
                }

                val messages = mutableListOf<Notification>()

                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val message = document.toObject(Notification::class.java)

                        if (message != null) {
                            messages.add(message.copy(id = document.id))
                        }
                    }
                }
                outgoing = messages
                publishMessages()
            }

        return {
            incomingListener.remove()
            outgoingListener.remove()
        }
    }

    /**
     * Retrieves all messages sent or received by the current user.
     *
     * @param currentUserId: ID of the signed-in user.
     * @param onMessages: called with the updated messages, newest first.
     * @param onFailure: called if messages cannot be loaded.
     * @return a function that removes both message listeners.
     */
    fun getUserMessages(
        currentUserId: String,
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ): () -> Unit {

    var incoming = emptyList<Notification>()
    var outgoing = emptyList<Notification>()

    // Combine messages and remove duplicates
    fun publishMessages() {
        val allMessages = incoming + outgoing
        val uniqueMessages = allMessages.distinctBy { it.id }
        val sortedMessages = uniqueMessages.sortedByDescending { it.timestamp }

        onMessages(sortedMessages)
    }

    // Get received messages
    val incomingListener = messagesRef
        .whereEqualTo("recipientId", currentUserId)
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                onFailure(error)
                return@addSnapshotListener
            }

            val messages = mutableListOf<Notification>()

            if (snapshot != null) {
                for (document in snapshot.documents) {
                    val message = document.toObject(Notification::class.java)

                    if (message != null) {
                        messages.add(message.copy(id = document.id))
                    }
                }
            }

            incoming = messages
            publishMessages()
        }

    // Get sent messages
    val outgoingListener = messagesRef
        .whereEqualTo("senderId", currentUserId)
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                onFailure(error)
                return@addSnapshotListener
            }

            val messages = mutableListOf<Notification>()

            if (snapshot != null) {
                for (document in snapshot.documents) {
                    val message = document.toObject(Notification::class.java)

                    if (message != null) {
                        messages.add(message.copy(id = document.id))
                    }
                }
            }

            outgoing = messages
            publishMessages()
        }

        // Stop listening when leaving the screen
        return {
            incomingListener.remove()
            outgoingListener.remove()
        }
    }

    /**
     * Retrieves all private messages for admin review.
     *
     * @param onMessages: called with all messages, newest first.
     * @param onFailure: called if messages cannot be loaded.
     * @return a function that stops listening for messages.
     */
    fun getAllMessages(
        onMessages: (List<Notification>) -> Unit,
        onFailure: (Exception) -> Unit
    ): () -> Unit {
        val listener = messagesRef.addSnapshotListener { snapshot, error ->
            val messages = mutableListOf<Notification>()

            if (error != null) {
                onFailure(error)
                return@addSnapshotListener
            }

            if (snapshot != null) {
                for (document in snapshot.documents) {
                    val message = document.toObject(Notification::class.java)

                    if (message != null) {
                        messages.add(message.copy(id = document.id))
                    }
                }
            }

            onMessages(messages.sortedByDescending { it.timestamp })
        }

        return {
            listener.remove()
        }
    }
}