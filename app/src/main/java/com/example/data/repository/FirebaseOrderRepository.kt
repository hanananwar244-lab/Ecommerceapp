package com.example.data.repository

import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.firebase.CustomerOrderDoc
import com.example.data.remote.firebase.OperationType
import com.example.data.remote.firebase.handleFirestoreError
import com.example.domain.model.CustomerOrder
import com.example.domain.model.DeliveryAddressInput
import com.example.domain.model.ShoppingCart
import com.example.domain.repository.OrderRepository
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseOrderRepository(
    private val db: FirebaseFirestore,
    private val localStore: LocalPreferencesStore,
) : OrderRepository {

    private val auth = Firebase.auth

    override fun observeOrders(userId: String): Flow<List<CustomerOrder>> {
        if (userId.isBlank()) {
            return flow { emit(emptyList()) }
        }
        val path = "users/$userId/orders"
        return flow {
            emitAll(
                db.collection("users")
                    .document(userId)
                    .collection("orders")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            CustomerOrderDoc::class.java,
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

    override fun observeTrackableOrders(userId: String?): Flow<List<CustomerOrder>> {
        if (userId.isNullOrBlank()) {
            return localStore.localOrders
        }
        return combine(
            observeOrders(userId).catch { emit(emptyList()) },
            localStore.localOrders,
        ) { remote, local ->
            (remote + local)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAtMillis }
        }
    }

    override suspend fun getOrderById(userId: String, orderId: String): Result<CustomerOrder?> {
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = auth.currentUser?.uid
                ?: throw IllegalStateException("User must be signed in to view order details.")
            check(uid == userId) { "Signed-in user mismatch." }
            val doc = db.collection("users").document(uid).collection("orders").document(orderId)
                .get()
                .await()
                .toObject(CustomerOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(doc?.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    override suspend fun getTrackableOrderById(userId: String?, orderId: String): Result<CustomerOrder?> {
        localStore.getLocalOrderById(orderId)?.let { return Result.success(it) }
        if (!userId.isNullOrBlank()) {
            return getOrderById(userId, orderId)
        }
        return Result.success(null)
    }

    override suspend fun recordPendingShopifyCheckoutOrder(
        userId: String?,
        cart: ShoppingCart,
        address: DeliveryAddressInput,
    ): Result<CustomerOrder> {
        val orderRefId = "ord_${System.currentTimeMillis()}"
        val summary = cart.lines.joinToString(", ") { "${it.title} x${it.quantity}" }.take(980)
            .ifBlank { "Dawood Designers Order" }
        val addrSummary = "${address.streetAddress}, ${address.area}, ${address.city}, ${address.province}".take(390)
        val itemCount = cart.totalQuantity.coerceAtLeast(1)

        val localOrder = CustomerOrder(
            id = orderRefId,
            orderNumber = "DD-COD-${orderRefId.takeLast(6)}",
            checkoutId = cart.id,
            checkoutUrl = cart.checkoutUrl,
            subtotalPkr = cart.subtotal.amount,
            shippingPkr = cart.estimatedShipping?.amount ?: com.example.utils.ShopifyConfig.STANDARD_DELIVERY_FEE_PKR,
            totalPkr = cart.total.amount,
            paymentMethod = "Cash on Delivery (COD)",
            financialStatus = "CONFIRMED_COD",
            fulfillmentStatus = "ORDER_CONFIRMED",
            shippingAddressSummary = addrSummary,
            itemCount = itemCount,
            itemsSummary = summary,
            createdAtMillis = System.currentTimeMillis(),
        )

        runCatching { localStore.saveLocalOrder(localOrder) }

        if (userId.isNullOrBlank()) {
            return Result.success(localOrder)
        }

        val docPath = "users/$userId/orders/$orderRefId"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.success(localOrder)
            val payload = mapOf(
                "userId" to uid,
                "orderNumber" to localOrder.orderNumber,
                "checkoutId" to localOrder.checkoutId?.take(200),
                "checkoutUrl" to localOrder.checkoutUrl?.take(800),
                "subtotalPkr" to localOrder.subtotalPkr,
                "shippingPkr" to localOrder.shippingPkr,
                "totalPkr" to localOrder.totalPkr,
                "paymentMethod" to localOrder.paymentMethod,
                "financialStatus" to localOrder.financialStatus,
                "fulfillmentStatus" to localOrder.fulfillmentStatus,
                "shippingAddressSummary" to localOrder.shippingAddressSummary,
                "itemCount" to localOrder.itemCount,
                "itemsSummary" to localOrder.itemsSummary,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            db.collection("users").document(uid).collection("orders").document(orderRefId)
                .set(payload)
                .await()
            Result.success(localOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
