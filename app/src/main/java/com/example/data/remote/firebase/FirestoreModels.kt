package com.example.data.remote.firebase

import androidx.annotation.Keep
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerOrder
import com.example.domain.model.CustomerProfile
import com.example.domain.model.NotificationType
import com.example.domain.model.SavedAddress
import com.example.domain.model.WishlistProduct
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val shopifyCustomerEmail: String = "",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): CustomerProfile = CustomerProfile(
        userId = userId.ifBlank { id },
        displayName = displayName,
        email = email,
        phone = phone,
        photoUrl = photoUrl.takeIf { it.isNotBlank() },
        shopifyCustomerEmail = shopifyCustomerEmail.takeIf { it.isNotBlank() },
        notificationsEnabled = notificationsEnabled,
    )
}

@Keep
@IgnoreExtraProperties
data class DeliveryAddressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): SavedAddress = SavedAddress(
        id = id,
        label = label,
        fullName = fullName,
        phone = phone,
        province = province,
        city = city,
        area = area,
        streetAddress = streetAddress,
        postalCode = postalCode,
        deliveryInstructions = deliveryInstructions,
        defaultAddress = defaultAddress,
    )
}

@Keep
@IgnoreExtraProperties
data class WishlistItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productHandle: String = "",
    val title: String = "",
    val pricePkr: Double = 0.0,
    val compareAtPricePkr: Double? = null,
    val imageUrl: String = "",
    val availableForSale: Boolean = true,
    val vendor: String = "Dawood Designers",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): WishlistProduct = WishlistProduct(
        productId = id,
        productHandle = productHandle,
        title = title,
        pricePkr = pricePkr,
        compareAtPricePkr = compareAtPricePkr,
        imageUrl = imageUrl.takeIf { it.isNotBlank() },
        availableForSale = availableForSale,
        vendor = vendor,
    )
}

@Keep
@IgnoreExtraProperties
data class CustomerOrderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val checkoutId: String = "",
    val checkoutUrl: String = "",
    val subtotalPkr: Double = 0.0,
    val shippingPkr: Double = 0.0,
    val totalPkr: Double = 0.0,
    val paymentMethod: String = "Cash on Delivery (COD)",
    val financialStatus: String = "PENDING",
    val fulfillmentStatus: String = "UNFULFILLED",
    val trackingNumber: String = "",
    val trackingUrl: String = "",
    val shippingAddressSummary: String = "",
    val itemCount: Long = 1L,
    val itemsSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): CustomerOrder = CustomerOrder(
        id = id,
        orderNumber = orderNumber,
        checkoutId = checkoutId.takeIf { it.isNotBlank() },
        checkoutUrl = checkoutUrl.takeIf { it.isNotBlank() },
        subtotalPkr = subtotalPkr,
        shippingPkr = shippingPkr,
        totalPkr = totalPkr,
        paymentMethod = paymentMethod,
        financialStatus = financialStatus,
        fulfillmentStatus = fulfillmentStatus,
        trackingNumber = trackingNumber.takeIf { it.isNotBlank() },
        trackingUrl = trackingUrl.takeIf { it.isNotBlank() },
        shippingAddressSummary = shippingAddressSummary,
        itemCount = itemCount.toInt().coerceAtLeast(1),
        itemsSummary = itemsSummary,
        createdAtMillis = createdAt?.toDate()?.time ?: 0L,
    )
}

@Keep
@IgnoreExtraProperties
data class NotificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.PROMO.name,
    val targetId: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): AppNotification = AppNotification(
        id = id,
        title = title,
        body = body,
        type = NotificationType.entries.firstOrNull { it.name == type } ?: NotificationType.PROMO,
        targetId = targetId.takeIf { it.isNotBlank() },
        readStatus = readStatus,
        createdAtMillis = createdAt?.toDate()?.time ?: 0L,
    )
}

@Keep
@IgnoreExtraProperties
data class ProductReviewDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productHandle: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val photoUrls: List<String> = emptyList(),
    val fabricAspects: List<String> = emptyList(),
    val verifiedPurchase: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): com.example.domain.model.ProductReview =
        com.example.domain.model.ProductReview(
            id = id,
            userId = userId,
            productHandle = productHandle,
            authorName = authorName.ifBlank { "Dawood Customer" },
            authorPhotoUrl = authorPhotoUrl.takeIf { it.isNotBlank() },
            rating = rating.toInt().coerceIn(1, 5),
            comment = comment,
            photoUrls = photoUrls.filter { it.isNotBlank() }.take(2),
            fabricAspects = fabricAspects.filter { it.isNotBlank() }.take(5),
            verifiedPurchase = verifiedPurchase,
            createdAtMillis = createdAt?.toDate()?.time ?: 0L,
        )
}

