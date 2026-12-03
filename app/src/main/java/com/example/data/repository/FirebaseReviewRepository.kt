package com.example.data.repository

import com.example.data.remote.firebase.CustomerOrderDoc
import com.example.data.remote.firebase.OperationType
import com.example.data.remote.firebase.ProductReviewDoc
import com.example.data.remote.firebase.handleFirestoreError
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.domain.repository.ReviewRepository
import com.example.utils.BrandAndBadgeHelper
import com.example.utils.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class FirebaseReviewRepository(
    private val db: FirebaseFirestore,
) : ReviewRepository {

    private val auth = Firebase.auth
    private val summaryCache = ConcurrentHashMap<String, ProductRatingSummary>()

    override fun observeReviews(productHandle: String): Flow<List<ProductReview>> {
        if (productHandle.isBlank()) return flow { emit(emptyList()) }
        val path = "reviews"
        return flow {
            emitAll(
                db.collection(path)
                    .whereEqualTo("productHandle", productHandle)
                    .limit(100)
                    .snapshots()
                    .map { snapshot ->
                        val reviews = snapshot.toObjects(
                            ProductReviewDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ).map { it.toDomain() }
                            .sortedByDescending { it.createdAtMillis }
                        summaryCache[productHandle] = BrandAndBadgeHelper.computeRatingSummary(
                            productHandle = productHandle,
                            ratings = reviews.map { it.rating },
                        )
                        reviews
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    override suspend fun getRatingSummary(productHandle: String): Result<ProductRatingSummary> {
        if (productHandle.isBlank()) return Result.success(ProductRatingSummary(productHandle))
        return try {
            val snapshot = db.collection("reviews")
                .whereEqualTo("productHandle", productHandle)
                .limit(100)
                .get()
                .await()
            val ratings = snapshot.toObjects(
                ProductReviewDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).map { it.rating.toInt().coerceIn(1, 5) }
            val summary = BrandAndBadgeHelper.computeRatingSummary(productHandle, ratings)
            summaryCache[productHandle] = summary
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "reviews")
            Result.failure(e)
        }
    }

    override suspend fun getRatingSummaries(productHandles: List<String>): Map<String, ProductRatingSummary> {
        val uniqueHandles = productHandles.filter { it.isNotBlank() }.distinct()
        if (uniqueHandles.isEmpty()) return emptyMap()

        val result = mutableMapOf<String, ProductRatingSummary>()
        val missing = mutableListOf<String>()
        uniqueHandles.forEach { handle ->
            val cached = summaryCache[handle]
            if (cached != null) result[handle] = cached else missing += handle
        }

        if (missing.isNotEmpty()) {
            missing.chunked(30).forEach { batch ->
                coroutineScope {
                    batch.map { handle ->
                        async {
                            handle to getRatingSummary(handle).getOrNull()
                        }
                    }.awaitAll().forEach { (handle, summary) ->
                        if (summary != null) {
                            result[handle] = summary
                        }
                    }
                }
            }
        }
        return result
    }

    override suspend fun submitReview(
        productHandle: String,
        productTitle: String,
        rating: Int,
        comment: String,
        photoUrls: List<String>,
        fabricAspects: List<String>,
    ): Result<Unit> {
        val cleanHandle = productHandle.trim().take(160)
        val cleanComment = comment.trim()
        val boundedRating = rating.coerceIn(1, 5)
        val sanitizedPhotos = photoUrls
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 120_000 }
            .take(2)
        val sanitizedAspects = fabricAspects
            .map { it.trim().take(40) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(5)
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in to submit a customer review."))

        if (cleanHandle.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid product reference."))
        }
        if (cleanComment.length < 3) {
            return Result.failure(IllegalArgumentException("Please write at least 3 characters for your review."))
        }

        val reviewId = Formatters.sanitizeFirestoreId(
            raw = "${cleanHandle.take(70)}_${uid.take(28)}",
            prefix = "rev_",
        )
        val docPath = "reviews/$reviewId"

        return try {
            val authorName = auth.currentUser?.displayName?.trim()?.take(80)
                ?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.email?.substringBefore('@')?.take(80)
                ?: "Dawood Customer"
            val photoUrl = auth.currentUser?.photoUrl?.toString()?.take(500)

            val docRef = db.collection("reviews").document(reviewId)
            val existing = docRef.get().await()

            if (existing.exists()) {
                val updates = buildMap<String, Any> {
                    put("authorName", authorName)
                    if (photoUrl != null) put("authorPhotoUrl", photoUrl)
                    put("rating", boundedRating)
                    put("comment", cleanComment.take(1000))
                    put("photoUrls", sanitizedPhotos)
                    put("fabricAspects", sanitizedAspects)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                // Only mark Verified Purchase when matched against the signed-in user's real recorded orders
                val isVerifiedPurchase = runCatching {
                    val ordersSnap = db.collection("users").document(uid).collection("orders")
                        .limit(50)
                        .get()
                        .await()
                    val orders = ordersSnap.toObjects(CustomerOrderDoc::class.java)
                    val normalizedTitle = productTitle.trim().replace(Regex("\\s+"), " ")
                    val handleWords = cleanHandle.replace('-', ' ').trim()
                    orders.any { order ->
                        order.itemsSummary.isNotBlank() && (
                            (normalizedTitle.length >= 3 && order.itemsSummary.contains(normalizedTitle, ignoreCase = true)) ||
                                (handleWords.length >= 3 && order.itemsSummary.contains(handleWords, ignoreCase = true))
                            )
                    }
                }.getOrDefault(false)

                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("productHandle", cleanHandle)
                    put("authorName", authorName)
                    if (photoUrl != null) put("authorPhotoUrl", photoUrl)
                    put("rating", boundedRating)
                    put("comment", cleanComment.take(1000))
                    if (sanitizedPhotos.isNotEmpty()) put("photoUrls", sanitizedPhotos)
                    if (sanitizedAspects.isNotEmpty()) put("fabricAspects", sanitizedAspects)
                    put("verifiedPurchase", isVerifiedPurchase)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            summaryCache.remove(cleanHandle)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteReview(reviewId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in to remove your review."))
        val docPath = "reviews/$reviewId"
        return try {
            val docRef = db.collection("reviews").document(reviewId)
            val snap = docRef.get().await()
            val ownerId = snap.getString("userId")
            if (ownerId != null && ownerId != uid) {
                return Result.failure(IllegalStateException("You can only delete your own review."))
            }
            val handle = snap.getString("productHandle")
            docRef.delete().await()
            if (!handle.isNullOrBlank()) {
                summaryCache.remove(handle)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
