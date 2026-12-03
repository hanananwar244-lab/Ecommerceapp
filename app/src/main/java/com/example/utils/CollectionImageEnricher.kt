package com.example.utils

import com.example.domain.model.Product
import com.example.domain.model.StoreCollection

object CollectionImageEnricher {

    /**
     * Populates each category/collection card with the most popular (best-selling) product's image
     * from that category, falling back gracefully to collection artwork/banner image if needed.
     */
    fun enrichWithPopularProductImages(
        collections: List<StoreCollection>,
        bestSellingImageByHandle: Map<String, String> = emptyMap(),
        bestSellers: List<Product> = emptyList(),
        allProducts: List<Product> = emptyList(),
    ): List<StoreCollection> {
        val rankedProducts = (bestSellers + allProducts).distinctBy { it.id }
        return collections.map { col ->
            val handleKey = col.handle.lowercase()
            val directPopular = bestSellingImageByHandle[handleKey]?.takeIf { it.isNotBlank() }
                ?: bestSellingImageByHandle[col.handle]?.takeIf { it.isNotBlank() }

            val matchedPopular = directPopular ?: findMatchingProductImage(col, rankedProducts)
            if (!matchedPopular.isNullOrBlank()) {
                col.copy(imageUrl = matchedPopular)
            } else {
                col
            }
        }
    }

    /**
     * Sorts collections so categories appearing in Dawood Designers' storefront navigation menu
     * appear first in the exact shop menu order, followed by remaining store collections.
     */
    fun orderByShopMenu(
        collections: List<StoreCollection>,
        menuHandles: List<String>,
        menuTitles: List<String> = emptyList(),
    ): List<StoreCollection> {
        if (collections.isEmpty() || (menuHandles.isEmpty() && menuTitles.isEmpty())) {
            return collections
        }
        val handleRank = mutableMapOf<String, Int>()
        menuHandles.forEachIndexed { idx, h ->
            val key = h.trim().lowercase()
            if (key.isNotBlank() && !handleRank.containsKey(key)) {
                handleRank[key] = idx
            }
        }
        val titleRank = mutableMapOf<String, Int>()
        menuTitles.forEachIndexed { idx, t ->
            val key = t.trim().lowercase()
            if (key.isNotBlank() && !titleRank.containsKey(key)) {
                titleRank[key] = idx
            }
        }

        return collections.sortedWith(
            compareBy<StoreCollection>(
                { col ->
                    handleRank[col.handle.trim().lowercase()]
                        ?: titleRank[col.title.trim().lowercase()]
                        ?: Int.MAX_VALUE
                },
                { col ->
                    if (col.handle.equals("all", ignoreCase = true) ||
                        col.handle.equals("frontpage", ignoreCase = true)
                    ) 1 else 0
                },
            )
        )
    }

    private fun findMatchingProductImage(
        col: StoreCollection,
        rankedProducts: List<Product>,
    ): String? {
        val normalizedHandle = col.handle.trim().lowercase()
        val normalizedTitle = col.title.trim().lowercase()
        if (normalizedHandle.isBlank() && normalizedTitle.isBlank()) return null

        // Priority 1: Explicit collection membership
        rankedProducts.firstOrNull { product ->
            !product.primaryImageUrl.isNullOrBlank() &&
                product.collections.any { it.equals(normalizedHandle, ignoreCase = true) }
        }?.primaryImageUrl?.let { return it }

        // Priority 2: Tag or product type exact/partial match
        rankedProducts.firstOrNull { product ->
            !product.primaryImageUrl.isNullOrBlank() && (
                (normalizedTitle.length >= 3 && product.productType.contains(normalizedTitle, ignoreCase = true)) ||
                    product.tags.any {
                        it.equals(normalizedHandle, ignoreCase = true) ||
                            (normalizedTitle.length >= 3 && it.contains(normalizedTitle, ignoreCase = true))
                    } ||
                    (normalizedTitle.length >= 3 && product.title.contains(normalizedTitle, ignoreCase = true))
                )
        }?.primaryImageUrl?.let { return it }

        return null
    }
}
