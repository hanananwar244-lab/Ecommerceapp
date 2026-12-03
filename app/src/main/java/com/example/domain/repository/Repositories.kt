package com.example.domain.repository

import android.content.Context
import com.example.domain.model.AppNotification
import com.example.domain.model.AuthUser
import com.example.domain.model.CategoryMenuNode
import com.example.domain.model.CustomerOrder
import com.example.domain.model.CustomerProfile
import com.example.domain.model.DeliveryAddressInput
import com.example.domain.model.Product
import com.example.domain.model.ProductFilter
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.domain.model.PromotionalBanner
import com.example.domain.model.SavedAddress
import com.example.domain.model.ShoppingCart
import com.example.domain.model.StoreCollection
import com.example.domain.model.WishlistProduct
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
data class HomeShowcaseData(
    val banners: List<PromotionalBanner>,
    val collections: List<StoreCollection>,
    val newArrivals: List<Product>,
    val bestSellers: List<Product>,
    val trendingProducts: List<Product>,
    val featuredProducts: List<Product>,
    val saleProducts: List<Product>,
)

interface ProductRepository {
    suspend fun getCachedHomeShowcase(): HomeShowcaseData?
    suspend fun getHomeShowcase(forceRefresh: Boolean = false): Result<HomeShowcaseData>
    suspend fun searchAndFilterProducts(filter: ProductFilter): Result<List<Product>>
    suspend fun getProductByHandle(handle: String): Result<Product>
    fun observeRecentlyViewedHandles(): Flow<List<String>>
    suspend fun recordProductViewed(handle: String)
    suspend fun getProductsByHandles(handles: List<String>): Result<List<Product>>
    fun observeRecentSearches(): Flow<List<String>>
    suspend fun addRecentSearch(query: String)
    suspend fun clearRecentSearches()
}

interface CollectionRepository {
    suspend fun getCollections(forceRefresh: Boolean = false): Result<List<StoreCollection>>
    suspend fun getCategoryMenu(forceRefresh: Boolean = false): Result<List<CategoryMenuNode>>
    suspend fun getCollectionWithProducts(
        handle: String,
        filter: ProductFilter = ProductFilter(collectionHandle = handle),
    ): Result<Pair<StoreCollection, List<Product>>>
}

interface CartRepository {
    val cart: Flow<ShoppingCart>
    suspend fun refreshCart(): Result<ShoppingCart>
    suspend fun addToCart(variantId: String, quantity: Int = 1): Result<ShoppingCart>
    suspend fun updateLineQuantity(lineId: String, quantity: Int): Result<ShoppingCart>
    suspend fun removeLine(lineId: String): Result<ShoppingCart>
    suspend fun prepareCheckout(address: DeliveryAddressInput): Result<ShoppingCart>
    suspend fun clearLocalCartReference()
}

interface WishlistRepository {
    fun observeWishlist(userId: String?): Flow<List<WishlistProduct>>
    suspend fun toggleWishlist(userId: String?, product: Product): Result<Boolean>
    suspend fun removeFromWishlist(userId: String?, productId: String): Result<Unit>
    suspend fun syncGuestWishlistToUser(userId: String): Result<Unit>
}

interface OrderRepository {
    fun observeOrders(userId: String): Flow<List<CustomerOrder>>
    fun observeTrackableOrders(userId: String?): Flow<List<CustomerOrder>>
    suspend fun getOrderById(userId: String, orderId: String): Result<CustomerOrder?>
    suspend fun getTrackableOrderById(userId: String?, orderId: String): Result<CustomerOrder?>
    suspend fun recordPendingShopifyCheckoutOrder(
        userId: String?,
        cart: ShoppingCart,
        address: DeliveryAddressInput,
    ): Result<CustomerOrder>
}

interface CustomerRepository {
    fun observeProfile(userId: String): Flow<CustomerProfile?>
    suspend fun ensureProfileExists(user: AuthUser): Result<Unit>
    suspend fun updateProfile(
        userId: String,
        displayName: String,
        phone: String,
        shopifyCustomerEmail: String?,
        notificationsEnabled: Boolean,
    ): Result<Unit>
    fun observeAddresses(userId: String): Flow<List<SavedAddress>>
    suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit>
    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit>
}

interface NotificationRepository {
    fun observeNotifications(userId: String?): Flow<List<AppNotification>>
    suspend fun markAsRead(userId: String?, notificationId: String): Result<Unit>
    suspend fun addLocalOrRemoteNotification(userId: String?, notification: AppNotification): Result<Unit>
}

interface ReviewRepository {
    fun observeReviews(productHandle: String): Flow<List<ProductReview>>
    suspend fun getRatingSummary(productHandle: String): Result<ProductRatingSummary>
    suspend fun getRatingSummaries(productHandles: List<String>): Map<String, ProductRatingSummary>
    suspend fun submitReview(
        productHandle: String,
        productTitle: String,
        rating: Int,
        comment: String,
        photoUrls: List<String> = emptyList(),
        fabricAspects: List<String> = emptyList(),
    ): Result<Unit>
    suspend fun deleteReview(reviewId: String): Result<Unit>
}

interface AuthRepository {
    val authUserFlow: Flow<AuthUser?>
    val currentUser: AuthUser?
    suspend fun attemptAutoSignIn(context: Context): Boolean
    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun signUpWithEmail(fullName: String, email: String, password: String): Result<AuthUser>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun signOut(context: Context)
}
