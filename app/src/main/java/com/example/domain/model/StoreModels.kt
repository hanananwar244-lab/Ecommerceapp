package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Money(
    val amount: Double,
    val currencyCode: String = "PKR",
)

@Serializable
data class ProductImage(
    val id: String,
    val url: String,
    val altText: String? = null,
)

@Serializable
data class ProductOption(
    val id: String,
    val name: String,
    val values: List<String>,
)

@Serializable
data class SelectedOption(
    val name: String,
    val value: String,
)

@Serializable
data class ProductVariant(
    val id: String,
    val title: String,
    val sku: String? = null,
    val price: Money,
    val compareAtPrice: Money? = null,
    val availableForSale: Boolean,
    val quantityAvailable: Int? = null,
    val selectedOptions: List<SelectedOption> = emptyList(),
    val imageUrl: String? = null,
)

@Serializable
data class Product(
    val id: String,
    val handle: String,
    val title: String,
    val description: String,
    val descriptionHtml: String = "",
    val vendor: String = "Dawood Designers",
    val productType: String = "",
    val tags: List<String> = emptyList(),
    val availableForSale: Boolean,
    val price: Money,
    val compareAtPrice: Money? = null,
    val images: List<ProductImage> = emptyList(),
    val options: List<ProductOption> = emptyList(),
    val variants: List<ProductVariant> = emptyList(),
    val collections: List<String> = emptyList(),
) {
    val primaryImageUrl: String?
        get() = images.firstOrNull()?.url ?: variants.firstOrNull { !it.imageUrl.isNullOrBlank() }?.imageUrl

    val hasDiscount: Boolean
        get() = compareAtPrice != null && compareAtPrice.amount > price.amount

    val discountPercent: Int?
        get() {
            val compare = compareAtPrice?.amount ?: return null
            if (compare <= price.amount || compare <= 0.0) return null
            return (((compare - price.amount) / compare) * 100.0).toInt().coerceIn(1, 95)
        }
}

@Serializable
data class StoreCollection(
    val id: String,
    val handle: String,
    val title: String,
    val description: String,
    val imageUrl: String? = null,
    val productCount: Int? = null,
)

@Serializable
data class PromotionalBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val targetCollectionHandle: String? = null,
    val targetProductHandle: String? = null,
    val imageUrl: String? = null,
)

enum class ProductSortOrder(val label: String) {
    NEWEST("Newest"),
    BEST_SELLING("Best Selling"),
    PRICE_LOW_TO_HIGH("Price: Low to High"),
    PRICE_HIGH_TO_LOW("Price: High to Low"),
    RELEVANCE("Relevance"),
}

data class ProductFilter(
    val query: String = "",
    val collectionHandle: String? = null,
    val brandVendor: String? = null,
    val minPricePkr: Double? = null,
    val maxPricePkr: Double? = null,
    val selectedSize: String? = null,
    val selectedColor: String? = null,
    val inStockOnly: Boolean = false,
    val sortOrder: ProductSortOrder = ProductSortOrder.NEWEST,
)

@Serializable
data class CartLine(
    val id: String,
    val merchandiseId: String,
    val productId: String,
    val productHandle: String,
    val title: String,
    val variantTitle: String,
    val selectedOptions: List<SelectedOption> = emptyList(),
    val quantity: Int,
    val price: Money,
    val lineTotal: Money,
    val imageUrl: String? = null,
    val availableForSale: Boolean = true,
)

@Serializable
data class ShoppingCart(
    val id: String? = null,
    val checkoutUrl: String? = null,
    val lines: List<CartLine> = emptyList(),
    val subtotal: Money = Money(0.0),
    val discountAmount: Money? = null,
    val estimatedShipping: Money? = null,
    val total: Money = Money(0.0),
    val discountCodes: List<String> = emptyList(),
) {
    val totalQuantity: Int
        get() = lines.sumOf { it.quantity }
}

data class DeliveryAddressInput(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val province: String = "Punjab",
    val city: String = "",
    val area: String = "",
    val streetAddress: String = "",
    val postalCode: String = "",
    val deliveryInstructions: String = "",
)

data class SavedAddress(
    val id: String = "",
    val label: String = "Home",
    val fullName: String = "",
    val phone: String = "",
    val province: String = "Punjab",
    val city: String = "",
    val area: String = "",
    val streetAddress: String = "",
    val postalCode: String = "",
    val deliveryInstructions: String = "",
    val defaultAddress: Boolean = false,
)

@Serializable
data class CustomerOrder(
    val id: String = "",
    val orderNumber: String = "",
    val checkoutId: String? = null,
    val checkoutUrl: String? = null,
    val subtotalPkr: Double = 0.0,
    val shippingPkr: Double = 0.0,
    val totalPkr: Double = 0.0,
    val paymentMethod: String = "Cash on Delivery (COD)",
    val financialStatus: String = "PENDING",
    val fulfillmentStatus: String = "UNFULFILLED",
    val trackingNumber: String? = null,
    val trackingUrl: String? = null,
    val shippingAddressSummary: String = "",
    val itemCount: Int = 1,
    val itemsSummary: String = "",
    val createdAtMillis: Long = 0L,
)

enum class NotificationType {
    COLLECTION,
    PRODUCT,
    PROMO,
    ORDER,
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: NotificationType,
    val targetId: String? = null,
    val readStatus: Boolean = false,
    val createdAtMillis: Long = 0L,
)

data class WishlistProduct(
    val productId: String,
    val productHandle: String,
    val title: String,
    val pricePkr: Double,
    val compareAtPricePkr: Double? = null,
    val imageUrl: String? = null,
    val availableForSale: Boolean = true,
    val vendor: String = "Dawood Designers",
)

data class CustomerProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String? = null,
    val shopifyCustomerEmail: String? = null,
    val notificationsEnabled: Boolean = true,
)

data class AuthUser(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?,
)

@Serializable
data class CategorySubItem(
    val id: String,
    val title: String,
    val collectionHandle: String = "",
    val queryFilter: String = "",
    val imageUrl: String? = null,
)

@Serializable
data class CategoryMenuNode(
    val id: String,
    val title: String,
    val collectionHandle: String = "",
    val imageUrl: String? = null,
    val productCount: Int? = null,
    val subcategories: List<CategorySubItem> = emptyList(),
)

data class ProductReview(
    val id: String,
    val userId: String,
    val productHandle: String,
    val authorName: String,
    val authorPhotoUrl: String? = null,
    val rating: Int,
    val comment: String,
    val photoUrls: List<String> = emptyList(),
    val fabricAspects: List<String> = emptyList(),
    val verifiedPurchase: Boolean = false,
    val createdAtMillis: Long = 0L,
)

data class ProductRatingSummary(
    val productHandle: String,
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val starCounts: Map<Int, Int> = emptyMap(),
    val isSamplePreview: Boolean = false,
) {
    val hasReviews: Boolean
        get() = reviewCount > 0 && averageRating > 0.0
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val isConfigMissing: Boolean = false) : UiState<Nothing>
}

