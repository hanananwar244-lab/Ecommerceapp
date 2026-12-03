package com.example.data.remote.shopify

import com.example.domain.model.CartLine
import com.example.domain.model.Money
import com.example.domain.model.Product
import com.example.domain.model.ProductImage
import com.example.domain.model.ProductOption
import com.example.domain.model.ProductVariant
import com.example.domain.model.PromotionalBanner
import com.example.domain.model.SelectedOption
import com.example.domain.model.ShoppingCart
import com.example.domain.model.StoreCollection

object ShopifyMappers {

    fun MoneyDto.toDomain(): Money = Money(
        amount = amount.toDoubleOrNull() ?: 0.0,
        currencyCode = currencyCode.ifBlank { "PKR" },
    )

    fun ProductDto.toDomain(): Product {
        val domainPrice = priceRange.minVariantPrice.toDomain()
        val comparePrice = compareAtPriceRange?.minVariantPrice?.toDomain()
            ?.takeIf { it.amount > domainPrice.amount }

        return Product(
            id = id,
            handle = handle,
            title = title,
            description = description,
            descriptionHtml = descriptionHtml,
            vendor = vendor.ifBlank { "Dawood Designers" },
            productType = productType,
            tags = tags,
            availableForSale = availableForSale,
            price = domainPrice,
            compareAtPrice = comparePrice,
            images = images.edges.map { edge ->
                ProductImage(
                    id = edge.node.id ?: edge.node.url,
                    url = edge.node.url,
                    altText = edge.node.altText,
                )
            },
            options = options.map { opt ->
                ProductOption(
                    id = opt.id,
                    name = opt.name,
                    values = opt.values,
                )
            },
            variants = variants.edges.map { edge ->
                val v = edge.node
                val vPrice = v.price.toDomain()
                val vCompare = v.compareAtPrice?.toDomain()?.takeIf { it.amount > vPrice.amount }
                ProductVariant(
                    id = v.id,
                    title = v.title,
                    sku = v.sku,
                    price = vPrice,
                    compareAtPrice = vCompare,
                    availableForSale = v.availableForSale,
                    quantityAvailable = v.quantityAvailable,
                    selectedOptions = v.selectedOptions.map { SelectedOption(it.name, it.value) },
                    imageUrl = v.image?.url,
                )
            },
            collections = collections?.edges?.map { it.node.handle }.orEmpty(),
        )
    }

    fun CollectionDto.toDomain(): StoreCollection {
        val bestSellingProductImage = products?.edges
            ?.firstOrNull()
            ?.node
            ?.images
            ?.edges
            ?.firstOrNull()
            ?.node
            ?.url
            ?.takeIf { it.isNotBlank() }
        return StoreCollection(
            id = id,
            handle = handle,
            title = title,
            description = description,
            imageUrl = bestSellingProductImage ?: image?.url?.takeIf { it.isNotBlank() },
        )
    }

    data class CartTotals(
        val subtotal: Money,
        val discountAmount: Money?,
        val estimatedShipping: Money?,
        val total: Money,
    )

    fun computeCartTotals(
        subtotal: Money,
        backendTotal: Money,
        hasItems: Boolean,
        standardDeliveryFeePkr: Double = com.example.utils.ShopifyConfig.STANDARD_DELIVERY_FEE_PKR,
    ): CartTotals {
        val currency = subtotal.currencyCode.ifBlank { "PKR" }
        if (!hasItems || subtotal.amount <= 0.0) {
            return CartTotals(
                subtotal = Money(0.0, currency),
                discountAmount = null,
                estimatedShipping = null,
                total = Money(0.0, currency),
            )
        }

        val discountValue = (subtotal.amount - backendTotal.amount).takeIf { it > 0.01 }
        val discountMoney = discountValue?.let { Money(it, currency) }
        val afterDiscount = (subtotal.amount - (discountValue ?: 0.0)).coerceAtLeast(0.0)

        // If backend total already exceeds subtotal (shipping already added by backend), do NOT double-charge.
        val backendExtraShipping = (backendTotal.amount - subtotal.amount).takeIf { it > 0.01 }
        val shippingAmount = backendExtraShipping ?: standardDeliveryFeePkr
        val payableTotal = if (backendExtraShipping != null) {
            backendTotal.amount
        } else {
            afterDiscount + standardDeliveryFeePkr
        }

        return CartTotals(
            subtotal = Money(subtotal.amount, currency),
            discountAmount = discountMoney,
            estimatedShipping = Money(shippingAmount, currency),
            total = Money(payableTotal, currency),
        )
    }

