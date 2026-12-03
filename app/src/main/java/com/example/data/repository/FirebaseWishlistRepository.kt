package com.example.data.repository

import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.firebase.OperationType
import com.example.data.remote.firebase.WishlistItemDoc
import com.example.data.remote.firebase.handleFirestoreError
import com.example.domain.model.Product
import com.example.domain.model.WishlistProduct
import com.example.domain.repository.WishlistRepository
import com.example.utils.Formatters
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseWishlistRepository(
    private val db: FirebaseFirestore,
    private val localStore: LocalPreferencesStore,
) : WishlistRepository {

    private val auth = Firebase.auth

    override fun observeWishlist(userId: String?): Flow<List<WishlistProduct>> {
        if (userId.isNullOrBlank()) {
            return localStore.guestWishlist
        }
        val path = "users/$userId/wishlist"
        return flow {
            emitAll(
                db.collection("users")
                    .document(userId)
                    .collection("wishlist")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            WishlistItemDoc::class.java,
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

    override suspend fun toggleWishlist(userId: String?, product: Product): Result<Boolean> {
        val docId = Formatters.sanitizeFirestoreId(product.handle.ifBlank { product.id }, prefix = "prod_")
        if (userId.isNullOrBlank()) {
            val current = localStore.guestWishlist.first()
            val exists = current.any { it.productHandle == product.handle || it.productId == docId }
            val updated = if (exists) {
                current.filterNot { it.productHandle == product.handle || it.productId == docId }
            } else {
                listOf(
                    WishlistProduct(
                        productId = docId,
                        productHandle = product.handle,
                        title = product.title,
                        pricePkr = product.price.amount,
                        compareAtPricePkr = product.compareAtPrice?.amount,
                        imageUrl = product.primaryImageUrl,
                        availableForSale = product.availableForSale,
                        vendor = product.vendor,
                    )
                ) + current
            }
            localStore.setGuestWishlist(updated)
            return Result.success(!exists)
        }

        val docPath = "users/$userId/wishlist/$docId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before syncing wishlist.")
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("wishlist").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productHandle" to product.handle.take(160),
                    "title" to product.title.take(200),
                    "pricePkr" to product.price.amount,
                    "compareAtPricePkr" to product.compareAtPrice?.amount,
                    "imageUrl" to product.primaryImageUrl?.take(800),
                    "availableForSale" to product.availableForSale,
                    "vendor" to product.vendor.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun removeFromWishlist(userId: String?, productId: String): Result<Unit> {
        if (userId.isNullOrBlank()) {
            val current = localStore.guestWishlist.first()
            localStore.setGuestWishlist(current.filterNot { it.productId == productId || it.productHandle == productId })
            return Result.success(Unit)
        }
        val safeId = if (productId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
            productId
        } else {
            Formatters.sanitizeFirestoreId(productId, prefix = "prod_")
        }
        val docPath = "users/$userId/wishlist/$safeId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before removing wishlist item.")
            db.collection("users").document(uid).collection("wishlist").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun syncGuestWishlistToUser(userId: String): Result<Unit> {
        val guestItems = localStore.guestWishlist.first()
        if (guestItems.isEmpty()) return Result.success(Unit)
        val basePath = "users/$userId/wishlist"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in before syncing wishlist.")
            check(uid == userId) { "Signed-in user mismatch." }
            guestItems.forEach { item ->
                val docId = Formatters.sanitizeFirestoreId(item.productHandle.ifBlank { item.productId }, prefix = "prod_")
                val docRef = db.collection("users").document(uid).collection("wishlist").document(docId)
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    val payload = mapOf(
                        "userId" to uid,
                        "productHandle" to item.productHandle.take(160),
                        "title" to item.title.take(200),
                        "pricePkr" to item.pricePkr,
                        "compareAtPricePkr" to item.compareAtPricePkr,
                        "imageUrl" to item.imageUrl?.take(800),
                        "availableForSale" to item.availableForSale,
                        "vendor" to item.vendor.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null } as Map<String, Any>
                    docRef.set(payload).await()
                }
            }
            localStore.setGuestWishlist(emptyList())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }
}
