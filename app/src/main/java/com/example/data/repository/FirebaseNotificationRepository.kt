package com.example.data.repository

import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.firebase.NotificationDoc
import com.example.data.remote.firebase.OperationType
import com.example.data.remote.firebase.handleFirestoreError
import com.example.domain.model.AppNotification
import com.example.domain.repository.NotificationRepository
import com.example.utils.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseNotificationRepository(
    private val db: FirebaseFirestore,
    private val localStore: LocalPreferencesStore,
) : NotificationRepository {

    private val auth = Firebase.auth

    override fun observeNotifications(userId: String?): Flow<List<AppNotification>> {
        if (userId.isNullOrBlank()) {
            return localStore.guestNotifications
        }
        val path = "users/$userId/notifications"
        return flow {
            emitAll(
                db.collection("users")
                    .document(userId)
                    .collection("notifications")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            NotificationDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ).map { it.toDomain() }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    override suspend fun markAsRead(userId: String?, notificationId: String): Result<Unit> {
        if (userId.isNullOrBlank()) {
            localStore.markGuestNotificationRead(notificationId)
            return Result.success(Unit)
        }
        val safeId = if (notificationId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
            notificationId
        } else {
            Formatters.sanitizeFirestoreId(notificationId, prefix = "notif_")
        }
        val docPath = "users/$userId/notifications/$safeId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before updating notification.")
            db.collection("users").document(uid).collection("notifications").document(safeId)
                .update(
                    mapOf(
                        "readStatus" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addLocalOrRemoteNotification(
        userId: String?,
        notification: AppNotification,
    ): Result<Unit> {
        if (userId.isNullOrBlank()) {
            localStore.addGuestNotification(notification)
            return Result.success(Unit)
        }
        val docId = Formatters.sanitizeFirestoreId(notification.id, prefix = "notif_")
        val docPath = "users/$userId/notifications/$docId"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val payload = mapOf(
                "userId" to uid,
                "title" to notification.title.take(140),
                "body" to notification.body.take(500),
                "type" to notification.type.name,
                "targetId" to notification.targetId?.take(200),
                "readStatus" to notification.readStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            db.collection("users").document(uid).collection("notifications").document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