    fun CartDto.toDomain(): ShoppingCart {
        val domainLines = lines.edges.map { edge ->
            val node = edge.node
            val m = node.merchandise
            CartLine(
                id = node.id,
                merchandiseId = m.id,
                productId = m.product.id,
                productHandle = m.product.handle,
                title = m.product.title,
                variantTitle = m.title,
                selectedOptions = m.selectedOptions.map { SelectedOption(it.name, it.value) },
                quantity = node.quantity,
                price = m.price.toDomain(),
                lineTotal = node.cost.totalAmount.toDomain(),
                imageUrl = m.image?.url,
                availableForSale = m.availableForSale,
            )
        }
        val totals = computeCartTotals(
            subtotal = cost.subtotalAmount.toDomain(),
            backendTotal = cost.totalAmount.toDomain(),
            hasItems = domainLines.isNotEmpty(),
        )
        return ShoppingCart(
            id = id.ifBlank { null },
            checkoutUrl = checkoutUrl.ifBlank { null },
            lines = domainLines,
            subtotal = totals.subtotal,
            discountAmount = totals.discountAmount,
            estimatedShipping = totals.estimatedShipping,
            total = totals.total,
            discountCodes = discountCodes.filter { it.applicable }.map { it.code },
        )
    }

    fun ShopAndBannersDataDto.toBanners(collections: List<StoreCollection>): List<PromotionalBanner> {
        val metaBanners = metaobjects?.edges?.mapNotNull { edge ->
            val fields = edge.node.fields.associateBy { it.key.lowercase() }
            val title = fields["title"]?.value?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val subtitle = fields["subtitle"]?.value.orEmpty()
            val cta = fields["cta_label"]?.value?.ifBlank { "Explore Collection" } ?: "Explore Collection"
            val targetHandle = fields["collection_handle"]?.value
            val imageUrl = fields["image"]?.reference?.image?.url
            PromotionalBanner(
                id = edge.node.id,
                title = title,
                subtitle = subtitle,
                ctaLabel = cta,
                targetCollectionHandle = targetHandle,
                imageUrl = imageUrl,
            )
        }.orEmpty()

        if (metaBanners.isNotEmpty()) return metaBanners

        // Derive banners dynamically from live Shopify collections & brand metadata (no hardcoded sale promises)
        val featuredCollections = collections.take(3)
        if (featuredCollections.isNotEmpty()) {
            return featuredCollections.map { col ->
                PromotionalBanner(
                    id = col.id,
                    title = col.title,
                    subtitle = col.description.ifBlank { shop?.description ?: "Dawood Designers Official Collection" },
                    ctaLabel = "Shop ${col.title}",
                    targetCollectionHandle = col.handle,
                    imageUrl = col.imageUrl ?: shop?.brand?.coverImage?.image?.url,
                )
            }
        }

        return listOf(
            PromotionalBanner(
                id = "shop_brand",
                title = shop?.name ?: "Dawood Designers",
                subtitle = shop?.description ?: "Timeless Pakistani Couture & Ready-to-Wear",
                ctaLabel = "Explore Collections",
                targetCollectionHandle = null,
                imageUrl = shop?.brand?.coverImage?.image?.url,
            )
        )
    }
}
