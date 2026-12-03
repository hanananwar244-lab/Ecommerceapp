package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerOrder
import com.example.domain.model.NotificationType
import com.example.domain.model.ShoppingCart
import com.example.domain.model.WishlistProduct
import com.example.domain.repository.HomeShowcaseData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dawoodDataStore: DataStore<Preferences> by preferencesDataStore(name = "dawood_designers_prefs")

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
data class LocalWishlistRecord(
    val productId: String,
    val productHandle: String,
    val title: String,
    val pricePkr: Double,
    val compareAtPricePkr: Double? = null,
    val imageUrl: String? = null,
    val availableForSale: Boolean = true,
    val vendor: String = "Dawood Designers",
)

@Serializable
data class LocalNotificationRecord(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val targetId: String? = null,
    val readStatus: Boolean = false,
    val createdAtMillis: Long = 0L,
)

class LocalPreferencesStore(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_PREF = stringPreferencesKey("theme_pref")
        val SHOPIFY_CART_ID = stringPreferencesKey("shopify_cart_id")
        val GUEST_WISHLIST = stringPreferencesKey("guest_wishlist")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val RECENTLY_VIEWED = stringPreferencesKey("recently_viewed")
        val GUEST_NOTIFICATIONS = stringPreferencesKey("guest_notifications")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val CACHED_HOME_SHOWCASE = stringPreferencesKey("cached_home_showcase")
        val GUEST_ORDERS = stringPreferencesKey("guest_orders")
        val LOCAL_CART = stringPreferencesKey("local_cart")
    }

    val onboardingCompleted: Flow<Boolean> = context.dawoodDataStore.data.map {
        it[Keys.ONBOARDING_DONE] ?: false
    }

    val themePreference: Flow<ThemePreference> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_PREF] ?: ThemePreference.LIGHT.name
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.LIGHT
    }

    val shopifyCartId: Flow<String?> = context.dawoodDataStore.data.map {
        it[Keys.SHOPIFY_CART_ID]?.takeIf { id -> id.isNotBlank() }
    }

    val notificationsEnabled: Flow<Boolean> = context.dawoodDataStore.data.map {
        it[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val recentSearches: Flow<List<String>> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_SEARCHES] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    val recentlyViewedHandles: Flow<List<String>> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENTLY_VIEWED] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    val guestWishlist: Flow<List<WishlistProduct>> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.GUEST_WISHLIST] ?: return@map emptyList()
        runCatching {
            json.decodeFromString<List<LocalWishlistRecord>>(raw).map {
                WishlistProduct(
                    productId = it.productId,
                    productHandle = it.productHandle,
                    title = it.title,
                    pricePkr = it.pricePkr,
                    compareAtPricePkr = it.compareAtPricePkr,
                    imageUrl = it.imageUrl,
                    availableForSale = it.availableForSale,
                    vendor = it.vendor,
                )
            }
        }.getOrDefault(emptyList())
    }

    val guestNotifications: Flow<List<AppNotification>> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.GUEST_NOTIFICATIONS] ?: return@map emptyList()
        runCatching {
            json.decodeFromString<List<LocalNotificationRecord>>(raw).map {
                AppNotification(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    type = NotificationType.entries.firstOrNull { t -> t.name == it.type }
                        ?: NotificationType.PROMO,
                    targetId = it.targetId,
                    readStatus = it.readStatus,
                    createdAtMillis = it.createdAtMillis,
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dawoodDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.dawoodDataStore.edit { it[Keys.THEME_PREF] = pref.name }
    }

    suspend fun setShopifyCartId(cartId: String?) {
        context.dawoodDataStore.edit {
            if (cartId.isNullOrBlank()) it.remove(Keys.SHOPIFY_CART_ID)
            else it[Keys.SHOPIFY_CART_ID] = cartId
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dawoodDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun saveFcmToken(token: String) {
        context.dawoodDataStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        context.dawoodDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            }.orEmpty()
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) }).take(10)
            prefs[Keys.RECENT_SEARCHES] = json.encodeToString(updated)
        }
    }

    suspend fun clearRecentSearches() {
        context.dawoodDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun recordViewedHandle(handle: String) {
        if (handle.isBlank()) return
        context.dawoodDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_VIEWED]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            }.orEmpty()
            val updated = (listOf(handle) + current.filterNot { it == handle }).take(12)
            prefs[Keys.RECENTLY_VIEWED] = json.encodeToString(updated)
        }
    }

    suspend fun setGuestWishlist(items: List<WishlistProduct>) {
        context.dawoodDataStore.edit { prefs ->
            val records = items.map {
                LocalWishlistRecord(
                    productId = it.productId,
                    productHandle = it.productHandle,
                    title = it.title,
                    pricePkr = it.pricePkr,
                    compareAtPricePkr = it.compareAtPricePkr,
                    imageUrl = it.imageUrl,
                    availableForSale = it.availableForSale,
                    vendor = it.vendor,
                )
            }
            prefs[Keys.GUEST_WISHLIST] = json.encodeToString(records)
        }
    }

    suspend fun addGuestNotification(notification: AppNotification) {
        context.dawoodDataStore.edit { prefs ->
            val current = prefs[Keys.GUEST_NOTIFICATIONS]?.let {
                runCatching { json.decodeFromString<List<LocalNotificationRecord>>(it) }.getOrNull()
            }.orEmpty()
            val record = LocalNotificationRecord(
                id = notification.id,
                title = notification.title,
                body = notification.body,
                type = notification.type.name,
                targetId = notification.targetId,
                readStatus = notification.readStatus,
                createdAtMillis = notification.createdAtMillis,
            )
            val updated = (listOf(record) + current.filterNot { it.id == notification.id }).take(40)
            prefs[Keys.GUEST_NOTIFICATIONS] = json.encodeToString(updated)
        }
    }

    suspend fun markGuestNotificationRead(notificationId: String) {
        context.dawoodDataStore.edit { prefs ->
            val current = prefs[Keys.GUEST_NOTIFICATIONS]?.let {
                runCatching { json.decodeFromString<List<LocalNotificationRecord>>(it) }.getOrNull()
            }.orEmpty()
            val updated = current.map {
                if (it.id == notificationId) it.copy(readStatus = true) else it
            }
            prefs[Keys.GUEST_NOTIFICATIONS] = json.encodeToString(updated)
        }
    }

    val localOrders: Flow<List<CustomerOrder>> = context.dawoodDataStore.data.map { prefs ->
        val raw = prefs[Keys.GUEST_ORDERS] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<CustomerOrder>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveLocalOrder(order: CustomerOrder) {
        context.dawoodDataStore.edit { prefs ->
            val current = prefs[Keys.GUEST_ORDERS]?.let {
                runCatching { json.decodeFromString<List<CustomerOrder>>(it) }.getOrNull()
            }.orEmpty()
            val updated = (listOf(order) + current.filterNot { it.id == order.id }).take(25)
            prefs[Keys.GUEST_ORDERS] = json.encodeToString(updated)
        }
    }

    suspend fun getLocalCart(): ShoppingCart? {
        val raw = context.dawoodDataStore.data
            .map { it[Keys.LOCAL_CART] }
            .firstOrNull() ?: return null
        return runCatching { json.decodeFromString<ShoppingCart>(raw) }.getOrNull()
    }

    suspend fun saveLocalCart(cart: ShoppingCart?) {
        context.dawoodDataStore.edit { prefs ->
            if (cart == null || cart.lines.isEmpty()) {
                prefs.remove(Keys.LOCAL_CART)
            } else {
                prefs[Keys.LOCAL_CART] = json.encodeToString(cart)
            }
        }
    }

    suspend fun getLocalOrderById(orderId: String): CustomerOrder? {
        return localOrders.firstOrNull()?.firstOrNull { it.id == orderId }
    }

    suspend fun getCachedHomeShowcase(): HomeShowcaseData? {
        val raw = context.dawoodDataStore.data
            .map { it[Keys.CACHED_HOME_SHOWCASE] }
            .firstOrNull() ?: return null
        return runCatching { json.decodeFromString<HomeShowcaseData>(raw) }.getOrNull()
    }

    suspend fun saveCachedHomeShowcase(showcase: HomeShowcaseData) {
        val compact = showcase.copy(
            banners = showcase.banners.take(5),
            collections = showcase.collections.take(40),
            newArrivals = showcase.newArrivals.take(8),
            bestSellers = showcase.bestSellers.take(8),
            trendingProducts = showcase.trendingProducts.take(8),
            featuredProducts = showcase.featuredProducts.take(8),
            saleProducts = showcase.saleProducts.take(8),
        )
        context.dawoodDataStore.edit {
            it[Keys.CACHED_HOME_SHOWCASE] = json.encodeToString(compact)
        }
    }
}
