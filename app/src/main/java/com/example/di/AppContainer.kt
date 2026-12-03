package com.example.di

import android.content.Context
import com.example.R
import com.example.data.local.LocalPreferencesStore
import com.example.data.remote.firebase.FirebaseAuthRepository
import com.example.data.remote.shopify.ShopifyService
import com.example.data.repository.FirebaseCustomerRepository
import com.example.data.repository.FirebaseNotificationRepository
import com.example.data.repository.FirebaseOrderRepository
import com.example.data.repository.FirebaseReviewRepository
import com.example.data.repository.FirebaseWishlistRepository
import com.example.data.repository.ShopifyCartRepository
import com.example.data.repository.ShopifyCollectionRepository
import com.example.data.repository.ShopifyProductRepository
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CartRepository
import com.example.domain.repository.CollectionRepository
import com.example.domain.repository.CustomerRepository
import com.example.domain.repository.NotificationRepository
import com.example.domain.repository.OrderRepository
import com.example.domain.repository.ProductRepository
import com.example.domain.repository.ReviewRepository
import com.example.domain.repository.WishlistRepository
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val localPreferencesStore: LocalPreferencesStore by lazy {
        LocalPreferencesStore(appContext)
    }

    private val firestore: FirebaseFirestore by lazy {
        val databaseId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
    }

    private val shopifyService: ShopifyService by lazy {
        ShopifyService()
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository()
    }

    val productRepository: ProductRepository by lazy {
        ShopifyProductRepository(shopifyService, localPreferencesStore)
    }

    val collectionRepository: CollectionRepository by lazy {
        ShopifyCollectionRepository(shopifyService)
    }

    val cartRepository: CartRepository by lazy {
        ShopifyCartRepository(
            shopifyService = shopifyService,
            localStore = localPreferencesStore,
            findProductByVariantId = { variantId ->
                (productRepository as? ShopifyProductRepository)?.findCachedProductByVariantId(variantId)
            },
        )
    }

    val wishlistRepository: WishlistRepository by lazy {
        FirebaseWishlistRepository(firestore, localPreferencesStore)
    }

    val orderRepository: OrderRepository by lazy {
        FirebaseOrderRepository(firestore, localPreferencesStore)
    }

    val customerRepository: CustomerRepository by lazy {
        FirebaseCustomerRepository(firestore)
    }

    val notificationRepository: NotificationRepository by lazy {
        FirebaseNotificationRepository(firestore, localPreferencesStore)
    }

    val reviewRepository: ReviewRepository by lazy {
        FirebaseReviewRepository(firestore)
    }
}
