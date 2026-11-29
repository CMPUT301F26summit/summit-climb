package com.example.summit_climb.data

import com.example.summit_climb.model.Notification
import com.google.android.datatransport.runtime.ForcedSender

/** Defines the operations available for managing notifications. */
interface NotificationRepository {

    /** Returns all notifications and updates when Firestore changes */
    val notifications: List<Notification>

    /** Saves a new notification to Firestore */
    fun send(notification: Notification)

    /** Marks a notification as read */
    fun markRead(notificationId: String)

    /**
     * Deletes a notification from Firestore
     *
     * @param notificationId ID of the notification to delete
     */
    fun delete(notificationId: String)

    /** Returns a user's notifications, newest first. */
    fun forUser(userId: String): List<Notification>

    /** Returns notifications sent be a specific user, newest first */
    fun sentBy(senderId: String): List<Notification>

    /**
     * Listens for changes to a specific user's notifications.
     *
     * Calls the appropriate callback when a notification is added,
     * modified, or removed
     *
     * @param userId ID of the notification recipient
     * @param onAdded Callback for newly added notifications
     * @param onModified Callback for modified notifications
     * @param onRemoved Callback for removed notifications
     * @return A function that stops the listener when called
     */
    fun listenToUser(
        userId: String,
        onAdded: (Notification) -> Unit,
        onModified: (Notification) -> Unit,
        onRemoved: (Notification) -> Unit
    ): () -> Unit

    /**
     * Listens for notification changes from a specific sender
     *
     * Calls the appropriate callback when a notification is added,
     * modified, or removed
     *
     * @param senderId ID of the notification sender
     * @param onAdded Callback for newly added notifications
     * @param onModified Callback for modified notifications
     * @param onRemoved Callback for removed notifications
     * @return A function that stops the listener when called
     */
    fun listenToSender(
        senderId: String,
        onAdded: (Notification) -> Unit,
        onModified: (Notification) -> Unit,
        onRemoved: (Notification) -> Unit
    ): () -> Unit
}
