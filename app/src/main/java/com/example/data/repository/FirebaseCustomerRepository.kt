package com.example.data.repository

import com.example.data.remote.firebase.DeliveryAddressDoc
import com.example.data.remote.firebase.OperationType
import com.example.data.remote.firebase.UserProfileDoc
import com.example.data.remote.firebase.handleFirestoreError
import com.example.domain.model.AuthUser
import com.example.domain.model.CustomerProfile
import com.example.domain.model.SavedAddress
import com.example.domain.repository.CustomerRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseCustomerRepository(
    private val db: FirebaseFirestore,
) : CustomerRepository {

    private val auth = Firebase.auth

    override fun observeProfile(userId: String): Flow<CustomerProfile?> {
        if (userId.isBlank()) return flow { emit(null) }
        val path = "users/$userId"
        return flow {
            emitAll(
                db.collection("users")
                    .document(userId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObject(
                            UserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )?.toDomain()
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        throw error
                    }
            )
        }
    }

    override suspend fun ensureProfileExists(user: AuthUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before ensuring profile.")
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to user.displayName.take(80).ifBlank { "Dawood Guest" },
                    "email" to user.email?.take(160),
                    "photoUrl" to user.photoUrl?.take(500),
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        userId: String,
        displayName: String,
        phone: String,
        shopifyCustomerEmail: String?,
        notificationsEnabled: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before updating profile.")
            check(uid == userId) { "Signed-in user mismatch." }
            val trimmedName = displayName.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Display name cannot be empty." }

            val updates = mapOf(
                "displayName" to trimmedName,
                "phone" to phone.trim().take(30),
                "shopifyCustomerEmail" to shopifyCustomerEmail?.trim()?.take(160),
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override fun observeAddresses(userId: String): Flow<List<SavedAddress>> {
        if (userId.isBlank()) return flow { emit(emptyList()) }
        val path = "users/$userId/addresses"
        return flow {
            emitAll(
                db.collection("users")
                    .document(userId)
                    .collection("addresses")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            DeliveryAddressDoc::class.java,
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

    override suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit> {
        val addressId = address.id.ifBlank { "addr_${System.currentTimeMillis()}" }
        val docPath = "users/$userId/addresses/$addressId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before saving address.")
            check(uid == userId) { "Signed-in user mismatch." }
            require(address.fullName.trim().length >= 2) { "Enter full name (min 2 chars)." }
            require(address.phone.trim().length >= 7) { "Enter a valid Pakistan phone number." }
            require(address.city.trim().length >= 2) { "Enter a valid city." }
            require(address.area.trim().length >= 2) { "Enter a valid area or sector." }
            require(address.streetAddress.trim().length >= 5) { "Enter complete street address." }

            val docRef = db.collection("users").document(uid).collection("addresses").document(addressId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "label" to address.label.trim().take(40).ifBlank { "Home" },
                    "fullName" to address.fullName.trim().take(80),
                    "phone" to address.phone.trim().take(25),
                    "province" to address.province.trim().take(60),
                    "city" to address.city.trim().take(60),
                    "area" to address.area.trim().take(100),
                    "streetAddress" to address.streetAddress.trim().take(300),
                    "postalCode" to address.postalCode.trim().take(20),
                    "deliveryInstructions" to address.deliveryInstructions.trim().take(300),
                    "defaultAddress" to address.defaultAddress,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "label" to address.label.trim().take(40).ifBlank { "Home" },
                    "fullName" to address.fullName.trim().take(80),
                    "phone" to address.phone.trim().take(25),
                    "province" to address.province.trim().take(60),
                    "city" to address.city.trim().take(60),
                    "area" to address.area.trim().take(100),
                    "streetAddress" to address.streetAddress.trim().take(300),
                    "postalCode" to address.postalCode.trim().take(20),
                    "deliveryInstructions" to address.deliveryInstructions.trim().take(300),
                    "defaultAddress" to address.defaultAddress,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val docPath = "users/$userId/addresses/$addressId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before deleting address.")
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid).collection("addresses").document(addressId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
